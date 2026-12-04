package com.example.dantruventu.dto.response.partner;

import com.example.dantruventu.dto.response.PaginationResponse;
import java.util.List;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminSupplierListResponse {

  private List<AdminSupplierListItemResponse> items;

  private PaginationResponse pagination;
}
