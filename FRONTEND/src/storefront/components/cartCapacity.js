export function cartCapacity(items, variantId, stock) {
  const item = items.find(row => String(row.phienBanId) === String(variantId));
  const quantity = Number(item?.soLuong) || 0;
  const limit = Math.min(99, Math.max(0, Number(stock) || 0));
  const remaining = Math.max(0, limit - quantity);
  return {
    quantity,
    remaining,
    checkoutId: quantity > 0 && quantity <= limit && item.conHang !== false
      ? item.cartItemId : null,
  };
}
