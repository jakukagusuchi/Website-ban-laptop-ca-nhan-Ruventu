package com.example.dantruventu.dto.response.warehouse;

import com.example.dantruventu.dto.response.PaginationResponse;
import java.util.List;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminSerialListResponse {

  private List<AdminSerialListItemResponse> items;

  private PaginationResponse pagination;
}
