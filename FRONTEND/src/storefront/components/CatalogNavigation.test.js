import assert from 'node:assert/strict';
import { after, test } from 'node:test';
import React from 'react';
import { renderToStaticMarkup } from 'react-dom/server';
import { MemoryRouter } from 'react-router-dom';
import { createServer } from 'vite';

const vite = await createServer({ configFile: false, cacheDir: 'node_modules/.vite-navigation-test', server: { middlewareMode: true, ws: false }, appType: 'custom' });
const CatalogNavigation = (await vite.ssrLoadModule('/src/storefront/components/CatalogNavigation.jsx')).default;
const { categoryService } = await vite.ssrLoadModule('/src/shared/services/categoryService.js');
after(() => vite.close());

test('one catalog menu keeps laptop needs, budgets and brand routes', t => {
  t.mock.method(categoryService, 'getCachedOptions', () => ({
    danhMuc: [
      { id: 1, tenDanhMuc: 'CPU', duongDanUrl: 'cpu' },
      { id: 6, tenDanhMuc: 'Laptop', duongDanUrl: 'laptop' },
      { id: 8, tenDanhMuc: 'Laptop theo nhu cầu', duongDanUrl: 'laptop-theo-nhu-cau', danhMucChaId: 6 },
      { id: 9, tenDanhMuc: 'Laptop Gaming', duongDanUrl: 'laptop-gaming', danhMucChaId: 8 },
      { id: 10, tenDanhMuc: 'Laptop theo khoảng giá', duongDanUrl: 'laptop-theo-khoang-gia', danhMucChaId: 6 },
      { id: 11, tenDanhMuc: 'Laptop dưới 15 triệu', duongDanUrl: 'laptop-duoi-15-trieu', danhMucChaId: 10 },
    ],
    thuongHieu: [{ id: 7, tenThuongHieu: 'ASUS' }],
  }));
  const markup = renderToStaticMarkup(React.createElement(MemoryRouter, null,
    React.createElement('ul', null, React.createElement(CatalogNavigation))));
  assert.equal((markup.match(/class="catalog-trigger"/g) || []).length, 1);
  assert.match(markup, /Laptop theo thương hiệu/);
  assert.ok(markup.includes('/category/laptop?thuong_hieu_id=7'));
  assert.ok(markup.includes('/category/laptop-gaming'));
  assert.ok(markup.includes('/category/laptop-duoi-15-trieu'));
  assert.ok(!markup.includes('/category/cpu'));
});
