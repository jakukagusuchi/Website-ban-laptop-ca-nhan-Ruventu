# Kế hoạch triển khai VAT 8% trên frontend Ruventu

## Phương án áp dụng trực tiếp

Đề xuất triển khai trên một nhánh FE của repo jaku, chia commit theo nghiệp vụ và mở một PR về `main-test`. Backend đã chịu trách nhiệm định giá, phân bổ voucher và chốt đơn. Frontend gửi lựa chọn của người dùng, hiển thị báo giá BE trả về và đọc số đã lưu khi mở lại chứng từ.

1. **Lấy đúng nền và ghi kết quả trước sửa.** Khi bắt đầu triển khai, fetch `origin`, tạo nhánh đề xuất `feat/fe-vat8` từ `origin/main-test`. Mốc đã đối chiếu là `762ab4b`. Nếu nhánh tiến thêm, kiểm tra phần thay đổi liên quan trước khi sửa. Chạy các lệnh kiểm tra bên dưới một lần trên nền này và lưu tên ca đang lỗi để so sánh sau mỗi nhóm thay đổi.
2. **Sửa luồng thu tiền trước.** Bắt đầu từ state POS và bộ tạo request đơn online của admin, sau đó nối cùng trường tiền vào màn nhập đơn, bảng tổng và biên nhận. Khi người dùng đổi số lượng, voucher hoặc cách nhận, bỏ báo giá cũ, chờ BE báo lại tổng rồi mới cho chốt. Nghiệm thu bằng một giao dịch POS và một đơn online do nhân viên tạo trên DB thử, đối chiếu báo giá với đơn vừa lưu.
3. **Sửa luồng nhập hàng.** Thay phép cộng 10% trong phiếu mới bằng tổng giá nhập nhân số lượng. Đọc cờ giá đã gồm thuế và số tiền đã lưu trên phiếu chi tiết. Nghiệm thu một phiếu mới và một phiếu cũ từng cộng riêng 10% trước khi chuyển sang sửa các màn lịch sử.
4. **Đồng bộ các màn đọc lại và form danh mục.** Dùng cùng quy ước hiển thị cho chi tiết đơn khách, admin và giao hàng. Giữ riêng cách đọc tổng lồng trong response giao hàng. Khóa VAT trên form sản phẩm đang dùng. Với phạm vi laptop cá nhân, chỉ đưa màn combo vào đợt sửa nếu màn này còn được sử dụng. Chạy hồi quy giỏ và checkout cho cả nhận tại quầy và giao tận nơi.
5. **Nghiệm thu và tích hợp.** Trong PR, ghi mã đơn thử, hình thức nhận, voucher, tổng BE trả và số hiển thị tại mỗi màn. Đủ điều kiện gộp khi build đạt, các ca VAT bên dưới đạt, lỗi cũ đã được phân biệt với lỗi mới và mở lại đơn cũ vẫn đúng số từng chốt. Nếu API trả sai, ghi payload/response đã ẩn thông tin cá nhân để BE xử lý. Nếu API đúng mà màn hình sai, sửa tại phần đọc hoặc hiển thị dữ liệu của FE.

Bản để review ngày 20/12/2026. Nền là `jakukagusuchi/Website-ban-laptop-ca-nhan-Ruventu`, nhánh `main-test`, commit `762ab4b`. [PR #4](https://github.com/jakukagusuchi/Website-ban-laptop-ca-nhan-Ruventu/pull/4) merge commit BE `c20fba8` vào `441c1c6`. Diff có 30 file, toàn bộ thuộc backend và tài liệu. Đã đọc [bàn giao của BE](https://github.com/jakukagusuchi/Website-ban-laptop-ca-nhan-Ruventu/blob/762ab4b/docs/VAT8_MAINTEST_HANDOFF.md) và đối chiếu mã hai phía. Đã đối chiếu bốn mục trong note riêng `sclscl.txt` với logic BE tại commit trên. Note làm rõ cách nghiệm thu đơn bán và voucher. Phạm vi màn combo và cách trình bày đơn lịch sử vẫn dựa vào mã và bản bàn giao.

## Hành vi backend đã merge

- Bán hàng mới áp 8%, giá đã gồm thuế. Sản phẩm và combo tạo/sửa lưu 8%. Giá nhập vào được giữ nguyên. Hai test PC Builder được bổ sung mock cho constructor. PR không đổi schema, chạy cập nhật hàng loạt hay bổ sung module in.
- Voucher tính trên hàng đủ điều kiện theo giá gồm thuế. Voucher tiền toàn đơn trừ một lần, voucher tiền theo sản phẩm tính theo số lượng đủ điều kiện. Voucher phần trăm vẫn chịu trần. Quà tặng có giá 0. VAT tính trên số tiền từng dòng sau phân bổ giảm. Phí giao hàng lấy theo hình thức nhận và cấu hình.
- Đơn bán lưu giá tại thời điểm chốt. Đơn nhập mới lấy tổng giá nhập nhân số lượng, thuế đã nằm trong tổng. Đơn nhập cũ cộng riêng 10% dùng tổng lịch sử khi trả nhà cung cấp. BE từ chối đổi quy ước cho nháp cũ thuộc trường hợp đã chi tiền.
- Bản bàn giao báo 87 ca chọn lọc đạt. Bộ rộng còn 44 failures và 18 errors cả trước lẫn sau thay đổi. Đây là kết quả tác giả cung cấp. Lượt review này chỉ đọc mã, chưa chạy API hoặc DB thử trên bản merge.

## Quy ước tiền để FE sử dụng

| Vị trí | Giá trị dùng trên màn hình |
|---|---|
| Giá niêm yết và tiền hàng từng dòng trước giảm | `don_gia_da_gom_vat`, `thanh_tien_da_gom_vat` |
| Tổng hàng, voucher thực giảm | `tong_tien_hang_da_gom_vat`, `tien_giam_da_gom_vat` |
| Sau giảm, phí giao, tổng khách trả | `thanh_toan_dong` ở DTO có trường này, `phi_giao_hang`, `tong_thanh_toan` |
| VAT theo BE | `tong_tien_vat` là phần thuế trong hàng sau giảm. Nếu hiển thị trên admin, ghi “VAT đã bao gồm”. |
| Chiết khấu kế toán | `tien_chiet_khau`, `khuyen_mai.so_tien_giam` là số trước VAT. Chỉ hiển thị với nhãn tương ứng. |

Đọc đúng cấu trúc từng endpoint. Preview của khách có tổng giảm ở cấp đơn và giá gộp từng món. Preview admin còn có tiền dòng sau giảm. Chi tiết giao hàng chứa tổng trong `tong_tien`. Khi đọc lịch sử, phân biệt số 0 hợp lệ với trường thiếu hoặc null. Nếu thiếu giá gộp, hiển thị các số đã lưu với nhãn phù hợp và tổng thanh toán đã chốt. Tránh suy giá gộp từ catalog hoặc nhân 1,08 cho đơn cũ.

## Thứ tự thực hiện sau khi duyệt

| Ưu tiên | Hiện trạng trên main-test | Việc cần làm và điều kiện nghiệm thu |
|---|---|---|
| 1. POS và đơn online do nhân viên tạo | `salesState.js` khởi tạo tắt thuế, `orderTotals` đọc tổng hàng và chiết khấu trước VAT. `BanHang.jsx`, `DatHangOnline.jsx`, `onlineOrderApi.js` còn chế độ chưa gồm thuế. `PaymentSuccessModal.jsx` đọc chiết khấu kế toán. | Khóa chế độ đơn mới ở 8% đã gồm thuế trong state, UI, request và thao tác reset/mở tab. Đọc trường gộp ở từng dòng, tổng và biên nhận. Dùng tổng BE khi xác nhận thanh toán. Khi báo giá hết hiệu lực, lấy preview mới và cho nhân viên xem lại trước khi gửi. Test cả chọn serial, đổi voucher và mở lại đơn. |
| 2. Nhập hàng | `TaoDonNhapHang.jsx` cho bật/tắt thuế, tính `goods * 0.1` rồi hiển thị `goods + tax`. `purchaseOrderApi.js` bỏ qua cờ `gia_da_bao_gom_vat` khi đọc. | Với phiếu mới, tổng tạm tính bằng tổng giá nhập nhân số lượng. Map cờ giá đã gồm VAT cùng `thue_vat`, `tien_thue` và số tiền BE trả. Kiểm tra tạo/sửa và xem lại ở `ChiTietNhapHang.jsx`. Phiếu cũ dùng đúng số đã lưu. Nếu BE trả 409 yêu cầu đối soát, giữ nội dung nhập và hiển thị lý do. Test phiếu mới, phiếu cũ 10%, phiếu cũ không thuế và nháp cũ đã chi. |
| 3. Chi tiết đơn và giao hàng | `OrderDetailPage.jsx`, `ChiTietDonHang.jsx`, `QuanLyGiaoHang.jsx` và `OrderSaleDetails.jsx` đọc tiền hàng hoặc tiền giảm kế toán. Người mua có thể thấy số voucher khác lúc checkout. | Ưu tiên trường gộp cho đơn mới từ snapshot, kể cả số 0. Tách cách hiển thị lịch sử khi thiếu trường. So cùng một mã đơn qua màn khách, admin và giao hàng. Số tiền thu hộ/đã trả, hoàn và công nợ phải tiếp tục đọc theo chứng từ tương ứng. |
| 4. Quản trị sản phẩm và combo | `ThemSanPham.jsx` có giá trị VAT trong form/payload. `ThemComboSanPham.jsx` và `comboApi.js` cho phép gửi mức tùy chọn hoặc 0. | Hiển thị 8% cố định trên form còn sử dụng, thống nhất payload tạo/sửa với BE. Sửa riêng tên hoặc thông tin sản phẩm phải giữ nguyên giá đã nhập. Với repo laptop cá nhân, xác nhận combo còn trong phạm vi giao diện trước khi dành công cho màn này. |
| 5. Giỏ hàng và checkout khách | `CartPage.jsx` đã dùng tổng gộp cho phần giỏ được chọn. Giỏ chọn hết dùng tổng của API giỏ hàng. `CheckoutPage.jsx` đã dùng giá gộp, mức giảm thực, phí giao và tổng trả từ preview. | Chủ yếu kiểm thử hồi quy hai đường giỏ, nhận tại cửa hàng, giao hàng, đổi voucher và quote cũ. Giữ luồng đã khớp. Nếu báo giá thiếu dữ liệu, chặn xác nhận và cho lấy lại giá. |

## Bộ số đối chiếu

Quy tắc cho đơn bán mới theo note và mã BE: làm tròn đơn giá bán đến đồng theo `HALF_UP`, nhân số lượng để ra tiền gộp dòng, rồi trừ voucher BE phân bổ cho dòng đó. Lấy số sau giảm chia 1,08 và làm tròn đến đồng để ra tiền trước VAT. Phần còn lại là VAT trong dòng. FE dùng các bước này để kiểm tra số BE trả về. Màn bán hàng hiển thị tiền từ API để POS, checkout và biên nhận khớp từng đồng.

| Đối chiếu một món 2.000.000đ, nhận tại cửa hàng | Trước voucher | Sau voucher 150.000đ |
|---|---:|---:|
| Tiền hàng trước VAT | 1.851.852đ | 1.712.963đ |
| VAT trong giá | 148.148đ | 137.037đ |
| Khách trả | 2.000.000đ | 1.850.000đ |

- [ ] Trên checkout, biên nhận POS và chi tiết đơn mới, dòng voucher hiển thị **150.000đ** khi đơn đủ điều kiện. Khi đối soát, phần giảm trước VAT là 138.889đ và phần VAT giảm là 11.111đ. Hai số cộng lại đúng 150.000đ. Dùng chênh lệch VAT để đối chiếu, không giả định API có trường riêng cho 11.111đ.
- [ ] Đơn giá bán 9.999,49đ và 9.999,50đ phải cho đơn giá hiển thị lần lượt 9.999đ và 10.000đ trên preview và đơn đã lưu. Ca nhiều món bên dưới kiểm tra thêm thứ tự làm tròn theo dòng.

- [ ] Hai món giá 2.000.000đ/món, voucher toàn đơn 150.000đ, phí giao thử 30.000đ. Tiền hàng 4.000.000đ, khách thấy giảm 150.000đ, tổng trả 3.880.000đ. Số giảm kế toán 138.889đ và VAT 285.185đ chỉ dùng để đối chiếu. Thay phí giao theo cấu hình phải đổi đúng tổng.
- [ ] Một món 2.000.000đ, nhận tại cửa hàng, cùng voucher. Phí 0đ, tổng 1.850.000đ. Kiểm tra trước và sau lưu đơn.
- [ ] Ba món 9.999đ. Tiền hàng 29.997đ, VAT trong dòng 2.222đ. Kiểm tra voucher phần trăm có trần, voucher theo sản phẩm, dòng quà 0đ và voucher giảm hết tiền hàng.
- [ ] Phiếu nhập mới có tổng hàng 1.080.000đ. Tổng nhập 1.080.000đ, VAT trong giá 80.000đ. Phiếu cũ có tiền hàng 1.000.000đ, cộng riêng 10% thì tổng lịch sử vẫn là 1.100.000đ.
- [ ] Kiểm tra một đơn cũ thiếu trường gộp và một đơn mới có voucher bằng 0. Hai màn phải phân biệt được “không có dữ liệu” và “không giảm”. Giá catalog thay đổi sau khi bán không làm đổi số trên đơn.

## Cách xác nhận khi triển khai

1. Kiểm tra response thực của một đơn mới và một đơn cũ trên DB thử để chốt cách ghi nhãn khi thiếu trường gộp. Theo note, khách cần thấy voucher thực giảm cho toàn đơn. Dùng tổng giảm thực từ preview khách, giữ phần phân bổ từng dòng cho luồng có dữ liệu từ BE.
2. Với mỗi nhóm màn, thêm ca kiểm tra vào bộ test gần nhất, ưu tiên `salesState.test.js`, `onlineOrderApi.test.js`, `purchaseOrderApi.test.js`. Đối chiếu payload và số hiển thị ở cả lần preview lẫn lần đọc lại. Chạy frontend build và các test liên quan.
3. Dùng DB thử để kiểm tra xuyên suốt POS, mua online, nhập hàng và chứng từ lịch sử. Ghi kết quả theo màn và loại đơn. Nếu API đã sai ngay trong response, chuyển kèm ví dụ cho BE trước khi điều chỉnh FE.

Các lệnh dưới đây chạy từ thư mục `FRONTEND` ở bước lấy kết quả ban đầu và bước nghiệm thu.

```powershell
npm.cmd ci
node --test src/features/admin/sales/state/salesState.test.js src/features/admin/orders/api/onlineOrderApi.test.js src/features/admin/purchasing/api/purchaseOrderApi.test.js src/storefront/pages/CheckoutPage.test.js
npm.cmd run lint
npm.cmd run build
```

## Kết luận hướng tới

Kết quả cần bàn giao là một PR FE có thể kiểm chứng bằng cùng một mã đơn từ lúc báo giá đến lúc mở lại. Với hàng 2.000.000đ, voucher đủ điều kiện 150.000đ và nhận tại cửa hàng, người mua và nhân viên đều thấy giảm 150.000đ, thanh toán 1.850.000đ. Khi giao tận nơi, tổng tăng đúng bằng phí BE trả về. Nhân viên nhập hàng nhìn thấy tổng sẽ được lưu ngay trên phiếu mới. Bộ phận đối soát vẫn tra được số đã ghi trên chứng từ cũ. Đây là tiêu chí hoàn thành của đợt triển khai.
