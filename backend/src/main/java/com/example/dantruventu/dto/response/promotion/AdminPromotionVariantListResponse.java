package com.example.dantruventu.dto.response.promotion;

import com.example.dantruventu.dto.response.PaginationResponse;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminPromotionVariantListResponse {

  private List<AdminPromotionVariantItemResponse> items;

  private PaginationResponse pagination;
}
