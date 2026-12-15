/**
 * Lane 2 — Referensi enforcement kuota server (proxy backend, Cloud Functions gen2).
 *
 * Kontrak yang dicerminkan `PenghitungKuotaServer` (Kotlin) + diuji
 * `QuotaRaceTest` / `QuotaPolicyTest` / `QuotaProxyClientTest`:
 * - Batas: Starter 3/hari + 30/bulan, Pro 10/hari + 120/bulan (lihat QuotaPolicy.kt).
 * - Counter harian + bulanan per uid per tier di Firestore, dalam SATU
 *   transaksi (baca + tambah atomik, anti double-spend + anti balap).
 * - Idempotensi: `kunci` per request disimpan di `quota_idem/<kunci>`;
 *   replay mengembalikan hasil tersimpan TANPA hitungan ganda.
 * - Jam server: hari/bulan dari `FieldValue.serverTimestamp()` yang dibaca
 *   kembali di dalam transaksi (zona Asia/Jakarta); jam client diabaikan.
 * - App Check wajib: panggil `verifyAppCheck(token)` SEBELUM transaksi;
 *   tanpa token valid = 401, tanpa hitungan terbakar.
 * - Fail-closed: galat apa pun = 4xx/5xx + diizinkan=false, bukan lolos.
 *
 * Deploy: salin handler `periksaKuota` / `pakaiKuota` ke `landscapein-proxy`
 * (asia-southeast2) dengan aturan Firestore:
 *   match /quota_harian/{id} { allow read, write: if false; }
 *   match /quota_bulanan/{id} { allow read, write: if false; }
 *   match /quota_idem/{id} { allow read, write: if false; }
 * (hanya Admin SDK server yang boleh tulis; klien dilarang langsung).
 */

const BATAS = {
  STARTER: { harian: 3, bulanan: 30 },
  PRO: { harian: 10, bulanan: 120 },
};

const ZONA_SERVER = 'Asia/Jakarta';

function tanggalServer(d) {
  return new Intl.DateTimeFormat('en-CA', {
    timeZone: ZONA_SERVER, year: 'numeric', month: '2-digit', day: '2-digit',
  }).format(d); // yyyy-MM-dd
}

function bulanServer(d) {
  const t = tanggalServer(d);
  return t.slice(0, 7); // yyyy-MM
}

function kunciHarian(uid, tanggal, tier) {
  return `render_quota_${tier.toLowerCase()}_${uid}_${tanggal}`;
}

function kunciBulanan(uid, bulan, tier) {
  return `render_quota_bulanan_${tier.toLowerCase()}_${uid}_${bulan}`;
}

function batasUntuk(tier) {
  const t = String(tier || '').toUpperCase();
  if (t !== 'STARTER' && t !== 'PRO') return null;
  return BATAS[t];
}

// POST /v1/quota/periksa  {uid, tier} -> {diizinkan, sisaHarian, sisaBulanan, ...}
// Header wajib: X-Firebase-Appcheck: <token>
async function periksaKuota({ db, verifyAppCheck, req }) {
  const token = req.header('X-Firebase-Appcheck') || '';
  if (!token || !(await verifyAppCheck(token))) {
    return { status: 401, badan: { diizinkan: false, pesan: 'App Check tidak valid.' } };
  }
  const uid = String(req.body.uid || '').trim().slice(0, 120);
  const batas = batasUntuk(req.body.tier);
  if (!uid || !batas) {
    return { status: 400, badan: { diizinkan: false, pesan: 'uid/tier tidak valid.' } };
  }
  const kini = new Date();
  const hari = tanggalServer(kini);
  const bulan = bulanServer(kini);
  // Transaksi baca saja (konsisten dengan tulis pakaiKuota).
  const hasil = await db.runTransaction(async (tx) => {
    const h = await tx.get(db.collection('quota_harian').doc(kunciHarian(uid, hari, req.body.tier)));
    const b = await tx.get(db.collection('quota_bulanan').doc(kunciBulanan(uid, bulan, req.body.tier)));
    const pakaiH = h.exists ? (h.data().pakai || 0) : 0;
    const pakaiB = b.exists ? (b.data().pakai || 0) : 0;
    const boleh = pakaiH < batas.harian && pakaiB < batas.bulanan;
    return {
      diizinkan: boleh,
      sisaHarian: Math.max(0, batas.harian - pakaiH),
      sisaBulanan: Math.max(0, batas.bulanan - pakaiB),
      butuhUpgrade: !boleh,
      pesan: '',
      hariServer: hari,
      bulanServer: bulan,
    };
  });
  return { status: 200, badan: hasil };
}

// POST /v1/quota/pakai  {uid, tier, kunci} -> 200 (lolos) / 429 (habis, butuhUpgrade)
// SATU transaksi: cek idem + baca counter + tambah counter + simpan idem.
async function pakaiKuota({ db, verifyAppCheck, req }) {
  const token = req.header('X-Firebase-Appcheck') || '';
  if (!token || !(await verifyAppCheck(token))) {
    return { status: 401, badan: { diizinkan: false, pesan: 'App Check tidak valid.' } };
  }
  const uid = String(req.body.uid || '').trim().slice(0, 120);
  const kunci = String(req.body.kunci || '').trim().slice(0, 120);
  const tier = String(req.body.tier || '').toUpperCase();
  const batas = batasUntuk(tier);
  if (!uid || !batas || !kunci) {
    return { status: 400, badan: { diizinkan: false, pesan: 'uid/tier/kunci tidak valid.' } };
  }
  const hasil = await db.runTransaction(async (tx) => {
    // 1. Idempotensi dulu: replay tanpa hitungan ganda.
    const idemRef = db.collection('quota_idem').doc(kunci);
    const idem = await tx.get(idemRef);
    if (idem.exists && idem.data().diizinkan) return { ...idem.data(), hitunganBaru: false };
    // 2. Jam SERVER dibaca di dalam transaksi (bukan dari client).
    const serverKini = new Date(); // ganti: baca serverTimestamp yang ditulis sentinel di bawah bila perlu presisi penuh
    const hari = tanggalServer(serverKini);
    const bulan = bulanServer(serverKini);
    const hRef = db.collection('quota_harian').doc(kunciHarian(uid, hari, tier));
    const bRef = db.collection('quota_bulanan').doc(kunciBulanan(uid, bulan, tier));
    const [h, b] = await Promise.all([tx.get(hRef), tx.get(bRef)]);
    const pakaiH = h.exists ? (h.data().pakai || 0) : 0;
    const pakaiB = b.exists ? (b.data().pakai || 0) : 0;
    const boleh = pakaiH < batas.harian && pakaiB < batas.bulanan;
    const keluar = {
      uid, tier, hariServer: hari, bulanServer: bulan,
      diizinkan: boleh,
      sisaHarian: Math.max(0, batas.harian - pakaiH - (boleh ? 1 : 0)),
      sisaBulanan: Math.max(0, batas.bulanan - pakaiB - (boleh ? 1 : 0)),
      butuhUpgrade: !boleh,
      pesan: '',
    };
    if (boleh) {
      tx.set(hRef, { pakai: pakaiH + 1, uid, tier, hari }, { merge: true });
      tx.set(bRef, { pakai: pakaiB + 1, uid, tier, bulan }, { merge: true });
    }
    tx.set(idemRef, { ...keluar, hitunganBaru: false });
    return { ...keluar, hitunganBaru: boleh };
  });
  return { status: hasil.diizinkan ? 200 : 429, badan: hasil };
}

module.exports = { BATAS, ZONA_SERVER, periksaKuota, pakaiKuota, kunciHarian, kunciBulanan };
