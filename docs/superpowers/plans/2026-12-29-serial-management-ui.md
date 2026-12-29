# Kế hoạch chỉnh giao diện quản lý serial ngày 29/12/2026

> Khi triển khai, dùng kỹ năng executing-plans để làm và nghiệm thu lần lượt từng mục.

**Phụ trách** Nguyễn Huy Hoàng · **Nhánh** `FE_Ruventu_v.5.6_QuanLySerial` · **Mốc đối chiếu** `702f85b`

**Mục tiêu** Cho phép xem lý do khóa mà không làm dịch bảng, thống nhất thao tác và bộ lọc serial, mở chi tiết phiên bản trong tab hiện tại.

**Cách làm** Sửa hai thành phần dùng chung của trang đơn nhập và chi tiết serial. Giữ cách bố trí riêng của từng trang. Giới hạn thay đổi điều hướng ở liên kết chi tiết phiên bản.

**Công nghệ** React 19, React Router 7, CSS, lucide-react, Vite, node:test.

**Nguồn yêu cầu** Tóm tắt ngày 28/12 và Wispr Flow Notetaker “Serial Management UI Improvements”, 00:04–03:40. Các đường dẫn bên dưới tính từ `FRONTEND/`, viết tắt `admin/` cho `src/features/admin/`.

## Phạm vi và điểm cần kiểm tra

- Bỏ qua thanh điều hướng và phân trang theo đoạn 01:50–02:25. Giữ hành vi phân trang khi lọc.
- Không sửa API, phân quyền, điều kiện khóa, số tồn, tiền đơn nhập hoặc quy trình xác nhận sửa và hủy.
- Trên nhánh này, hai trang cùng hiển thị **Lịch sử sửa và hủy serial** qua `SerialHistory`. Kiểm tra cả chế độ mọi thao tác và riêng hủy mã ở hai trang. Không tạo thêm màn hình lịch sử.
- Phân biệt **lý do khóa thao tác** với **lý do đã sửa hoặc hủy** ở cột Lý do. Giữ nguyên nội dung chứng từ. Chỉ hiện dấu hỏi khi có thao tác bị khóa. Nếu bản chạy có khối khóa riêng trong lịch sử, áp dụng cùng cách hiện ở đó.
- Trước khi sửa, đối chiếu bản chạy với nhánh v5.6, chụp hai trang khi có mã được phép và mã bị khóa. Chú ý năm trường hợp dễ sót gồm khóa một phần, hai lý do trùng nhau, dòng cuối vùng cuộn, đặt lại sau khi lọc và dòng combo.

## Buổi sáng · Nút và lý do khóa

### 1. Chuẩn hóa nút tại bảng Serial đã nhận theo đơn nhập (00:04–00:41, 03:14–03:26)

- [ ] Mở `admin/purchasing/pages/ChiTietNhapHang.jsx` tại `SerialActions`. Ghi nhận độ cao, viền, khoảng cách biểu tượng và chữ của nút chuẩn cạnh bảng. Kiểm tra tình trạng bo góc và xuống dòng trước khi sửa.
- [ ] Trong `admin/inventory/components/SerialMaintenance.css`, tách kiểu nút thao tác khỏi quy tắc chung đang áp dụng cả cho ô nhập trong hộp thoại. Đặt góc vuông, căn giữa biểu tượng và nhãn, giữ màu cảnh báo của Hủy mã và trạng thái vô hiệu hóa. Chỉ chỉnh cột thao tác bên đơn nhập nếu thiếu chỗ.
- [ ] Kiểm tra hai nút cùng hàng ở màn hình rộng, nhãn không gãy chữ. Thử mở rồi đóng từng hộp thoại, đúng serial của dòng đã chọn. Kiểm tra cả lúc bảng đang tải lại.

### 2. Thay khối mở rộng bằng biểu tượng dấu hỏi (00:41, 02:57–03:36)

- [ ] Tạo `tests/serial-maintenance-ui.test.js` theo cách render của `tests/admin-table-layout.test.js`. Kiểm tra không có dấu hỏi khi cả hai thao tác được phép, chỉ có một dấu hỏi khi khóa một hoặc cả hai, không còn `details`. Chạy test để thấy lỗi trước khi sửa.
- [ ] Trong `admin/inventory/components/SerialMaintenance.jsx`, thay `details/summary` bằng `SerialLockHint({ reasons })` dùng chung. Lấy lý do từ `renameReason` và `cancelReason` theo quyền tương ứng, bỏ trùng, giữ thông báo dự phòng khi thiếu dữ liệu. Bỏ tooltip mặc định trùng nội dung.
- [ ] Dùng nút dấu hỏi có tên truy cập “Lý do khóa”, liên kết với nội dung bằng `aria-describedby`. Rê chuột hoặc Tab để xem, chạm để bật/tắt, Escape để đóng. Hiển thị nổi ngoài luồng bố cục, tránh bị vùng cuộn cắt ở dòng cuối.
- [ ] Chạy lại test. Kiểm tra lý do dài, trùng và khác nhau ở cả hai trang. So sánh trước và sau khi hiện lý do, chiều cao dòng, chiều rộng cột và vị trí chữ phải giữ nguyên.

### 3. Đặt Sửa mã và Hủy mã cạnh Quay lại (02:57–03:20)

- [ ] Từ Danh sách serial mở một mã. Xác nhận `admin/inventory/pages/ChiTietSerial.jsx` là nơi có Quay lại và cụm nút cũ nằm dưới `SerialOverview`.
- [ ] Chuyển nguyên `SerialActions` vào `.serial-detail-actions`. Thứ tự đề xuất là **Quay lại → Sửa mã → Hủy mã → ? nếu khóa → Sửa trạng thái nếu có quyền**. Giữ `onRefresh`, thông báo và cập nhật `revision`.
- [ ] Trong `admin/inventory/pages/SerialPages.css` căn theo nút Quay lại cao 40px. Bỏ lề dọc cũ của `.serial-page .sm-actions` trong tiêu đề. Cho xuống hàng theo nhóm ở màn hình hẹp.
- [ ] Xác nhận không lặp nút bên dưới, Quay lại về đúng danh sách và Sửa trạng thái vẫn hoạt động. Kiểm tra tài khoản không có quyền và tài khoản quản trị.

## Buổi chiều · Lịch sử và phiên bản

### 4. Đồng bộ bộ lọc ở cả hai vị trí dùng SerialHistory (00:41–01:45, 03:26)

- [ ] Ghi nhận kích thước thực của ô ID người thực hiện và ô ngày. Thử chọn Hủy mã, lọc rồi đặt lại để lấy kết quả đối chiếu.
- [ ] Trong `SerialMaintenance.jsx`, dùng `FormDropdown` từ `src/shared/components/ui/FilterDropdown.jsx` với `name="hanh_dong"`. Giữ ba giá trị rỗng, `SUA_MA`, `HUY_MA`. Dùng trạng thái riêng cho lựa chọn đang soạn để chỉ gửi khi bấm Lọc. Khi đặt lại, xóa cả lựa chọn đang hiển thị và bộ lọc đã áp dụng.
- [ ] Trong `SerialMaintenance.css`, giới hạn kiểu ở `.sm-history form`. Đồng bộ ô tìm mã, Mọi thao tác, ID, Từ, Đến, Lọc và Đặt lại về góc vuông, cùng chiều cao và đường căn giữa. Dùng 34px hiện có làm mốc ban đầu, kiểm tra chiều cao thực của nút mở dropdown. Tránh tác động đến select ẩn của FormDropdown.
- [ ] Kiểm tra yêu cầu mạng theo đơn nhập và theo serial. Thử từng thao tác, kết hợp mã cũ/mới, ID và khoảng ngày. Lọc và Đặt lại đều về trang đầu. Đặt lại phải hiện Mọi thao tác, xóa dữ liệu nhập và trả đủ kết quả. Kiểm tra trạng thái rỗng, lỗi và Tải lại.

### 5. Mở chi tiết phiên bản trong tab hiện tại (02:25–02:57)

- [ ] Kiểm tra hai dòng phiên bản thường và combo ở `admin/catalog/products/pages/QuanLyPhienBan.jsx`. Ghi nhận liên kết Chi tiết hiện mở tab mới do `AdminLink`.
- [ ] Dùng `Link` của React Router riêng cho Chi tiết, giữ lớp `version-detail-btn`, biểu tượng và URL `/kho-hang/quan-ly-phien-ban/chi-tiet/${encodeURIComponent(item.id)}`. Giữ `AdminLink` cho Thành phần của combo và giữ nguyên liên kết ảnh. Không đổi mặc định toàn hệ thống.
- [ ] Bấm thường và dùng Enter. Số tab không tăng, đúng phiên bản được hiển thị trong khung quản trị hiện tại. Dùng Back để kiểm tra đường về danh sách và các tham số URL trước đó. Xác nhận combo và ảnh vẫn hoạt động như cũ.

## Nghiệm thu cuối ngày

Chạy từ `FRONTEND/`. Ngày 28/12, ba tệp kiểm thử sẵn có ở lệnh đầu đạt 14/14. Lệnh thứ hai dành cho tệp tạo ở mục 2.

```powershell
node --test tests/admin-table-layout.test.js src/features/admin/inventory/api/serialMaintenance.test.js src/features/admin/inventory/api/serialApi.test.js
node --test tests/serial-maintenance-ui.test.js
npm run build
```

- [ ] Kiểm tra ở 1440px, 1024px và 390px. Bộ lọc không chồng nhau, bảng cuộn trong khung, dấu hỏi không bị cắt. Chụp trước và sau ở cùng kích thước.
- [ ] Dùng dữ liệu thử để xác nhận sửa và hủy cập nhật đúng dòng, quyền và lịch sử. Không hủy mã thật để thử giao diện.
- [ ] Rà soát diff theo từng mục, tách thay đổi có sẵn ngoài phạm vi. Ghi kết quả kiểm thử, ảnh hai màn hình và kết quả kiểm tra số tab trước khi bàn giao.
