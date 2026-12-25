package com.example.dantruventu.Services.warehouse;

import static org.junit.jupiter.api.Assertions.*;

import com.example.dantruventu.Entity.*;
import com.example.dantruventu.Enum.*;
import com.example.dantruventu.Services.warehouse.SerialMaintenancePolicy.*;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;

class SerialMaintenancePolicyTest {
  static SoSerialSanPham serial() {
    return SoSerialSanPham.builder()
        .id(501L)
        .soSerial("SN-OLD")
        .trangThai(TrangThaiSerial.TRONG_KHO)
        .phienBan(
            PhienBanSanPham.builder()
                .id(101L)
                .coQuanLySerial(true)
                .sanPham(SanPham.builder().id(1L).loaiSanPham(LoaiSanPham.DON).build())
                .build())
        .build();
  }

  static TonKho stock(int physical, int available, int damaged, int warranty, int recalled) {
    return TonKho.builder()
        .tonThucTe(physical)
        .tonCoTheBan(available)
        .hangLoi(damaged)
        .soLuongGiuChoBaoHanh(warranty)
        .soLuongCachLyThuHoi(recalled)
        .build();
  }

  @Test
  void unusedInitialReceiptSerialCanBeRenamed() {
    assertNull(SerialMaintenancePolicy.commonReason(serial(), Evidence.NONE));
  }

  @Test
  void legacyActivationDatesProtectADeviceEvenWhenItsCurrentOrderLinkWasCleared() {
    var row = serial();
    row.setNgayKichHoat(java.time.LocalDateTime.of(2026, 12, 1, 10, 0));
    assertNotNull(SerialMaintenancePolicy.commonReason(row, Evidence.NONE));
    row.setNgayKichHoat(null);
    row.setHanBaoHanh(java.time.LocalDateTime.of(2027, 12, 1, 10, 0));
    assertNotNull(SerialMaintenancePolicy.commonReason(row, Evidence.NONE));
  }

  @ParameterizedTest
  @EnumSource(value = TrangThaiSerial.class, names = "TRONG_KHO", mode = EnumSource.Mode.EXCLUDE)
  void everyNonStockStateIncludingCancelledIsBlocked(TrangThaiSerial state) {
    var row = serial();
    row.setTrangThai(state);
    assertNotNull(SerialMaintenancePolicy.commonReason(row, Evidence.NONE));
  }

  @Test
  void packedAndLinkedSerialsAreProtectedEvenBeforeTheyAreSold() {
    var row = serial();
    row.setChiTietDongGoi(ChiTietDonHang.builder().id(9L).build());
    assertTrue(SerialMaintenancePolicy.commonReason(row, Evidence.NONE).contains("đóng gói"));
    row.setDonHang(DonHang.builder().id(7L).build());
    assertTrue(SerialMaintenancePolicy.commonReason(row, Evidence.NONE).contains("đơn bán"));
  }

  @Test
  void recalledAndUnmanagedProductsAreBlocked() {
    var row = serial();
    row.setBiThuHoi(true);
    assertNotNull(SerialMaintenancePolicy.commonReason(row, Evidence.NONE));
    row.setBiThuHoi(false);
    row.getPhienBan().setCoQuanLySerial(false);
    assertNotNull(SerialMaintenancePolicy.commonReason(row, Evidence.NONE));
    row.getPhienBan().setCoQuanLySerial(true);
    row.getPhienBan().getSanPham().setLoaiSanPham(LoaiSanPham.BO_PC);
    assertNotNull(SerialMaintenancePolicy.commonReason(row, Evidence.NONE));
  }

  static Stream<Evidence> histories() {
    return Stream.of(
        new Evidence(true, false, false, false),
        new Evidence(false, true, false, false),
        new Evidence(false, false, true, false),
        new Evidence(false, false, false, true));
  }

  @ParameterizedTest
  @MethodSource("histories")
  void completedHistoriesStillPreventRewritingTheDevice(Evidence evidence) {
    assertNotNull(SerialMaintenancePolicy.commonReason(serial(), evidence));
  }

  @ParameterizedTest
  @CsvSource({
    "10,10,0,0,0,10,10",
    "10,8,0,0,0,10,10",
    "10,8,2,0,0,10,8",
    "10,8,0,2,0,10,8",
    "10,8,0,0,2,10,8"
  })
  void oneCodePerPhysicalUnitCannotBeCancelled(
      int actual,
      int available,
      int damaged,
      int warranty,
      int recalled,
      long physical,
      long healthy) {
    assertNotNull(
        SerialMaintenancePolicy.cancelReason(
            stock(actual, available, damaged, warranty, recalled), new Counts(physical, healthy)));
  }

  @ParameterizedTest
  @CsvSource({"10,10,11,11", "10,8,11,11", "0,0,1,1"})
  void cancellingASurplusIdentifierDoesNotRequireAnInventoryMovement(
      int actual, int available, long physical, long healthy) {
    var stock = stock(actual, available, 0, 0, 0);
    assertNull(SerialMaintenancePolicy.cancelReason(stock, new Counts(physical, healthy)));
    assertEquals(actual, stock.getTonThucTe());
    assertEquals(available, stock.getTonCoTheBan());
  }

  @Test
  void aSurplusDamagedCodeCannotStandInForHealthyReservedGoods() {
    assertNotNull(SerialMaintenancePolicy.cancelReason(stock(10, 8, 0, 0, 0), new Counts(12, 10)));
  }

  @Test
  void missingCountsAndCorruptStockCannotEnableCancellation() {
    assertNotNull(SerialMaintenancePolicy.cancelReason(stock(1, 1, 0, 0, 0), null));
    assertThrows(
        RuntimeException.class,
        () -> SerialMaintenancePolicy.cancelReason(stock(1, 2, 0, 0, 0), new Counts(5, 5)));
  }
}
