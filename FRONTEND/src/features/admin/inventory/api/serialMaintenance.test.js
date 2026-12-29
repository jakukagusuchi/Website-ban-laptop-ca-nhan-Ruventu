import { before, after, test } from 'node:test';
import assert from 'node:assert/strict';
import { createServer } from 'vite';
import { withIdempotency } from '../../../../shared/services/mutationUtils.js';
import { nextWarehouseStatus } from './serialStatus.js';
let server, api, serials, previous;
before(async () => {
  previous = globalThis.localStorage;
  globalThis.localStorage = { getItem: () => 'token' };
  server = await createServer({
    configFile: false,
    cacheDir: 'node_modules/.vite-serial-maintenance',
    server: { middlewareMode: true, ws: false },
    appType: 'custom',
  });
  api = await server.ssrLoadModule('/src/features/admin/inventory/api/serialMaintenance.js');
  serials = await server.ssrLoadModule('/src/features/admin/inventory/api/serialApi.js');
});
after(async () => {
  globalThis.localStorage = previous;
  await server.close();
});
const ok = (data) => new Response(JSON.stringify({ data }));
test('only duplicate codes are handled as editable serial conflicts', () => {
  assert.equal(api.duplicateSerialError({status:409,message:'Mã serial đã tồn tại, kể cả mã đã hủy'}), true);
  assert.equal(api.duplicateSerialError({status:409,message:'Mã serial bị trùng hoặc vừa được giao dịch khác sử dụng'}), true);
  assert.equal(api.duplicateSerialError({status:409,message:'Mã serial vừa được thay đổi'}), false);
});
test('permissions require explicit flags and an active warehouse serial', () => {
  assert.equal(api.permissions({ trang_thai: 'TRONG_KHO' }).canRename, false);
  assert.equal(api.permissions({ trang_thai: 'TRONG_KHO', co_the_sua: true }).canRename, true);
  assert.equal(api.permissions({ trang_thai: 'DA_HUY', co_the_xoa: true }).canCancel, false);
  assert.equal(nextWarehouseStatus('DA_HUY'), null);
});
test('reject invalid changes before submission', () => {
  for (const value of ['', ' sn ', 'abc\t123', 'x'.repeat(101)])
    assert.throws(() => api.serialBody('SN', value, 'reason'));
  for (const reason of [' ', 'x'.repeat(151)])
    assert.throws(() => api.serialBody('SN', null, reason));
});
test('rename and cancellation send exact JSON and reuse one key after uncertain response', async (t) => {
  const calls = [];
  t.mock.method(globalThis, 'fetch', async (url, options) => {
    calls.push({ url, options });
    if (calls.length === 1) throw new Error('offline');
    return ok({ serial_id: 9 });
  });
  const slot = { current: null };
  const send = (key, body) => api.changeSerial(9, key, body);
  const rename = () => withIdempotency(slot, 'rename', api.serialBody(' A ', ' B ', ' fix '), send);
  await assert.rejects(rename());
  await rename();
  await withIdempotency(slot, 'cancel', api.serialBody('B', null, 'extra'), send);
  const keys = calls.map((c) => new Headers(c.options.headers).get('Idempotency-Key'));
  assert.ok(keys[0]);
  assert.equal(keys[0], keys[1]);
  assert.notEqual(keys[1], keys[2]);
  assert.deepEqual(
    calls.map((c) => c.options.method),
    ['PATCH', 'PATCH', 'DELETE']
  );
  assert.equal(calls[0].options.body, calls[1].options.body);
  assert.deepEqual(JSON.parse(calls[1].options.body), {
    so_serial_hien_tai: 'A',
    so_serial_moi: 'B',
    ly_do: 'fix',
  });
  assert.deepEqual(JSON.parse(calls[2].options.body), { so_serial_hien_tai: 'B', ly_do: 'extra' });
  assert.match(calls[2].url, /admin\/serials\/9$/);
});
test('history is scoped by order or serial and retains filters', async (t) => {
  const urls = [];
  t.mock.method(globalThis, 'fetch', async (url) => {
    urls.push(new URL(url, 'http://localhost'));
    return ok({ items: [] });
  });
  await api.getHistory({ orderId: 7 }, { page: 2, keyword: 'A&B' });
  await api.getHistory({ serialId: 5 }, { page: 0 });
  assert.equal(urls[0].pathname, '/api/v1/admin/purchase-orders/7/serial-history');
  assert.equal(urls[0].searchParams.get('keyword'), 'A&B');
  assert.equal(urls[0].searchParams.get('page'), '2');
  assert.equal(urls[1].pathname, '/api/v1/admin/serials/5/history');
});
test('sales exclude cancelled, recalled and assigned serials', async (t) => {
  const items = [
    { id: 1 },
    { id: 2, trang_thai: 'DA_HUY' },
    { id: 3, bi_thu_hoi: true },
    { id: 4, don_hang_id: 7 },
  ].map((row) => ({ trang_thai: 'TRONG_KHO', ...row }));
  t.mock.method(globalThis, 'fetch', async () =>
    ok({ items, pagination: { total_pages: 1, total_elements: 4 } })
  );
  assert.deepEqual(
    (await serials.getAvailableSerials(1, '')).items.map((i) => i.id),
    [1]
  );
});
