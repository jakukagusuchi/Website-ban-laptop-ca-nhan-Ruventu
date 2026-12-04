package com.example.dantruventu.dto.response.product;

import com.example.dantruventu.dto.response.PaginationResponse;
import java.util.List;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminBrandListResponse {

  private List<AdminBrandListItemResponse> items;

  private PaginationResponse pagination;
}
