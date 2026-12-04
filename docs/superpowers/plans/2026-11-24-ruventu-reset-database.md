# Kế hoạch tạo lại DB Ruventu cục bộ

**Đích ban đầu** – Thay DB `dant_ruventu` của Docker cục bộ bằng DB mới. Khởi tạo bằng image backend đang chạy.

- [x] Khởi động backend trên `dant_ruventu_rehearsal_20261124` với Redis tách riêng. Kiểm tra schema, đăng nhập admin và quyền trên trang nhân viên.
- [x] Nạp `backend/sql/seed-catalog-foundation.sql`. Kiểm tra 122 danh mục ở 4 cấp và 30 thương hiệu.
- [ ] Xóa DB gốc `dant_ruventu`. Công cụ thực thi chặn lệnh xóa. DB này còn nguyên 159 đơn hàng.
- [x] Chuyển backend chính sang DB mới đã kiểm thử và Redis DB 15 bằng cấu hình Docker cục bộ. Xác nhận danh mục, thương hiệu và đăng nhập admin qua cổng frontend.
- [x] Kiểm đếm toàn bộ bảng trong DB đang dùng. Ngoài danh mục, thương hiệu và admin, chỉ có hai vai trò hệ thống và một bản ghi cài đặt nền. Các bảng nghiệp vụ đều rỗng.
