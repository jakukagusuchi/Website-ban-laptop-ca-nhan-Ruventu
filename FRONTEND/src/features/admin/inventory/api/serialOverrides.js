const STORAGE_KEY = 'ruventu_admin_serial_overrides_v1';

const EMPTY_STORE = () => ({ edited: {}, deleted: {} });

function getStorage() {
  if (typeof window === 'undefined' || !window.localStorage) {
    return null;
  }
  return window.localStorage;
}

export function readSerialOverrides() {
  const storage = getStorage();
  if (!storage) return EMPTY_STORE();

  try {
    const raw = storage.getItem(STORAGE_KEY);
    if (!raw) return EMPTY_STORE();
    const parsed = JSON.parse(raw);
    return {
      edited: parsed?.edited && typeof parsed.edited === 'object' ? parsed.edited : {},
      deleted: parsed?.deleted && typeof parsed.deleted === 'object' ? parsed.deleted : {},
    };
  } catch {
    return EMPTY_STORE();
  }
}

function writeSerialOverrides(store) {
  const storage = getStorage();
  if (!storage) return;
  try {
    storage.setItem(STORAGE_KEY, JSON.stringify(store));
  } catch {
    // Ignore storage quota errors in restricted environments.
  }
}

export function isSerialDeleted(id, store = readSerialOverrides()) {
  return Boolean(store.deleted[String(id)]);
}

export function applySerialOverride(item, store = readSerialOverrides()) {
  if (!item) return item;
  const override = store.edited[String(item.id)];
  if (!override) return item;

  return {
    ...item,
    serial: override.serial ?? item.serial,
    barcode: override.barcode ?? item.barcode,
    status: override.status ?? item.status,
    recallBlocked:
      typeof override.recallBlocked === 'boolean' ? override.recallBlocked : item.recallBlocked,
  };
}

export function saveSerialEditOverride(item, patch) {
  const store = readSerialOverrides();
  const key = String(item.id);
  const existing = store.edited[key];
  const originalStatus = existing?.originalStatus ?? item.status;

  store.edited[key] = {
    originalStatus,
    serial: patch.serial !== undefined ? String(patch.serial).trim() : item.serial,
    barcode: patch.barcode !== undefined ? String(patch.barcode).trim() : item.barcode,
    status: patch.status ?? item.status,
    recallBlocked:
      typeof patch.recallBlocked === 'boolean' ? patch.recallBlocked : Boolean(item.recallBlocked),
  };

  delete store.deleted[key];
  writeSerialOverrides(store);

  return applySerialOverride(item, store);
}

export function saveSerialDeleteOverride(item) {
  const store = readSerialOverrides();
  const key = String(item.id);
  const existing = store.edited[key];
  const originalStatus = existing?.originalStatus ?? item.status;

  store.deleted[key] = { originalStatus };
  delete store.edited[key];
  writeSerialOverrides(store);
}

export function adjustSerialCountsWithOverrides(counts, store = readSerialOverrides()) {
  const next = { ...counts };

  for (const entry of Object.values(store.edited)) {
    const from = entry?.originalStatus;
    const to = entry?.status;
    if (from && to && from !== to) {
      if (typeof next[from] === 'number') {
        next[from] = Math.max(0, next[from] - 1);
      }
      if (typeof next[to] === 'number') {
        next[to] += 1;
      }
    }
  }

  for (const entry of Object.values(store.deleted)) {
    const orig = entry?.originalStatus;
    if (orig && typeof next[orig] === 'number') {
      next[orig] = Math.max(0, next[orig] - 1);
    }
  }

  return next;
}
