import assert from 'node:assert/strict';
import test from 'node:test';
import { defaultVariantName } from './variantNames.ts';

test('uses the product name for one variant and appends attributes for multiple variants', () => {
  assert.equal(defaultVariantName('Aloo', 'Đỏ - 16GB', 2), 'Aloo - Đỏ - 16GB');
  assert.equal(defaultVariantName('Aloo', 'Mặc định', 1), 'Aloo');
});
