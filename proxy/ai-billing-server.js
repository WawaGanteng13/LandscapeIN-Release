/**
 * Lane 5 — Proxy backend AI (mock) + billing counter per-tenant.
 *
 * Pasangan `BillingCounterServer` (Kotlin, cermin JVM) + `ProxyContract`
 * (path/header/medan/status) + `AiBillingProxyClient` (klien).
 *
 * Kontrak yang dicerminkan ketiganya:
 * - App Check wajib: panggil `verifyAppCheck(token)` SEBELUM counter,
 *   billing, atau AI disentuh; tanpa token valid = 401, tanpa hitungan
 *   terbakar.
 * - Render AI SELALU mock lokal (`mock: true`): tanpa kunci API berbayar
 *   di sisi mana pun. Ganti ke penyedia berbayar hanya bilaidez
 *   proyek memutuskan, bukan dari client.
 * - Billing: counter bulanan per tenant per fitur dalam SATU transaksi
 *   (baca + tambah atomik, anti double-spend + anti balap). Idempotensi:
 *   `kunci` per request disimpan di `billing_idem/<kunci>`; replay
 *   mengembalikan hasil tersimpan TANPA hitungan ganda.
 * - Jam server: bulan dari waktu server zona Asia/Jakarta; jam client
 *   diabaikan.
 * - Fail-closed: tenant tak valid, medan hilang, atau galat apa pun =
 *   4xx/5xx + diizinkan/ok=false, bukan lolos.
 */

const ZONA_SERVER = 'Asia/Jakarta';

function bulanServer(d) {
  const t = new Intl.DateTimeFormat('en-CA', {
    timeZone: ZONA_SERVER, year: 'numeric', month: '2-digit', day: '2-digit',
  }).format(d); // yyyy-MM-dd
  return t.slice(0, 7); // yyyy-MM
}

const AI_RENDER_WAJIB = ['tenantId', 'projectId', 'proposalId', 'gaya'];
const BILLING_CATAT_WAJIB = ['tenantId', 'fitur', 'jumlah', 'kunci'];
const BILLING_PERIKSA_WAJIB = ['tenantId', 'fitur'];

function medanHilang(badan, wajib) {
  return wajib.filter((k) => {
    const v = badan ? badan[k] : undefined;
    return v === undefined || v === null || String(v).trim() === '';
  });
}

function kunciBilling(tenantId, fitur, bulan) {
  return `billing_${String(fitur).trim().slice(0, 80)}_${String(tenantId).trim().slice(0, 120)}_${bulan}`;
}

// POST /v1/ai/render {tenantId, projectId, proposalId, gaya} -> {ok, mock:true, renderId}
// Selalu mock: tanpa panggilan AI berbayar. `cekKuota({uid, tier})` opsional:
// bila ada dan {cukup:false} -> 429.
async function renderMock({ verifyAppCheck, isTenantValid, cekKuota, req }) {
  const token = req.header('X-Firebase-Appcheck') || '';
  if (!token || !(await verifyAppCheck(token))) {
    return { status: 401, badan: { ok: false, mock: true, renderId: '', pesan: 'App Check tidak valid.' } };
  }
  const hilang = medanHilang(req.body, AI_RENDER_WAJIB);
  if (hilang.length > 0) {
    return { status: 400, badan: { ok: false, mock: true, renderId: '', pesan: `Medan hilang: ${hilang.join(', ')}.` } };
  }
  const tenantId = String(req.body.tenantId).trim();
  if (isTenantValid && !(await isTenantValid(tenantId))) {
    return { status: 403, badan: { ok: false, mock: true, renderId: '', pesan: 'Tenant tidak valid/aktif.' } };
  }
  if (cekKuota) {
    const cek = await cekKuota(req.body);
    if (!cek || cek.cukup === false) {
      return { status: 429, badan: { ok: false, mock: true, renderId: '', pesan: 'Jatah habis.' } };
    }
  }
  const renderId = `mock-${Date.now().toString(36)}-${Math.floor(Math.random() * 1e6).toString(36)}`;
  return { status: 200, badan: { ok: true, mock: true, renderId, pesan: '' } };
}

// POST /v1/billing/catat {tenantId, fitur, jumlah, kunci} -> 200 {ok, pakaiBulanIni, ...}
// SATU transaksi: idem dulu, lalu baca + tambah counter + simpan idem.
async function catatBilling({ db, verifyAppCheck, isTenantValid, req }) {
  const token = req.header('X-Firebase-Appcheck') || '';
  if (!token || !(await verifyAppCheck(token))) {
    return { status: 401, badan: { ok: false, pesan: 'App Check tidak valid.' } };
  }
  const hilang = medanHilang(req.body, BILLING_CATAT_WAJIB);
  if (hilang.length > 0) {
    return { status: 400, badan: { ok: false, pesan: `Medan hilang: ${hilang.join(', ')}.` } };
  }
  const tenantId = String(req.body.tenantId).trim().slice(0, 120);
  const fitur = String(req.body.fitur).trim().slice(0, 80);
  const jumlah = Number(req.body.jumlah);
  const kunci = String(req.body.kunci).trim().slice(0, 120);
  if (!tenantId || !fitur || !Number.isInteger(jumlah) || jumlah < 1 || jumlah > 10000 || !kunci) {
    return { status: 400, badan: { ok: false, pesan: 'tenantId/fitur/jumlah/kunci tidak valid.' } };
  }
  if (isTenantValid && !(await isTenantValid(tenantId))) {
    return { status: 403, badan: { ok: false, pesan: 'Tenant tidak valid/aktif.' } };
  }
  const hasil = await db.runTransaction(async (tx) => {
    const idemRef = db.collection('billing_idem').doc(kunci);
    const idem = await tx.get(idemRef);
    if (idem.exists && idem.data().ok) return { ...idem.data(), hitunganBaru: false };
    const bulan = bulanServer(new Date());
    const bRef = db.collection('billing_pakai').doc(kunciBilling(tenantId, fitur, bulan));
    const b = await tx.get(bRef);
    const pakai = (b.exists ? (b.data().pakai || 0) : 0) + jumlah;
    tx.set(bRef, { pakai, tenantId, fitur, bulan }, { merge: true });
    const keluar = { ok: true, tenantId, fitur, bulanServer: bulan, pakaiBulanIni: pakai, hitunganBaru: true };
    tx.set(idemRef, { ...keluar, hitunganBaru: false });
    return keluar;
  });
  return { status: 200, badan: hasil };
}

// POST /v1/billing/periksa {tenantId, fitur} -> 200 {ok, pakaiBulanIni, bulanServer}
async function periksaBilling({ db, verifyAppCheck, isTenantValid, req }) {
  const token = req.header('X-Firebase-Appcheck') || '';
  if (!token || !(await verifyAppCheck(token))) {
    return { status: 401, badan: { ok: false, pesan: 'App Check tidak valid.' } };
  }
  const hilang = medanHilang(req.body, BILLING_PERIKSA_WAJIB);
  if (hilang.length > 0) {
    return { status: 400, badan: { ok: false, pesan: `Medan hilang: ${hilang.join(', ')}.` } };
  }
  const tenantId = String(req.body.tenantId).trim();
  const fitur = String(req.body.fitur).trim();
  if (isTenantValid && !(await isTenantValid(tenantId))) {
    return { status: 403, badan: { ok: false, pesan: 'Tenant tidak valid/aktif.' } };
  }
  const bulan = bulanServer(new Date());
  const hasil = await db.runTransaction(async (tx) => {
    const b = await tx.get(db.collection('billing_pakai').doc(kunciBilling(tenantId, fitur, bulan)));
    return { ok: true, tenantId, fitur, bulanServer: bulan, pakaiBulanIni: b.exists ? (b.data().pakai || 0) : 0 };
  });
  return { status: 200, badan: hasil };
}

module.exports = {
  ZONA_SERVER,
  AI_RENDER_WAJIB,
  BILLING_CATAT_WAJIB,
  BILLING_PERIKSA_WAJIB,
  medanHilang,
  kunciBilling,
  bulanServer,
  renderMock,
  catatBilling,
  periksaBilling,
};
