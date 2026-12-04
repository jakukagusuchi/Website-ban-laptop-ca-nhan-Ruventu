package com.example.dantruventu.dto.response.warehouse;

import com.example.dantruventu.dto.response.PaginationResponse;
import java.util.List;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminInventoryLedgerListResponse {

  private List<AdminInventoryLedgerResponse> items;

  private PaginationResponse pagination;
}
