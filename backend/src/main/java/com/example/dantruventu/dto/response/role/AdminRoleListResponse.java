package com.example.dantruventu.dto.response.role;

import com.example.dantruventu.dto.response.PaginationResponse;
import java.util.List;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminRoleListResponse {

  private List<RoleListItemResponse> items;
  private PaginationResponse pagination;
}
