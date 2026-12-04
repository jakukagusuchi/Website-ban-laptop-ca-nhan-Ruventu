package com.example.dantruventu.dto.response.warehouse;

import com.example.dantruventu.enums.TrangThaiNhapHang;
import com.example.dantruventu.enums.TrangThaiThanhToanNhap;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminPurchaseOrderStatusResponse {

  private Long id;

  @JsonProperty("ma_don_nhap")
  private String maDonNhap;

  @JsonProperty("tong_tien")
  private BigDecimal tongTien;

  @JsonProperty("trang_thai_nhap")
  private TrangThaiNhapHang trangThaiNhap;

  @JsonProperty("trang_thai_thanh_toan")
  private TrangThaiThanhToanNhap trangThaiThanhToan;
}
