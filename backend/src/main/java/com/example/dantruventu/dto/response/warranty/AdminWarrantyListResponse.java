package com.example.dantruventu.dto.response.warranty;

import com.example.dantruventu.dto.response.PaginationResponse;
import java.util.List;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminWarrantyListResponse {
  private List<AdminWarrantyListItemResponse> items;
  private PaginationResponse pagination;
}
