package com.example.dantruventu.dto.response.cashbook;

import com.example.dantruventu.enums.LoaiPhieuThuChi;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminReceiptTypeResponse {

  private Long id;

  @JsonProperty("ma_loai")
  private String maLoai;

  @JsonProperty("ten_loai")
  private String tenLoai;

  @JsonProperty("loai_phieu")
  private LoaiPhieuThuChi loaiPhieu;

  @JsonProperty("ghi_chu")
  private String ghiChu;

  @JsonProperty("trang_thai")
  private Integer trangThai;
}
