package com.example.dantruventu.dto.response.product;

import com.example.dantruventu.dto.response.PaginationResponse;
import java.util.List;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminCategoryListResponse {

  private List<AdminCategoryListItemResponse> items;

  private PaginationResponse pagination;
}
