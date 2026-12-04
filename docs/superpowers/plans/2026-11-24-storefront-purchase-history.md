# Tối ưu lịch sử đơn mua hàng Ruventu

**Phạm vi** – Mục **Tài khoản → Đơn hàng** ở trang khách hàng. Dùng dữ liệu từ API danh sách đơn hiện có và liên kết đến trang chi tiết từng đơn.

1. **Đọc nhanh từng đơn.** Dùng thẻ viền vuông, nền trắng, điểm nhấn đen đỏ của Ruventu. Đặt mã đơn, ngày đặt và trạng thái ở đầu thẻ. Nhóm thanh toán và số sản phẩm, ưu tiên tổng tiền và liên kết xem chi tiết ở cuối thẻ. Cho phép nội dung dài xuống dòng trên điện thoại.
2. **Làm rõ điều hướng và trạng thái tải.** Dùng liên kết cho các mục tài khoản để hỗ trợ bàn phím và nút Quay lại của trình duyệt. Tách các trạng thái đang tải, tải lỗi và chưa có đơn. Thêm thao tác thử lại, tái sử dụng phân trang và cache hiện có, và chỉ hiển thị đơn thuộc trang được chọn.
3. **Giới hạn hiển thị yêu cầu trả hàng.** Với đơn đủ điều kiện, tính 7 ngày từ mốc hoàn thành mà API chi tiết trả về. Tự ẩn nút khi hết hạn, kể cả khi trang đang mở. Nếu biểu mẫu đã mở, báo hết hạn và chặn gửi. Giữ phần theo dõi các yêu cầu đã gửi.
4. **Kiểm tra và xem trước.** Dùng dữ liệu mẫu kiểm tra trạng thái và thông tin đơn, chuyển trang khi phản hồi chậm, tải lỗi rồi thử lại, liên kết chi tiết, trạng thái trống, hết hạn trả hàng và bố cục ở cỡ chữ lớn. Kiểm tra trên Chrome và Firefox rồi đưa bản mới lên Docker cục bộ.
