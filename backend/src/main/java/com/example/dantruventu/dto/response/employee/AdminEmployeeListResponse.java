package com.example.dantruventu.dto.response.employee;

import com.example.dantruventu.dto.response.PaginationResponse;
import java.util.List;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminEmployeeListResponse {

  private List<EmployeeListItemResponse> items;
  private PaginationResponse pagination;
}
