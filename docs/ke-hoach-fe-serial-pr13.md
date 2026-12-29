# Kế hoạch tích hợp quản lý serial vào FE Ruventu

Đối chiếu ngày 26/12/2026 với [PR #13](https://github.com/jakukagusuchi/Website-ban-laptop-ca-nhan-Ruventu/pull/13), commit `c80c060`, nền `main-test` tại `f013456`. Nhánh FE v5.5.1 tại `18292b4` đã nằm trong nền này. Hai lần mô phỏng merge đều cho cây mã nguồn giống PR. PR không sửa FE.

## 1. Chuẩn bị và thứ tự triển khai

- Phát triển FE từ main-test mới nhất. Có thể kiểm thử cùng BE của PR trên môi trường riêng trước khi merge. Kiểm tra lại nếu đầu PR hoặc main-test thay đổi.
- Xác nhận đúng DB thử, sao lưu và xem SHOW CREATE TABLE của so_serial_san_pham. Kiểm tra CHECK tùy chỉnh có chặn DA_HUY và các bảng nguồn rv_*, ncc_*, sales_idempotency cùng cột phieu_kiem_kho.du_lieu_kiem_serial.
- Người quản lý chạy BACKEND/src/main/resources/db/manual/014-serial-maintenance.sql một lần trên DB chung. Mỗi DB riêng cần chạy riêng trước khi bật BE mới. File đính kèm khớp bản PR. Xác minh lich_su_serial, các khóa ngoại và cột trạng thái chấp nhận DA_HUY. Script chỉ mở rộng ENUM nếu cần, không tự sửa CHECK riêng.
- Khởi động BE và kiểm tra quyền trả về trên đơn nhập, sau đó bật FE. Khi cần lùi phiên bản, tắt thao tác FE trước. Giữ lịch sử và kiểm tra BE cũ đọc được DA_HUY trước khi hạ phiên bản.

## 2. API và quyền

Trong FRONTEND/src/features/admin, cập nhật inventory/api/serialApi.js và purchasing/api/purchaseOrderApi.js. Dùng chung hàm ánh xạ co_the_sua, co_the_xoa, ly_do_khong_the_sua, ly_do_khong_the_xoa ở cấp từng serial, kể cả serial_da_nhan. Chỉ mở thao tác cho ADMIN khi cờ tương ứng đúng bằng true. Khi thiếu cờ, giữ màn hình ở chế độ xem. BE kiểm lại khi lưu.

Các đường dẫn dưới đây dùng tiền tố `/api/v1/admin`.

| Thao tác | API | Dữ liệu |
|---|---|---|
| Sửa mã | PATCH /serials/{id} | so_serial_hien_tai, so_serial_moi, ly_do |
| Hủy mã | DELETE /serials/{id} | JSON body gồm so_serial_hien_tai, ly_do |
| Lịch sử thiết bị | GET /serials/{id}/history | ID serial cố định, kể cả sau khi hủy |
| Lịch sử đơn nhập | GET /purchase-orders/{id}/serial-history | ID đơn đang xem |

Dùng withIdempotency cho PATCH và DELETE, phân biệt theo thao tác và ID. Gửi UUID trong Idempotency-Key. Chống bấm đúp, giữ nguyên khóa và body khi mất phản hồi, chỉ cấp khóa mới cho thao tác mới sau khi biết kết quả cũ. Kiểm tra proxy chuyển tiếp body DELETE. Không gửi người thực hiện, thời gian, tồn hoặc tiền.

## 3. Giao diện

1. Ưu tiên purchasing/pages/ChiTietNhapHang.jsx. Thêm cột Thao tác ở bảng serial đã nhận, giữ liên kết chi tiết. Hiện lý do khóa ngay tại dòng hoặc qua nút trợ giúp dùng được trên điện thoại. Đổi nhãn đếm thành “Mã còn hiệu lực” để tránh nhầm với số lượng hàng đã nhận. Đặt lịch sử dưới bảng, vẫn xem được khi danh sách trống.
2. Dùng chung hộp thoại ở chi tiết nhập và inventory/pages/ChiTietSerial.jsx. Mã hiện tại chỉ đọc. Sửa yêu cầu mã mới khác mã cũ cả khi bỏ qua hoa thường. Mã tối đa 100 ký tự, lý do bắt buộc tối đa 150 ký tự, bỏ khoảng trắng hai đầu và chặn ký tự điều khiển. Hủy cần xác nhận “Chỉ hủy mã dư. Mã này không thể dùng lại. Tồn kho, tiền đơn nhập và công nợ giữ nguyên.” Tách khỏi nút đổi trạng thái TRONG_KHO ↔ LOI.
3. Thêm “Đã hủy” vào inventory/api/serialStatus.js. Kiểm tra bộ lọc, thống kê, nhãn và xuất dữ liệu trong DanhSachSerial.jsx. Mặc định BE ẩn mã hủy. Chọn DA_HUY để đối soát, chỉ cho xem. Không tính mã hủy vào tồn khả dụng.
4. Lịch sử dùng chung, mỗi màn gọi đúng endpoint. Hiện nội dung thay đổi, phiên bản, người, giờ Việt Nam và lý do. Đọc data.items và data.pagination, bắt đầu page=0, limit=20. Hỗ trợ keyword, hanh_dong (SUA_MA/HUY_MA), tu_ngay, den_ngay và nguoi_thuc_hien_id. Hủy truy vấn cũ khi đổi đơn. Không tự xóa sau 30 ngày.
5. Sau thành công tải lại dữ liệu màn hiện tại và lịch sử, cập nhật thống kê khi quay lại danh sách. Nếu tải lại lỗi, báo đã lưu và cho tải lại riêng. Với 400 hiện lỗi trường, 401/403 xử lý phiên hoặc quyền, 404/409 hiện thông báo BE và tải lại trạng thái trước khi thao tác tiếp. Không tự gửi lại khi mã đã thay đổi.

## 4. Điều kiện nghiệm thu

- Mốc ban đầu có 68/68 test SerialMaintenance*Test đạt. Ba bộ test FE liên quan đạt 7/8. Trong availableSerials.test.js, bổ sung trang_thai TRONG_KHO cho 101 mẫu hợp lệ và kiểm tra riêng mẫu DA_HUY, đang gắn đơn, bị thu hồi bị loại. Giữ nguyên bộ lọc nghiệp vụ.
- Test hợp đồng API, JSON body DELETE, cờ thiếu hoặc false, phân trang, lịch sử đúng đơn, lỗi mạng và hai lần bấm. Kiểm tra FE build.
- Trên DB thử, sửa mã nhập sai giữ nguyên ID và liên kết. Kiểm tra mã trùng kể cả mã đã hủy, serial đã kích hoạt, bảo hành, kiểm kho, thu hồi, phân bổ hoặc gắn đơn bị chặn. Hủy khi 10 mã ứng với 10 hàng phải bị chặn. Với 11 mã cho 10 hàng chỉ cho hủy mã dư nếu vẫn đủ hàng tốt cho phần bán và giữ chỗ.
- Đối chiếu trước và sau về tồn, tiền, công nợ, lịch sử. Thử cùng key và body chỉ tạo một dòng, đổi body cùng key trả 409. Dùng hai phiên thử sửa đồng thời, đóng gói và hủy, kiểm tra rollback khi ghi lịch sử lỗi trên DB cô lập.
- Kiểm tra lại nhập hàng, POS, checkout, đóng gói, trả NCC, thu hồi và bảo hành. Mã đã hủy không được chọn hoặc đăng ký lại.
