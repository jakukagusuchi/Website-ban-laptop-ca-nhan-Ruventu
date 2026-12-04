import { expect, test } from '@playwright/test';

test('signed-out visitor is redirected from admin to login', async ({ page }) => {
  await page.route('**/api/**', (route) => route.fulfill({
    json: { data: { maintenance: false } },
  }));

  await page.goto('/admin');

  await expect(page).toHaveURL(/\/login$/);
  await expect(page.locator('input[type=password]').first()).toBeVisible();
});

test('admin order list loads fixture records', async ({ page }) => {
  await page.goto('/tests/order-pagination.html');

  await expect(page).toHaveURL(/#\/admin\/don-hang\/danh-sach-don-hang$/);
  await expect(page.locator('table tbody tr').first()).toBeVisible();
  await expect(page.locator('#pagination-request-log')).not.toBeEmpty();
});
