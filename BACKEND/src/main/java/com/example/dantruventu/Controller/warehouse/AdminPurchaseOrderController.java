package com.example.dantruventu.Controller.warehouse;

import com.example.dantruventu.DTO.Request.warehouse.*;
import com.example.dantruventu.DTO.Response.ApiResponse;
import com.example.dantruventu.DTO.Response.warehouse.*;
import com.example.dantruventu.Services.AdminPurchaseOrderService;
import com.example.dantruventu.Services.warehouse.SerialMaintenanceService;
import com.example.dantruventu.Services.warehouse.WarehouseOperations;
import jakarta.validation.Valid;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/purchase-orders")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminPurchaseOrderController {

  private final AdminPurchaseOrderService service;
  private final WarehouseOperations warehouseOperations;
  private final SerialMaintenanceService serialMaintenance;

  @GetMapping
  public ApiResponse<AdminPurchaseOrderListResponse> getList(
      @RequestParam(required = false) String keyword,
      @RequestParam(name = "nha_cung_cap_id", required = false) Long nhaCungCapId,
      @RequestParam(name = "trang_thai_nhap", required = false) String trangThaiNhap,
      @RequestParam(name = "trang_thai_thanh_toan", required = false) String trangThaiThanhToan,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int limit) {

    return ApiResponse.<AdminPurchaseOrderListResponse>builder()
        .status(200)
        .message("Lấy danh sách đơn nhập hàng thành công")
        .data(
            service.getList(keyword, nhaCungCapId, trangThaiNhap, trangThaiThanhToan, page, limit))
        .build();
  }

  @GetMapping("/{id}")
  public ApiResponse<AdminPurchaseOrderDetailResponse> getDetail(@PathVariable Long id) {

    var data = service.getDetail(id);
    if (data.getSerialDaNhan() != null && !data.getSerialDaNhan().isEmpty()) {
      var permissions =
          serialMaintenance.permissions(
              data.getSerialDaNhan().stream().map(item -> item.getId()).toList());
      data.getSerialDaNhan().forEach(item -> item.setThaoTac(permissions.get(item.getId())));
    }
    return ApiResponse.<AdminPurchaseOrderDetailResponse>builder()
        .status(200)
        .message("Lấy chi tiết đơn nhập hàng thành công")
        .data(data)
        .build();
  }

  @PostMapping
  public ResponseEntity<ApiResponse<AdminPurchaseOrderDetailResponse>> create(
      @Valid @RequestBody AdminPurchaseOrderSaveRequest request) {

    ApiResponse<AdminPurchaseOrderDetailResponse> response =
        ApiResponse.<AdminPurchaseOrderDetailResponse>builder()
            .status(201)
            .message("Tạo đơn nhập hàng thành công")
            .data(service.create(request))
            .build();

    return ResponseEntity.status(HttpStatus.CREATED).body(response);
  }

  @PutMapping("/{id}")
  public ApiResponse<AdminPurchaseOrderStatusResponse> update(
      @PathVariable Long id, @Valid @RequestBody AdminPurchaseOrderSaveRequest request) {

    return ApiResponse.<AdminPurchaseOrderStatusResponse>builder()
        .status(200)
        .message("Cập nhật đơn nhập hàng thành công")
        .data(service.update(id, request))
        .build();
  }

  @PostMapping("/{id}/approve")
  public ApiResponse<AdminPurchaseOrderStatusResponse> approve(@PathVariable Long id) {

    return ApiResponse.<AdminPurchaseOrderStatusResponse>builder()
        .status(200)
        .message("Duyệt đơn nhập hàng thành công")
        .data(service.approve(id))
        .build();
  }

  @PostMapping("/{id}/payments")
  public ApiResponse<AdminPurchaseOrderPaymentResponse> pay(
      @PathVariable Long id,
      @RequestHeader("Idempotency-Key") String idempotencyKey,
      @Valid @RequestBody AdminPurchaseOrderPaymentRequest request) {

    return ApiResponse.<AdminPurchaseOrderPaymentResponse>builder()
        .status(200)
        .message("Thanh toán nhà cung cấp thành công")
        .data(service.pay(id, idempotencyKey, request))
        .build();
  }

  @PostMapping("/{id}/receive")
  public ApiResponse<AdminPurchaseOrderReceiveResponse> receive(
      @PathVariable Long id,
      @RequestHeader("Idempotency-Key") String idempotencyKey,
      @Valid @RequestBody AdminPurchaseOrderReceiveRequest request) {

    return ApiResponse.<AdminPurchaseOrderReceiveResponse>builder()
        .status(200)
        .message("Nhập kho thành công")
        .data(warehouseOperations.receivePurchase(id, idempotencyKey, request))
        .build();
  }

  @PostMapping("/{id}/returns")
  public ResponseEntity<ApiResponse<AdminPurchaseOrderReturnResponse>> returnToSupplier(
      @PathVariable Long id,
      @RequestHeader("Idempotency-Key") String idempotencyKey,
      @Valid @RequestBody AdminPurchaseOrderReturnRequest request) {

    ApiResponse<AdminPurchaseOrderReturnResponse> response =
        ApiResponse.<AdminPurchaseOrderReturnResponse>builder()
            .status(201)
            .message("Ghi nhận trả nhà cung cấp thành công")
            .data(service.returnToSupplier(id, idempotencyKey, request))
            .build();

    return ResponseEntity.status(HttpStatus.CREATED).body(response);
  }

  @PostMapping("/{id}/refunds")
  public ApiResponse<AdminPurchaseOrderRefundResponse> receiveRefund(
      @PathVariable Long id,
      @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
      @Valid @RequestBody AdminPurchaseOrderRefundRequest request) {

    return ApiResponse.<AdminPurchaseOrderRefundResponse>builder()
        .status(200)
        .message("Ghi nhận nhận tiền hoàn từ nhà cung cấp thành công")
        .data(service.receiveRefund(id, idempotencyKey, request))
        .build();
  }

  @PostMapping("/{id}/cancel")
  public ApiResponse<AdminPurchaseOrderStatusResponse> cancel(@PathVariable Long id) {

    return ApiResponse.<AdminPurchaseOrderStatusResponse>builder()
        .status(200)
        .message("Hủy đơn nhập hàng thành công")
        .data(service.cancel(id))
        .build();
  }

  @GetMapping("/{id}/return-serials")
  public ApiResponse<java.util.List<AdminPurchaseOrderReceiveResponse.SerialData>> getReturnSerials(
      @PathVariable Long id, @RequestParam("chi_tiet_don_nhap_id") Long detailId) {

    return ApiResponse.<java.util.List<AdminPurchaseOrderReceiveResponse.SerialData>>builder()
        .status(200)
        .message("Lấy serial có thể trả nhà cung cấp thành công")
        .data(service.getReturnSerials(id, detailId))
        .build();
  }

  @GetMapping("/{id}/serial-history")
  public ApiResponse<AdminSerialMaintenanceResponse.HistoryPage> serialHistory(
      @PathVariable Long id,
      @RequestParam(required = false) String keyword,
      @RequestParam(name = "hanh_dong", required = false) String action,
      @RequestParam(name = "nguoi_thuc_hien_id", required = false) Long actorId,
      @RequestParam(name = "tu_ngay", required = false) LocalDate from,
      @RequestParam(name = "den_ngay", required = false) LocalDate to,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int limit) {
    return ApiResponse.<AdminSerialMaintenanceResponse.HistoryPage>builder()
        .status(200)
        .message("Lấy lịch sử sửa/hủy serial của đơn nhập thành công")
        .data(
            serialMaintenance.purchaseHistory(id, keyword, action, actorId, from, to, page, limit))
        .build();
  }
}
