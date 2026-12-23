export const STATIC_NAV_ITEMS_STORAGE_KEY = 'ruventu_static_nav_items_v2';
export const STATIC_NAV_ITEMS_EVENT = 'ruventu:static-nav-items-updated';

export const DEFAULT_STATIC_NAV_ITEMS = [
  {
    id: 'cat-laptop',
    type: 'catalog',
    slug: 'laptop',
    label: 'Laptop',
    visible: true,
  },
  {
    id: 'builtin-laptop-office',
    type: 'builtin',
    key: 'laptop-office',
    label: 'Laptop Văn Phòng',
    to: '/search?q=Laptop%20v%C4%83n%20ph%C3%B2ng',
    visible: true,
  },
  {
    id: 'builtin-laptop-gaming',
    type: 'builtin',
    key: 'laptop-gaming',
    label: 'Laptop Gaming',
    to: '/search?q=Laptop%20Gaming',
    visible: true,
  },
  {
    id: 'builtin-laptop-graphics',
    type: 'builtin',
    key: 'laptop-graphics',
    label: 'Laptop Đồ Họa',
    to: '/search?q=Laptop%20%C4%91%E1%BB%93%20h%E1%BB%8Da',
    visible: true,
  },
  {
    id: 'builtin-promotions',
    type: 'builtin',
    key: 'promotions',
    label: 'Khuyến Mãi',
    to: '/promotions',
    highlight: true,
    visible: true,
  },
  {
    id: 'builtin-warranty',
    type: 'builtin',
    key: 'warranty-lookup',
    label: 'Tra Cứu Bảo Hành',
    to: '/warranty-lookup',
    visible: true,
  },
];

export function loadStaticNavItems() {
  try {
    const raw = localStorage.getItem(STATIC_NAV_ITEMS_STORAGE_KEY);
    if (!raw) return DEFAULT_STATIC_NAV_ITEMS;
    const parsed = JSON.parse(raw);
    if (!Array.isArray(parsed) || parsed.length === 0) return DEFAULT_STATIC_NAV_ITEMS;
    return parsed.filter((item) => item && item.id && item.label);
  } catch {
    return DEFAULT_STATIC_NAV_ITEMS;
  }
}

export function saveStaticNavItems(items) {
  localStorage.setItem(STATIC_NAV_ITEMS_STORAGE_KEY, JSON.stringify(items));
  window.dispatchEvent(new CustomEvent(STATIC_NAV_ITEMS_EVENT));
}

export function resetStaticNavItems() {
  localStorage.removeItem(STATIC_NAV_ITEMS_STORAGE_KEY);
  window.dispatchEvent(new CustomEvent(STATIC_NAV_ITEMS_EVENT));
  return DEFAULT_STATIC_NAV_ITEMS;
}
