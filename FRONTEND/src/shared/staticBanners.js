export const STATIC_BANNERS_STORAGE_KEY = 'ruventu_static_banners_v2';
export const STATIC_BANNERS_EVENT = 'ruventu:static-banners-updated';

export const DEFAULT_STATIC_BANNERS = [
  {
    id: 'hero-main',
    slot: 'Banner chính (Trang chủ)',
    badge: 'LAPTOP CHÍNH HÃNG',
    title: 'THẾ GIỚI LAPTOP CÁ NHÂN',
    description:
      'Đầy đủ laptop cá nhân từ mọi thương hiệu: Apple, Asus, Dell, HP, Lenovo, Acer, MSI. Bảo hành chính hãng, giao hàng toàn quốc.',
    imageUrl:
      'https://images.unsplash.com/photo-1517336714731-489689fd1ca8?auto=format&fit=crop&q=80&w=1200&h=600',
    linkUrl: '/category/laptop',
    price: '',
    active: true,
  },
  {
    id: 'side-banner-1',
    slot: 'Banner phụ trên (Trang chủ)',
    badge: 'MỎNG NHẸ - CAO CẤP',
    title: 'ULTRABOOK & MACBOOK',
    description: '',
    imageUrl:
      'https://images.unsplash.com/photo-1496181133206-80ce9b88a853?auto=format&fit=crop&q=80&w=600&h=300',
    linkUrl: '/category/laptop',
    price: 'Từ 15.990.000đ',
    active: true,
  },
  {
    id: 'side-banner-2',
    slot: 'Banner phụ dưới (Trang chủ)',
    badge: 'HIỆU NĂNG CAO',
    title: 'LAPTOP GAMING & ĐỒ HỌA',
    description: '',
    imageUrl:
      'https://images.unsplash.com/photo-1603302576837-37561b2e2302?auto=format&fit=crop&q=80&w=600&h=300',
    linkUrl: '#laptop-noi-bat',
    price: 'Từ 19.990.000đ',
    active: true,
  },
];

export function loadStaticBanners() {
  try {
    const raw = localStorage.getItem(STATIC_BANNERS_STORAGE_KEY);
    if (!raw) return DEFAULT_STATIC_BANNERS;
    const parsed = JSON.parse(raw);
    if (!Array.isArray(parsed) || parsed.length === 0) return DEFAULT_STATIC_BANNERS;
    const byId = new Map(parsed.map((item) => [item.id, item]));
    return DEFAULT_STATIC_BANNERS.map((def) => ({
      ...def,
      ...(byId.get(def.id) || {}),
    }));
  } catch {
    return DEFAULT_STATIC_BANNERS;
  }
}

export function saveStaticBanners(banners) {
  localStorage.setItem(STATIC_BANNERS_STORAGE_KEY, JSON.stringify(banners));
  window.dispatchEvent(new CustomEvent(STATIC_BANNERS_EVENT));
}

export function resetStaticBanners() {
  localStorage.removeItem(STATIC_BANNERS_STORAGE_KEY);
  window.dispatchEvent(new CustomEvent(STATIC_BANNERS_EVENT));
  return DEFAULT_STATIC_BANNERS;
}
