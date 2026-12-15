/**
 * Lane 5 — Uji kontrak proxy AI (mock) + billing per-tenant.
 * Jalan mandiri: `node --test proxy/ai-billing-server.test.js` (tanpa deps).
 */
const { describe, it } = require('node:test');
const assert = require('node:assert/strict');
const {
  AI_RENDER_WAJIB,
  BILLING_CATAT_WAJIB,
  medanHilang,
  renderMock,
  catatBilling,
  periksaBilling,
} = require('./ai-billing-server');

// Firestore palsu: runTransaction mengeksekusi langsung, koleksi Map.
function dbPalsu() {
  const toko = new Map();
  const doc = (koleksi, id) => {
    const kunci = `${koleksi}/${id}`;
    return {
      ref: kunci,
      data: () => toko.get(kunci),
    };
  };
  return {
    collection: (koleksi) => ({ doc: (id) => ({ path: `${koleksi}/${id}` }) }),
    runTransaction: async (fn) => {
      const tx = {
        get: async (ref) => {
          const v = toko.get(ref.path);
          return { exists: v !== undefined, data: () => v };
        },
        set: (ref, v) => { toko.set(ref.path, { ...(toko.get(ref.path) || {}), ...v }); },
      };
      return fn(tx);
    },
    _toko: toko,
  };
}

const req = (kepala, badan) => ({
  header: (nama) => kepala[nama] || '',
  body: badan,
});

const untenanValid = new Set(['t-awu', 't-bayu']);
const isTenantValid = async (t) => untenanValid.has(t);

describe('kontrak proxy ai + billing (lane-5)', () => {
  it('tanpa token app check ditolak 401 sebelum apa pun disentuh', async () => {
    let tersentuh = 0;
    const db = dbPalsu();
    const orisinal = db.runTransaction.bind(db);
    db.runTransaction = async (fn) => { tersentuh++; return orisinal(fn); };
    const r1 = await renderMock({
      verifyAppCheck: async () => true, isTenantValid,
      req: req({}, { tenantId: 't-awu', projectId: 'p', proposalId: 'i', gaya: 'tropis' }),
    });
    assert.equal(r1.status, 401);
    const r2 = await catatBilling({
      db, verifyAppCheck: async () => false, isTenantValid,
      req: req({ 'X-Firebase-Appcheck': 'palsu' }, { tenantId: 't-awu', fitur: 'render', jumlah: 1, kunci: 'k' }),
    });
    assert.equal(r2.status, 401);
    assert.equal(tersentuh, 0);
  });

  it('medan hilang dipetakan 400', async () => {
    const r = await renderMock({
      verifyAppCheck: async () => true, isTenantValid,
      req: req({ 'X-Firebase-Appcheck': 'tok' }, { tenantId: 't-awu' }),
    });
    assert.equal(r.status, 400);
    assert.ok(r.badan.pesan.includes('proposalId'));
  });

  it('tenant tak valid ditolak 403', async () => {
    const r = await renderMock({
      verifyAppCheck: async () => true, isTenantValid,
      req: req({ 'X-Firebase-Appcheck': 'tok' }, { tenantId: 'asing', projectId: 'p', proposalId: 'i', gaya: 'g' }),
    });
    assert.equal(r.status, 403);
  });

  it('render selalu mock lokal tanpa kunci api', async () => {
    const r = await renderMock({
      verifyAppCheck: async () => true, isTenantValid,
      req: req({ 'X-Firebase-Appcheck': 'tok' }, { tenantId: 't-awu', projectId: 'p', proposalId: 'i', gaya: 'tropis' }),
    });
    assert.equal(r.status, 200);
    assert.equal(r.badan.ok, true);
    assert.equal(r.badan.mock, true);
    assert.ok(r.badan.renderId.startsWith('mock-'));
    assert.ok(!JSON.stringify(r.badan).toLowerCase().includes('api_key'));
  });

  it('kuota habis dipetakan 429', async () => {
    const r = await renderMock({
      verifyAppCheck: async () => true, isTenantValid,
      cekKuota: async () => ({ cukup: false }),
      req: req({ 'X-Firebase-Appcheck': 'tok' }, { tenantId: 't-awu', projectId: 'p', proposalId: 'i', gaya: 'g' }),
    });
    assert.equal(r.status, 429);
  });

  it('billing per tenant terisolasi dan replay idempoten', async () => {
    const db = dbPalsu();
    const baik = async () => true;
    const catat = (tenant, fitur, jumlah, kunci) => catatBilling({
      db, verifyAppCheck: baik, isTenantValid,
      req: req({ 'X-Firebase-Appcheck': 'tok' }, { tenantId: tenant, fitur, jumlah, kunci }),
    });
    const a1 = await catat('t-awu', 'render', 2, 'k-1');
    assert.equal(a1.status, 200);
    assert.equal(a1.badan.pakaiBulanIni, 2);
    const replay = await catat('t-awu', 'render', 2, 'k-1');
    assert.equal(replay.badan.pakaiBulanIni, 2);
    assert.equal(replay.badan.hitunganBaru, false);
    await catat('t-bayu', 'render', 5, 'k-2');
    const cek = async (tenant, fitur) => periksaBilling({
      db, verifyAppCheck: baik, isTenantValid,
      req: req({ 'X-Firebase-Appcheck': 'tok' }, { tenantId: tenant, fitur }),
    });
    assert.equal((await cek('t-awu', 'render')).badan.pakaiBulanIni, 2);
    assert.equal((await cek('t-bayu', 'render')).badan.pakaiBulanIni, 5);
    assert.equal((await cek('t-awu', 'proposal-pdf')).badan.pakaiBulanIni, 0);
  });

  it('jumlah tak valid ditolak 400 tanpa hitungan', async () => {
    const db = dbPalsu();
    for (const jumlah of [0, -3, 1.5, 'banyak']) {
      const r = await catatBilling({
        db, verifyAppCheck: async () => true, isTenantValid,
        req: req({ 'X-Firebase-Appcheck': 'tok' }, { tenantId: 't-awu', fitur: 'render', jumlah, kunci: `k-${jumlah}` }),
      });
      assert.equal(r.status, 400, `jumlah ${jumlah}`);
    }
    const cek = await periksaBilling({
      db, verifyAppCheck: async () => true, isTenantValid,
      req: req({ 'X-Firebase-Appcheck': 'tok' }, { tenantId: 't-awu', fitur: 'render' }),
    });
    assert.equal(cek.badan.pakaiBulanIni, 0);
  });

  it('medan wajib kotlin dan js selaras', async () => {
    assert.deepEqual([...AI_RENDER_WAJIB].sort(), ['gaya', 'projectId', 'proposalId', 'tenantId']);
    assert.deepEqual([...BILLING_CATAT_WAJIB].sort(), ['fitur', 'jumlah', 'kunci', 'tenantId']);
    assert.deepEqual(medanHilang({ tenantId: 't' }, BILLING_CATAT_WAJIB), ['fitur', 'jumlah', 'kunci']);
  });
});
