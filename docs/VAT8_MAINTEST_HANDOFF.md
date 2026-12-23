# VAT 8% va voucher giam dung gia tri — main-test 441c1c6

Nguồn nhận: `jakukagusuchi/Website-ban-laptop-ca-nhan-Ruventu`, nhánh `main-test`, commit `441c1c6716f7d343e7b473cdd51be3d269c134eb`.
Nhánh đề nghị: `backend-khoi-fix-vat8`. Tạo PR vào `main-test`, chờ chủ repo duyệt và merge.

## Phạm vi thực tế

Chuyển logic BE đã kiểm thử từ nhánh VAT cũ sang nền của nhóm, đối chiếu từng file. Không chép toàn bộ BE cũ. Giữ các API và nghiệp vụ không liên quan của nền nhận.

- Cố định VAT 8%, chế độ `DA_BAO_GOM`. Client cũ gửi tắt thuế hoặc `CHUA_BAO_GOM` được chuẩn hóa về chính sách này.
- Tạo/sửa sản phẩm và combo lưu 8%, giữ nguyên giá nhập/giá bán đã nhập. Các mapper danh mục đang bán trả 8% cả khi bản ghi cũ còn thuế suất khác; không chạy cập nhật hàng loạt DB.
- Giá nhập mới là giá trọn gói, tổng nhập = tổng (giá nhập × số lượng), không cộng thêm VAT. Response tiền thuế là phần nằm trong tổng nhập.
- Voucher tính trên giá hàng đã gồm VAT: giảm 150.000đ thì khách được giảm đúng 150.000đ. Giữ điều kiện/phạm vi từng chương trình.
- Lưu giá gộp vào JSON snapshot hiện có; giữ ý nghĩa trước VAT của các cột kế toán. Đơn đã lưu không lấy giá hiện tại để tính lại; hoàn trả dựa trên tiền đã chốt.
- Giữ số tiền đơn nhập cũ từng cộng riêng 10% khi đối soát/trả NCC; không áp chính sách mới lên lịch sử đó. Chặn đổi quy ước của nháp cũ đã chi tiền, yêu cầu đối soát trước.
- Bổ sung kiểu response `OrderTax`, trường `Order.thue` và hàm đọc chế độ thuế từ snapshot vì nền 441c1c6 chưa có chúng.
- Hai test PC Builder có sẵn bị thiếu tham số `CatalogSupport` khi tạo `PcBuilderService`: chỉ bổ sung dependency mock trong test, không sửa nghiệp vụ PC Builder.
- Không thêm/sửa Entity, bảng/cột, SQL, POM, cấu hình ứng dụng hoặc FE. Module in phiếu của nhánh cũ không có trên nền này, không được mang sang.

## Công thức cho đơn bán mới

Tính bằng BigDecimal, `HALF_UP` đến đồng cho tiền bán:

1. Giá gộp đơn vị = làm tròn giá bán đã nhập.
2. Tiền gộp dòng = giá gộp đơn vị × số lượng.
3. Tiền trước VAT ban đầu của dòng = làm tròn(tiền gộp dòng / 1,08).
4. Tiền khách trả cho dòng = tiền gộp dòng − giảm thực tế được phân bổ.
5. Tiền trước VAT sau giảm = làm tròn(tiền khách trả cho dòng / 1,08).
6. VAT nằm trong dòng = tiền khách trả cho dòng − tiền trước VAT sau giảm.
7. Chiết khấu kế toán = tiền trước VAT ban đầu − tiền trước VAT sau giảm.
8. Tổng thanh toán = tổng tiền gộp hàng − tổng giảm thực tế + phí giao hàng.

Đơn giá trước VAT có thể đã được làm tròn; không lấy đơn giá trước VAT × số lượng thay cho tiền trước VAT của cả dòng. Mỗi dòng được tách thuế một lần trên tổng dòng.

Voucher số tiền/toàn đơn trừ một lần, giới hạn tối đa bằng hàng đủ điều kiện. Voucher số tiền theo sản phẩm giữ cách áp dụng mỗi đơn vị trong luồng hiện có. Voucher % tính trên hàng gộp đủ điều kiện, làm tròn đến đồng, áp trần của chương trình và giới hạn không vượt tiền hàng. Phân bổ các dòng bằng tỷ trọng; phần dư được chuyển tiếp để tổng giảm khớp từng đồng. Không giảm phí giao hàng, không tính VAT thêm lên phí giao hàng. Quà tặng giá 0.

| Ví dụ | Hàng gộp | Giảm thực | Phí giao | Khách trả |
|---|---:|---:|---:|---:|
| 1 món giá 2 triệu, không giảm | 2000000 | 0 | 0 | 2000000 |
| 2 món giá 2 triệu, voucher 150 nghìn | 4000000 | 150000 | 30000 | 3880000 |
| USER lấy 1 món tại cửa hàng, voucher 150 nghìn | 2000000 | 150000 | 0 | 1850000 |

Phí giao hàng USER lấy cấu hình hiện tại của hệ thống; không cố định 30.000đ cho mọi trường hợp. Nhận tại cửa hàng dùng 0.

Làm tròn đã kiểm thử: giá 9999 × 1 = 9999, VAT trong giá 741; giá 9999 × 3 = 29997, VAT trong dòng 2222. Giá nhập bán 9999.49 làm tròn thành 9999; 9999.50 thành 10000. Nhập hàng giữ scale 2 theo luồng nhập có sẵn.

## FE cần ghép

| Nội dung | Trường response |
|---|---|
| Giá niêm yết đã gồm VAT mỗi món | `don_gia_da_gom_vat` |
| Tiền dòng trước giảm, đã gồm VAT | `thanh_tien_da_gom_vat` |
| Tổng hàng trước giảm, đã gồm VAT | `tong_tien_hang_da_gom_vat` |
| Voucher khách thực được giảm | `tien_giam_da_gom_vat` |
| Khách trả cho dòng sau giảm | `thanh_toan_dong` |
| Phí vận chuyển | `phi_giao_hang` |
| Tổng cuối cùng khách trả | `tong_thanh_toan` |
| VAT nằm trong hàng sau giảm, chỉ thuyết minh | `tong_tien_vat` |

Giữ `don_gia`, `thanh_tien`, `tong_tien_hang`, `tien_chiet_khau`, `khuyen_mai.so_tien_giam` cho số liệu trước VAT. Không dùng chúng để hiển thị giá bán/voucher thực giảm. Ở ví dụ 4 triệu, giảm 150 nghìn: giảm kế toán 138889 và VAT 285185 là các thành phần đối chiếu; khách vẫn chỉ trả 3880000 gồm phí giao.

Bên khách hiển thị giá gộp, voucher thực giảm, phí giao, tổng trả và dòng “Giá sản phẩm đã bao gồm VAT”; FE quyết định ẩn số VAT. API vẫn trả số VAT để tương thích. FE admin khóa 8% và chế độ đã gồm thuế; BE luôn cưỡng chế chính sách này.

Với đơn cũ không lưu giá gộp, trường gộp có thể null: FE phải có nhánh hiển thị lịch sử, không lấy giá catalog hiện tại để lấp chỗ trống. Mã xác nhận giá trước khi cập nhật hết giá trị theo phiên bản tính giá mới: preview lại để lấy mã mới.

## Kiểm chứng và giới hạn

- Biên dịch source BE và toàn bộ test source đạt sau khi bổ sung mock cho hai test PC Builder nêu trên.
- 87 ca chọn lọc đạt: 57 ca VAT/voucher/nhập hàng/snapshot/làm tròn mới, 1 ca đọc snapshot và 29 ca của hai lớp test PC Builder.
- Spotless đạt trên 28 file Java thuộc gói.
- Bộ test rộng (loại `DantRuventuApplicationTests` cần application context): nền gốc sau cùng hai sửa constructor chạy 886 ca, 44 failures/18 errors; bản sửa chạy 943 ca, 44 failures/18 errors. Đối chiếu tên ca lỗi và loại exception không có ca lỗi phát sinh. Toàn bộ test dự án CHƯA xanh.
- ZIP nguồn không có main resources/application.properties. Đã kiểm thử không khởi động app, không kết nối DB, không tự chạy SQL. Việc triển khai và Postman cần kiểm tra trên cấu hình/DB thử của nhóm. Các lần Postman thành công trước đây thuộc worktree VAT cũ, chưa phải clone nhóm này.
- Script PowerShell được soát nội dung; môi trường tạo gói là Linux, chưa chạy thực tế script trên Windows. Các hash normalized UTF-8/LF được kiểm tra và mô phỏng cả file LF/CRLF, chặn preimage khác.
- Chi tiết đối chiếu nằm trong `docs/VAT8_MAINTEST_REGRESSION.json`.

## Áp dụng trên Windows

Giữ ZIP cũ ở VAT-Fix làm bản tham chiếu. Gói mới chỉ áp dụng tại clone `Ruventu-Team-VAT`, nhánh `backend-khoi-fix-vat8`, HEAD 441c1c6.

1. Giải nén gói vào `D:\DANT-RUVEN\VAT8-MainTest-Patch`.
2. Chạy `APPLY-VAT8-MAINTEST.ps1`: kiểm repo/nhánh/HEAD/hash từng file, sao lưu ngoài repo trước khi ghi. Tham số `-CheckOnly` chỉ kiểm tra. File đã áp dụng đúng được bỏ qua khi chạy lại.
3. Chạy `TEST-VAT8-MAINTEST.ps1`: format đúng file trong gói, chạy 87 test và kiểm tra format. Không khởi động app hay SQL.
4. Kiểm `git diff`, chạy Postman với cấu hình DB thử của nhóm và lấy lại token/mã xác nhận giá. Không giả định các ID sản phẩm/voucher của DB cá nhân đã có trên DB nhóm.
5. Commit và push nhánh `backend-khoi-fix-vat8`, tạo PR với base `main-test`. Chủ repo kiểm tra và duyệt merge. Không push thẳng `main-test`, không force-push.
