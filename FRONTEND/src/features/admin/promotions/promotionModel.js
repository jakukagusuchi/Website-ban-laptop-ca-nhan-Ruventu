export const PROMOTION_STATUS = {
    DANG_AP_DUNG: 'ĐANG ÁP DỤNG',
    TAM_DUNG: 'TẠM DỪNG',
    CHUA_BAT_DAU: 'CHƯA BẮT ĐẦU',
    HET_HAN: 'HẾT HẠN',
    HET_LUOT: 'HẾT LƯỢT',
};

export function computePromotionStatus(item) {
    if (!item) return 'CHƯA XÁC ĐỊNH';

    const now = new Date();
    const startStr = item.startDate || item.ngay_bat_dau;
    const endStr = item.endDate || item.ngay_ket_thuc;

    const startDate = startStr ? new Date(startStr) : null;
    const endDate = endStr ? new Date(endStr) : null;

    // 1. Khi hết thời gian khuyến mại -> Hết Hạn
    if (endDate && !isNaN(endDate.getTime()) && endDate < now) {
        return 'HẾT HẠN';
    }

    // 2. Nếu chưa đến ngày bắt đầu -> Chưa Bắt Đầu
    if (startDate && !isNaN(startDate.getTime()) && startDate > now) {
        return 'CHƯA BẮT ĐẦU';
    }

    // 3. Trong thời gian khuyến mại: kiểm tra cờ tạm dừng
    const isPaused = item.savedStatus === 0 || item.trang_thai === 0 || item.status === 'TẠM DỪNG';
    if (isPaused) {
        return 'TẠM DỪNG';
    }

    // 4. Kiểm tra hết lượt nếu có cấu hình giới hạn
    const maxUsage = item.maxUsage ?? item.so_luong_ap_dung;
    const remaining = item.remainingUsage ?? item.so_luong_con_lai;
    const used = item.usedUsage ?? item.so_luong_da_dung ?? 0;
    if (maxUsage !== null && maxUsage !== undefined) {
        if ((remaining !== null && remaining !== undefined && remaining <= 0) || (used >= maxUsage)) {
            return 'HẾT LƯỢT';
        }
    }

    // 5. Đang trong thời gian và đang hoạt động -> Đang áp dụng
    return 'ĐANG ÁP DỤNG';
}

const targets = {
    TONG_DON: 'TỔNG ĐƠN HÀNG', TUNG_SAN_PHAM: 'PHIÊN BẢN SẢN PHẨM',
    DANH_MUC: 'DANH MỤC', THUONG_HIEU: 'THƯƠNG HIỆU',
    LOAI_SAN_PHAM: 'DANH MỤC', NHAN_HIEU: 'THƯƠNG HIỆU',
};

export function normalizePromotion(item) {
    const percent = item.loai_chiet_khau === 'PHAN_TRAM';
    const rawStatus = PROMOTION_STATUS[item.trang_thai_hien_thi];
    const computed = computePromotionStatus({
        startDate: item.ngay_bat_dau,
        endDate: item.ngay_ket_thuc,
        savedStatus: item.trang_thai,
        status: rawStatus,
        maxUsage: item.so_luong_ap_dung,
        usedUsage: item.so_luong_da_dung,
        remainingUsage: item.so_luong_con_lai,
    });

    return {
        id: item.id,
        code: item.ma_chuong_trinh,
        name: item.ten_chuong_trinh,
        method: item.phuong_thuc_khuyen_mai === 'TANG_SAN_PHAM' ? 'TẶNG SẢN PHẨM' : 'CHIẾT KHẤU',
        target: targets[item.doi_tuong_khuyen_mai] || 'Chưa xác định',
        scopeName: item.ten_danh_muc || item.ten_thuong_hieu || '',
        configVersion: item.phien_ban_cau_hinh,
        discountKind: percent ? 'PERCENT' : 'AMOUNT',
        maxDiscount: item.muc_giam_toi_da,
        minQuantity: item.so_luong_mua_toi_thieu,
        minOrderValue: item.gia_tri_hang_toi_thieu,
        maxUsage: item.so_luong_ap_dung,
        usedUsage: item.so_luong_da_dung,
        remainingUsage: item.so_luong_con_lai,
        startDate: item.ngay_bat_dau,
        endDate: item.ngay_ket_thuc,
        status: computed,
        savedStatus: item.trang_thai,
        description: item.mo_ta,
        remainingSeconds: item.thoi_gian_con_lai_giay,
        discountValue: item.gia_tri_khuyen_mai,
        discountType: percent ? 'PHẦN TRĂM' : 'SỐ TIỀN',
        appliedProducts: (item.chi_tiet_khuyen_mai || []).map(line => ({
            variantId: line.phien_ban_id,
            role: line.loai_ap_dung === 'SAN_PHAM_TANG' ? 'SẢN PHẨM TẶNG' : 'SẢN PHẨM MUA',
            code: line.ma_san_pham,
            name: line.ten_san_pham,
            version: line.ten_phien_ban,
            quantity: `SL: ${line.so_luong}`,
        })),
        raw: item,
    };
}

// Các ô datetime-local của luồng này nhập giờ Việt Nam như BE.
export const promotionTime = value => !value ? null : /(?:Z|[+-]\d{2}:\d{2})$/i.test(value) ? value : `${value}+07:00`;

function positiveInteger(value, message) {
    const number = Number(value);
    if (!Number.isSafeInteger(number) || number <= 0) throw new Error(message);
    return number;
}

function decimal(value, zeroAllowed = false) {
    return /^\d{1,13}(?:\.\d{1,2})?$/.test(String(value)) && (zeroAllowed || Number(value) > 0);
}

export function promotionErrors(form) {
    const errors = {};
    const gift = form.method === 'TẶNG SẢN PHẨM';
    if (gift && form.scope && form.scope !== 'PHIEN_BAN') {
        errors.gift = 'Quà tặng cần chọn phiên bản mua và phiên bản tặng.';
    }
    if (!gift && form.discountKind === 'PERCENT') {
        if (!decimal(form.discountPercent) || Number(form.discountPercent) > 100) {
            errors.discountPercent = 'Nhập tỷ lệ lớn hơn 0 đến 100%, tối đa 2 chữ số thập phân.';
        }
        if (form.maxDiscount != null && form.maxDiscount !== '' && !decimal(form.maxDiscount)) {
            errors.maxDiscount = 'Mức giảm tối đa phải lớn hơn 0.';
        }
    } else if (!gift && !decimal(form.discountValue)) {
        errors.discountValue = 'Nhập số tiền giảm lớn hơn 0, tối đa 13 chữ số và 2 số lẻ.';
    }
    if (!decimal(form.minOrderValue || 0, true)) errors.minOrderValue = 'Giá trị tối thiểu phải từ 0 trở lên, tối đa 2 số lẻ.';
    if (!/^\d+$/.test(String(form.minQuantity || 0)) || Number(form.minQuantity) > 2147483647) {
        errors.minQuantity = 'Số lượng mua tối thiểu phải là số nguyên không âm.';
    }
    if (form.scope === 'DANH_MUC' && !(Number(form.selectedCategory) > 0)) errors.category = 'Vui lòng chọn danh mục áp dụng.';
    if (form.scope === 'THUONG_HIEU' && !(Number(form.selectedBrand) > 0)) errors.brand = 'Vui lòng chọn thương hiệu áp dụng.';
    return errors;
}

export function createPromotionBody(form) {
    const errors = promotionErrors(form);
    if (Object.keys(errors).length) throw new Error(Object.values(errors)[0]);
    const gift = form.method === 'TẶNG SẢN PHẨM';
    const percent = !gift && form.discountKind === 'PERCENT';
    const scope = form.scope ?? (gift || form.discountType === 'PRODUCT' ? 'PHIEN_BAN' : 'TOAN_DON');
    const target = { TOAN_DON: 'TONG_DON', PHIEN_BAN: 'TUNG_SAN_PHAM', DANH_MUC: 'DANH_MUC', THUONG_HIEU: 'THUONG_HIEU' }[scope];
    if (!Object.hasOwn(targets, target)) throw new Error('Phạm vi khuyến mại không hợp lệ.');
    const lines = (ids, type, quantities = {}) => ids.map(id => ({
        phien_ban_id: id,
        loai_ap_dung: type,
        so_luong: positiveInteger(quantities[id] ?? 1, 'Số lượng chi tiết phải là số nguyên dương'),
    }));
    return {
        ma_chuong_trinh: form.code.trim().toUpperCase(),
        ten_chuong_trinh: form.name.trim(),
        phuong_thuc_khuyen_mai: gift ? 'TANG_SAN_PHAM' : 'CHIET_KHAU',
        doi_tuong_khuyen_mai: target,
        danh_muc_id: target === 'DANH_MUC' ? positiveInteger(form.selectedCategory, 'Danh mục không hợp lệ') : null,
        thuong_hieu_id: target === 'THUONG_HIEU' ? positiveInteger(form.selectedBrand, 'Thương hiệu không hợp lệ') : null,
        loai_chiet_khau: gift ? null : percent ? 'PHAN_TRAM' : 'SO_TIEN',
        muc_giam_toi_da: percent && form.maxDiscount ? Number(form.maxDiscount) : null,
        so_luong_mua_toi_thieu: Number(form.minQuantity || 0),
        gia_tri_hang_toi_thieu: Number(form.minOrderValue || 0),
        so_luong_ap_dung: form.unlimited ? null : positiveInteger(form.limit, 'Số lượng áp dụng phải là số nguyên dương'),
        gia_tri_khuyen_mai: gift ? null : Number(percent ? form.discountPercent : form.discountValue),
        mo_ta: form.description.trim(),
        ngay_bat_dau: promotionTime(form.fromDate),
        ngay_ket_thuc: promotionTime(form.toDate),
        chi_tiet_khuyen_mai: gift ? [
            ...lines(form.selectedGiftBuyProducts, 'SAN_PHAM_MUA', form.giftBuyQuantities),
            ...lines(form.selectedGiftReceiveProducts, 'SAN_PHAM_TANG', form.giftReceiveQuantities),
        ] : target === 'TUNG_SAN_PHAM' ? lines(form.selectedDiscountProducts, 'SAN_PHAM_MUA', form.buyQuantities) : [],
    };
}

export function editPromotionBody(item, form) {
    return {
        ma_chuong_trinh: item.ma_chuong_trinh,
        ten_chuong_trinh: form.name.trim(),
        phuong_thuc_khuyen_mai: item.phuong_thuc_khuyen_mai,
        doi_tuong_khuyen_mai: item.doi_tuong_khuyen_mai,
        so_luong_ap_dung: form.limit == null || form.limit === '' ? null : positiveInteger(form.limit, 'Số lượng áp dụng phải là số nguyên dương'),
        gia_tri_khuyen_mai: item.gia_tri_khuyen_mai,
        loai_chiet_khau: item.loai_chiet_khau,
        muc_giam_toi_da: item.muc_giam_toi_da ?? null,
        so_luong_mua_toi_thieu: item.so_luong_mua_toi_thieu ?? 0,
        gia_tri_hang_toi_thieu: item.gia_tri_hang_toi_thieu ?? 0,
        danh_muc_id: item.danh_muc_id ?? null,
        thuong_hieu_id: item.thuong_hieu_id ?? null,
        mo_ta: form.description.trim(),
        ngay_bat_dau: item.ngay_bat_dau,
        ngay_ket_thuc: form.endDate === item.ngay_ket_thuc.slice(0, 16)
            ? item.ngay_ket_thuc : promotionTime(form.endDate),
        chi_tiet_khuyen_mai: item.chi_tiet_khuyen_mai.map(line => ({
            phien_ban_id: line.phien_ban_id,
            loai_ap_dung: line.loai_ap_dung,
            so_luong: line.so_luong,
        })),
    };
}

export function paginateDisplayStatus(items, status, page, limit) {
    const filtered = items.filter(item => item.trang_thai_hien_thi === status);
    return {
        items: filtered.slice(page * limit, (page + 1) * limit),
        pagination: { page, limit, total_elements: filtered.length, total_pages: Math.ceil(filtered.length / limit) },
    };
}

// Chỉ giữ nhánh laptop có phiên bản đang bán, kể cả các danh mục cha trung gian.
export function promotionCatalog(categories, brands, items) {
    const active = new Map(categories.filter(c => c.status === 'active').map(c => [Number(c.id), c]));
    const eligible = new Set();
    const variants = items.flatMap(item => {
        let category = active.get(Number(item.danh_muc_id));
        const path = new Set();
        while (category && !path.has(category.id)) {
            path.add(category.id);
            if (category.slug === 'laptop' || category.name?.trim().toLowerCase() === 'laptop') {
                path.forEach(id => eligible.add(id));
                return [{ ...item, categoryPath: [...path] }];
            }
            category = active.get(Number(category.parentId));
        }
        return [];
    });
    const brandIds = new Set(variants.map(item => Number(item.thuong_hieu_id)));
    return {
        categories: categories.filter(c => eligible.has(c.id)),
        brands: brands.filter(b => b.status === 'active' && brandIds.has(Number(b.id))),
        variants,
    };
}
