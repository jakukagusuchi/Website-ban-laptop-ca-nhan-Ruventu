package com.example.dantruventu.Controller.warehouse;

import com.example.dantruventu.DTO.Request.warehouse.AdminSerialMaintenanceRequest;
import com.example.dantruventu.DTO.Request.warehouse.AdminSerialStatusRequest;
import com.example.dantruventu.DTO.Response.ApiResponse;
import com.example.dantruventu.DTO.Response.warehouse.AdminSerialDetailResponse;
import com.example.dantruventu.DTO.Response.warehouse.AdminSerialListResponse;
import com.example.dantruventu.DTO.Response.warehouse.AdminSerialMaintenanceResponse;
import com.example.dantruventu.DTO.Response.warehouse.AdminSerialStatusResponse;
import com.example.dantruventu.Enum.TrangThaiSerial;
import com.example.dantruventu.Services.AdminSerialService;
import com.example.dantruventu.Services.warehouse.SerialMaintenanceService;
import com.example.dantruventu.Services.warehouse.WarehouseOperations;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/serials")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminSerialController {

  private final AdminSerialService adminSerialService;
  private final WarehouseOperations warehouseOperations;
  private final SerialMaintenanceService maintenance;

  @GetMapping
  public ApiResponse<AdminSerialListResponse> getSerials(
      @RequestParam(name = "keyword", required = false) String keyword,
      @RequestParam(name = "so_serial", required = false) String soSerial,
      @RequestParam(name = "trang_thai", required = false) TrangThaiSerial trangThai,
      @RequestParam(name = "phien_ban_id", required = false) Long phienBanId,
      @RequestParam(name = "page", defaultValue = "0") int page,
      @RequestParam(name = "limit", defaultValue = "20") int limit) {

    var data = adminSerialService.getSerials(keyword, soSerial, trangThai, phienBanId, page, limit);
    var permissions =
        maintenance.permissions(data.getItems().stream().map(item -> item.getId()).toList());
    data.getItems().forEach(item -> item.setThaoTac(permissions.get(item.getId())));
    return ApiResponse.<AdminSerialListResponse>builder()
        .status(200)
        .message("Lấy danh sách serial thành công")
        .data(data)
        .build();
  }

  @GetMapping("/{id}")
  public ApiResponse<AdminSerialDetailResponse> getDetail(@PathVariable("id") Long id) {

    var data = adminSerialService.getDetail(id);
    data.setThaoTac(maintenance.permissions(List.of(id)).get(id));
    return ApiResponse.<AdminSerialDetailResponse>builder()
        .status(200)
        .message("Lấy chi tiết serial thành công")
        .data(data)
        .build();
  }

  @PatchMapping("/{id}/status")
  public ApiResponse<AdminSerialStatusResponse> updateStatus(
      @PathVariable("id") Long id,
      @RequestHeader("Idempotency-Key") String idempotencyKey,
      @Valid @RequestBody AdminSerialStatusRequest request) {

    return ApiResponse.<AdminSerialStatusResponse>builder()
        .status(200)
        .message("Cập nhật trạng thái serial thành công")
        .data(warehouseOperations.changeSerialStatus(id, idempotencyKey, request))
        .build();
  }

  @PatchMapping("/{id}")
  public ApiResponse<AdminSerialMaintenanceResponse.Mutation> rename(
      @PathVariable("id") Long id,
      @RequestHeader("Idempotency-Key") String key,
      @Valid @RequestBody AdminSerialMaintenanceRequest.Rename request) {
    return ApiResponse.<AdminSerialMaintenanceResponse.Mutation>builder()
        .status(200)
        .message("Sửa mã serial thành công")
        .data(maintenance.rename(id, key, request))
        .build();
  }

  @DeleteMapping("/{id}")
  public ApiResponse<AdminSerialMaintenanceResponse.Mutation> delete(
      @PathVariable("id") Long id,
      @RequestHeader("Idempotency-Key") String key,
      @Valid @RequestBody AdminSerialMaintenanceRequest.Cancel request) {
    return ApiResponse.<AdminSerialMaintenanceResponse.Mutation>builder()
        .status(200)
        .message("Hủy mã serial thành công")
        .data(maintenance.cancel(id, key, request))
        .build();
  }

  @GetMapping("/{id}/history")
  public ApiResponse<AdminSerialMaintenanceResponse.HistoryPage> history(
      @PathVariable("id") Long id,
      @RequestParam(required = false) String keyword,
      @RequestParam(name = "hanh_dong", required = false) String action,
      @RequestParam(name = "nguoi_thuc_hien_id", required = false) Long actorId,
      @RequestParam(name = "tu_ngay", required = false) LocalDate from,
      @RequestParam(name = "den_ngay", required = false) LocalDate to,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int limit) {
    return ApiResponse.<AdminSerialMaintenanceResponse.HistoryPage>builder()
        .status(200)
        .message("Lấy lịch sử sửa/hủy serial thành công")
        .data(maintenance.serialHistory(id, keyword, action, actorId, from, to, page, limit))
        .build();
  }
}
