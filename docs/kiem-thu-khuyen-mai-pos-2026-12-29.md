# Kết quả kiểm thử khuyến mại và bán hàng tại quầy ngày 29/12/2026

Phạm vi là lỗi 2 của tester 2 và khoảng trắng dưới cửa sổ Bán hàng. Các thao tác tạo chương trình, thêm tồn, đặt hàng, bán hàng và thu tiền chỉ diễn ra trên Docker thử nghiệm tại cổng 5186 với MySQL và Redis riêng. Dùng phiên bản laptop đang có trong bản sao dữ liệu cùng serial thử mới. Cổng 5173 dùng cùng hai image `promo1229`. Đã xác nhận API trạng thái trả 200 và số khuyến mại trong DB chính vẫn là 0 sau triển khai. Không có migration.

## Tái hiện và kiểm tra giao diện trên Chrome

| Ca thử | Kết quả |
| --- | --- |
| Giảm 10.000đ toàn đơn, không giới hạn hoặc 5 lượt | Trước sửa, cả hai POST trả 500 do thiếu loại chiết khấu. Sau sửa, cả hai trả 201 và có loại SO_TIEN. |
| Trùng mã | API trả 409. Giữ form, báo lỗi tại ô mã, đổi mã rồi lưu thành công. |
| Nhập 101%, số lượng 1,5 và thiếu thương hiệu | Hiển thị đủ ba lỗi, không lưu chương trình. |
| ASUSQA10, 10%, trần 1.500.000đ, từ 2 máy ASUS và 20 triệu | Đổi tên và tải lại vẫn đúng điều kiện. Một ASUS bị chặn. Một ASUS và một Acer cũng bị chặn, giỏ hiển thị lý do. |
| LAPTOPQA theo danh mục cha | ASUS Zenbook nằm trong danh mục con được giảm 2.929.000đ từ giá 29.290.000đ. |
| KMT2QA01 trên giỏ 2 máy | Giảm 10.000đ một lần, còn 58.570.000đ. |
| PBQA theo phiên bản, tối thiểu 2 | Bấm checkbox một lần chỉ có một dòng. Hai máy được giảm 20.000đ. |
| QUAQA mua Zenbook tặng một máy mẫu | Lưu thành công. Báo giá POS hiển thị một dòng quà 0đ và yêu cầu serial riêng. Không chốt đơn quà. |
| Bán hàng tại 1024×768, 1280×720, 1366×768 và 1920×945 | Đệm dưới 0px, mép cột thanh toán khớp đáy cửa sổ. Nút Thanh toán nằm trong vùng nhìn thấy khi có nhiều khuyến mại. |
| Lệch giờ giữa Chrome và Docker | Trước sửa, thanh toán bị từ chối do thời điểm từ trình duyệt đi trước BE. POS dùng giờ BE nếu không truyền ngày, ngày chỉ định trong tương lai vẫn bị từ chối. Phiếu thu thứ nhất hiển thị 15:18:27 theo giờ Việt Nam. |

## Đơn và đối soát

| Đơn trên DB thử nghiệm | Giảm | Phải trả | Kết quả |
| --- | ---: | ---: | --- |
| DH-20261229-000001, web, ASUSQA10 | 1.500.000đ | 57.080.000đ | HTTP 201, chờ duyệt, chọn nhận tại cửa hàng |
| DH-20261229-000002, POS, ASUSQA10 | 1.500.000đ | 57.080.000đ | HTTP 201, hoàn thành, phiếu PT-20261229-000001 |
| DH-20261229-000003, POS, PBQA | 20.000đ | 58.560.000đ | HTTP 201, hoàn thành, phiếu PT-20261229-000002 |

Tồn phiên bản 32 từ 6 xuống 4 rồi 2 sau hai lần bán POS. Đã kiểm tra serial KMQA-32-5 và KMQA-32-6 chuyển sang DA_BAN, gắn với đơn 14. Hai chương trình ASUSQA10 và PBQA mỗi chương trình đã dùng một lượt.

## Kiểm thử tự động

- FE đạt 17/17 trong `promotionModel.test.js` và `onlineOrderApi.test.js`. Build Vite thành công.
- BE đạt 48/48 trong `AdminPromotionServiceTest`, `FixedVatSalesCalculationTest`, `OrderSaleSnapshotReadTest` và `PosPaymentTimeTest`. Tái sử dụng bộ kiểm thử tính tiền hiện có để kiểm tra ngưỡng, hàng ngoài phạm vi, trần và báo giá cũ. Đóng gói Maven thành công.
- Toàn bộ FE tính cả thư mục tests đạt 214/225. Toàn bộ BE đạt 966/1028, gồm 44 kiểm thử sai kỳ vọng và 18 lỗi khi chạy. Lint còn 5 lỗi quy tắc React Hooks trong các tệp test.
- So sánh tên ca với log trước đó ở 3487448, 11 ca FE và 62 ca BE chưa đạt đều đã xuất hiện. Tổng số này không phải số lỗi nghiệp vụ riêng biệt. Phần rà soát mã được thực hiện thủ công do phiên review độc lập hết hạn mức.
