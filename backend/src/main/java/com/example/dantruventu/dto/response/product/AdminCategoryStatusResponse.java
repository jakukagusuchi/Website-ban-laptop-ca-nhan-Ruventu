package com.example.dantruventu.dto.response.product;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminCategoryStatusResponse {
  private Long id;

  @JsonProperty("trang_thai")
  private Short trangThai;
}
