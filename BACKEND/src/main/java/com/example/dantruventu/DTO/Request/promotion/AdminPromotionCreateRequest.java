package com.example.dantruventu.DTO.Request.promotion;

import com.example.dantruventu.Enum.DoiTuongKhuyenMai;
import com.example.dantruventu.Enum.LoaiApDungKhuyenMai;
import com.example.dantruventu.Enum.LoaiChietKhau;
import com.example.dantruventu.Enum.PhuongThucKhuyenMai;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AdminPromotionCreateRequest {

  @NotBlank(message = "Mã chương trình không được để trống")
  @Size(max = 50, message = "Mã chương trình tối đa 50 ký tự")
  @JsonProperty("ma_chuong_trinh")
  private String maChuongTrinh;

  @NotBlank(message = "Tên chương trình không được để trống")
  @Size(max = 150, message = "Tên chương trình tối đa 150 ký tự")
  @JsonProperty("ten_chuong_trinh")
  private String tenChuongTrinh;

  @NotNull(message = "Phương thức khuyến mại không được để trống")
  @JsonProperty("phuong_thuc_khuyen_mai")
  private PhuongThucKhuyenMai phuongThucKhuyenMai;

  @NotNull(message = "Đối tượng khuyến mại không được để trống")
  @JsonProperty("doi_tuong_khuyen_mai")
  private DoiTuongKhuyenMai doiTuongKhuyenMai;

  @Positive(message = "Số lượng áp dụng phải là số nguyên dương")
  @JsonProperty("so_luong_ap_dung")
  private Integer soLuongApDung;

  @DecimalMin(value = "0", inclusive = false, message = "Giá trị khuyến mại phải lớn hơn 0")
  @Digits(integer = 13, fraction = 2, message = "Giá trị khuyến mại không hợp lệ")
  @JsonProperty("gia_tri_khuyen_mai")
  private BigDecimal giaTriKhuyenMai;

  @JsonProperty("loai_chiet_khau")
  private LoaiChietKhau loaiChietKhau;

  @JsonProperty("muc_giam_toi_da")
  @Positive(message = "Mức giảm tối đa phải lớn hơn 0")
  @Digits(integer = 13, fraction = 2, message = "Mức giảm tối đa không hợp lệ")
  private BigDecimal mucGiamToiDa;

  @JsonProperty("gia_tri_hang_toi_thieu")
  @DecimalMin(value = "0", message = "Giá trị tối thiểu không được âm")
  @Digits(integer = 13, fraction = 2, message = "Giá trị tối thiểu không hợp lệ")
  private BigDecimal giaTriHangToiThieu;

  // Giữ phần thập phân đến khi kiểm tra để tránh tự cắt 1.5 thành 1.
  @JsonProperty("so_luong_mua_toi_thieu")
  private BigDecimal soLuongMuaToiThieu;

  @JsonProperty("danh_muc_id")
  @Positive(message = "Danh mục không hợp lệ")
  private Long danhMucId;

  @JsonProperty("thuong_hieu_id")
  @Positive(message = "Thương hiệu không hợp lệ")
  private Long thuongHieuId;

  @Size(max = 10000, message = "Mô tả tối đa 10000 ký tự")
  @JsonProperty("mo_ta")
  private String moTa;

  @NotNull(message = "Ngày bắt đầu không được để trống")
  @JsonProperty("ngay_bat_dau")
  private OffsetDateTime ngayBatDau;

  @NotNull(message = "Ngày kết thúc không được để trống")
  @JsonProperty("ngay_ket_thuc")
  private OffsetDateTime ngayKetThuc;

  @NotNull(message = "Chi tiết khuyến mại không được để trống")
  @Size(max = 1000, message = "Tối đa 1000 dòng chi tiết khuyến mại")
  @Valid
  @JsonProperty("chi_tiet_khuyen_mai")
  private List<@NotNull PromotionLine> chiTietKhuyenMai = new ArrayList<>();

  @JsonAnySetter
  public void rejectUnknownField(String name, Object value) {
    throw new IllegalArgumentException("Trường không được hỗ trợ: " + name);
  }

  @Getter
  @Setter
  public static class PromotionLine {

    @NotNull(message = "Phiên bản sản phẩm không được để trống")
    @Positive(message = "Phiên bản sản phẩm không hợp lệ")
    @JsonProperty("phien_ban_id")
    private Long phienBanId;

    @NotNull(message = "Loại áp dụng không được để trống")
    @JsonProperty("loai_ap_dung")
    private LoaiApDungKhuyenMai loaiApDung;

    @NotNull(message = "Số lượng chi tiết không được để trống")
    @Positive(message = "Số lượng chi tiết phải là số nguyên dương")
    @JsonProperty("so_luong")
    private Integer soLuong;

    @JsonAnySetter
    public void rejectUnknownField(String name, Object value) {
      throw new IllegalArgumentException("Trường không được hỗ trợ: " + name);
    }
  }
}
