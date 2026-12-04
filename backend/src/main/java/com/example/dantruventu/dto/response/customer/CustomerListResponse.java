package com.example.dantruventu.dto.response.customer;

import com.example.dantruventu.dto.response.PaginationResponse;
import java.util.List;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CustomerListResponse {

  private List<CustomerListItemResponse> items;
  private PaginationResponse pagination;
}
