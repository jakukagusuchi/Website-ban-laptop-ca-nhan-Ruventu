# Sửa / hủy serial và lịch sử — BE f013456

Base: `f0134569b13879134e3d030df27d8306b59342cf`, repo `jakukagusuchi/Website-ban-laptop-ca-nhan-Ruventu`, nhánh nguồn `main-test`. Nhánh làm việc: `backend-khoi-fix-serial`, thư mục Windows `D:\DANT-RUVEN\Serial-Fix`.

## Phạm vi đã được đồng ý

Sửa mã serial hiện có, hủy hiệu lực mã hiện có và lưu lịch sử. Một bảng mới `lich_su_serial`, một trạng thái bổ sung `DA_HUY`. Không có `CHUA_NHAN`, không có luồng khai báo trước khi nhận hàng. Không tự xóa lịch sử sau 30 ngày. Không sửa FE, không tự chạy SQL, không commit/push/merge.

ID serial, sản phẩm/phiên bản, đơn nhập và các FK hiện có được giữ nguyên. Sửa đổi chuỗi `so_serial`; hủy chỉ đổi trạng thái sang `DA_HUY`, giữ mã UNIQUE để không đăng ký lại mã đã hủy. Không tự cộng/trừ kho, tiền nhập, tiền đơn hoặc công nợ. Giá/VAT/voucher không thay đổi.

## Điều kiện và ý nghĩa của thao tác hủy

Sửa/hủy chỉ cho serial TRONG_KHO thuộc sản phẩm đơn quản lý serial, không đang gắn đơn, không phân bổ đóng gói, không bị thu hồi và chưa có bằng chứng nghiệp vụ sau nhập: thiết bị bán/bảo hành, hồ sơ NCC, thu hồi hoặc kiểm kho. Kiểm cả hồ sơ đã kết thúc để không sửa lại định danh của thiết bị từng bán rồi trả về kho. Lần nhận hàng gốc không tự coi là lý do cấm sửa mã nhập sai.

Riêng hủy cần thêm căn cứ số lượng: tổng serial vật lý còn lại phải ít nhất bằng tồn thực tế; số serial tốt còn lại phải đủ cho tồn có thể bán cộng phần giữ cho đơn. Ví dụ có 10 serial và tồn thực tế 10 thì hủy 1 bị chặn. Có 11 định danh hợp lệ nhưng tồn thực tế 10, hủy 1 định danh dư có thể được phép nếu các điều kiện khác đều đạt. Đây là hủy định danh dư; không thay thế điều chỉnh tồn, xử lý mất hàng hay nhận thiếu. Không tạo giả serial/tồn trên DB thật để ép nút được phép.

Bảng serial bình thường và `serial_da_nhan` của chi tiết đơn nhập bỏ mã DA_HUY; lọc quản trị `trang_thai=DA_HUY` vẫn tra được mã đã hủy. Chọn bán, đóng gói, trả NCC tiếp tục dùng các trạng thái hợp lệ cũ nên DA_HUY không được chọn. Bổ sung chặn DA_HUY khi ghi nguồn nhận hàng cũ, tạo thu hồi và tra cứu bảo hành kiểu serial dự phòng.

Khóa theo thứ tự: đơn nhập (nếu có), phiên bản, tồn kho rồi serial; đọc lại sau khóa. Transaction sửa/hủy dùng READ_COMMITTED để số đếm sau khi chờ khóa không lấy snapshot cũ. Request mang mã đang hiển thị để phát hiện popup cũ. Chỉ có gắn/giữ số lượng cho đơn chưa làm tất cả serial của phiên bản bị khóa; hủy vẫn phải giữ đủ số lượng đáp ứng đơn.

## API cho FE

Tất cả endpoint sau yêu cầu đăng nhập Admin đang hoạt động; BE lấy tài khoản từ phiên đăng nhập. Không nhận actor/thời gian từ FE.

| Method | URL | Nội dung |
|---|---|---|
| PATCH | `/api/v1/admin/serials/{id}` | Sửa chuỗi serial |
| DELETE | `/api/v1/admin/serials/{id}` | Hủy hiệu lực, có JSON body lý do |
| GET | `/api/v1/admin/serials/{id}/history` | Lịch sử một serial, kể cả đã hủy |
| GET | `/api/v1/admin/purchase-orders/{id}/serial-history` | Lịch sử của đúng đơn nhập để đặt dưới bảng serial |

PATCH/DELETE bắt buộc header `Idempotency-Key` là UUID hợp lệ. Mỗi thao tác mới dùng key mới. Khi gửi lại cùng một thao tác vì mạng gián đoạn, giữ nguyên key và body để nhận kết quả cũ, không ghi thêm lịch sử. Key đã dùng cho body/serial/actor khác trả 409. Dùng lại cơ chế `sales_idempotency` hiện có, không thêm bảng chống lặp.

Body PATCH:
```json
{"so_serial_hien_tai":"ASUS-00I","so_serial_moi":"ASUS-001","ly_do":"Nhập nhầm chữ I thành số 1"}
```
Body DELETE:
```json
{"so_serial_hien_tai":"ASUS-010","ly_do":"Mã khai báo dư đã kiểm tra lại"}
```
Mã và lý do bắt buộc; mã tối đa 100, lý do tối đa 150 ký tự; bỏ khoảng trắng đầu/cuối; không chứa ký tự điều khiển. Mã mới phải khác mã hiện tại, không trùng mã khác kể cả DA_HUY. Không dùng thay đổi hoa/thường để ghi một lần sửa giả. Body không nhận trường lạ.

Response thành công có `data.serial_id`, `data.so_serial`, `data.trang_thai` và `data.lich_su`. `serial_id` giữ nguyên. Khi hủy, `so_serial` vẫn là mã cũ và `trang_thai=DA_HUY`.

Lịch sử trả `data.items` và `data.pagination`. Các trường mỗi dòng:
- `id`, `serial_id`, `don_nhap_hang_id`, `ma_don_nhap`, `phien_ban_id`;
- `ma_san_pham`, `ten_san_pham`, `ten_phien_ban` chụp tại thời điểm thao tác;
- `hanh_dong`: `SUA_MA` hoặc `HUY_MA`;
- `noi_dung_thay_doi`: **Đổi mã ASUS-00I thành ASUS-001** hoặc **Hủy mã ASUS-010**;
- `so_serial_cu`, `so_serial_moi` (null khi hủy, FE không cần hiện dấu gạch);
- `trang_thai_cu`, `trang_thai_moi`, `ly_do`;
- `nguoi_thuc_hien_id`, `ten_nguoi_thuc_hien` chụp tại thời điểm thao tác;
- `ngay_thuc_hien`: ISO-8601 có múi giờ từ cấu hình kho, mặc định +07:00.

Lịch sử mới nhất trước; cùng thời gian sắp theo id giảm dần. Query: `keyword` tìm mã cũ/mới, `hanh_dong`, `nguoi_thuc_hien_id`, `tu_ngay`, `den_ngay` (yyyy-MM-dd, gồm hết ngày kết thúc), `page=0`, `limit=20` (1..100). Không có API sửa/xóa lịch sử.

GET danh sách serial, chi tiết serial và từng phần tử `serial_da_nhan` trên GET chi tiết đơn nhập bổ sung các trường **ở cùng cấp với id/so_serial**:
```json
{"co_the_sua":true,"co_the_xoa":false,"ly_do_khong_the_sua":null,"ly_do_khong_the_xoa":"Hủy mã sẽ làm thiếu serial so với tồn thực tế; cần kiểm tra lại dữ liệu kho"}
```
Đây là gợi ý hiển thị tại thời điểm đọc. BE luôn kiểm lại khi lưu; không tin cờ từ FE. Nút Sửa/Xóa đặt cạnh liên kết đơn bán; khóa nút theo cờ và hiện lý do. Sau thành công tải lại bảng serial và history của đơn nhập. Chỉ hiện history của đơn đang xem. Có thể phân trang/lọc ngày để tránh tải toàn bộ lịch sử.

Mã lỗi: 400 body/header/filters sai; 401 chưa đăng nhập; 403 không phải Admin/tài khoản không hợp lệ; 404 không tồn tại; 409 serial vừa thay đổi/đã dùng/đang giữ/bị hủy/trùng mã/không đủ căn cứ kho. Nếu cùng lúc đặt hàng và sửa/hủy, yêu cầu đến sau phải kiểm trạng thái mới dưới khóa.

## Database và áp dụng

Chạy bằng công cụ MySQL trên DB thử đúng cấu hình của clone này, không phải DB production mặc định. Dùng file chỉ đọc `CHECK-SERIAL-SCHEMA.sql` trong gói để lấy SHOW CREATE TABLE của các bảng liên quan và CHECK hiện có; kiểm `SHOW CREATE TABLE so_serial_san_pham` trước để biết VARCHAR/ENUM và CHECK hiện có. Migration `BACKEND/src/main/resources/db/manual/014-serial-maintenance.sql` tạo đúng một bảng và thêm DA_HUY nếu cột cũ là ENUM. Nếu có CHECK tùy biến giới hạn trạng thái, phải đối chiếu để mở rộng đúng điều kiện trước; không bỏ CHECK một cách tùy tiện. Nếu cột vốn VARCHAR đúng entity thì không cần đổi loại cột.

Các bảng nguồn `rv_*`, `ncc_*`, `phieu_kiem_kho.du_lieu_kiem_serial` phải đã có theo các migration đang dùng của dự án. Không ghép ghi chú vào thẻ kho hay giả lập phiếu kiểm kho để làm lịch sử sửa/hủy.

APPLY-SERIAL.ps1 chỉ kiểm base/nhánh/hash và chép file có backup; không chạy SQL hay app. TEST-SERIAL.ps1 chỉ format đúng Java trong gói và chạy bộ test chọn lọc, không dùng DB. Chạy SQL sau khi đã đối chiếu schema, trước khi khởi động BE có bảng Entity mới.

## Kiểm tra trực tiếp trước khi đề nghị merge

1. Đọc serial trên dữ liệu thử; kiểm cờ và lý do.
2. Sửa mã đủ điều kiện: mã mới, cùng id, cùng đơn nhập; kho và tiền không đổi; lịch sử đúng người/giờ/mã/lý do.
3. Serial đang gắn đơn/đóng gói hoặc từng có hồ sơ: nhận 409, không đổi dữ liệu.
4. Hủy khi số serial vừa đủ tồn: nhận 409. Hủy định danh dư trên dữ liệu thử đã đối soát: trạng thái DA_HUY, không đổi tồn/tiền, mã biến mất khỏi bảng thông thường nhưng còn history.
5. Gửi lại key/body cũ: một lịch sử. Đổi body dùng key cũ: 409. Popup giữ mã cũ sau người khác vừa sửa: 409.
6. Kiểm MySQL thực tế khi hai phiên cùng đặt/đóng gói và sửa/hủy. Unit/MockMvc không thay thế kiểm chứng khóa và rollback trên DB thật.
7. Chạy kiểm thử nhập hàng, checkout/POS, đóng gói, trả hàng và bảo hành trên DB thử của nhóm rồi tạo PR từ backend-khoi-fix-serial vào main-test; để chủ repo review/merge.
