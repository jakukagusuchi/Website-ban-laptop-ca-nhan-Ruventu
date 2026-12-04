-- Cấu hình hệ thống cho API thu khách và chi đơn vị bảo hành hiện có.
-- Chỉ bổ sung mã còn thiếu; không ghi đè cấu hình đang tồn tại.
START TRANSACTION;
INSERT INTO loai_thu_chi (ma_loai, ten_loai, loai_phieu, trang_thai)
SELECT 'THU_BAO_HANH', 'Thu khách bảo hành', 'THU', 1
WHERE NOT EXISTS (SELECT 1 FROM loai_thu_chi WHERE ma_loai = 'THU_BAO_HANH');
INSERT INTO loai_thu_chi (ma_loai, ten_loai, loai_phieu, trang_thai)
SELECT 'CHI_DON_VI_BAO_HANH', 'Chi đơn vị bảo hành', 'CHI', 1
WHERE NOT EXISTS (SELECT 1 FROM loai_thu_chi WHERE ma_loai = 'CHI_DON_VI_BAO_HANH');
COMMIT;
