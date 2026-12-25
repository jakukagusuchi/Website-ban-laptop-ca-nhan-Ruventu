package com.example.dantruventu.DTO.Response.warehouse;

import com.example.dantruventu.DTO.Response.PaginationResponse;
import com.example.dantruventu.Enum.TrangThaiSerial;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.OffsetDateTime;
import java.util.List;

public final class AdminSerialMaintenanceResponse {
  private AdminSerialMaintenanceResponse() {}

  @JsonInclude(JsonInclude.Include.ALWAYS)
  public record Permissions(
      @JsonProperty("co_the_sua") boolean coTheSua,
      @JsonProperty("co_the_xoa") boolean coTheXoa,
      @JsonProperty("ly_do_khong_the_sua") String lyDoKhongTheSua,
      @JsonProperty("ly_do_khong_the_xoa") String lyDoKhongTheXoa) {}

  @JsonInclude(JsonInclude.Include.ALWAYS)
  public record HistoryItem(
      Long id,
      @JsonProperty("serial_id") Long serialId,
      @JsonProperty("don_nhap_hang_id") Long donNhapHangId,
      @JsonProperty("ma_don_nhap") String maDonNhap,
      @JsonProperty("phien_ban_id") Long phienBanId,
      @JsonProperty("ma_san_pham") String maSanPham,
      @JsonProperty("ten_san_pham") String tenSanPham,
      @JsonProperty("ten_phien_ban") String tenPhienBan,
      @JsonProperty("hanh_dong") String hanhDong,
      @JsonProperty("noi_dung_thay_doi") String noiDungThayDoi,
      @JsonProperty("so_serial_cu") String soSerialCu,
      @JsonProperty("so_serial_moi") String soSerialMoi,
      @JsonProperty("trang_thai_cu") String trangThaiCu,
      @JsonProperty("trang_thai_moi") String trangThaiMoi,
      @JsonProperty("ly_do") String lyDo,
      @JsonProperty("nguoi_thuc_hien_id") Long nguoiThucHienId,
      @JsonProperty("ten_nguoi_thuc_hien") String tenNguoiThucHien,
      @JsonProperty("ngay_thuc_hien")
          @JsonFormat(without = JsonFormat.Feature.ADJUST_DATES_TO_CONTEXT_TIME_ZONE)
          OffsetDateTime ngayThucHien) {}

  public record HistoryPage(List<HistoryItem> items, PaginationResponse pagination) {}

  public record Mutation(
      @JsonProperty("serial_id") Long serialId,
      @JsonProperty("so_serial") String soSerial,
      @JsonProperty("trang_thai") TrangThaiSerial trangThai,
      @JsonProperty("lich_su") HistoryItem lichSu) {}
}
