import { apiRequest } from '../../../../auth/backendAuth.js';

const PATH = '/api/v1/admin/promotions';
const query = values => new URLSearchParams(Object.entries(values).filter(([, value]) => value !== '' && value != null));
const createIdempotencyKey = () => globalThis.crypto?.randomUUID?.() || `promo-${Date.now()}-${Math.random().toString(16).slice(2)}`;

export function getPromotions(
    { keyword = '', method = 'ALL', target = 'ALL', status = 'ALL', fromDate = '', toDate = '', page = 0, limit = 10 } = {},
    signal
) {
    return apiRequest(
        `${PATH}?${query({
            keyword: keyword.trim(),
            phuong_thuc_khuyen_mai: method === 'ALL' ? '' : method,
            doi_tuong_khuyen_mai: target === 'ALL' ? '' : target,
            trang_thai: status === 'TAM_DUNG' ? 0 : '',
            trang_thai_hien_thi: status && status !== 'ALL' && status !== 'TAM_DUNG' ? status : '',
            tu_ngay: fromDate || '',
            den_ngay: toDate || '',
            page,
            limit,
        })}`,
        { signal }
    );
}

export async function getPromotionVariants(keyword = '', signal, { categoryId = '', brandId = '' } = {}) {
    const items = [];
    for (let page = 0, pages = 1; page < pages; page += 1) {
        const data = await apiRequest(
            `${PATH}/variants?${query({
                keyword: keyword.trim(),
                danh_muc_id: categoryId || '',
                thuong_hieu_id: brandId || '',
                page,
                limit: 100,
            })}`,
            { signal }
        );
        items.push(...data.items);
        pages = data.pagination.total_pages;
    }
    return items;
}

export const getPromotion = (id, signal) => apiRequest(`${PATH}/${encodeURIComponent(id)}`, { signal });
export const getPromotionOrders = (
    id,
    { keyword = '', status = 'ALL', fromDate = '', toDate = '', page = 0, limit = 20 } = {},
    signal
) =>
    apiRequest(
        `${PATH}/${encodeURIComponent(id)}/orders?${query({
            keyword: keyword.trim(),
            trang_thai_ap_dung: status && status !== 'ALL' ? status : '',
            tu_ngay: fromDate || '',
            den_ngay: toDate || '',
            page,
            limit,
        })}`,
        { signal }
    );
export const getPromotionStatistics = (id, { fromDate, toDate }, signal) =>
    apiRequest(`${PATH}/${encodeURIComponent(id)}/statistics?${query({ tu_ngay: fromDate, den_ngay: toDate })}`, { signal });
export const getPromotionProductId = async variantId => (await apiRequest(`/api/v1/admin/inventory/items/${encodeURIComponent(variantId)}?loai_doi_tuong=PHIEN_BAN`)).phien_ban.san_pham_id;
export const createPromotion = (body, idempotencyKey = createIdempotencyKey()) =>
    apiRequest(PATH, { method: 'POST', headers: { 'Idempotency-Key': idempotencyKey }, body: JSON.stringify(body) });
export const updatePromotion = (id, body, idempotencyKey = createIdempotencyKey()) =>
    apiRequest(`${PATH}/${encodeURIComponent(id)}`, { method: 'PATCH', headers: { 'Idempotency-Key': idempotencyKey }, body: JSON.stringify(body) });
export const setPromotionStatus = (id, status) => apiRequest(`${PATH}/${encodeURIComponent(id)}/status`, { method: 'PATCH', body: JSON.stringify({ trang_thai: status }) });
export const deletePromotion = id => apiRequest(`${PATH}/${encodeURIComponent(id)}`, { method: 'DELETE' });
