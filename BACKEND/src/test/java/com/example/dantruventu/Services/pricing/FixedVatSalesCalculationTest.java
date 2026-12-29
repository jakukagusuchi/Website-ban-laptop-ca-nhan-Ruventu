package com.example.dantruventu.Services.pricing;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.example.dantruventu.Config.SalesProperties;
import com.example.dantruventu.DTO.Request.order.AdminSalesRequest;
import com.example.dantruventu.Entity.*;
import com.example.dantruventu.Enum.*;
import com.example.dantruventu.Repository.order.*;
import com.example.dantruventu.Repository.product.*;
import com.example.dantruventu.Repository.warehouse.*;
import com.example.dantruventu.Services.catalog.CatalogSupport;
import com.example.dantruventu.Services.order.sales.*;
import com.example.dantruventu.Services.warehouse.RecallSafety;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import tools.jackson.databind.ObjectMapper;

class FixedVatSalesCalculationTest {
  private final PhienBanSanPhamRepository variants = mock(PhienBanSanPhamRepository.class);
  private final TonKhoRepository stocks = mock(TonKhoRepository.class);
  private final SalesPromotionRepository promotions = mock(SalesPromotionRepository.class);
  private final SalesPromotionDetailRepository details = mock(SalesPromotionDetailRepository.class);
  private final SanPham product =
      SanPham.builder()
          .id(1L)
          .loaiSanPham(LoaiSanPham.DON)
          .trangThai(TrangThaiCoBanEnum.HOAT_DONG)
          .thueVat(new BigDecimal("10"))
          .build();
  private final PhienBanSanPham variant =
      PhienBanSanPham.builder()
          .id(2L)
          .sanPham(product)
          .coQuanLySerial(false)
          .trangThai(TrangThaiCoBanEnum.HOAT_DONG)
          .giaBanLe(new BigDecimal("20000000"))
          .build();
  private SalesCalculationService service;
  private final EntityManager entityManager = mock(EntityManager.class);

  @SuppressWarnings("unchecked")
  private void noHeldPromotions() {
    var query =
        (jakarta.persistence.TypedQuery<Long>)
            mock(jakarta.persistence.TypedQuery.class, RETURNS_SELF);
    when(entityManager.createQuery(anyString(), eq(Long.class))).thenReturn(query);
    when(query.getSingleResult()).thenReturn(0L);
  }

  @BeforeEach
  void setup() {
    service =
        new SalesCalculationService(
            mock(SalesContext.class),
            new SalesProperties(),
            variants,
            mock(SanPhamRepository.class),
            mock(ThanhPhanComboRepository.class),
            stocks,
            mock(SoSerialSanPhamRepository.class),
            promotions,
            details,
            entityManager,
            mock(RecallSafety.class));
    when(variants.findProductIdForSale(2L)).thenReturn(Optional.of(1L));
    when(variants.findById(2L)).thenReturn(Optional.of(variant));
    var stock =
        TonKho.builder()
            .id(1L)
            .tonThucTe(100000)
            .tonCoTheBan(100000)
            .hangLoi(0)
            .soLuongGiuChoBaoHanh(0)
            .build();
    when(stocks.findByKhoHang_IdAndPhienBan_IdOrderByIdAsc(1L, 2L)).thenReturn(List.of(stock));
  }

  private AdminSalesRequest.Preview request(int quantity) {
    var request = new AdminSalesRequest.Preview();
    request.setKhoHangId(1L);
    var line = new AdminSalesRequest.Line();
    line.setPhienBanId(2L);
    line.setSoLuong(quantity);
    request.setSanPham(List.of(line));
    return request;
  }

  private static void money(String expected, BigDecimal actual) {
    assertEquals(
        0,
        new BigDecimal(expected).compareTo(actual),
        () -> "expected " + expected + " got " + actual);
  }

  @ParameterizedTest
  @CsvSource({
    "9999,1,9999,741",
    "9999,3,29997,2222",
    "9999.49,1,9999,741",
    "9999.50,1,10000,741",
    "20000000,1,20000000,1481481",
    "28690000,1,28690000,2125185",
    "20000000,3,60000000,4444444",
    "1,100000,100000,7407",
    "0,1,0,0"
  })
  void advertisedPriceIsNeverIncreasedAndVatIsRoundedOncePerLine(
      String price, int qty, String total, String vat) {
    variant.setGiaBanLe(new BigDecimal(price));
    var plan = service.calculate(request(qty), LoaiDonHang.TAI_QUAY, false);
    money(total, plan.data().getTongThanhToan());
    money(total, plan.data().getTongTienHangDaGomVat());
    money(vat, plan.data().getTongTienVat());
    money("8", plan.data().getSanPham().getFirst().thueVat());
    money("0", plan.data().getTienGiamDaGomVat());
    var body = new ObjectMapper().readTree(new ObjectMapper().writeValueAsString(plan.data()));
    money(total, new BigDecimal(body.path("tong_tien_hang_da_gom_vat").asText()));
    assertTrue(body.path("thue").path("ap_dung").asBoolean());
    assertEquals("DA_BAO_GOM", body.path("thue").path("che_do_gia").asText());
  }

  @Test
  void mixedExistingZeroAndTenPercentProductsBothUseEight() {
    var request = mixedOrder();
    var data = service.calculate(request, LoaiDonHang.ONLINE, false).data();
    money("20108000", data.getTongThanhToan());
    money("1489481", data.getTongTienVat());
    assertTrue(
        data.getSanPham().stream()
            .allMatch(row -> row.thueVat().compareTo(new BigDecimal("8")) == 0));
  }

  private AdminSalesRequest.Preview mixedOrder() {
    var secondProduct =
        SanPham.builder()
            .id(3L)
            .loaiSanPham(LoaiSanPham.DON)
            .trangThai(TrangThaiCoBanEnum.HOAT_DONG)
            .thueVat(BigDecimal.ZERO)
            .build();
    var second =
        PhienBanSanPham.builder()
            .id(4L)
            .sanPham(secondProduct)
            .coQuanLySerial(false)
            .trangThai(TrangThaiCoBanEnum.HOAT_DONG)
            .giaBanLe(new BigDecimal("108000"))
            .build();
    when(variants.findProductIdForSale(4L)).thenReturn(Optional.of(3L));
    when(variants.findById(4L)).thenReturn(Optional.of(second));
    when(stocks.findByKhoHang_IdAndPhienBan_IdOrderByIdAsc(1L, 4L))
        .thenReturn(
            List.of(
                TonKho.builder()
                    .id(2L)
                    .tonThucTe(10)
                    .tonCoTheBan(10)
                    .hangLoi(0)
                    .soLuongGiuChoBaoHanh(0)
                    .build()));
    var request = request(1);
    var line = new AdminSalesRequest.Line();
    line.setPhienBanId(4L);
    line.setSoLuong(1);
    request.setSanPham(List.of(request.getSanPham().getFirst(), line));
    return request;
  }

  @ParameterizedTest
  @CsvSource({"ONLINE,THUONG_HIEU", "TAI_QUAY,DANH_MUC"})
  void promotionCountsOnlyMatchingLaptops(LoaiDonHang channel, DoiTuongKhuyenMai scope) {
    var promo = voucher(LoaiChietKhau.PHAN_TRAM, "10");
    var brand = ThuongHieu.builder().id(7L).build();
    var root = DanhMuc.builder().id(8L).build();
    product.setThuongHieu(brand);
    product.setDanhMuc(DanhMuc.builder().id(9L).danhMucCha(root).build());
    promo.setDoiTuongKhuyenMai(scope);
    if (scope == DoiTuongKhuyenMai.DANH_MUC) promo.setDanhMuc(root);
    else promo.setThuongHieu(brand);
    promo.setSoLuongMuaToiThieu(2);
    promo.setGiaTriHangToiThieu(BigDecimal.valueOf(20000000));
    promo.setMucGiamToiDa(BigDecimal.valueOf(1500000));
    var request = mixedOrder();
    request.setMaChuongTrinh("TEST");
    // One qualifying laptop worth 20M plus one other item cannot meet the quantity.
    assertThrows(
        com.example.dantruventu.Error.AppException.class,
        () -> service.calculate(request, channel, false));
    request.getSanPham().getFirst().setSoLuong(2);
    variant.setGiaBanLe(BigDecimal.valueOf(9999999));
    assertThrows(
        com.example.dantruventu.Error.AppException.class,
        () -> service.calculate(request, channel, false));
    variant.setGiaBanLe(BigDecimal.valueOf(10000000));
    var data = service.calculate(request, channel, false).data();
    money("1500000", data.getTienGiamDaGomVat());
    money("18608000", data.getTongThanhToan());
    promo.setMucGiamToiDa(null);
    money("2000000", service.calculate(request, channel, false).data().getTienGiamDaGomVat());
  }

  @Test
  void onlineCheckoutAddsShippingOnceAndDoesNotTaxShipping() {
    var request = request(1);
    request.setPhiGiaoHang(new BigDecimal("30000"));
    var data = service.calculate(request, LoaiDonHang.ONLINE, false).data();
    money("20030000", data.getTongThanhToan());
    money("1481481", data.getTongTienVat());
  }

  @Test
  void aLegacyClientCannotDisableVatOrAddEightPercentAgain() {
    var request = request(1);
    var tax = new AdminSalesRequest.Tax();
    tax.setApDung(false);
    tax.setCheDoGia("CHUA_BAO_GOM");
    request.setThue(tax);
    var data = service.calculate(request, LoaiDonHang.ONLINE, false).data();
    money("20000000", data.getTongThanhToan());
    money("1481481", data.getTongTienVat());
  }

  @Test
  void voucherReducesTheAdvertisedPriceByExactlyTheConfiguredAmount() {
    noHeldPromotions();
    var promotion =
        KhuyenMai.builder()
            .id(3L)
            .maChuongTrinh("TEST")
            .tenChuongTrinh("TEST")
            .trangThai(TrangThaiCoBanEnum.HOAT_DONG)
            .ngayBatDau(LocalDateTime.of(2020, 1, 1, 0, 0))
            .ngayKetThuc(LocalDateTime.of(2090, 1, 1, 0, 0))
            .phuongThucKhuyenMai(PhuongThucKhuyenMai.CHIET_KHAU)
            .doiTuongKhuyenMai(DoiTuongKhuyenMai.TONG_DON)
            .loaiChietKhau(LoaiChietKhau.SO_TIEN)
            .giaTriKhuyenMai(new BigDecimal("100000"))
            .build();
    when(promotions.findByMaChuongTrinhIgnoreCase("TEST")).thenReturn(Optional.of(promotion));
    when(details.findByKhuyenMai_IdOrderByIdAsc(3L)).thenReturn(List.of());
    var request = request(1);
    request.setMaChuongTrinh("TEST");
    var data = service.calculate(request, LoaiDonHang.ONLINE, false).data();
    money("92593", data.getTienChietKhau());
    money("100000", data.getTienGiamDaGomVat());
    money("19900000", data.getTongThanhToan());
    assertEquals(
        0,
        data.getTongTienHangDaGomVat()
            .subtract(data.getTienGiamDaGomVat())
            .compareTo(data.getTongThanhToan()));
  }

  @Test
  void savedGrossPriceAndRefundDoNotChangeWhenTheCatalogPriceChanges() {
    noHeldPromotions();
    doAnswer(
            call -> {
              ChiTietDonHang row = call.getArgument(0);
              row.setId(20L);
              return null;
            })
        .when(entityManager)
        .persist(any());
    var request = request(3);
    var plan = service.calculate(request, LoaiDonHang.ONLINE, false);
    var order =
        DonHang.builder()
            .id(10L)
            .tongTienHang(plan.data().getTongTienHang())
            .tienChietKhau(plan.data().getTienChietKhau())
            .phiGiaoHang(BigDecimal.ZERO)
            .tongThanhToan(plan.data().getTongThanhToan())
            .build();
    var snapshots =
        new OrderSaleSnapshotService(
            entityManager, new ObjectMapper(), mock(CatalogSupport.class), null);
    var rows = snapshots.saveLines(order, plan, request);
    variant.setGiaBanLe(new BigDecimal("30000000"));
    product.setThueVat(new BigDecimal("5"));
    var saved = snapshots.product(rows.getFirst());
    money("20000000", saved.getDonGiaDaGomVat());
    money("60000000", saved.getThanhTienDaGomVat());
    money("8", saved.getThueVat());
    money("4444444", saved.getTienVat());
    var original =
        new com.example.dantruventu.Services.order.ReturnMoneySnapshotService(
                null, new ObjectMapper())
            .original(rows.getFirst());
    money("60000000", original.afterVat());
  }

  @Test
  void giftLinesHaveZeroPriceAndZeroVat() {
    noHeldPromotions();
    var promo =
        KhuyenMai.builder()
            .id(3L)
            .phienBanCauHinh(1)
            .maChuongTrinh("GIFT")
            .tenChuongTrinh("GIFT")
            .trangThai(TrangThaiCoBanEnum.HOAT_DONG)
            .ngayBatDau(LocalDateTime.of(2020, 1, 1, 0, 0))
            .ngayKetThuc(LocalDateTime.of(2090, 1, 1, 0, 0))
            .phuongThucKhuyenMai(PhuongThucKhuyenMai.TANG_SAN_PHAM)
            .doiTuongKhuyenMai(DoiTuongKhuyenMai.TONG_DON)
            .build();
    when(promotions.findByMaChuongTrinhIgnoreCase("GIFT")).thenReturn(Optional.of(promo));
    var gift =
        ChiTietKhuyenMai.builder()
            .phienBan(variant)
            .loaiApDung(LoaiApDungKhuyenMai.SAN_PHAM_TANG)
            .soLuong(1)
            .build();
    when(details.findByKhuyenMai_IdOrderByIdAsc(3L)).thenReturn(List.of(gift));
    var request = request(1);
    request.setMaChuongTrinh("GIFT");
    var data = service.calculate(request, LoaiDonHang.ONLINE, false).data();
    money("20000000", data.getTongThanhToan());
    var row = data.getSanPham().stream().filter(r -> r.laQuaTang()).findFirst().orElseThrow();
    money("0", row.thanhToanDong());
    money("0", row.tienVat());
    money("0", row.donGiaDaGomVat());
  }

  private KhuyenMai voucher(LoaiChietKhau type, String value) {
    noHeldPromotions();
    var promotion =
        KhuyenMai.builder()
            .id(3L)
            .maChuongTrinh("TEST")
            .tenChuongTrinh("TEST")
            .trangThai(TrangThaiCoBanEnum.HOAT_DONG)
            .ngayBatDau(LocalDateTime.of(2020, 1, 1, 0, 0))
            .ngayKetThuc(LocalDateTime.of(2090, 1, 1, 0, 0))
            .phuongThucKhuyenMai(PhuongThucKhuyenMai.CHIET_KHAU)
            .doiTuongKhuyenMai(DoiTuongKhuyenMai.TONG_DON)
            .loaiChietKhau(type)
            .giaTriKhuyenMai(new BigDecimal(value))
            .build();
    when(promotions.findByMaChuongTrinhIgnoreCase("TEST")).thenReturn(Optional.of(promotion));
    when(details.findByKhuyenMai_IdOrderByIdAsc(3L)).thenReturn(List.of());
    return promotion;
  }

  private static void reconciles(
      com.example.dantruventu.DTO.Response.order.AdminSalesResponse.Preview data) {
    money(
        data.getTongThanhToan().toPlainString(),
        data.getTongTienHangDaGomVat()
            .subtract(data.getTienGiamDaGomVat())
            .add(data.getPhiGiaoHang()));
    money(
        data.getTongThanhToan().toPlainString(),
        data.getTongTienHang()
            .subtract(data.getTienChietKhau())
            .add(data.getTongTienVat())
            .add(data.getPhiGiaoHang()));
    money(
        data.getTienGiamDaGomVat().toPlainString(),
        data.getSanPham().stream()
            .map(row -> row.thanhTienDaGomVat().subtract(row.thanhToanDong()))
            .reduce(BigDecimal.ZERO, BigDecimal::add));
    for (var line : data.getSanPham()) {
      assertTrue(line.tienChietKhau().signum() >= 0);
      assertTrue(line.tienVat().signum() >= 0);
      money(
          line.thanhToanDong().toPlainString(),
          line.thanhTien().subtract(line.tienChietKhau()).add(line.tienVat()));
      money(line.tienVat().toPlainString(), VatPolicy.includedVat(line.thanhToanDong(), 0));
    }
  }

  @ParameterizedTest
  @CsvSource({
    "2000000,2,150000,30000,150000,3880000,285185",
    "2000000,1,150000,0,150000,1850000,137037",
    "2000000,1,3000000,30000,2000000,30000,0",
    "1,3,1,0,1,2,0",
    "7,3,1,0,1,20,1",
    "0,1,150000,30000,0,30000,0"
  })
  void fixedVoucherIsExactAndNeverMakesGoodsNegative(
      String price,
      int qty,
      String value,
      String shipping,
      String discount,
      String total,
      String vat) {
    variant.setGiaBanLe(new BigDecimal(price));
    voucher(LoaiChietKhau.SO_TIEN, value);
    var request = request(qty);
    request.setMaChuongTrinh("TEST");
    request.setPhiGiaoHang(new BigDecimal(shipping));
    var data = service.calculate(request, LoaiDonHang.ONLINE, false).data();
    money(discount, data.getTienGiamDaGomVat());
    money(total, data.getTongThanhToan());
    money(vat, data.getTongTienVat());
    reconciles(data);
  }

  @ParameterizedTest
  @CsvSource({"10,,400000,3630000", "10,150000,150000,3880000", "100,,4000000,30000"})
  void percentageAndMaximumDiscountUseTheAdvertisedPrice(
      String percent, String maximum, String discount, String total) {
    variant.setGiaBanLe(new BigDecimal("2000000"));
    var promotion = voucher(LoaiChietKhau.PHAN_TRAM, percent);
    promotion.setMucGiamToiDa(maximum == null ? null : new BigDecimal(maximum));
    var request = request(2);
    request.setMaChuongTrinh("TEST");
    request.setPhiGiaoHang(new BigDecimal("30000"));
    var data = service.calculate(request, LoaiDonHang.ONLINE, false).data();
    money(discount, data.getTienGiamDaGomVat());
    money(total, data.getTongThanhToan());
    reconciles(data);
  }

  @Test
  void minimumPurchaseUsesGrossEligibleGoodsAndExcludesShipping() {
    variant.setGiaBanLe(new BigDecimal("2000000"));
    var promotion = voucher(LoaiChietKhau.SO_TIEN, "150000");
    promotion.setGiaTriHangToiThieu(new BigDecimal("4000000"));
    var request = request(2);
    request.setMaChuongTrinh("TEST");
    request.setPhiGiaoHang(new BigDecimal("30000"));
    money(
        "3880000", service.calculate(request, LoaiDonHang.ONLINE, false).data().getTongThanhToan());
    promotion.setGiaTriHangToiThieu(new BigDecimal("4000001"));
    assertThrows(
        com.example.dantruventu.Error.AppException.class,
        () -> service.calculate(request, LoaiDonHang.ONLINE, false));
  }

  @Test
  void discountRemainderAcrossDifferentLinesIsNotLostOrTaxedAgain() {
    variant.setGiaBanLe(new BigDecimal("2000000"));
    voucher(LoaiChietKhau.SO_TIEN, "150001");
    var request = request(1);
    request.getSanPham().getFirst().setMaDong("a");
    var second = new AdminSalesRequest.Line();
    second.setPhienBanId(2L);
    second.setSoLuong(2);
    second.setMaDong("b");
    request.setSanPham(List.of(request.getSanPham().getFirst(), second));
    request.setMaChuongTrinh("TEST");
    var data = service.calculate(request, LoaiDonHang.TAI_QUAY, false).data();
    money("150001", data.getTienGiamDaGomVat());
    money("5849999", data.getTongThanhToan());
    assertEquals(2, data.getSanPham().size());
    reconciles(data);
  }

  @Test
  void perProductFixedVoucherReducesExactlyTheConfiguredAmountPerUnit() {
    variant.setGiaBanLe(new BigDecimal("2000000"));
    var promotion = voucher(LoaiChietKhau.SO_TIEN, "150000");
    promotion.setDoiTuongKhuyenMai(DoiTuongKhuyenMai.TUNG_SAN_PHAM);
    var condition =
        ChiTietKhuyenMai.builder()
            .phienBan(variant)
            .loaiApDung(LoaiApDungKhuyenMai.SAN_PHAM_MUA)
            .soLuong(1)
            .build();
    when(details.findByKhuyenMai_IdOrderByIdAsc(3L)).thenReturn(List.of(condition));
    var request = request(2);
    request.setMaChuongTrinh("TEST");
    var data = service.calculate(request, LoaiDonHang.TAI_QUAY, false).data();
    money("300000", data.getTienGiamDaGomVat());
    money("3700000", data.getTongThanhToan());
    reconciles(data);
  }

  @Test
  void discountedOrderSnapshotAndRefundKeepTheExactAmountAfterCatalogChanges() {
    variant.setGiaBanLe(new BigDecimal("2000000"));
    voucher(LoaiChietKhau.SO_TIEN, "150000");
    doAnswer(
            call -> {
              ChiTietDonHang row = call.getArgument(0);
              row.setId(20L);
              return null;
            })
        .when(entityManager)
        .persist(any());
    var request = request(2);
    request.setMaChuongTrinh("TEST");
    var plan = service.calculate(request, LoaiDonHang.ONLINE, false);
    var order =
        DonHang.builder()
            .id(10L)
            .tongTienHang(plan.data().getTongTienHang())
            .tienChietKhau(plan.data().getTienChietKhau())
            .phiGiaoHang(BigDecimal.ZERO)
            .tongThanhToan(plan.data().getTongThanhToan())
            .build();
    var snapshots =
        new OrderSaleSnapshotService(
            entityManager, new ObjectMapper(), mock(CatalogSupport.class), null);
    var row = snapshots.saveLines(order, plan, request).getFirst();
    variant.setGiaBanLe(new BigDecimal("3000000"));
    product.setThueVat(BigDecimal.TEN);
    var stored = snapshots.product(row);
    money("150000", stored.getTienGiamDaGomVat());
    money("285185", stored.getTienVat());
    var refund =
        new com.example.dantruventu.Services.order.ReturnMoneySnapshotService(
                null, new ObjectMapper())
            .original(row);
    money("3850000", refund.afterVat());
    money("285185", refund.vat());
    money("3564815", refund.beforeVat());
  }

  @Test
  @SuppressWarnings("unchecked")
  void promotionSnapshotRecordsExactSavingsWithoutChangingAccountingColumns() {
    variant.setGiaBanLe(new BigDecimal("2000000"));
    var promotion = voucher(LoaiChietKhau.SO_TIEN, "150000");
    when(entityManager.find(
            eq(KhuyenMai.class), eq(3L), any(jakarta.persistence.LockModeType.class)))
        .thenReturn(promotion);
    var detailQuery =
        (jakarta.persistence.TypedQuery<ChiTietKhuyenMai>)
            mock(jakarta.persistence.TypedQuery.class, RETURNS_SELF);
    when(entityManager.createQuery(anyString(), eq(ChiTietKhuyenMai.class)))
        .thenReturn(detailQuery);
    when(detailQuery.getResultList()).thenReturn(List.of());
    var usageQuery =
        (jakarta.persistence.TypedQuery<KhuyenMaiDonHang>)
            mock(jakarta.persistence.TypedQuery.class, RETURNS_SELF);
    when(entityManager.createQuery(anyString(), eq(KhuyenMaiDonHang.class))).thenReturn(usageQuery);
    when(usageQuery.getResultList()).thenReturn(List.of());
    var request = request(2);
    request.setMaChuongTrinh("TEST");
    var plan = service.calculate(request, LoaiDonHang.ONLINE, false);
    var order = DonHang.builder().id(10L).trangThaiDonHang(TrangThaiDonHang.CHO_DUYET).build();
    var snapshots =
        new OrderSaleSnapshotService(
            entityManager, new ObjectMapper(), mock(CatalogSupport.class), null);
    snapshots.recordPromotion(order, plan, request, null);
    var captured = org.mockito.ArgumentCaptor.forClass(KhuyenMaiDonHang.class);
    verify(entityManager).persist(captured.capture());
    var usage = captured.getValue();
    money("138889", usage.getSoTienGiam());
    var json = new ObjectMapper().readTree(usage.getDuLieuApDung());
    money("150000", json.path("tien_giam_da_gom_vat").decimalValue());
    assertEquals("GIA_DA_BAO_GOM_VAT", json.path("co_so_tinh_khuyen_mai").asText());
  }

  @Test
  @SuppressWarnings("unchecked")
  void quotePublishesExactSavingsAndStillRejectsPriceChanges() {
    variant.setGiaBanLe(new BigDecimal("2000000"));
    var promotion = voucher(LoaiChietKhau.SO_TIEN, "150000");
    when(entityManager.find(PhienBanSanPham.class, 2L)).thenReturn(variant);
    var request = request(2);
    request.setMaChuongTrinh("TEST");
    var plan = service.calculate(request, LoaiDonHang.ONLINE, false);
    var redis = mock(org.springframework.data.redis.core.StringRedisTemplate.class);
    var values =
        (org.springframework.data.redis.core.ValueOperations<String, String>)
            mock(org.springframework.data.redis.core.ValueOperations.class);
    when(redis.opsForValue()).thenReturn(values);
    var catalog = mock(CatalogSupport.class);
    when(catalog.attributes(any())).thenReturn(Map.of());
    var quotes =
        new SalesQuoteService(
            redis, new ObjectMapper(), entityManager, details, catalog, new SalesProperties());
    org.springframework.test.util.ReflectionTestUtils.setField(quotes, "ttlSeconds", 600L);
    var data = quotes.issue(plan.data(), "USER:1", SalesQuoteService.ADMIN_CREATE, request, plan);
    money("150000", (BigDecimal) data.getKhuyenMai().get("tien_giam_da_gom_vat"));
    var stored = org.mockito.ArgumentCaptor.forClass(String.class);
    verify(values).set(anyString(), stored.capture(), any(java.time.Duration.class));
    when(values.get(anyString())).thenReturn(stored.getValue());
    assertDoesNotThrow(
        () ->
            quotes.require(
                data.getMaXacNhanGia(), "USER:1", SalesQuoteService.ADMIN_CREATE, request, plan));
    promotion.setPhienBanCauHinh(2);
    assertThrows(
        com.example.dantruventu.Error.AppException.class,
        () ->
            quotes.require(
                data.getMaXacNhanGia(), "USER:1", SalesQuoteService.ADMIN_CREATE, request, plan));
    promotion.setPhienBanCauHinh(1);
    variant.setGiaBanLe(new BigDecimal("3000000"));
    assertThrows(
        com.example.dantruventu.Error.AppException.class,
        () ->
            quotes.require(
                data.getMaXacNhanGia(), "USER:1", SalesQuoteService.ADMIN_CREATE, request, plan));
  }

  @Test
  void oldBeforeVatVoucherOrdersKeepTheirOriginalRefundAmount() {
    var line =
        ChiTietDonHang.builder()
            .id(20L)
            .soLuong(2)
            .thanhTien(new BigDecimal("3703704"))
            .tienChietKhau(new BigDecimal("150000"))
            .thanhToanDong(new BigDecimal("3838000"))
            .laQuaTang(false)
            .build();
    var original =
        new com.example.dantruventu.Services.order.ReturnMoneySnapshotService(
                null, new ObjectMapper())
            .original(line);
    money("3838000", original.afterVat());
    money("284296", original.vat());
  }

  @Test
  @SuppressWarnings("unchecked")
  void twoPartialRefundsRecoverExactlyTheDiscountedGoodsAmount() {
    var order = DonHang.builder().id(10L).build();
    var line =
        ChiTietDonHang.builder()
            .id(20L)
            .donHang(order)
            .soLuong(2)
            .thanhTien(new BigDecimal("3703704"))
            .tienChietKhau(new BigDecimal("138889"))
            .thanhToanDong(new BigDecimal("3850000"))
            .laQuaTang(false)
            .build();
    var previousQuery =
        (jakarta.persistence.TypedQuery<ChiTietTraHang>)
            mock(jakarta.persistence.TypedQuery.class, RETURNS_SELF);
    when(entityManager.createQuery(anyString(), eq(ChiTietTraHang.class)))
        .thenReturn(previousQuery);
    when(previousQuery.getResultList()).thenReturn(List.of());
    var returns =
        new com.example.dantruventu.Services.order.ReturnMoneySnapshotService(
            entityManager, new ObjectMapper());
    var requested =
        new com.example.dantruventu.DTO.Request.order.AdminReturnCreateRequest.ReturnLine();
    requested.setChiTietDonHangId(20L);
    requested.setSoLuong(1);
    var first = returns.plan(order, List.of(line), List.of(requested));
    var slip =
        PhieuTraHang.builder()
            .id(30L)
            .duLieuNhanHang(returns.createSnapshot(order, List.of(line), first))
            .build();
    var previous =
        ChiTietTraHang.builder()
            .id(40L)
            .phieuTraHang(slip)
            .chiTietDonHang(line)
            .soLuong(1)
            .thanhTienHoan(first.getFirst().afterVat())
            .build();
    when(previousQuery.getResultList()).thenReturn(List.of(previous));
    var second = returns.plan(order, List.of(line), List.of(requested));
    money("3850000", first.getFirst().afterVat().add(second.getFirst().afterVat()));
    money("285185", first.getFirst().vat().add(second.getFirst().vat()));
    money("3564815", first.getFirst().beforeVat().add(second.getFirst().beforeVat()));
  }
}
