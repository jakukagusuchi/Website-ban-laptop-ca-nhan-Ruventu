# Kế hoạch xử lý lỗi 2 của tester 2 – Tạo khuyến mại

> Khi triển khai, dùng `executing-plans` và đánh dấu từng bước sau khi kiểm tra.

**Mục tiêu** là lưu được chương trình giảm 10.000đ trong ảnh, thiết lập được điều kiện mua, giảm theo phần trăm, chọn danh mục hoặc thương hiệu và áp dụng đúng khi bán laptop.

**Kiến trúc** dùng chung cấu hình giữa API quản trị Spring Boot, MySQL và giao diện React/Vite. Giữ quy tắc tính tiền tại `SalesCalculationService`. FE chỉ hiển thị điều kiện và số tiền do BE xác nhận khi bán.

**Phạm vi** theo [báo cáo tester 2, lỗi 2 và hai ảnh đính kèm](https://docs.google.com/document/d/1HhnuOzOQ1YHsYCMRlu4aUJwP9NWro_bejhzkYBdQAoE/edit?hl=vi&tab=t.0). Bỏ qua lỗi 1. Giữ nguyên phạm vi quà tặng hiện có.

## Kết quả khảo sát và giới hạn

- Trong `TaoKhuyenMai.jsx`, hai ngưỡng mua cố định ở 0. Các lựa chọn phần trăm, danh mục và thương hiệu bị khóa. `createPromotionBody` còn từ chối các cấu hình này trước khi gửi.
- `AdminPromotionCreateRequest` và `AdminPromotionService` thiếu dữ liệu tương ứng. Khi tạo chiết khấu, service chưa gán `loaiChietKhau` dù `KhuyenMai.isLoaiChietKhauHopLe()` yêu cầu. Đây là giả thuyết đầu tiên cần kiểm chứng cho thông báo “Đã xảy ra lỗi hệ thống”.
- Bảng `khuyen_mai` trên MySQL local đã có các cột cần thiết. Kiểm tra schema môi trường test trước khi quyết định có cần migration. Không ghi dữ liệu thử vào DB chung.
- 7/7 kiểm thử hiện tại trong `promotionModel.test.js` đạt trước khi sửa. Dòng 68–72 còn yêu cầu từ chối phần trăm, danh mục và ngưỡng mua. Ở bước 3, thay kỳ vọng này bằng kiểm tra dữ liệu gửi đi chính xác với cấu hình hợp lệ và vẫn từ chối dữ liệu thiếu hoặc mâu thuẫn.

## Năm điểm cần kiểm tra kỹ

1. Bỏ giới hạn lượt dùng vẫn xét số máy tối thiểu trong từng đơn.
2. Đổi phạm vi phải xóa lựa chọn cũ, tránh vô tình giảm toàn đơn.
3. Danh mục cha bao gồm danh mục con. Máy ngoài phạm vi không được cộng vào ngưỡng.
4. Sửa tên chương trình đã dùng phải giữ nguyên loại giảm, phạm vi, ngưỡng và trần.
5. Đơn đang báo giá phải được tính lại nếu cấu hình thay đổi trước lúc chốt.

Đường dẫn bên dưới tính từ `BACKEND/src/main/java/com/example/dantruventu/` cho BE, `BACKEND/src/test/java/com/example/dantruventu/` cho test Java và `FRONTEND/src/features/admin/promotions/` cho FE. Chạy Maven từ `BACKEND` với DB test riêng, chạy Node từ `FRONTEND`.

## 1. Ưu tiên cao nhất — tái hiện và sửa lỗi lưu cơ bản

- [ ] Mở Google Chrome phóng to tại `/admin/khuyen-mai/tao-khuyen-mai`. Dùng mã mới, khoảng ngày hợp lệ, giảm 10.000đ toàn đơn, hai ngưỡng 0, không giới hạn lượt. Lặp lại với giới hạn 5 lượt. Đối chiếu yêu cầu `POST /api/v1/admin/promotions`, phản hồi và ngoại lệ BE theo thời điểm.
- [ ] Tạo `Services/AdminPromotionServiceTest.java` với ca `createsFixedDiscountWithAndWithoutUsageLimit`. Ghi và đọc lại qua JPA, kiểm tra loại `SO_TIEN`, mức 10000, ngưỡng 0 và lượt dùng tương ứng null hoặc 5. Chạy `.\mvnw.cmd "-Dtest=AdminPromotionServiceTest" test` để xác nhận lỗi trước khi sửa.
- [ ] Sửa nguyên nhân theo log tại `Services/AdminPromotionService.java` và `DTO/Request/promotion/AdminPromotionCreateRequest.java`. Đề xuất mặc định `SO_TIEN` riêng cho yêu cầu tạo chiết khấu kiểu cũ thiếu loại. Không suy diễn cho quà tặng hay ghi đè loại khi cập nhật. Phân biệt trùng mã, sai dữ liệu và lỗi lưu bất ngờ.
- [ ] Chạy lại test và hai ca Chrome. Mỗi lần lưu thành công tạo đúng một bản ghi. Thử trùng mã và kiểm tra form giữ dữ liệu, báo lỗi rõ tại ô mã.

## 2. Hoàn thiện cấu hình qua API quản trị

- [ ] Thêm ca tạo, đọc, sửa, đọc lại vào `AdminPromotionServiceTest` cho bốn phạm vi. Thử ID sai, ngưỡng âm, số lượng lẻ, tỷ lệ 0 và 101, trần bằng 0, sửa tên và đổi cấu hình sau khi đã dùng. Chạy lại lệnh Maven ở bước 1 và ghi nhận ca chưa đạt.
- [ ] Bổ sung các trường dưới đây vào request dùng cho POST và PUT, đồng bộ với `DTO/Response/promotion/AdminPromotionDetailResponse.java`, `AdminPromotionListItemResponse.java` và `AdminPromotionMutationResponse.java` theo cấu trúc hiện có.

| Trường API đề xuất | Quy tắc |
| --- | --- |
| `loai_chiet_khau`, `gia_tri_khuyen_mai` | `SO_TIEN` dương hoặc `PHAN_TRAM` lớn hơn 0 và tối đa 100. Quà tặng để trống cả hai. |
| `muc_giam_toi_da` | Tùy chọn cho phần trăm, phải dương nếu nhập. |
| `so_luong_mua_toi_thieu`, `gia_tri_hang_toi_thieu` | Số máy nguyên và tiền hàng không âm. 0 nghĩa là bỏ ngưỡng tương ứng. |
| `so_luong_ap_dung` | Số lượt dùng toàn chương trình, null nếu không giới hạn. |
| `doi_tuong_khuyen_mai` | `TONG_DON`, `TUNG_SAN_PHAM` kèm phiên bản, `DANH_MUC` kèm `danh_muc_id` hoặc `THUONG_HIEU` kèm `thuong_hieu_id`. |

- [ ] Trong `AdminPromotionService`, dùng chung kiểm tra điều kiện cho tạo và sửa. Xác thực đối tượng tồn tại, đang hoạt động và đúng phạm vi. Từ chối dữ liệu mâu thuẫn. Khi đổi phạm vi hợp lệ, xóa liên kết cũ.
- [ ] Mở rộng `configurationChanged` để bảo vệ chương trình đã có lượt dùng. Giữ cấu hình khi chỉ sửa thông tin mô tả. Cập nhật `phien_ban_cau_hinh` khi điều kiện tính tiền thay đổi. Chạy lại test Maven và so sánh phản hồi với dữ liệu đã lưu.

## 3. Mở các lựa chọn trên giao diện

- [ ] Trong `promotionModel.test.js`, kiểm tra `createPromotionBody(form)`, `normalizePromotion(item)` và `editPromotionBody(item, form)` với từng phạm vi, đổi phần trăm sang tiền, đổi thương hiệu sang toàn đơn và sửa tên. Chạy `node --test src/features/admin/promotions/promotionModel.test.js` để thấy các ca mới thất bại.
- [ ] Sửa `promotionModel.js` để gửi đúng giá trị tiền hoặc tỷ lệ, ID và ngưỡng. Loại dữ liệu của các lựa chọn đã bỏ. Giữ dữ liệu hợp lệ khi mở lại.
- [ ] Trong `pages/TaoKhuyenMai.jsx`, thay hằng số bằng ô nhập, hiển thị trần khi chọn %, nêu rõ “Số máy tối thiểu mỗi đơn” và “Số lượt áp dụng”. Dùng danh mục và thương hiệu thật của laptop. Khi API lỗi, cho phép tải lại và chặn lưu phạm vi thiếu ID. Bỏ lựa chọn mẫu trong luồng lưu.
- [ ] Kiểm tra `pages/DanhSachKhuyenMai.jsx` và `pages/ChiTietKhuyenMai.jsx` hiển thị đúng đơn vị, phạm vi, điều kiện và giới hạn khi tải lại. Giữ quy tắc khóa hiện hành. Chạy lại test Node và `npm run build`.

## 4. Nghiệm thu từ quản trị đến thanh toán

- [ ] Tạo `Services/order/sales/PromotionEligibilityTest.java` đối chiếu `Services/order/sales/SalesCalculationService.java` với các ca dưới đây. Chạy `.\mvnw.cmd "-Dtest=AdminPromotionServiceTest,PromotionEligibilityTest,FixedVatSalesCalculationTest,OrderSaleSnapshotReadTest" test`. Nếu sai, truy vết dữ liệu đầu vào trước khi sửa cách tính.
- [ ] Cập nhật Docker test theo thứ tự BE rồi FE. Dùng Chrome phóng to, laptop mới có tồn kho và serial hợp lệ. Kiểm tra từng chương trình riêng ở web và tại quầy, từ báo giá đến chi tiết đơn đã chốt trên dữ liệu test.

| Dữ liệu kiểm thử | Kết quả mong đợi |
| --- | --- |
| Hai máy, giảm cố định 10.000đ toàn đơn | Tổng giảm đúng 10.000đ một lần. |
| Giảm 10% theo thương hiệu A, tối thiểu 2 máy và 20 triệu, trần 1,5 triệu. Một máy A giá 10 triệu và một máy B giá 15 triệu | Chưa đủ điều kiện dù tổng đơn 25 triệu. |
| Hai máy A tổng 19.999.999đ rồi 20 triệu, giữ máy B | Lần đầu chưa đạt. Lần sau giảm 1,5 triệu, máy B không hưởng giảm. |
| Giảm 10% theo danh mục cha, một máy thuộc danh mục con giá 12 triệu và một máy ngoài phạm vi | Giảm 1,2 triệu trên máy thuộc danh mục con. |
| Đổi cấu hình sau báo giá, trước khi đặt đơn | Báo giá cũ bị từ chối hoặc được tính lại trước khi xác nhận. |
| Chương trình theo phiên bản và chương trình tặng quà cũ | Giữ cách tính và số lượng quà như trước. |

- [ ] Ghi lại mã test, kết quả API, ảnh Chrome và tổng tiền từng kênh. Chạy bộ test đầy đủ với DB riêng, đối chiếu lỗi có sẵn. Chỉ đánh dấu đạt khi lưu, mở lại và áp dụng thực tế đều khớp.
