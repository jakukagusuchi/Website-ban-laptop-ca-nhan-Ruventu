import { adminRequest } from '../../catalog/products/api/versionApi.js';
export function permissions(row) {
  const active = row.trang_thai === 'TRONG_KHO';
  return {
    canRename: active && row.co_the_sua === true,
    canCancel: active && row.co_the_xoa === true,
    renameReason: row.ly_do_khong_the_sua,
    cancelReason: row.ly_do_khong_the_xoa,
  };
}
export function duplicateSerialError(error) {
  return error.status === 409 && /^Mã serial (đã tồn tại|bị trùng)/i.test(error.message);
}
export function serialBody(current, next, reason) {
  const validate = (value, max, label) => {
    if (!value.trim() || value.trim().length > max || /[\p{Cc}]/u.test(value))
      throw new Error(label + ' phải có từ 1 đến ' + max + ' ký tự, không chứa ký tự điều khiển.');
    return value.trim();
  };
  const body = {
    so_serial_hien_tai: validate(current, 100, 'Mã hiện tại'),
    ly_do: validate(reason, 150, 'Lý do'),
  };
  if (next !== null) {
    body.so_serial_moi = validate(next, 100, 'Mã mới');
    if (body.so_serial_moi.toUpperCase() === body.so_serial_hien_tai.toUpperCase())
      throw new Error('Mã mới phải khác mã hiện tại.');
  }
  return body;
}
export function changeSerial(id, key, body) {
  return adminRequest('/api/v1/admin/serials/' + encodeURIComponent(id), {
    method: body.so_serial_moi ? 'PATCH' : 'DELETE',
    headers: { 'Idempotency-Key': key },
    body: JSON.stringify(body),
  });
}
export function getHistory({ orderId, serialId }, filters, signal) {
  const path = orderId
    ? 'purchase-orders/' + encodeURIComponent(orderId) + '/serial-history'
    : 'serials/' + encodeURIComponent(serialId) + '/history';
  const params = new URLSearchParams({ limit: 20, page: 0 });
  for (const [name, value] of Object.entries(filters))
    if (String(value).trim()) params.set(name, String(value).trim());
  return adminRequest('/api/v1/admin/' + path + '?' + params, { signal });
}
