package com.example.dantruventu.dto.response.product;

import com.example.dantruventu.dto.response.PaginationResponse;
import java.util.List;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminProductListResponse {

  private List<AdminProductListItemResponse> items;

  private PaginationResponse pagination;
}
