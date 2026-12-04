import assert from 'node:assert/strict';
import { after, test } from 'node:test';
import React from 'react';
import { renderToStaticMarkup } from 'react-dom/server';
import { MemoryRouter } from 'react-router-dom';
import { createServer } from 'vite';

const vite = await createServer({ configFile: false, cacheDir: 'node_modules/.vite-navigation-test', server: { middlewareMode: true, ws: false }, appType: 'custom' });
const CatalogNavigation = (await vite.ssrLoadModule('/src/storefront/components/CatalogNavigation.tsx')).default;
const { categoryService } = await vite.ssrLoadModule('/src/shared/services/categoryService.ts');
after(() => vite.close());

test('one catalog disclosure preserves group routes and nested categories', t => {
  t.mock.method(categoryService, 'getCachedOptions', () => ({
    danhMuc: [
      { id: 12, tenDanhMuc: 'Danh mục', duongDanUrl: 'danh-muc' },
      { id: 1, tenDanhMuc: 'CPU', duongDanUrl: 'cpu', danhMucChaId: 12 },
      { id: 2, tenDanhMuc: 'RAM', duongDanUrl: 'ram', danhMucChaId: 12 },
      { id: 13, tenDanhMuc: 'CPU Intel', duongDanUrl: 'cpu-intel', danhMucChaId: 1 },
      { id: 3, tenDanhMuc: 'Phụ kiện', duongDanUrl: 'phu-kien' },
      { id: 4, tenDanhMuc: 'Chuột', duongDanUrl: 'chuot', danhMucChaId: 3 },
      { id: 5, tenDanhMuc: 'Màn hình', duongDanUrl: 'man-hinh' },
      { id: 11, tenDanhMuc: 'Màn hình gaming độ phân giải cao', duongDanUrl: 'man-hinh-gaming', danhMucChaId: 5 },
      { id: 6, tenDanhMuc: 'Laptop', duongDanUrl: 'laptop' },
      { id: 8, tenDanhMuc: 'Chuột không dây', duongDanUrl: 'chuot-khong-day', danhMucChaId: '4' },
      { id: 9, tenDanhMuc: 'Chuột Bluetooth', duongDanUrl: 'chuot-bluetooth', danhMucChaId: 8 },
      { id: 10, tenDanhMuc: 'Ổ cứng', duongDanUrl: 'o-cung', danhMucChaId: 99 },
    ],
    thuongHieu: [{ id: 7, tenThuongHieu: 'ASUS' }],
  }));
  const markup = renderToStaticMarkup(React.createElement(MemoryRouter, null,
    React.createElement('ul', null, React.createElement(CatalogNavigation))));
  const panelId = markup.match(/aria-controls="([^"]+)" aria-expanded="false"[^>]*>.*?Danh mục<\//)?.[1];
  assert.ok(panelId, 'Danh mục has a single closed header trigger');
  assert.match(markup, new RegExp(`id="${panelId}"[^>]*hidden=""`));
  assert.equal((markup.match(/<span>Danh mục<\/span>/g) || []).length, 1);
  for (const slug of ['linh-kien', 'phu-kien', 'man-hinh', 'laptop', 'cpu', 'ram', 'chuot']) {
    assert.match(markup, new RegExp(`href="/category/${slug}"`));
  }
  assert.doesNotMatch(markup, /thuong_hieu_id=|ASUS/);
  assert.doesNotMatch(markup, /href="\/category\/danh-muc"/);
  assert.match(markup, /class="catalog-category-links"><li><a[^>]*href="\/category\/cpu"[^>]*>CPU<\/a><ul[^>]*><li><a[^>]*href="\/category\/cpu-intel"/);
  assert.match(markup, />Màn hình gaming độ phân giải cao<\/a>/);
  assert.match(markup, /href="\/category\/o-cung"/);
  assert.match(markup, /href="\/category\/chuot"[^>]*>Chuột<\/a><ul[^>]*><li><a[^>]*href="\/category\/chuot-khong-day"[^>]*>Chuột không dây<\/a><ul[^>]*><li><a[^>]*href="\/category\/chuot-bluetooth"/);
  assert.equal((markup.match(/href="\/category\/chuot-bluetooth"/g) || []).length, 1);
});
