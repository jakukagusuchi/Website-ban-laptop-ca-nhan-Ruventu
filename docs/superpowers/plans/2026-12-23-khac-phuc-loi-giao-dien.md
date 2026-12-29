# Kế hoạch xử lý khẩn – lỗi giao diện quản trị và khuyến mại ngày 23/12/2026

Nguồn: báo cáo Google Docs 1HhnuOzOQ1YHsYCMRlu4aUJwP9NWro_bejhzkYBdQAoE (4 mục, 6 ảnh). Mốc mã khảo sát: nhánh FE_Ruventu_v.5.5_SuaLoiQuanTri. Trước khi sửa, xác nhận SHA, image FE/BE và DB của máy tái hiện; lưu đường dẫn, thao tác, stack và phản hồi API đã bỏ thông tin cá nhân.

## P0 – khôi phục các màn hình kho
- Ảnh Quản lý phiên bản báo ReferenceError: Link is not defined. QuanLyPhienBan.jsx, ChiTietSerial.jsx và ThuHoiHang.jsx đều render Link nhưng thiếu import tương ứng. Các route vẫn có trong AdminApp.jsx.
- Khôi phục import; rà cả các tham chiếu chưa khai báo trong những component được render tiếp theo, gồm màn chi tiết phiên bản. Kiểm tra menu và mở URL trực tiếp với ID hợp lệ, dữ liệu trống, ID không tồn tại. ID sai cần thông báo nghiệp vụ và đường quay lại.
- Đạt khi danh sách phiên bản mở được, xem chi tiết serial rồi quay lại được, mở được danh sách và chi tiết thu hồi. Ghi nhận pageerror và nội dung ErrorBoundary để test thất bại cả khi HTTP trả 200.

## P0 – mở khóa bước tiếp nhận bảo hành
- Hai nút Thêm trong LapPhieuBaoHanh dùng IntakeDescriptionField rồi mở WarrantyDialog trong WarrantyShell.jsx. Ảnh báo useRef is not defined; file chỉ import useState nhưng dialog dùng useRef, useId và useEffect. Sửa đủ dependency của dialog, rà các modal dùng chung.
- Kiểm tra riêng cho lý do và tình trạng: mở, chọn có sẵn, thêm mục Khác, Áp dụng, Hủy, mở lại, quay bước rồi đi tiếp. Dùng dữ liệu thử để lưu phiếu và mở lại xác nhận hai trường riêng biệt. Kiểm tra modal lập báo giá dùng chung nếu có.
- Chốt P0 bằng kiểm thử trình duyệt trên bản Docker production; chạy build đơn thuần không phát hiện được lỗi render này.

## P1 – hiển thị sẵn Có serial
- Trên form tạo laptop, giữ nguyên vị trí và nhãn trường Quản lý serial của mỗi phiên bản; hiển thị giá trị Có serial ngay khi hàng xuất hiện, khóa điều khiển, không có placeholder và không cho chuyển sang Không serial. Hiện tại serialMode còn khởi tạo rỗng ở nhiều đường và phần hiển thị cố định phụ thuộc việc tìm đúng danh mục gốc qua slug.
- Khởi tạo giá trị ở dữ liệu form, đồng bộ khi tải danh mục hoặc đổi sang danh mục laptop con; dùng cùng quy tắc cho phiên bản tự sinh từ thuộc tính, thêm tay và nhân bản. Đối chiếu payload và BE sau lưu. Tách trường hợp mở sửa bản cũ đã khóa theo tồn/giao dịch; không tự chuyển lịch sử.
- Đạt khi bản đầu và mọi bản thêm đều thấy Có serial trước khi lưu, không thao tác chọn; request có co_quan_ly_serial=true và mở lại thấy đúng giá trị.

## P1 – SALE10K đang áp dụng nhưng giỏ hàng báo không tồn tại
- Dùng đúng luồng khách /cart. Đối chiếu mã SALE10K, phiên bản đã phát hành, thời điểm hiệu lực, kênh bán, ngưỡng tổng đơn, lượt sử dụng, giỏ hàng và DB dùng bởi admin/storefront. Ghi mã gửi thật, endpoint, HTTP status và mã lỗi nghiệp vụ.
- SalesCalculationService có nhánh trả thông báo này khi tra không thấy. Theo request thật để phân biệt sai mã/loại mã, nhầm dữ liệu hoặc điều kiện áp dụng; kiểm tra cả lần đầu sau phát hành. Chỉ sửa nơi làm mất mã hoặc trả sai lý do.
- Nghiệm thu giỏ đủ điều kiện được giảm đúng một lần từ giỏ tới checkout; ca dưới ngưỡng, sai kênh, hết hạn và mã sai trả đúng lý do; VAT 8% vẫn khớp trước và sau giảm.

## Thứ tự giao bản
1. Tách bản sửa hai nhóm P0, kiểm thử trực tiếp các route và hai nút Thêm trước để người kiểm thử tiếp tục nghiệp vụ.
2. Giao sửa serial và khuyến mại thành hai commit riêng; mỗi commit kèm ca tái hiện trước/sau.
3. Trên Docker 5173 kiểm tra lại menu Danh mục, luồng kho, tạo sản phẩm, tiếp nhận bảo hành và giỏ → checkout. Ghi SHA, kết quả và ca chưa xác minh trước PR vào main-test.
