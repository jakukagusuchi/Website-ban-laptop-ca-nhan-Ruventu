import assert from 'node:assert/strict';
import test, { after } from 'node:test';
import React from 'react';
import { renderToStaticMarkup } from 'react-dom/server';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { createServer } from 'vite';

const vite = await createServer({ cacheDir: 'node_modules/.vite-catalog-page-test', server: { middlewareMode: true, ws: false }, appType: 'custom' });
const CategoryPage = (await vite.ssrLoadModule('/src/storefront/pages/CategoryPage.jsx')).default;
const SearchPage = (await vite.ssrLoadModule('/src/storefront/pages/SearchPage.jsx')).default;
const Home = (await vite.ssrLoadModule('/src/storefront/pages/Home.jsx')).default;
const ProductDetail = (await vite.ssrLoadModule('/src/storefront/pages/ProductDetail.jsx')).default;
const { productService } = await vite.ssrLoadModule('/src/shared/services/productService.js');
const { categoryService } = await vite.ssrLoadModule('/src/shared/services/categoryService.js');
const MockAuthContext = (await vite.ssrLoadModule('/src/auth/mockAuthContext.js')).default;
const FontPreferenceContext = (await vite.ssrLoadModule('/src/typography/FontPreferenceContext.js')).default;
after(() => vite.close());

const render = path => renderToStaticMarkup(React.createElement(MemoryRouter, { initialEntries: [path] },
  React.createElement(MockAuthContext.Provider, { value: { currentAccount: null, roles: [], logout() {} } },
  React.createElement(FontPreferenceContext.Provider, { value: { font: { name: 'Roboto', family: 'Roboto, sans-serif' }, selectFont() {} } },
  React.createElement(Routes, null,
    React.createElement(Route, { path: '/', element: React.createElement(Home) }),
    React.createElement(Route, { path: '/product/:id', element: React.createElement(ProductDetail) }),
    React.createElement(Route, { path: '/category/:slug', element: React.createElement(CategoryPage) }),
    React.createElement(Route, { path: '/search', element: React.createElement(SearchPage) }))))));

test('reload renders cached home products immediately without a product loading screen', t => {
  t.mock.method(productService, 'getCachedAllProducts', () => [{ id: 42, title: 'Laptop đã tải trong phiên', category: 'Laptop', loaiSanPham: 'DON', priceValue: 1000000, specs: [] }]);
  const markup = render('/');
  assert.match(markup, /Laptop đã tải trong phiên/);
  assert.doesNotMatch(markup, /Đang tải sản phẩm/);
});

test('home replaces PC sections with the three laptop lines', t => {
  t.mock.method(categoryService, 'getCachedOptions', () => ({
    danhMuc: [
      { id: 1, duongDanUrl: 'laptop' },
      { id: 2, danhMucChaId: 1, duongDanUrl: 'laptop-gaming' },
      { id: 3, duongDanUrl: 'cpu' },
    ],
    thuongHieu: [],
  }));
  t.mock.method(productService, 'getCachedAllProducts', () => [
    { id: 10, title: 'PC Intel', loaiSanPham: 'BO_PC', specs: [{ label: 'CPU', value: 'Intel Core i5' }] },
    { id: 11, title: 'PC AMD', loaiSanPham: 'BO_PC', specs: [{ label: 'CPU', value: 'Ryzen7-7800X3D' }] },
    { id: 12, title: 'Linh kiện test', loaiSanPham: 'DON', categoryId: 3, category: 'CPU' },
    ...Array.from({ length: 5 }, (_, index) => ({
      id: 20 + index,
      title: `Máy thử ${index}`,
      loaiSanPham: 'DON',
      categoryId: 2,
      category: 'Laptop gaming',
    })),
  ]);
  const markup = render('/');
  for (const slug of ['laptop-gaming', 'laptop-van-phong-hoc-tap', 'laptop-workstation']) {
    assert.match(markup, new RegExp('href="/category/' + slug + '"'));
  }
  assert.match(markup, /Máy thử 0/);
  assert.doesNotMatch(markup, /PC BUILD SẴN|LINH KIỆN KHỦNG|GAMING GEAR|Linh kiện test|PC Intel/);
});

test('returning to a detail renders its own cached product and default variant synchronously', t => {
  t.mock.method(productService, 'getCachedProductDetail', id => ({ data: {
    id: Number(id), tenSanPham: `Sản phẩm đã xem ${id}`, danhSachPhienBan: [{ id: Number(id) + 1, giaBanLe: 1000, tonCoTheBan: 2 }],
  } }));
  t.mock.method(productService, 'getCachedAllProducts', () => []);
  for (const id of [42, 43]) {
    const html = render(`/product/${id}`);
    assert.match(html, new RegExp(`Sản phẩm đã xem ${id}`));
    assert.doesNotMatch(html, /Đang tải thông tin sản phẩm|Đang tải sản phẩm gợi ý/);
  }
});

test('the purchase sidebar starts on a sellable variant when the default variant is out of stock', t => {
  t.mock.method(productService, 'getCachedProductDetail', () => ({ data: {
    id: 42,
    tenSanPham: 'Laptop nhiều phiên bản',
    loaiSanPham: 'DON',
    phienBanMacDinhId: 1,
    danhSachPhienBan: [
      { id: 1, tenPhienBan: 'Phiên bản hết hàng', giaBanLe: 1000, tonCoTheBan: 0 },
      { id: 2, tenPhienBan: 'Phiên bản còn hàng', giaBanLe: 2000, tonCoTheBan: 2 },
    ],
  } }));
  t.mock.method(productService, 'getCachedAllProducts', () => []);
  const html = render('/product/42');
  assert.match(html, /CÒN HÀNG — 2 SẢN PHẨM/);
  assert.match(html, /class="sidebar-btn-buy-now"[^>]*>/);
  assert.doesNotMatch(html, /class="sidebar-btn-buy-now"[^>]*disabled/);
});

test('cached category listings render without another loading screen', t => {
  t.mock.method(productService, 'getCachedAllProducts', () => [{ id: 42, title: 'Laptop đã xem', loaiSanPham: 'DON', category: 'Laptop', categoryId: 4, specs: [], priceValue: 1000 }]);
  const html = render('/search');
  assert.match(html, /Laptop đã xem/);
  assert.doesNotMatch(html, /Đang tải sản phẩm/);
});

test('price categories use actual laptop prices across the laptop subtree', t => {
  t.mock.method(categoryService, 'getCachedOptions', () => ({
    danhMuc: [
      { id: 1, duongDanUrl: 'laptop' },
      { id: 2, danhMucChaId: 1, duongDanUrl: 'laptop-gaming' },
      { id: 3, danhMucChaId: 1, duongDanUrl: 'laptop-theo-khoang-gia' },
      { id: 4, danhMucChaId: 3, duongDanUrl: '20-25-trieu' },
    ],
    thuongHieu: [],
  }));
  t.mock.method(productService, 'getCachedAllProducts', () => [
    { id: 10, loaiSanPham: 'DON', categoryId: 2, title: 'Laptop hợp giá', priceValue: 24_999_000 },
    { id: 11, loaiSanPham: 'DON', categoryId: 2, title: 'Laptop quá giá', priceValue: 30_000_000 },
    { id: 12, loaiSanPham: 'DON', categoryId: 5, title: 'Linh kiện cùng giá', priceValue: 20_000_000 },
  ]);
  const html = render('/category/20-25-trieu');
  assert.match(html, /Laptop hợp giá/);
  assert.doesNotMatch(html, /Laptop quá giá|Linh kiện cùng giá/);
});

test('direct category navigation uses the same compact listing and filters as submenu search', () => {
  for (const path of ['/category/linh-kien', '/category/gaming-gear', '/category/man-hinh', '/category/laptop', '/search?q=CPU%20Intel']) {
    const markup = render(path);
    assert.match(markup, /class="search-page-wrapper"/);
    assert.match(markup, /class="search-main container"/);
    assert.match(markup, /KHOẢNG GIÁ/);
    assert.match(markup, /TÌNH TRẠNG/);
    assert.match(markup, /<button\b[^>]*aria-haspopup="listbox"[^>]*aria-label="Sắp xếp sản phẩm"/);
    assert.doesNotMatch(markup, /<select\b/);
    assert.doesNotMatch(markup, /class="category-banner"/);
  }
  assert.match(render('/category/linh-kien'), /<h1 class="catalog-listing-title">LINH KIỆN PC<\/h1>/);
  assert.match(render('/search?q=CPU%20Intel'), /CPU Intel/);
});

test('special search phrases take priority over literal product matching and use the results layout', () => {
  for (const path of ['/search?q=ASUS%20sản%20phẩm%20tôi%20thích', '/search?mode=recommended', '/search?q=goi%20y%20cho%20toi']) {
    const markup = render(path);
    assert.match(markup, /Gợi ý dành cho bạn/);
    assert.match(markup, /class="search-main container"/);
    assert.doesNotMatch(markup, /Kết quả cho:/);
    assert.match(markup, /Gợi ý ngẫu nhiên/);
  }
  assert.doesNotMatch(render('/search?q=RTX%204090'), /Gợi ý dành cho bạn/);
});
