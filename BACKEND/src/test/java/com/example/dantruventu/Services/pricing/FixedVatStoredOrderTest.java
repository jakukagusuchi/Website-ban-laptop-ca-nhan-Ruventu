package com.example.dantruventu.Services.pricing;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.example.dantruventu.Entity.*;
import com.example.dantruventu.Error.AppException;
import com.example.dantruventu.Repository.order.ChiTietDonHangRepository;
import com.example.dantruventu.Services.order.AdminOrderService;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class FixedVatStoredOrderTest {
  @Test
  void orderProcessingAcceptsProvenAggregateRoundingAndRejectsCorruptEvidence() {
    var service = mock(AdminOrderService.class, CALLS_REAL_METHODS);
    var lines = mock(ChiTietDonHangRepository.class);
    ReflectionTestUtils.setField(service, "lineRepository", lines);
    var order =
        DonHang.builder()
            .id(1L)
            .tongTienHang(new BigDecimal("55555556"))
            .tongThanhToan(new BigDecimal("60000000"))
            .tienChietKhau(BigDecimal.ZERO)
            .phiGiaoHang(BigDecimal.ZERO)
            .build();
    var line =
        ChiTietDonHang.builder()
            .id(1L)
            .soLuong(3)
            .donGia(new BigDecimal("18518519"))
            .thanhTien(new BigDecimal("55555556"))
            .phienBan(PhienBanSanPham.builder().id(2L).build())
            .build();
    line.setCauHinhDaBan(
        "{\"phien_ban_snapshot\":1,\"phien_ban_id\":2,\"so_luong\":3,\"ap_dung_vat\":true,\"che_do_gia\":\"DA_BAO_GOM\",\"thue_vat\":8,\"don_gia_da_gom_vat\":20000000}");
    when(lines.findByDonHang_IdOrderByIdAsc(1L)).thenReturn(List.of(line));
    assertDoesNotThrow(
        () -> ReflectionTestUtils.invokeMethod(service, "validateStoredAmounts", order));
    line.setCauHinhDaBan(line.getCauHinhDaBan().replace("20000000", "21000000"));
    assertThrows(
        AppException.class,
        () -> ReflectionTestUtils.invokeMethod(service, "validateStoredAmounts", order));
  }
}
