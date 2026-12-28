import assert from 'node:assert/strict';
import test, { after } from 'node:test';
import React from 'react';
import { renderToStaticMarkup } from 'react-dom/server';
import { createServer } from 'vite';

const server = await createServer({ configFile: false, server: { middlewareMode: true, ws: false } });
after(() => server.close());
const { SerialActions, SerialHistory } = await server.ssrLoadModule('/src/features/admin/inventory/components/SerialMaintenance.jsx');

function asAdmin(t) {
  t.mock.method(storage, 'getItem', key => key === 'user' ? '{"vaiTro":"admin_toan_quyen"}' : 'test');
  Object.defineProperty(globalThis, 'localStorage', { configurable: true, value: storage });
  t.after(() => delete globalThis.localStorage);
}
const storage = { getItem() {} };

test('one lock hint per restricted serial, no expanding row', t => {
  asAdmin(t);
  const render = item => renderToStaticMarkup(React.createElement(SerialActions, { item }));
  for (const [canRename, canCancel] of [[true,false],[false,true],[false,false],[true,true]]) {
    const html = render({canRename, canCancel});
    assert.equal(html.split('aria-label="Lý do khóa"').length - 1, Number(!canRename || !canCancel));
    assert.doesNotMatch(html, /<details/);
  }
  assert.equal(render({ status: 'DA_HUY' }), '');
});

test('history dropdown submits the action field', t => {
  asAdmin(t);
  const html = renderToStaticMarkup(React.createElement(SerialHistory, {orderId: 1}));
  assert.match(html, /filter-dropdown--form/);
  assert.match(html, /name="hanh_dong"/);
});
