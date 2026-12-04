package com.example.dantruventu.controller.order;

import com.example.dantruventu.dto.request.order.AdminReturnInspectionRequest;
import com.example.dantruventu.dto.response.ApiResponse;
import com.example.dantruventu.dto.response.order.AdminReturnInspectionResponse;
import com.example.dantruventu.entity.NguoiDung;
import com.example.dantruventu.service.order.AdminReturnInspectionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/returns")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminReturnInspectionController {

  private final AdminReturnInspectionService inspectionService;

  @PostMapping("/{id}/inspection")
  public ApiResponse<AdminReturnInspectionResponse> inspect(
      @PathVariable("id") Long id,
      @RequestHeader(name = "Idempotency-Key", required = false) String key,
      @Valid @RequestBody AdminReturnInspectionRequest request,
      @AuthenticationPrincipal NguoiDung actor) {
    return ApiResponse.<AdminReturnInspectionResponse>builder()
        .status(200)
        .message("Ghi nhận thực tiếp nhận thành công")
        .data(inspectionService.inspect(id, key, request, actor))
        .build();
  }
}
