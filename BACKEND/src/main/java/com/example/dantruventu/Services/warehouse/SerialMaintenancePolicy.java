package com.example.dantruventu.Services.warehouse;

import com.example.dantruventu.Entity.SoSerialSanPham;
import com.example.dantruventu.Entity.TonKho;
import com.example.dantruventu.Enum.LoaiSanPham;
import com.example.dantruventu.Enum.TrangThaiSerial;

/** Chỉ hủy định danh dư; không dùng hủy serial thay cho nghiệp vụ điều chỉnh tồn. */
public final class SerialMaintenancePolicy {
  private SerialMaintenancePolicy() {}

  public record Evidence(
      boolean soldOrWarranty, boolean supplier, boolean recall, boolean inventory) {
    public static final Evidence NONE = new Evidence(false, false, false, false);
  }

  public record Counts(long physical, long healthy) {}

  public static String commonReason(SoSerialSanPham serial, Evidence evidence) {
    if (serial.getTrangThai() == TrangThaiSerial.DA_HUY) return "Serial đã được hủy";
    if (serial.getDonHang() != null) return "Serial đang liên kết với đơn bán";
    if (serial.getChiTietDongGoi() != null) return "Serial đang được phân bổ đóng gói";
    if (Boolean.TRUE.equals(serial.getBiThuHoi())) return "Serial đang bị chặn thu hồi";
    if (serial.getNgayKichHoat() != null || serial.getHanBaoHanh() != null)
      return "Serial có dấu vết kích hoạt hoặc bảo hành; cần đối soát lịch sử thiết bị";
    if (serial.getTrangThai() != TrangThaiSerial.TRONG_KHO)
      return "Chỉ thao tác với serial đang trong kho, chưa phát sinh nghiệp vụ tiếp theo";
    if (serial.getPhienBan() == null
        || serial.getPhienBan().getSanPham() == null
        || serial.getPhienBan().getSanPham().getLoaiSanPham() != LoaiSanPham.DON
        || !Boolean.TRUE.equals(serial.getPhienBan().getCoQuanLySerial()))
      return "Phiên bản không phải sản phẩm đơn có quản lý serial";
    if (evidence.soldOrWarranty()) return "Serial đã có lịch sử bán hàng hoặc bảo hành";
    if (evidence.supplier()) return "Serial đã có hồ sơ xử lý nhà cung cấp";
    if (evidence.recall()) return "Serial đã có hồ sơ thu hồi";
    if (evidence.inventory()) return "Serial đã được sử dụng trong phiếu kiểm kho";
    return null;
  }

  public static String cancelReason(TonKho stock, Counts counts) {
    var numbers = WarehouseSupport.numbers(stock);
    if (counts == null || counts.physical() <= 0 || counts.healthy() <= 0)
      return "Chưa đủ căn cứ số serial tương ứng với tồn kho";
    if (counts.physical() - 1 < numbers.actual())
      return "Hủy mã sẽ làm thiếu serial so với tồn thực tế; cần kiểm tra lại dữ liệu kho";
    if (counts.healthy() - 1 < (long) numbers.available() + numbers.orderHeld())
      return "Hủy mã sẽ làm thiếu serial cho hàng có thể bán hoặc phần hàng đang giữ cho đơn";
    return null;
  }
}
