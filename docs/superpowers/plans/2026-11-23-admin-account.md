# Kế hoạch tối ưu trang tài khoản quản trị

**Mục tiêu**  
Giúp người quản trị tìm đúng nhóm cài đặt, thấy bản nháp và biết thay đổi nào đã được lưu.

**Phạm vi**  
Trang `/admin/tai-khoan`. Dùng các API hồ sơ, kiểu chữ, vận hành và bảo trì hiện có. Giữ cơ chế phân quyền của backend và scrollbar Ruventu.

## 1. Sắp xếp lại trang

- Trình bày họ tên, email và số điện thoại trong một khối hồ sơ gọn. Hiển thị trạng thái tải và nút thử lại nếu API hồ sơ lỗi.
- Tách cài đặt thành ba thẻ **Giao diện**, **Vận hành**, **Bảo trì**. Mở mặc định **Giao diện**. Hiển thị **Vận hành** và **Bảo trì** khi API xác nhận quyền quản trị.
- Giữ bản nháp khi đổi thẻ. Tải thiết lập vận hành khi mở thẻ lần đầu và giữ dữ liệu trong khi người dùng ở trang.
- Kiểm tra bố cục ở desktop, điện thoại và cỡ chữ 20 px. Hỗ trợ Tab, phím mũi tên, Home và End trong dãy thẻ.

## 2. Cải thiện các luồng thao tác

- **Giao diện** dùng bộ chọn phông chữ gọn và một mẫu xem trước. Chỉ bật **Lưu** và **Hủy thay đổi** khi bản nháp khác giá trị đã lưu. Hiển thị kết quả lưu ngay trong thẻ.
- **Vận hành** giữ năm nhóm thiết lập hiện có. Phát hiện ngày nghỉ trùng, giữ các thay đổi khi lỗi lưu và cho phép hoàn tác về lần lưu gần nhất. Giữ hợp đồng API cho ca qua đêm, ca 24 giờ và các giới hạn dữ liệu.
- **Bảo trì** hiển thị trạng thái rõ ràng và yêu cầu xác nhận trước khi đổi trạng thái. Chỉ cập nhật trạng thái sau khi API phản hồi thành công.

## 3. Kiểm tra và chạy thử

- Kiểm tra hồi quy bản nháp, ngày nghỉ, trạng thái lỗi và phân quyền.
- Dùng dữ liệu giả lập cho kiểm tra lưu và bật bảo trì để tránh đổi cài đặt đang dùng.
- Build frontend, chạy lại container frontend Docker và kiểm tra tuyến tài khoản trên image mới.
