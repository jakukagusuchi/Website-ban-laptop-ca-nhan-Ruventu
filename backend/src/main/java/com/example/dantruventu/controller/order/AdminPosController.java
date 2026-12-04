package com.example.dantruventu.controller.order;

import com.example.dantruventu.dto.request.order.AdminSalesRequest;
import com.example.dantruventu.dto.response.ApiResponse;
import com.example.dantruventu.dto.response.order.AdminSalesResponse;
import com.example.dantruventu.service.order.sales.AdminSalesService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/pos")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminPosController {

  private final AdminSalesService service;

  @PostMapping("/checkout")
  public ResponseEntity<ApiResponse<AdminSalesResponse.Checkout>> checkout(
      @RequestHeader(name = "Idempotency-Key", required = false) String key,
      @Valid @RequestBody AdminSalesRequest.Pos request) {

    return ResponseEntity.status(201)
        .body(
            ApiResponse.<AdminSalesResponse.Checkout>builder()
                .status(201)
                .message("Thanh toán đơn hàng tại quầy thành công")
                .data(service.checkout(key, request))
                .build());
  }
}
