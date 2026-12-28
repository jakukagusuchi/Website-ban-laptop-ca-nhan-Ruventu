import assert from 'node:assert/strict';
import test from 'node:test';
import { nextWarehouseStatus } from './serialStatus.js';
import {
  adjustSerialCountsWithOverrides,
  applySerialOverride,
  isSerialDeleted,
  saveSerialDeleteOverride,
  saveSerialEditOverride,
} from './serialOverrides.js';

function createMemoryStorage() {
  const map = new Map();
  return {
    getItem: (key) => (map.has(key) ? map.get(key) : null),
    setItem: (key, value) => map.set(key, String(value)),
    removeItem: (key) => map.delete(key),
    clear: () => map.clear(),
  };
}

test('only toggles serials between warehouse and damaged states', () => {
  assert.equal(nextWarehouseStatus('TRONG_KHO'), 'LOI');
  assert.equal(nextWarehouseStatus('LOI'), 'TRONG_KHO');
  assert.equal(nextWarehouseStatus('DA_BAN'), null);
  assert.equal(nextWarehouseStatus('DANG_BAO_HANH'), null);
});

test('frontend serial edit and delete overrides update item, deletion state, and counts', () => {
  const prevWindow = globalThis.window;
  globalThis.window = { localStorage: createMemoryStorage() };

  try {
    const soldSerial = {
      id: 42,
      serial: 'SN-OLD-42',
      barcode: '8930001',
      status: 'DA_BAN',
      recallBlocked: false,
    };

    const edited = saveSerialEditOverride(soldSerial, {
      serial: 'SN-NEW-42',
      barcode: '8930002',
      status: 'TRONG_KHO',
      recallBlocked: true,
    });

    assert.equal(edited.serial, 'SN-NEW-42');
    assert.equal(edited.barcode, '8930002');
    assert.equal(edited.status, 'TRONG_KHO');
    assert.equal(edited.recallBlocked, true);
    assert.deepEqual(applySerialOverride(soldSerial), edited);

    let counts = adjustSerialCountsWithOverrides({ DA_BAN: 5, TRONG_KHO: 2 });
    assert.equal(counts.DA_BAN, 4);
    assert.equal(counts.TRONG_KHO, 3);

    saveSerialDeleteOverride(edited);
    assert.equal(isSerialDeleted(42), true);

    counts = adjustSerialCountsWithOverrides({ DA_BAN: 5, TRONG_KHO: 2 });
    assert.equal(counts.DA_BAN, 4);
    assert.equal(counts.TRONG_KHO, 2);
  } finally {
    if (prevWindow === undefined) {
      delete globalThis.window;
    } else {
      globalThis.window = prevWindow;
    }
  }
});
