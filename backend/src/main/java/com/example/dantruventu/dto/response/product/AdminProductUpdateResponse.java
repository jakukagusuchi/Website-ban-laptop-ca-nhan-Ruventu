package com.example.dantruventu.dto.response.product;

import com.example.dantruventu.dto.catalog.CatalogFields;
import com.example.dantruventu.enums.LoaiSanPham;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminProductUpdateResponse extends CatalogFields.Metadata {

  private Long id;

  @JsonProperty("ma_san_pham")
  private String maSanPham;

  @JsonProperty("ten_san_pham")
  private String tenSanPham;

  @JsonProperty("loai_san_pham")
  private LoaiSanPham loaiSanPham;
}
