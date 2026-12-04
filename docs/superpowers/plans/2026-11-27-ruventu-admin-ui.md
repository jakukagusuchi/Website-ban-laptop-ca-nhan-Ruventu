# Kế hoạch triển khai giao diện quản trị Ruventu

> Khi triển khai, dùng Superpowers Writing Plans làm bản bàn giao và Executing Plans để xử lý từng nhóm, kiểm chứng rồi mới sang nhóm tiếp theo.

**Mục tiêu** — Xử lý đủ tám mục trong ghi chú và dùng lại quy chuẩn giao diện của Ruventu trên các trang được nêu.

**Cấu trúc** — Dùng lớp nền hiện có trong `adminControls.css` và `AdminPageAction` cho nút và thanh lọc. Giữ bố cục riêng ở cấp trang. Dùng Chi tiết bảo hành làm mẫu phân nhóm Chi tiết đơn hàng.

**Kỹ thuật** — React, Vite, CSS của dự án, kiểm thử Node và kiểm tra trên Chrome với frontend Docker.

**Nguồn** — Đã đọc nội dung và đối chiếu 32 ảnh trong [Công việc cần sửa tối nay trên Notion](https://app.notion.com/p/4259c077e9ed80f88a5eca5fe26b99ae). Nút và thanh lọc lấy mẫu hiện tại từ Danh sách đơn hàng.

## Ràng buộc áp dụng cho mọi nhóm

- Rà chênh lệch giữa ảnh, mã nguồn và bản Docker trước khi sửa. Workspace có nhiều thay đổi đang làm dở. Giới hạn diff theo từng nhóm.
- Dùng kích thước thanh lọc 42 px và nút mở chi tiết 32 px đã có. Các nút đầu trang có chiều cao theo nhóm. Dùng kiểu chữ đậm, viết hoa và viền cùng hàng cho các nút nền trắng được nêu. Giữ màu, viền, chữ và vai trò đang có của nút nền đỏ hoặc đen. Nút hủy nền trắng vẫn dùng viền đỏ.
- Chỉ thay đổi trình bày và cách tổ chức màn hình. Giữ API, payload, điều kiện hiển thị, quyền, xác nhận và hành vi nghiệp vụ. Ràng buộc này đặc biệt quan trọng với Tạo khuyến mại, Bán hàng và Chi tiết đơn hàng.
- Dùng dữ liệu đang có để xem giao diện. Mô phỏng yêu cầu ghi khi kiểm thử trên trình duyệt, kể cả thanh toán, hủy đơn, nhập Excel và tạo khuyến mại.

## Điểm cần kiểm tra kỹ

| Tình huống dễ sót | Nhóm chịu trách nhiệm |
| --- | --- |
| Ở 390 px hoặc cỡ chữ 125%, nút có tên dài và dropdown đang chọn vẫn hiển thị, không chồng lấn | 1 |
| Dùng bàn phím hoặc màn hình cảm ứng vẫn mở và đóng được mô tả | 2 |
| Hai loại ưu đãi, phạm vi áp dụng, hạn mức và báo lỗi gửi ra đúng payload trước khi đổi bố cục | 3 |
| Bảng Bán hàng từ trống đến dài, có serial hoặc thanh toán, vẫn cuộn đúng và thấy nút thanh toán | 4 |
| Đổi tab trong Chi tiết đơn hàng giữ trang sản phẩm, dữ liệu đang nhập, quyền và điều kiện của các thao tác | 5 |

## 1. Chuẩn nút, dropdown và focus tìm kiếm — Notion 1 và 8

**Tệp dùng chung** — `frontend/src/styles/adminControls.css`, `frontend/src/shared/components/ui/AdminPageAction.css`, `frontend/src/shared/components/ui/FilterDropdown.css`. Dùng các lớp `admin-toolbar`, `admin-toolbar-search` và `admin-toolbar-button` đã có. Các selector chính hiện nằm trong CSS của `DanhSachDonHang`, `QuanLyGiaoHang`, `KhachTraHang` và `warrantyShell`.

- [ ] Chụp bốn thanh tìm kiếm ở trạng thái thường, nhấp chuột và focus bằng Tab. Đo chiều cao, viền và cỡ chữ của các nút trong ma trận bên dưới. Ghi lại chỗ hiện đạt chuẩn để tránh sửa lại.
- [ ] Đồng bộ `Tải lại` ở Quản lý giao hàng với chiều cao hàng lọc, viền `Xóa bộ lọc` ở Khách trả hàng với các nút nền trắng cùng hàng và cả ba dropdown ở Quản lý phiên bản với viền xám 2 px của Danh sách đơn hàng. Dùng cùng quy tắc cho các sai lệch còn lại xác nhận được trong ảnh.
- [ ] Dùng một trạng thái `:focus-within` trên khung tìm kiếm ở bốn trang. Lấy màu xám đậm đang dùng ở Danh sách đơn hàng làm chuẩn. Viền focus chuyển ra khung, áp dụng cho nhấp chuột và phím Tab. Giữ focus nhìn thấy rõ sau khi bỏ viền lặp bên trong. Không áp dụng selector này lên các input biểu mẫu hoặc trạng thái lỗi.
- [ ] Kiểm tra 20 màn trong ma trận và Danh sách đơn hàng làm mẫu ở 1860, 1024 và 390 px. Thử thêm cỡ chữ 125% ở mỗi mẫu bố cục, chọn/xóa bộ lọc, tìm bằng Enter ở nơi đang hỗ trợ, mở dropdown bằng bàn phím và thử trạng thái disabled.

| Các màn từ ảnh Notion | Tệp trang chính cần rà |
| --- | --- |
| Quản lý giao hàng, Khách trả hàng, Quản lý phiên bản, Danh sách Serial | `QuanLyGiaoHang.jsx`, `KhachTraHang.jsx`, `QuanLyPhienBan.jsx`, `DanhSachSerial.jsx` và CSS tương ứng |
| Thu hồi hàng, Combo sản phẩm, Nhập hàng, Kiểm hàng | `ThuHoiHang.jsx`, `ComboSanPham.jsx`, `DanhSachNhapHang.jsx`, `KiemHang.jsx` và CSS tương ứng |
| Khách hàng, Nhân viên, Danh sách khuyến mại | `DanhSachKhachHang.jsx`, `NhanVien.jsx`, `DanhSachKhuyenMai.jsx` và CSS tương ứng |
| Phiếu thu, Loại phiếu thu, Phiếu chi, Loại phiếu chi, Sổ quỹ | `DanhSachPhieuThu.jsx`, `DanhSachLoaiPhieuThu.jsx`, `DanhSachPhieuChi.jsx`, `DanhSachLoaiPhieuChi.jsx`, `SoQuy.jsx` và CSS tương ứng |
| Danh sách phiếu bảo hành, Danh mục sản phẩm, Thương hiệu, Tổng quát | `DanhSachBaoHanh.jsx`, `DanhMucSanPham.jsx`, `ThuongHieu.jsx`, `TongQuat.jsx` và CSS tương ứng |

## 2. Mô tả trợ giúp và đầu trang sản phẩm — Notion 3 và 5

**Tệp chính** — `frontend/src/features/admin/catalog/products/pages/DanhSachSanPham.jsx` và `DanhSachSanPham.css`. Với trợ giúp, rà các trang trong ma trận và các màn chi tiết, tạo, bán hàng trong ghi chú. Dùng một thành phần dùng chung nhận nhãn và nội dung mô tả nếu mã hiện tại chưa có tooltip phù hợp.

- [ ] Liệt kê mô tả chức năng tĩnh cạnh tiêu đề, nút hoặc nhãn trong phạm vi. Chuyển các đoạn đó vào icon dấu hỏi. Giữ cảnh báo, lỗi, điều kiện cần làm rõ trước khi xác nhận, lý do nút bị khóa và nội dung cho biết trạng thái ở vị trí có thể đọc ngay.
- [ ] Cho mở mô tả khi rê chuột, focus bằng Tab hoặc chạm. Hỗ trợ Esc để đóng, giữ focus trên icon, liên kết nội dung với `aria-describedby`, dùng `type="button"` trong biểu mẫu. Kiểm tra nội dung dài ở mép màn hình và trong vùng có cuộn.
- [ ] Gộp dải `product-actions-band` và hàng breadcrumb của Danh sách sản phẩm thành một đầu trang. Dùng nhóm `AdminPageAction` gọn với Nhập Excel bên trái và Thêm sản phẩm bên phải. Ở khổ hẹp, cho nhóm hành động xuống hàng trong cùng đầu trang.
- [ ] Đo phần đầu trang trước và sau. Ở 1860 px, hai nút cùng hàng với cụm tiêu đề và không còn dải trống riêng. Kiểm tra Nhập Excel vẫn mở hộp thoại nhập, chọn được tệp từ hộp thoại và Thêm sản phẩm vẫn đi đến biểu mẫu. Kiểm tra icon dấu hỏi bằng chuột, bàn phím và mô phỏng cảm ứng.

## 3. Giao diện khuyến mại — Notion 4 và 6

**Tệp chính** — `frontend/src/features/admin/promotions/pages/TaoKhuyenMai.jsx`, `TaoKhuyenMai.css`, `DanhSachKhuyenMai.jsx` và `ChiTietKhuyenMai.jsx` cùng CSS. Dùng `promotionModel.test.js` và `api/promotionApi.test.js` để bảo vệ hành vi hiện có. Mục 6 gọi tên trang danh sách, ảnh 13 là danh sách và ảnh 27 là chi tiết. Kế hoạch bao gồm cả hai, với chi tiết giới hạn ở trình bày.

- [ ] Chụp hiện trạng theo ba route. Ghi payload từ `handleSave → createPromotionBody → createPromotion` bằng phản hồi mô phỏng, gồm giảm tiền, giảm phần trăm, tặng sản phẩm và số lượt hữu hạn hoặc không giới hạn.
- [ ] Sắp biểu mẫu tạo thành các nhóm **Thông tin chương trình**, **Ưu đãi**, **Phạm vi và điều kiện**, **Thời gian và hạn mức**, sau đó là tóm tắt và nút lưu. Cân hai khối đầu trên desktop và xếp một cột trên mobile. Căn lại chiều cao trường, trạng thái đang chọn và phân cấp tiêu đề theo trang quản trị. Giữ nguyên cơ chế chọn biến thể, danh mục, thương hiệu, tự sinh mã, validation và thứ tự Tab.
- [ ] Dùng đầu trang, thanh lọc, bảng và phân trang theo mẫu Danh sách đơn hàng cho màn danh sách. Trên trang chi tiết, chỉnh kiểu chữ, nút đầu trang, khoảng cách và tab hiện có. Giữ nguyên cách mở cấu hình, trạng thái, phân trang, bộ lọc và quyền thao tác.
- [ ] So sánh payload trước và sau khi thử lưu bằng dữ liệu mô phỏng. Thử thêm ngày kết thúc trước ngày bắt đầu, trường bắt buộc thiếu và API lỗi. Chạy kiểm thử mô hình và API, rồi xác nhận cả ba trang ở khổ rộng và hẹp.

## 4. Khoảng trắng cuối trang Bán hàng — Notion 7

**Tệp chính** — `frontend/src/features/admin/sales/pages/BanHang.css` và `BanHang.jsx` nếu cần chỉnh wrapper. Xem trước `.pos-page`, `.pos-columns`, `.pos-middle`, `.pos-cart-scroll` và bố cục từ 1000 px trở xuống.

- [ ] Đo vùng trống trong ảnh 28 và trên Docker với giỏ trống, giỏ ngắn, giỏ dài. Xác định chính xác chiều cao dư đến từ vùng chứa, bảng, padding hay khu thanh toán.
- [ ] Sửa đúng vùng tạo khoảng trắng. Giữ khả năng cuộn danh sách dòng hàng và khả năng tiếp cận khu thanh toán khi bàn phím ảo mở hoặc cỡ chữ tăng.
- [ ] Kiểm tra giỏ trống và có nhiều dòng, đơn có serial, đổi tab đơn POS, tổng tiền và nút thanh toán. Dùng yêu cầu thanh toán mô phỏng để so lại luồng xác nhận. Chạy `salesState.test.js` và `comboSerials.test.js`.

## 5. Chia nhóm Chi tiết đơn hàng — Notion 2

**Tệp chính** — `frontend/src/features/admin/orders/pages/ChiTietDonHang.jsx`, `ChiTietDonHang.css`. Đối chiếu thanh điều hướng trong `frontend/src/features/admin/warranty/pages/ChiTietBaoHanh.jsx`. Các phần sẽ di chuyển gồm `DocumentPanel`, `OrderRefundPanel`, `SoldDevices` và các panel hiện có. Dùng `frontend/tests/order-dialogs.html` và các bài kiểm thử `orderApi.test.js`, `orderRealtime.test.js` cho hồi quy.

| Nhóm | Dữ liệu và thao tác |
| --- | --- |
| Tổng quan | Sản phẩm trong đơn, khuyến mại, ghi chú. Cột tóm tắt có khách hàng, người nhận và tổng tiền |
| Thanh toán và hoàn tiền | Trạng thái, giao dịch, phiếu thu, khoản còn phải thu, luồng hoàn tiền |
| Kho và nguồn hàng | Đóng gói, phiếu xuất, nguồn nhận và chứng từ liên quan trong `DocumentPanel` |
| Giao hàng | Phiếu giao, tiến độ, bàn giao, đối soát COD và các thao tác giao nhận |
| Thiết bị và bảo hành | Danh sách thiết bị, serial, đổi thiết bị và quyền mở nghiệp vụ liên quan |
| Lịch sử | Lịch sử xử lý và liên kết chứng từ từ các sự kiện |

- [ ] Kiểm kê nơi gọi hộp thoại, tải lại dữ liệu, phân trang sản phẩm, xác nhận nguồn và đường quay về danh sách. Chụp ít nhất một đơn chờ giao, một đơn hoàn tất và một đơn có COD hoặc hoàn tiền.
- [ ] Giữ mã, trạng thái, cảnh báo và các thao tác chính ở đầu trang. Cho Bắt đầu giao hàng và Hủy đơn dùng cùng cỡ gọn với Quay lại danh sách theo giá trị đo trên bản hiện hành. Giữ kiểu nền đen của thao tác giao hàng và viền đỏ của hủy đơn.
- [ ] Tạo thanh nhóm theo mẫu Bảo hành, mặc định ở Tổng quan. Di chuyển từng phần đang có vào đúng nhóm. Giữ một phiên bản của từng phần để đổi nhóm không làm mất trang bảng, dữ liệu nhập dở hoặc gọi lại API ngoài ý muốn. Tái sử dụng điều kiện hiện tại để quyết định nhóm Thiết bị và bảo hành có nội dung. Hộp thoại và thông báo liên quan toàn đơn nằm ngoài vùng được ẩn.
- [ ] Kiểm tra trạng thái chờ giao, COD, thanh toán một phần, hoàn tiền, đơn hoàn tất hoặc đã hủy và quyền hạn chế. Dùng dữ liệu mô phỏng cho thao tác ghi. Đổi nhóm rồi quay lại kiểm tra số trang sản phẩm, dữ liệu đang nhập và khả năng quay lại danh sách với bộ lọc cũ. So sánh `disabled`, payload và số lần gọi API trước/sau.

## Nghiệm thu

- [ ] Chạy kiểm thử theo nhóm trong `FRONTEND`. Chạy thêm `node --test tests/admin-table-layout.test.js`, `npm run build` và `git diff --check`.
- [ ] Cập nhật container frontend, kiểm tra lại bốn thanh tìm kiếm, ba trang khuyến mại, các tab Chi tiết đơn và Bán hàng ở các khổ đã nêu. Đối chiếu chức năng với yêu cầu mô phỏng trước khi đưa lên môi trường dùng dữ liệu thật.
- [ ] Đối chiếu lại đủ tám mục theo thứ tự **1 → nhóm 1**, **2 → nhóm 5**, **3 → nhóm 2**, **4 → nhóm 3**, **5 → nhóm 2**, **6 → nhóm 3**, **7 → nhóm 4**, **8 → nhóm 1**. Mỗi nhóm có kết quả kiểm chứng riêng để dễ rà soát và hoàn tác.
