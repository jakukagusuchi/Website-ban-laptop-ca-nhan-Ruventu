package com.example.dantruventu.dto.response.cashbook;

import com.example.dantruventu.dto.response.PaginationResponse;
import java.util.List;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminReceiptTypeListResponse {

  @Builder.Default private List<AdminReceiptTypeResponse> items = List.of();

  private PaginationResponse pagination;
}
