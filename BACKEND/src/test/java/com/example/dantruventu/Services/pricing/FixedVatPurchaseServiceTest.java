package com.example.dantruventu.Services.pricing;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.example.dantruventu.DTO.Request.warehouse.AdminPurchaseOrderSaveRequest;
import com.example.dantruventu.DTO.Response.warehouse.AdminPurchaseOrderDetailResponse;
import com.example.dantruventu.Entity.*;
import com.example.dantruventu.Enum.*;
import com.example.dantruventu.Repository.partner.NhaCungCapRepository;
import com.example.dantruventu.Repository.product.PhienBanSanPhamRepository;
import com.example.dantruventu.Repository.warehouse.*;
import com.example.dantruventu.Services.AdminPurchaseOrderService;
import com.example.dantruventu.Services.documents.DocumentNumberService;
import com.example.dantruventu.Services.order.OrderEvents;
import java.math.BigDecimal;
import java.util.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

class FixedVatPurchaseServiceTest {
  @AfterEach
  void cleanup() {
    SecurityContextHolder.clearContext();
  }

  @ParameterizedTest
  @ValueSource(booleans = {false, true})
  @NullSource
  void twentyMillionInclusiveInputPersistsExactlyTwentyMillionRegardlessOfOldSwitch(
      Boolean clientTax) {
    var service = mock(AdminPurchaseOrderService.class, CALLS_REAL_METHODS);
    var orders = mock(DonNhapHangRepository.class);
    var details = mock(ChiTietDonNhapRepository.class);
    var warehouses = mock(KhoHangRepository.class);
    var suppliers = mock(NhaCungCapRepository.class);
    var variants = mock(PhienBanSanPhamRepository.class);
    var numbers = mock(DocumentNumberService.class);
    ReflectionTestUtils.setField(service, "donNhapHangRepository", orders);
    ReflectionTestUtils.setField(service, "chiTietDonNhapRepository", details);
    ReflectionTestUtils.setField(service, "khoHangRepository", warehouses);
    ReflectionTestUtils.setField(service, "nhaCungCapRepository", suppliers);
    ReflectionTestUtils.setField(service, "phienBanSanPhamRepository", variants);
    ReflectionTestUtils.setField(service, "documentNumbers", numbers);
    ReflectionTestUtils.setField(service, "orderEvents", mock(OrderEvents.class));
    ReflectionTestUtils.setField(service, "defaultWarehouseId", 1L);
    when(warehouses.findById(1L))
        .thenReturn(
            Optional.of(KhoHang.builder().id(1L).trangThai(TrangThaiCoBanEnum.HOAT_DONG).build()));
    when(suppliers.findById(1L))
        .thenReturn(
            Optional.of(
                NhaCungCap.builder().id(1L).trangThai(TrangThaiCoBanEnum.HOAT_DONG).build()));
    when(variants.findAllById(any())).thenReturn(List.of(PhienBanSanPham.builder().id(2L).build()));
    when(numbers.next("DN")).thenReturn("DN-TEST");
    when(orders.saveAndFlush(any()))
        .thenAnswer(
            call -> {
              DonNhapHang order = call.getArgument(0);
              order.setId(1L);
              return order;
            });
    doReturn(new AdminPurchaseOrderDetailResponse()).when(service).getDetail(1L);
    SecurityContextHolder.getContext()
        .setAuthentication(
            new UsernamePasswordAuthenticationToken(NguoiDung.builder().id(1L).build(), null));
    var item =
        AdminPurchaseOrderSaveRequest.Item.builder()
            .phienBanId(2L)
            .soLuong(2)
            .giaNhap(new BigDecimal("10000000"))
            .build();
    var request =
        AdminPurchaseOrderSaveRequest.builder()
            .khoHangId(1L)
            .nhaCungCapId(1L)
            .apDungThue(clientTax)
            .items(List.of(item))
            .build();
    service.create(request);
    verify(orders)
        .saveAndFlush(
            argThat(
                order ->
                    order.getTongTien().compareTo(new BigDecimal("20000000")) == 0
                        && Boolean.TRUE.equals(order.getApDungThue())));
    verify(details)
        .saveAll(
            argThat(
                rows -> {
                  var line = rows.iterator().next();
                  return line.getGiaNhap().compareTo(new BigDecimal("10000000")) == 0
                      && line.getThanhTien().compareTo(new BigDecimal("20000000")) == 0;
                }));
  }

  @Test
  void supplierBookValueUsesTheSavedPriceConvention() {
    var service = mock(AdminPurchaseOrderService.class, CALLS_REAL_METHODS);
    var details = mock(ChiTietDonNhapRepository.class);
    ReflectionTestUtils.setField(service, "chiTietDonNhapRepository", details);
    when(details.findByDonNhapHangIdOrderByIdAsc(1L))
        .thenReturn(
            List.of(ChiTietDonNhap.builder().thanhTien(new BigDecimal("20000000")).build()));
    var order =
        DonNhapHang.builder().id(1L).apDungThue(true).tongTien(new BigDecimal("20000000")).build();
    assertEquals(
        0,
        new BigDecimal("10000000")
            .compareTo(service.purchaseBookValue(order, new BigDecimal("10000000"))));
    order.setTongTien(new BigDecimal("22000000"));
    assertEquals(
        0,
        new BigDecimal("11000000")
            .compareTo(service.purchaseBookValue(order, new BigDecimal("10000000"))));
  }
}
