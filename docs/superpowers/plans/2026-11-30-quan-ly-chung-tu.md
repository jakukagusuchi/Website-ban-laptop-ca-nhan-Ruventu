# Kế hoạch Quản lý chứng từ Ruventu

Ngày khảo sát 30/11/2026. Mốc kỹ thuật là `origin/main-test` tại `31081be`, đã chứa giao diện v5.0 từ PR #183 và API in chứng từ từ PR #180. Triển khai trên nhánh tách từ `main-test` sau khi chốt các quyết định ở cuối tài liệu. Workspace hiện có các thay đổi cục bộ trên một nhánh khác.

Nguồn yêu cầu nghiệp vụ là bản xem trước đã mở và thao tác trực tiếp trong Figma Make. Nguồn quy chuẩn giao diện là admin Ruventu hiện hành, với Danh sách đơn hàng làm mẫu cho bộ lọc, bảng, nút thao tác và nhãn trạng thái. [Figma Make – Website bán đồ công nghệ Ruventu](https://www.figma.com/make/W4aWzUn2itCW6EpDBnUP7n/Website-b%C3%A1n-%C4%91%E1%BB%93-c%C3%B4ng-ngh%E1%BB%87-Ruventu)

## 1. Phạm vi chức năng đã đọc trong Figma

| Khu vực | Chức năng quan sát được |
| --- | --- |
| Danh sách hóa đơn | Tất cả, Đầu ra, Đầu vào, Lịch sử điều chỉnh. Tóm tắt tổng hóa đơn, giá trị hiệu lực đầu ra, giá trị hiệu lực đầu vào và nghĩa vụ đang mở. Tìm mã hóa đơn, mã điều chỉnh, tham chiếu, tên, mã số thuế và người lập. Lọc loại, hiệu lực, điều chỉnh, thanh toán, hoàn tiền, người lập và khoảng ngày. Làm mới, đặt lại, sắp xếp, đổi số dòng, chọn từng dòng hoặc cả trang. |
| Chi tiết hóa đơn | Nhận diện hóa đơn và hồ sơ nguồn, dữ liệu xuất hóa đơn, các dòng hàng và giá trị thuế khi có, thông tin thanh toán, chứng từ liên quan, lịch sử điều chỉnh. Hiển thị giá trị gốc, giá trị hiện hành, đã thu/trả, đã hoàn và nghĩa vụ còn lại. Có lối đi đến hồ sơ nguồn. |
| Điều chỉnh | Điều chỉnh thông tin, tăng/giảm, VAT và miễn giảm theo loại hóa đơn. Mẫu bảo hành có nhánh điều chỉnh thông tin và nhánh điều chỉnh nghĩa vụ qua nghiệp vụ bảo hành. Bản nháp, xem trước, lý do, căn cứ, tài liệu hỗ trợ, xác nhận, gửi duyệt hoặc áp dụng trực tiếp theo quyền và điều kiện. |
| Lịch sử và duyệt | Lọc theo loại điều chỉnh, loại hóa đơn nguồn, trạng thái, người lập/người duyệt và ngày. Chi tiết có so sánh trước/sau, liên kết gốc, tài liệu và lịch sử xử lý. Mẫu đang chờ duyệt có Phê duyệt, Yêu cầu bổ sung, Từ chối. Bản nháp có chỉnh sửa, gửi duyệt, hủy yêu cầu. Mẫu đã áp dụng vẫn có thể xuất hiện cùng yêu cầu mới chưa áp dụng trên một hóa đơn. |
| Thay thế và hủy | Thay thế có xem trước, lý do, căn cứ và liên kết sang hồ sơ thay thế. Hủy có lý do, căn cứ, bằng chứng và dự kiến khoản cần hoàn nếu đã thu tiền. Hồ sơ đã hủy hoặc bị thay thế vẫn tra cứu được. Hủy yêu cầu điều chỉnh là một thao tác khác với hủy hóa đơn. |
| Quyền và xuất | Figma có vai trò mô phỏng quản trị, kế toán trưởng, nhân viên kế toán, người chỉ tra cứu và người thiếu quyền. Bản xem trước có PDF từng dòng, in phần đã chọn, gộp PDF hoặc tải tệp ZIP. Giao diện thực tế dùng phiên người dùng và quyền máy chủ. |
| Quản lý phiếu | Nhóm Bán hàng, Kho hàng, Nhập hàng, Giao hàng, Trả hàng, Bảo hành, Sổ quỹ và Nhà cung cấp. Tóm tắt tổng phiếu, phiếu hôm nay, có thể in và chưa thể in. Lọc nhóm/loại, trạng thái, người lập, khoảng ngày và khả năng in. Chi tiết phiếu giao hàng có thông tin giao nhận, dòng hàng, chứng từ liên quan và lịch sử xử lý. Phân loại khả năng in theo đủ điều kiện, thiếu dữ liệu, thiếu mẫu hoặc thiếu quyền. |

Khảo sát đã mở màn hình chi tiết, lịch sử, yêu cầu chờ duyệt, các biểu mẫu điều chỉnh, thay thế, hủy, chế độ chỉ xem/thiếu quyền và menu tải hàng loạt. Các lệnh ghi dữ liệu và sinh tệp thực tế chưa được thực thi từ bản mẫu.

## 2. Nguồn dữ liệu và phần cần xây

| Nghiệp vụ | Phần Ruventu hiện có | Cách triển khai |
| --- | --- | --- |
| Bán online, tại quầy, đặt hộ | Đơn hàng và dòng hàng là nguồn bán. `SalesInvoicePrintSource` tạo PDF từ đơn `HOAN_THANH` và dùng mã đơn. | Giữ hợp đồng in từ đơn đang có. Chỉ gán số và hiệu lực hóa đơn riêng khi có quy tắc ghi nhận được chốt. Nếu cần dữ liệu cũ, thử đối soát trước trên bản sao dữ liệu, có báo cáo trường thiếu và khóa chống trùng theo nguồn. |
| Hóa đơn đầu vào | `rv_supplier_document` và `rv_supplier_document_line` lưu chứng từ NCC và phân bổ qua dòng nhận hàng. `DocumentPanel` tra cứu theo đơn nhập. Thanh toán thuộc nghiệp vụ nhập hàng/sổ quỹ. | Đưa loại `HOA_DON` lên tab đầu vào, loại phiếu giao lên Quản lý phiếu. Định danh theo chứng từ gốc, một hóa đơn có thể liên kết nhiều đơn/lần nhập. Dùng tiền đã trả/còn trả theo hóa đơn khi có phân bổ thanh toán. Trường hợp chỉ có tổng cấp đơn nhập hiển thị “Chưa phân bổ theo hóa đơn” và có lối xem chứng từ nguồn. |
| Hóa đơn bảo hành | `HoaDonBaoHanh`, `WarrantyInvoiceTransactions`, `WarrantyInvoiceAdjustments`, `WarrantyFinanceCalculator`, sổ quỹ và lịch sử phiếu. Nghiệp vụ hiện hỗ trợ áp dụng báo giá đã duyệt, duyệt miễn giảm, duyệt công nợ và hủy theo điều kiện. | Đọc giá trị, khoản thu/hoàn và lịch sử từ nghiệp vụ bảo hành. Dẫn đúng phiếu/khu vực thao tác, hoặc tái sử dụng dịch vụ nguồn khi tích hợp trực tiếp. Bổ sung các loại sửa đổi khác khi đã có quy tắc nguồn rõ ràng. |
| Phiếu nội bộ | Đơn bán, `rv_issue`, `rv_receipt`, kiểm hàng, giao hàng, trả hàng, bảo hành, `so_quy_thu_chi` và chứng từ NCC có hồ sơ riêng. | Chỉ lập danh sách từ phiếu có gốc nghiệp vụ xác định. Bảo toàn mã, đối tượng, thời gian, trạng thái và liên kết. Nhiều tham chiếu vẫn là một dòng phiếu. Mục chưa có nguồn dữ liệu hoặc mẫu in phải thể hiện đúng khả năng hỗ trợ. |
| In và tệp PDF | `AdminDocumentPrintController`, `AdminPrintService` và `VoucherPdfRenderer` trên `main-test` đã hỗ trợ in theo đơn bán, hóa đơn bán, nhập, xuất, giao, thu và chi. Kho đã có PDFBox. Bảo hành có luồng in riêng ở `warrantyPrint.js`. | Dùng API và bộ tạo PDF hiện có cho loại được hỗ trợ. Kiểm tra theo đúng ID nguồn và điều kiện của từng loại. Nối bảo hành, trả hàng, kiểm hàng và chứng từ NCC theo mẫu và quyền thực có. Quản lý phiên bản mẫu và tệp gốc khi loại hóa đơn cần lưu bản đã ghi nhận. |

Các đầu mối code quan trọng gồm `frontend/src/app/AdminApp.jsx`, `frontend/src/auth/roleModel.js`, `frontend/src/features/admin/documents/DocumentPanel.jsx`, `DocumentController`, `DocumentService`, `AdminWarrantyController`, `AdminPurchaseOrderService` và migration `011-source-trace-and-documents.sql`. Các thao tác và đường dẫn hiện có tiếp tục đi qua màn nghiệp vụ tương ứng.

## 3. Quy tắc nghiệp vụ để nghiệm thu

- **Hiệu lực, thanh toán, hoàn tiền và điều chỉnh** là bốn trạng thái độc lập. Ví dụ hóa đơn đã hủy vẫn có thể còn khoản hoàn, hóa đơn còn hiệu lực có thể đã áp dụng một điều chỉnh và đang chờ duyệt yêu cầu khác. Phiếu dùng thêm khả năng in độc lập với trạng thái xử lý.
- **Giá trị có hiệu lực** lấy từ bản gốc cộng các thay đổi đã áp dụng theo nghiệp vụ tương ứng. Bản nháp, chờ duyệt, yêu cầu bổ sung, đã duyệt, từ chối và hủy yêu cầu đều giữ nguyên giá trị đang hiệu lực. Điều chỉnh thông tin chỉ tác động trường xuất hóa đơn. Cho phép giá trị sau điều chỉnh bằng 0 khi nguồn cho phép. Giữ giá trị gốc trong lịch sử.
- **Thanh toán, hoàn và công nợ** lấy từ giao dịch đã ghi nhận, giới hạn bởi phạm vi hóa đơn và chứng từ nguồn. Khoản phải thu, phải trả, phải hoàn khách và phải nhận lại từ NCC cần được nhận diện theo chiều. Hạn công nợ và mức đã duyệt là nghĩa vụ theo kỳ hạn riêng. Trường hợp chưa phân bổ hoặc thiếu căn cứ phải hiển thị đúng trạng thái thiếu dữ liệu. Dùng `BigDecimal` và quy tắc làm tròn của nghiệp vụ nguồn, tránh tính lại bằng số thực trên trình duyệt.
- **Quy trình yêu cầu** là Nháp → Chờ phê duyệt → Đã phê duyệt → Đã áp dụng. Người duyệt có thể yêu cầu bổ sung rồi nhận lại hồ sơ để duyệt, hoặc từ chối. Hủy yêu cầu thực hiện ở trạng thái được phép. Áp dụng trực tiếp chỉ mở khi quyền, loại, phiên bản và căn cứ hợp lệ. Mỗi chuyển trạng thái lưu người, thời gian, lý do, căn cứ và ảnh chụp dữ liệu trước/sau khi phù hợp.
- **Hủy và thay thế** xác nhận trên số liệu mới nhất. Hủy giữ nguyên bản ghi cũ và lịch sử đã thu/chi, cập nhật hiệu lực và nghĩa vụ, điều hướng đến nơi xử lý thu/hoàn. Thay thế tạo liên kết hai chiều và bảo đảm chỉ bản hiệu lực tham gia giá trị KPI. Việc chuyển hoặc phân bổ các khoản đã thu/trả phải theo quy tắc nguồn được chốt trước. Màn này tra cứu và điều phối, mọi thao tác thu/chi thực, hoàn kho, trả hàng và hủy đơn vẫn thuộc dịch vụ nguồn.
- **Kiểm tra lại khi ghi** gồm quyền, trạng thái hiện tại, phiên bản, số tiền, loại và quyền truy cập căn cứ. Dùng giao dịch, ràng buộc chống trùng và khóa chống gửi lặp theo mẫu hiện có. Hai người duyệt cùng lúc, thao tác sau khi tiền đã cập nhật hoặc cùng một yêu cầu gửi lại phải cho kết quả xác định. Khi dữ liệu đã đổi, báo tải lại và đối chiếu trước khi tiếp tục.
- **Dữ liệu và quyền** được lọc trên máy chủ trước tìm kiếm, tổng hợp, phân trang và xuất tệp. Tóm tắt cần định nghĩa số hóa đơn duy nhất, số yêu cầu điều chỉnh và phạm vi bộ lọc. Quyền xem chứng từ và quyền mở đơn hàng, kho, nhân sự, sổ quỹ nguồn được kiểm độc lập. Hồ sơ tham chiếu bị hạn chế chỉ hiển thị nội dung được phép, kể cả trong PDF, tệp đính kèm, menu chọn và kết quả tìm. Quyền thao tác áp dụng tại từng API.

## 4. Quy chuẩn giao diện Ruventu

| Thành phần | Quy chuẩn triển khai |
| --- | --- |
| Tiêu đề và bố cục | Dùng vỏ admin, breadcrumb và `.admin-page-heading`. Cùng lề cho tiêu đề, bộ lọc, tổng quan và bảng. Tiêu đề và cụm thao tác căn giữa theo trục dọc khi cùng hàng, tự xuống hàng khi thiếu chỗ. |
| Chữ | Lấy phông và cỡ theo cài đặt hệ thống, dùng `--project-font-scale` và các độ đậm 400/500/600/700 hiện có. Mẫu thực tế là Danh sách đơn hàng cho cấp tiêu đề, chữ bảng, nhãn lọc và nhóm số tiền. |
| Bộ lọc | Dùng `FilterDropdown`, `.admin-toolbar`, `.admin-toolbar-field` và nhóm nút chung. Chiều cao tối thiểu 42 px, khoảng cách 10 px theo token hiện có. Ô tìm kiếm co giãn, ô ngày cùng chiều cao dropdown và nút. Nhãn và field dùng cùng cấu trúc để căn hàng ổn định khi xuống dòng hoặc tăng cỡ chữ. |
| Thao tác | Dùng `AdminPageAction`. Biến thể chính/tiện ích gọn có kích thước tối thiểu 36 px ngoài toolbar, cỡ chữ cơ sở 12 px có scale. Đỏ thương hiệu `#e31e24` cho hành động chính phù hợp, viền đỏ cho thao tác hủy, xem/in/tải dùng biến thể tiện ích. Nút trong cột thao tác dùng kích cỡ bảng và nhãn truy cập cho menu icon. |
| Bảng và trạng thái | Dùng `adminTables.css`, `TablePagination` và palette nhãn Danh sách đơn hàng. Tiêu đề bảng đen, đường viền và nền xen kẽ theo admin. Nhãn trạng thái vuông, chữ rõ và màu theo ý nghĩa với văn bản đi kèm. Dữ liệu tiền căn phải, menu và checkbox không ép cột tiền lệch. Cuộn ngang trong vùng bảng khi màn hẹp. |
| Ghi chú và phản hồi | Icon `?` dùng `AdminHelp`, nằm ngay sau nội dung chính cùng hàng. Hỗ trợ hover, Tab/focus và chạm. Thông báo lỗi, yêu cầu xác nhận rủi ro và trạng thái nghiệp vụ cần ra quyết định được hiển thị tại nơi thao tác. |

## 5. Thứ tự triển khai và điều kiện hoàn tất

### Giai đoạn 1 — Chốt nguồn, quyền và danh sách chỉ đọc

- [ ] Lập bảng quyền xem, xem nguồn, in/tải, sửa thông tin, tạo/gửi yêu cầu, duyệt, áp dụng, thay thế và hủy. Dùng `VaiTro.quyen` và tài khoản đăng nhập. Đối chiếu `PermissionGate`, menu admin và quyền API hiện đang dựa trên vai trò ở nhiều tuyến.
- [ ] Chốt cách xác định hồ sơ bán, cách lấy tiền đã phân bổ của đầu vào và nhận diện từng loại phiếu. Đối chiếu số đếm với dữ liệu từng nguồn. Viết test tổng hợp cho trùng tham chiếu, có nhiều dòng nhận, mã nguồn trống/cũ và hạn chế quyền.
- [ ] Thêm menu Quản lý chứng từ, hai tuyến danh sách với tìm, lọc, sắp xếp, phân trang và tổng quan. Tóm tắt theo phạm vi truy vấn đã được cấp quyền. Bảo toàn bộ lọc khi đi từ danh sách sang chi tiết rồi quay lại. Chuẩn hóa trạng thái trống, lỗi và tải lại.

**Đạt khi** danh sách hóa đơn/phiếu đối chiếu được với nguồn, chạy với số lượng nhiều hơn một trang và tài khoản thiếu quyền cũng bị từ chối khi truy cập thẳng API.

### Giai đoạn 2 — Chi tiết và đối chiếu

- [ ] Hoàn thiện chi tiết hóa đơn, chi tiết phiếu, chứng từ liên quan và lịch sử. Ưu tiên bảo hành, hóa đơn NCC, bán hàng theo phạm vi nguồn đã chốt, rồi các nhóm phiếu có dữ liệu thực. Tham chiếu ngắn trên bảng và đầy đủ ở chi tiết.
- [ ] Tách giá trị gốc, có hiệu lực, thanh toán, công nợ và nghĩa vụ hoàn. Ghi nhận ảnh chụp đầu vào/trường hóa đơn tại thời điểm phát hành nếu có hồ sơ phát hành mới. Kiểm tra thiếu mã số thuế, thiếu người lập, người đã nghỉ, giá trị 0 và hàng trả có/không có giao dịch hoàn.

**Đạt khi** một dòng từ danh sách mở đúng hồ sơ, khoản tiền đối chiếu được với nguồn và tài khoản bị hạn chế vẫn tra cứu chứng từ trong phạm vi đã cấp.

### Giai đoạn 3 — Xem trước, in và xuất hàng loạt

- [ ] Dùng API PDF hiện có để xem trước, in hoặc tải từng hồ sơ theo loại thực. Bổ sung khả năng in trên từng dòng bằng cùng điều kiện backend mà thao tác xuất sử dụng. Nêu rõ lý do khi thiếu nguồn, mẫu hoặc quyền. Khi chọn nhiều dòng, hiển thị số lượng chọn và số dòng đủ điều kiện.
- [ ] Dùng PDFBox cho tệp PDF gộp và thư viện chuẩn Java cho ZIP. Giới hạn lô, giữ thứ tự, tránh trùng tên tệp, xác thực lại từng ID. Hiển thị kết quả lô kèm lý do các mục bị bỏ qua theo quyền. Nếu cả lô không hợp lệ, trả lỗi rõ. Xóa lựa chọn khi đổi phạm vi lọc để tránh xuất nhầm.
- [ ] Kiểm tra mẫu tiếng Việt, nhiều trang, xem trước và tải tệp, phiếu chưa thể in, lô hợp lệ và lô trộn loại/trạng thái. Giữ khả năng dùng bản in hiện hành từ các trang nguồn.

**Đạt khi** xem trước và tệp tải thể hiện cùng dữ liệu được phép, kể cả khi hồ sơ hết đủ điều kiện hoặc đổi quyền sau lúc chọn.

### Giai đoạn 4 — Điều chỉnh, phê duyệt, thay thế và hủy

- [ ] Triển khai thông tin trước, sau đó các yêu cầu ảnh hưởng tiền theo từng loại đã chốt. Form có so sánh trước/sau, lý do, căn cứ, kiểm tra tệp nếu loại yêu cầu cho phép, bản nháp, xem trước và hành động theo quyền.
- [ ] Dùng luồng bảo hành hiện có cho báo giá, miễn giảm, công nợ và hủy. Các loại khác áp dụng qua dịch vụ sở hữu hóa đơn tương ứng. Triển khai thay thế và hủy sau khi có kiểm thử trạng thái hiệu lực, nghĩa vụ và đối soát giao dịch gốc.
- [ ] Chạy kịch bản hai người thao tác, gửi lại, chỉnh sau khi có thanh toán xen giữa, hóa đơn đã thanh toán rồi giảm/hủy, thay thế không đếm trùng, hủy yêu cầu và chứng từ bị hạn chế quyền. Đối chiếu sổ quỹ/kho trước và sau thao tác quản lý hóa đơn.

**Đạt khi** chỉ yêu cầu đã áp dụng mới đổi giá trị, số dư và lịch sử khớp nghiệp vụ nguồn, và chức năng cũ trên đơn hàng, nhập, giao, trả, bảo hành, khuyến mại và sổ quỹ chạy lại đạt.

### Giai đoạn 5 — Nghiệm thu trên Docker

- [ ] Chạy test backend theo nhóm chứng từ, in, bảo hành, đơn hàng và tiền. Kiểm tra frontend bằng lint, build và ca tương tác cho lọc, quay lại, trạng thái, quyền và PDF.
- [ ] Dùng Docker với dữ liệu nghiệm thu. Kiểm tra cả màn rộng và màn hẹp, cỡ chữ 12/14/20 px, hover/focus/chạm icon `?`, dropdown, menu bảng, hàng tổng quan và nút đỏ. Đối chiếu cạnh Danh sách đơn hàng và kiểm tra điều hướng từ chứng từ về hồ sơ nguồn.
- [ ] Gửi đường dẫn hai trang quản lý và các hồ sơ mẫu, kèm các trường hợp cần xác nhận. Ghi lại kết quả theo giai đoạn trước khi mở tính năng cho người dùng.

**Đạt khi** các kịch bản đã chốt có kết quả kiểm tra, hai trang mở được từ menu admin trên Docker và giao diện dùng đúng thành phần Ruventu ở các cỡ chữ đã thử.

## 6. Quyết định cần chốt trước khi mở phần ghi dữ liệu

1. **Hồ sơ bán hàng.** Khi nào Ruventu ghi nhận hóa đơn quản trị cho bán tại quầy, online và đặt hộ. Quy tắc mã/phiên bản, dữ liệu xuất hóa đơn phải lưu và cách xử lý đơn cũ. Nếu có yêu cầu phát hành hóa đơn điện tử, cần đặc tả tích hợp và quy trình riêng được xác nhận trước.
2. **Công nợ và chỉ số tổng hợp.** Cách phân bổ tiền cấp đơn nhập qua nhiều hóa đơn, định nghĩa số ròng đầu ra/đầu vào và dấu, tác động của hoàn tiền còn treo, phạm vi chỉ số theo kỳ và bộ lọc. Đề xuất hiển thị riêng phải thu và phải trả, bổ sung số ròng khi công thức đã chốt.
3. **Quyền phê duyệt.** Ai được duyệt và áp dụng trực tiếp, có yêu cầu người duyệt khác người lập hay không, phạm vi theo loại chứng từ. Xác định xử lý yêu cầu đang chờ khi hồ sơ gốc bị hủy hoặc thay thế.
4. **Phạm vi theo nguồn.** Danh sách loại nào hỗ trợ tăng/giảm, VAT, miễn giảm hoặc thay thế. Quy tắc chuyển khoản đã thu/trả khi thay thế, căn cứ bắt buộc, mẫu in từng loại và quyền tải bản gốc, bản thay thế hoặc tệp đính kèm.

Có thể hoàn thiện phần tra cứu đã có nguồn và quyền rõ ràng trong khi xác nhận phần còn thiếu. Các ca tài chính ở trên là kế hoạch kiểm thử trên dữ liệu nghiệm thu.
