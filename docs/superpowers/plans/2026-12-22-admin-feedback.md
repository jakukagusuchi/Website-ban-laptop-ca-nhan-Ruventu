# Kế hoạch xử lý phản hồi quản trị Ruventu – 22/12/2026

Mốc khảo sát: mã v5.4, Docker cổng 5173. Khi triển khai, lấy main-test mới nhất của jaku và đối chiếu phiên bản bundle/API trên máy báo lỗi. Dùng dữ liệu thử độc lập để kiểm tra nghiệp vụ ghi tiền và tồn kho.

## 1. POS – thống nhất giá và VAT
- BanHang.jsx trong v5.4 đã hiển thị VAT 8% nằm trong giá. Ảnh có công tắc và VAT 10%. So bundle, image, API preview và thanh toán thực tế trước khi sửa công thức.
- Quyết định đã chốt: POS áp dụng tự động VAT 8% cho giao dịch mới. Bỏ công tắc Áp dụng VAT, lựa chọn chế độ giá và đường xử lý 10% cũ. Tiếp tục dùng quy ước giá đã gồm VAT của v5.4; hiển thị phần giá trước thuế, tiền VAT và tổng khách trả từ kết quả BE. Không cộng thêm thuế lần thứ hai.
- Kiểm tra cả đơn nháp cũ từng chọn 10% khi mở lại trước thanh toán; giữ nguyên chứng từ đã chốt. Đối chiếu voucher, nhiều dòng và quy tắc làm tròn đến đồng.
- Đạt khi tổng dòng, preview, số thu thực tế và bản in khớp trong cả ca có và không có giảm giá.

## 2. Hoàn tiền nhà cung cấp – phiếu thu và đối chiếu
- Lần theo đơn nhận DN-20261221-000002 đến phiếu PT-20261221-000001 trong bộ dữ liệu báo lỗi. Đối chiếu ID nguồn, nhà cung cấp, phương thức hoàn, số tiền 33 triệu và trạng thái ở cả hai phía.
- DocumentPanel.jsx đã có form tạo quỹ/tài khoản và lọc danh sách đối chiếu theo TIEN_MAT hoặc NGAN_HANG. Kiểm tra nơi mở form, quyền người dùng, API danh sách, trạng thái hoạt động và cách phân loại phương thức trên phiếu tự sinh.
- Phân biệt nhà cung cấp trả tiền, nhân viên ghi nhận và quỹ/tài khoản cửa hàng thực nhận. Chọn và lưu quỹ khi ghi nhận khoản hoàn hoặc khi đối chiếu phiếu cũ. Nếu thiếu quỹ phù hợp, chỉ rõ loại cần tạo và đường vào quản lý quỹ. Chặn gửi khi thiếu fundId, trả lỗi tiếng Việt cụ thể ở cả FE và BE.
- Nghiệm thu hoàn tiền mặt và chuyển khoản, thiếu quỹ, quỹ ngừng dùng và lưu lặp. Sau tải lại phải truy được chứng từ nguồn, quỹ và số tiền đúng; số dư chỉ ghi nhận một lần.

## 3. Laptop – bắt buộc theo dõi serial
- ThemSanPham.jsx có nhiều đường khởi tạo serialMode rỗng, nhận cả true/false, và có nhánh payload ghi false. Rà từng nhánh tạo mới, nhân bản và thêm phiên bản. Hiển thị cố định “Có serial” và gửi true cho phiên bản laptop; BE kiểm tra cùng quy tắc.
- Phân biệt khai báo SKU với nhập máy vật lý. SKU tồn 0 vẫn tạo được. Khi nhập N máy, yêu cầu N serial khác nhau và chặn trùng với kho. Kiểm tra phiên bản cũ đã có tồn/giao dịch trước khi chuyển đổi.
- Nghiệm thu tạo nhiều phiên bản, nhập thiếu/trùng, bán đúng serial, tra cứu bảo hành; kiểm tra tương thích các mặt hàng cũ ngoài laptop.

## 4. Bảo hành – chọn kết luận khi lập báo giá
- Với BH-000003, kiểm tra đã bắt đầu kiểm tra và lưu kết luận chưa. Đối chiếu detail.ket_luan và lich_su_id giữa API, warrantyExperience.js, WarrantyActionForm.jsx và payload lập báo giá.
- Nếu thiếu kết luận, hướng dẫn đi tới bước kiểm tra và ghi kết luận trước khi mở báo giá. Nếu đã lưu, làm mới dữ liệu và cho chọn đúng kết luận của phiếu. Khi có lựa chọn trong DOM mà bị che mới sửa vùng cuộn/định vị dropdown; kiểm tra bằng chuột và bàn phím trên modal thấp.
- Nghiệm thu phiếu chưa có, một và nhiều kết luận; tạo báo giá, duyệt rồi thu tiền theo đúng báo giá. Đối chiếu lại ID kết luận, phiên bản báo giá và số tiền sau tải lại.

## Bàn giao
Tách bốn thay đổi để kiểm thử độc lập trên Docker 5173. Lưu kết quả trước/sau gồm số tiền, mã chứng từ và trạng thái có thể kiểm chứng. Chạy hồi quy Danh mục khách hàng trước PR vào main-test.
