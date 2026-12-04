package com.example.dantruventu.dto.response.warehouse;

import com.example.dantruventu.dto.response.PaginationResponse;
import java.util.List;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminInventoryListResponse {

  private List<AdminInventoryItemResponse> items;

  private PaginationResponse pagination;
}
