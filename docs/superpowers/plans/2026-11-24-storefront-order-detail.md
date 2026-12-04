# Kế hoạch chỉnh trang chi tiết đơn hàng Ruventu

**Mục tiêu** – Khách mở một đơn và đọc được mã, trạng thái, tiến trình, sản phẩm và tổng tiền ngay ở các khu vực đầu trang. Áp dụng cho `/order/:id`.

## 1. Bố cục và khả năng đọc

- [x] Kiểm tra trang hiện tại với đơn chờ duyệt có mã dài và dữ liệu dòng hàng cũ.
- [x] Trong `frontend/src/storefront/pages/OrderDetailPage.jsx` và `OrderDetailPage.css`, gom mã đơn, ngày đặt, trạng thái và tiến trình thành phần đầu trang. Dùng thẻ viền vuông, màu đen trắng đỏ của Ruventu và nhãn trạng thái có nền, viền và chữ phù hợp. Đơn hủy hiển thị trạng thái hủy thay cho các bước giao hàng còn lại.
- [x] Trình bày sản phẩm và tóm tắt thanh toán cạnh nhau trên máy tính. Trên màn hình nhỏ, xếp theo thứ tự sản phẩm, chi phí, người nhận và hỗ trợ. Cho mã, tên dài và địa chỉ xuống dòng. Giữ bảng bảo hành cuộn trong khung dùng thanh cuộn chung.

## 2. Trạng thái tải và thao tác

- [x] Chỉ tải lịch sử trả hàng của đơn đã hoàn thành. Hiển thị đang tải, danh sách hoặc thông báo dễ hiểu khi dữ liệu chưa lấy được.
- [x] Chỉ hiện nút thao tác phù hợp với trạng thái đơn. Giữ quy tắc 7 ngày và khóa gửi nếu biểu mẫu trả hàng đang mở lúc hết hạn. Dùng hộp thoại hiện có với vùng nội dung cuộn.
- [x] Khi tải đơn thất bại, chỉ đưa khách tới đăng nhập nếu phiên xác thực hết hạn. Các lỗi tải khác có thao tác thử lại cùng đường dẫn.

## 3. Kiểm tra và chạy

- [x] Kiểm tra Chrome ở 1440 px và Firefox ở 390 px với mã đơn dài, cỡ chữ 20 px, đơn cũ thiếu dữ liệu, đơn đang giao chờ đối soát COD, đơn hủy và đơn đã hoàn thành.
- [x] Kiểm đếm truy vấn lịch sử, kiểm tra lỗi tải rồi thử lại và chạy lại 6 tình huống hạn trả hàng bằng dữ liệu mô phỏng. Chạy lint và build, cập nhật frontend Docker và xác minh bố cục mới trên đơn 321.

Backend hiện tại thiếu điểm truy cập gửi và lấy yêu cầu trả hàng phía khách. Kiểm tra liên quan dùng dữ liệu mô phỏng. Lint báo hai cảnh báo React ở phần đồng bộ dữ liệu và hộp thoại đã có từ trước.
