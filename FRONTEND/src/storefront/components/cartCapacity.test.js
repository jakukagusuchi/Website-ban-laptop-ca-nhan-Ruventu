import test from 'node:test';
import assert from 'node:assert/strict';
import { cartCapacity } from './cartCapacity.js';

const items = [{ phienBanId: 41, cartItemId: 78, soLuong: 2, conHang: true }];
test('a full cart line can be checked out without adding another unit', () => {
  assert.deepEqual(cartCapacity(items, '41', 2), { quantity: 2, remaining: 0, checkoutId: 78 });
  assert.equal(cartCapacity(items, 41, 3).remaining, 1);
  assert.equal(cartCapacity(items, 42, 2).remaining, 2);
});
test('do not offer existing checkout for excessive or unavailable lines', () => {
  assert.equal(cartCapacity(items, 41, 1).checkoutId, null);
  assert.equal(cartCapacity([{ ...items[0], conHang: false }], 41, 2).checkoutId, null);
  assert.equal(cartCapacity([], 41, 0).checkoutId, null);
});
