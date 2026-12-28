package com.example.dantruventu.Services.warehouse;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.example.dantruventu.DTO.Request.warehouse.AdminSerialMaintenanceRequest.*;
import com.example.dantruventu.Entity.*;
import com.example.dantruventu.Enum.*;
import com.example.dantruventu.Error.*;
import com.example.dantruventu.Repository.order.SalesIdempotencyRepository;
import com.example.dantruventu.Repository.product.PhienBanSanPhamRepository;
import com.example.dantruventu.Repository.warehouse.*;
import com.example.dantruventu.Services.order.sales.SalesContext;
import com.example.dantruventu.Services.warehouse.SerialMaintenancePolicy.*;
import jakarta.persistence.EntityManager;
import java.time.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.annotation.*;
import tools.jackson.databind.ObjectMapper;

@ExtendWith(MockitoExtension.class)
@org.mockito.junit.jupiter.MockitoSettings(strictness = org.mockito.quality.Strictness.LENIENT)
class SerialMaintenanceServiceTest {
  @Mock SoSerialSanPhamRepository serials;
  @Mock DonNhapHangRepository purchases;
  @Mock TonKhoRepository stocks;
  @Mock SerialMaintenanceRepository maintenance;
  @Mock LichSuSerialRepository history;
  @Mock WarehouseSupport support;
  @Mock SalesContext context;
  @Mock EntityManager entityManager;
  SerialMaintenanceService service;
  SoSerialSanPham serial;
  TonKho stock;
  NguoiDung actor;
  DonNhapHang purchase;
  final String key = "6f690716-c8ac-492d-940f-3074241bbd40";

  @BeforeEach
  void setup() {
    serial = SerialMaintenancePolicyTest.serial();
    serial.getPhienBan().setTenPhienBan("SSD bản mẫu");
    serial.getPhienBan().getSanPham().setMaSanPham("SSD-01");
    serial.getPhienBan().getSanPham().setTenSanPham("SSD");
    purchase = DonNhapHang.builder().id(7L).maDonNhap("DN-007").build();
    serial.setDonNhapHang(purchase);
    actor = NguoiDung.builder().id(1L).hoTen("Nhân viên A").build();
    stock = SerialMaintenancePolicyTest.stock(10, 10, 0, 0, 0);
    service =
        new SerialMaintenanceService(
            serials, purchases, stocks, maintenance, history, support, context, entityManager);
    when(context.actor()).thenReturn(actor);
    when(context.defaultWarehouseId()).thenReturn(1L);
    when(maintenance.target(501L))
        .thenReturn(Optional.of(new SerialMaintenanceRepository.Target(501L, 101L, 7L)));
    when(purchases.findByIdForUpdate(7L)).thenReturn(Optional.of(purchase));
    when(stocks.findForSerialUpdate(1L, 101L)).thenReturn(List.of(stock));
    when(stocks.findByKhoHang_IdAndPhienBan_IdOrderByIdAsc(1L, 101L)).thenReturn(List.of(stock));
    when(serials.findByIdForUpdate(501L)).thenReturn(Optional.of(serial));
    when(serials.findMaintenanceByIds(anyCollection())).thenReturn(List.of(serial));
    when(maintenance.evidence(anyCollection())).thenReturn(Map.of(501L, Evidence.NONE));
    when(maintenance.counts(anyCollection())).thenReturn(Map.of(101L, new Counts(10, 10)));
    when(serials.saveAndFlush(any())).thenAnswer(call -> call.getArgument(0));
    when(history.saveAndFlush(any()))
        .thenAnswer(
            call -> {
              var row = call.getArgument(0, LichSuSerial.class);
              ReflectionTestUtils.setField(row, "id", 55L);
              return row;
            });
    when(support.once(anyString(), anyLong(), anyString(), any(), anyLong(), any(), any()))
        .thenAnswer(call -> call.getArgument(6, Supplier.class).get());
  }

  Rename rename() {
    var r = new Rename();
    r.setSoSerialHienTai("SN-OLD");
    r.setSoSerialMoi("SN-NEW");
    r.setLyDo("Nhập nhầm mã");
    return r;
  }

  Cancel cancel() {
    var r = new Cancel();
    r.setSoSerialHienTai("SN-OLD");
    r.setLyDo("Mã nhập dư");
    return r;
  }

  @Test
  void renameKeepsIdentityAndSourceAndCapturesHumanReadableHistory() {
    var r = rename();
    r.setSoSerialMoi("  SN-NEW  ");
    var result = service.rename(501L, key, r);
    assertEquals(501L, result.serialId());
    assertEquals("SN-NEW", serial.getSoSerial());
    assertSame(purchase, serial.getDonNhapHang());
    assertEquals(101L, serial.getPhienBan().getId());
    assertEquals("Đổi mã SN-OLD thành SN-NEW", result.lichSu().noiDungThayDoi());
    assertEquals("SN-OLD", result.lichSu().soSerialCu());
    assertEquals("SN-NEW", result.lichSu().soSerialMoi());
    assertEquals(1L, result.lichSu().nguoiThucHienId());
    assertEquals("Nhân viên A", result.lichSu().tenNguoiThucHien());
    assertEquals(ZoneOffset.ofHours(7), result.lichSu().ngayThucHien().getOffset());
    assertEquals(10, stock.getTonThucTe());
    assertEquals(10, stock.getTonCoTheBan());
    verify(stocks, never()).save(any());
    InOrder order = inOrder(purchases, support, stocks, serials, entityManager, history);
    order.verify(purchases).findByIdForUpdate(7L);
    order.verify(entityManager).refresh(purchase);
    order.verify(support).lockVariant(101L);
    order.verify(stocks).findForSerialUpdate(1L, 101L);
    order.verify(entityManager).refresh(stock);
    order.verify(serials).findByIdForUpdate(501L);
    order.verify(entityManager).refresh(serial);
    order.verify(serials).saveAndFlush(serial);
    order.verify(history).saveAndFlush(any());
  }

  @Test
  void cancelOnlyASurplusIdentifierAndNeverDeletesTheEntityOrChangesStock() {
    when(maintenance.counts(anyCollection())).thenReturn(Map.of(101L, new Counts(11, 11)));
    var result = service.cancel(501L, key, cancel());
    assertEquals(TrangThaiSerial.DA_HUY, serial.getTrangThai());
    assertEquals("SN-OLD", serial.getSoSerial());
    assertEquals("Hủy mã SN-OLD", result.lichSu().noiDungThayDoi());
    assertNull(result.lichSu().soSerialMoi());
    assertEquals("TRONG_KHO", result.lichSu().trangThaiCu());
    assertEquals("DA_HUY", result.lichSu().trangThaiMoi());
    assertEquals(10, stock.getTonThucTe());
    assertEquals(10, stock.getTonCoTheBan());
    verify(serials, never()).delete(any(SoSerialSanPham.class));
    verify(serials, never()).deleteById(any());
    verify(stocks, never()).save(any());
  }

  @Test
  void balancedStockAndReservedGoodsBlockCancellationWithoutSideEffects() {
    stock.setTonCoTheBan(8);
    assertThrows(AppException.class, () -> service.cancel(501L, key, cancel()));
    assertEquals(TrangThaiSerial.TRONG_KHO, serial.getTrangThai());
    verify(history, never()).saveAndFlush(any());
    verify(serials, never()).saveAndFlush(any());
  }

  @Test
  void stalePopupCannotModifyANewlyRenamedCode() {
    serial.setSoSerial("SOMEONE-ELSE");
    var error = assertThrows(AppException.class, () -> service.rename(501L, key, rename()));
    assertEquals(ErrorCode.CONFLICT, error.getErrorCode());
    verify(history, never()).saveAndFlush(any());
  }

  @Test
  void allocationThatAppearsAfterOpeningThePopupBlocksTheWrite() {
    serial.setChiTietDongGoi(ChiTietDonHang.builder().id(42L).build());
    assertThrows(AppException.class, () -> service.rename(501L, key, rename()));
    assertThrows(AppException.class, () -> service.cancel(501L, key, cancel()));
    verify(serials, never()).saveAndFlush(any());
  }

  @Test
  void previouslySoldSerialRemainsProtectedEvenAfterItsCurrentOrderLinkIsCleared() {
    when(maintenance.evidence(anyCollection()))
        .thenReturn(Map.of(501L, new Evidence(true, false, false, false)));
    assertThrows(AppException.class, () -> service.rename(501L, key, rename()));
    assertThrows(AppException.class, () -> service.cancel(501L, key, cancel()));
    verify(history, never()).saveAndFlush(any());
  }

  @Test
  void aCancelledIdentifierCannotBeReactivatedThroughRename() {
    serial.setTrangThai(TrangThaiSerial.DA_HUY);
    assertThrows(AppException.class, () -> service.rename(501L, key, rename()));
    assertThrows(AppException.class, () -> service.cancel(501L, key, cancel()));
    verify(history, never()).saveAndFlush(any());
  }

  @Test
  void missingProofDoesNotGrantPermission() {
    when(maintenance.evidence(anyCollection())).thenReturn(Map.of());
    assertThrows(AppException.class, () -> service.rename(501L, key, rename()));
    assertFalse(service.permissions(List.of(501L)).get(501L).coTheSua());
  }

  @Test
  void duplicateIncludingACancelledCodeIsRejected() {
    when(maintenance.otherCodeExists(501L, "SN-NEW")).thenReturn(true);
    assertThrows(AppException.class, () -> service.rename(501L, key, rename()));
    verify(serials, never()).saveAndFlush(any());
    verify(history, never()).saveAndFlush(any());
  }

  @Test
  void aConcurrentUniqueConstraintFailureIsReportedAsConflict() {
    when(serials.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("duplicate"));
    var error = assertThrows(AppException.class, () -> service.rename(501L, key, rename()));
    assertEquals(ErrorCode.CONFLICT, error.getErrorCode());
    verify(history, never()).saveAndFlush(any());
  }

  @Test
  void historyFailureMustEscapeTheTransactionRatherThanReportSuccess() {
    doThrow(new DataAccessResourceFailureException("history unavailable"))
        .when(history)
        .saveAndFlush(any());
    assertThrows(
        DataAccessResourceFailureException.class, () -> service.rename(501L, key, rename()));
    assertEquals(
        Isolation.READ_COMMITTED,
        assertDoesNotThrow(
                () ->
                    SerialMaintenanceService.class.getMethod(
                        "rename", Long.class, String.class, Rename.class))
            .getAnnotation(Transactional.class)
            .isolation());
  }

  @Test
  void transactionAdviceRollsBackWhenTheAuditWriteFails() {
    var transactions = mock(org.springframework.transaction.PlatformTransactionManager.class);
    when(transactions.getTransaction(any()))
        .thenReturn(new org.springframework.transaction.support.SimpleTransactionStatus());
    var factory = new org.springframework.aop.framework.ProxyFactory(service);
    factory.setProxyTargetClass(true);
    factory.addAdvice(
        new org.springframework.transaction.interceptor.TransactionInterceptor(
            transactions,
            new org.springframework.transaction.annotation.AnnotationTransactionAttributeSource()));
    var proxy = (SerialMaintenanceService) factory.getProxy();
    doThrow(new DataAccessResourceFailureException("audit unavailable"))
        .when(history)
        .saveAndFlush(any());
    assertThrows(DataAccessResourceFailureException.class, () -> proxy.rename(501L, key, rename()));
    verify(transactions).rollback(any());
    verify(transactions, never()).commit(any());
  }

  @ParameterizedTest
  @ValueSource(strings = {"", " ", "SN\nNEW"})
  void invalidNewCodeNeverAcquiresLocks(String value) {
    var request = rename();
    request.setSoSerialMoi(value);
    assertThrows(AppException.class, () -> service.rename(501L, key, request));
    verifyNoInteractions(maintenance);
  }

  @Test
  void nullAndOversizedCodesAndMissingReasonsAreRejected() {
    var request = rename();
    request.setSoSerialMoi(null);
    assertThrows(AppException.class, () -> service.rename(501L, key, request));
    request.setSoSerialMoi("x".repeat(101));
    assertThrows(AppException.class, () -> service.rename(501L, key, request));
    request.setSoSerialMoi("SN-NEW");
    request.setLyDo(" ");
    assertThrows(AppException.class, () -> service.rename(501L, key, request));
    request.setLyDo("x".repeat(151));
    assertThrows(AppException.class, () -> service.rename(501L, key, request));
    request.setLyDo("bad\nreason");
    assertThrows(AppException.class, () -> service.rename(501L, key, request));
    verifyNoInteractions(maintenance);
  }

  @Test
  void matchingCodeIsNotRecordedAsAChange() {
    var request = rename();
    request.setSoSerialMoi("sn-old");
    assertThrows(AppException.class, () -> service.rename(501L, key, request));
    verify(history, never()).saveAndFlush(any());
  }

  @Test
  void legacySurroundingWhitespaceCanBeCorrectedWithoutLosingTheIdentity() {
    serial.setSoSerial(" SN-OLD ");
    var request = rename();
    request.setSoSerialHienTai(" SN-OLD ");
    request.setSoSerialMoi("SN-OLD");
    var result = service.rename(501L, key, request);
    assertEquals(501L, result.serialId());
    assertEquals("SN-OLD", result.soSerial());
    assertEquals(" SN-OLD ", result.lichSu().soSerialCu());
  }

  @ParameterizedTest
  @ValueSource(longs = {0, -1})
  void invalidIdsAreRejectedBeforeIdempotency(long id) {
    assertThrows(AppException.class, () -> service.rename(id, key, rename()));
    verifyNoInteractions(support);
  }

  @Test
  void sourceChangesAndMultipleStockRowsAreRejectedAfterLocking() {
    when(maintenance.target(501L))
        .thenReturn(Optional.of(new SerialMaintenanceRepository.Target(501L, 102L, 7L)));
    when(stocks.findForSerialUpdate(1L, 102L)).thenReturn(List.of(stock));
    assertThrows(AppException.class, () -> service.rename(501L, key, rename()));
    when(maintenance.target(501L))
        .thenReturn(Optional.of(new SerialMaintenanceRepository.Target(501L, 101L, 7L)));
    when(stocks.findForSerialUpdate(1L, 101L)).thenReturn(List.of(stock, stock));
    assertThrows(AppException.class, () -> service.rename(501L, key, rename()));
    verify(history, never()).saveAndFlush(any());
  }

  @Test
  void permissionsGiveSeparateReasonsForRenameAndCancellation() {
    var response = service.permissions(List.of(501L)).get(501L);
    assertTrue(response.coTheSua());
    assertFalse(response.coTheXoa());
    assertNotNull(response.lyDoKhongTheXoa());
    serial.setChiTietDongGoi(ChiTietDonHang.builder().id(10L).build());
    response = service.permissions(List.of(501L)).get(501L);
    assertFalse(response.coTheSua());
    assertFalse(response.coTheXoa());
  }

  @Test
  void historyUsesSavedNamesEvenWhenCatalogAndAccountAreRenamed() {
    var result = service.rename(501L, key, rename());
    ArgumentCaptor<LichSuSerial> saved = ArgumentCaptor.forClass(LichSuSerial.class);
    verify(history).saveAndFlush(saved.capture());
    actor.setHoTen("Changed name");
    serial.getPhienBan().getSanPham().setTenSanPham("Changed product");
    when(purchases.existsById(7L)).thenReturn(true);
    when(history.findAll(any(Specification.class), any(Pageable.class)))
        .thenReturn(new PageImpl<>(List.of(saved.getValue())));
    var rows = service.purchaseHistory(7L, null, null, null, null, null, 0, 20);
    assertEquals("Nhân viên A", rows.items().getFirst().tenNguoiThucHien());
    assertEquals("SSD", rows.items().getFirst().tenSanPham());
    assertEquals(result.lichSu().noiDungThayDoi(), rows.items().getFirst().noiDungThayDoi());
  }

  @Test
  void invalidHistoryFiltersDoNotRunTheHistoryQuery() {
    when(purchases.existsById(7L)).thenReturn(true);
    assertThrows(
        AppException.class,
        () -> service.purchaseHistory(7L, null, null, null, null, null, -1, 20));
    assertThrows(
        AppException.class,
        () -> service.purchaseHistory(7L, null, null, null, null, null, 0, 101));
    assertThrows(
        AppException.class,
        () -> service.purchaseHistory(7L, null, "DELETE_ALL", null, null, null, 0, 20));
    assertThrows(
        AppException.class,
        () ->
            service.purchaseHistory(
                7L,
                null,
                null,
                null,
                LocalDate.of(2026, 12, 25),
                LocalDate.of(2026, 12, 24),
                0,
                20));
    verify(history, never()).findAll(any(Specification.class), any(Pageable.class));
  }

  @Test
  void replayWithTheSameKeyDoesNotChangeTheSerialOrAppendHistoryAgain() {
    var entries = mock(SalesIdempotencyRepository.class);
    var variants = mock(PhienBanSanPhamRepository.class);
    var realSupport = new WarehouseSupport(entries, variants, entityManager, new ObjectMapper());
    when(variants.findByIdForSaleUpdate(101L)).thenReturn(Optional.of(serial.getPhienBan()));
    AtomicReference<SalesIdempotencyRepository.Entry> entry = new AtomicReference<>();
    when(entries.acquire(anyString(), eq(1L), anyString()))
        .thenAnswer(
            call -> {
              if (entry.get() == null)
                entry.set(new SalesIdempotencyRepository.Entry(1L, call.getArgument(2), null));
              return entry.get();
            });
    doAnswer(
            call -> {
              entry.set(
                  new SalesIdempotencyRepository.Entry(
                      1L, entry.get().requestHash(), call.getArgument(1)));
              return null;
            })
        .when(entries)
        .complete(anyString(), anyString());
    var real =
        new SerialMaintenanceService(
            serials, purchases, stocks, maintenance, history, realSupport, context, entityManager);
    var request = rename();
    var first = real.rename(501L, key, request);
    var replay = real.rename(501L, key, request);
    assertEquals(first, replay);
    verify(history, times(1)).saveAndFlush(any());
    request.setSoSerialMoi("DIFFERENT");
    assertThrows(AppException.class, () -> real.rename(501L, key, request));
    verify(history, times(1)).saveAndFlush(any());
  }
}
