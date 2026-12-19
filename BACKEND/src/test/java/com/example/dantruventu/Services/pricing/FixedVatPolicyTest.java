package com.example.dantruventu.Services.pricing;

import static org.junit.jupiter.api.Assertions.*;

import com.example.dantruventu.DTO.Request.order.AdminSalesRequest;
import com.example.dantruventu.Entity.*;
import com.example.dantruventu.Error.AppException;
import com.example.dantruventu.Mapper.order.AdminSalesMapper;
import com.example.dantruventu.Mapper.product.SanPhamMapper;
import com.example.dantruventu.Mapper.warehouse.ComboMapper;
import com.example.dantruventu.Services.order.ReturnMoneySnapshotService;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mapstruct.factory.Mappers;
import tools.jackson.databind.ObjectMapper;

class FixedVatPolicyTest {
  private static BigDecimal n(String value) {
    return new BigDecimal(value);
  }

  @ParameterizedTest
  @CsvSource({
    "20000000,18518519,1481481",
    "28690000,26564815,2125185",
    "108000,100000,8000",
    "0,0,0",
    "1,1,0",
    "60000000,55555556,4444444"
  })
  void taxIsExtractedFromTheAdvertisedPrice(String gross, String net, String vat) {
    assertEquals(0, n(net).compareTo(VatPolicy.beforeVat(n(gross), 0)));
    assertEquals(0, n(vat).compareTo(VatPolicy.includedVat(n(gross), 0)));
    assertEquals(
        0,
        n(gross)
            .compareTo(VatPolicy.beforeVat(n(gross), 0).add(VatPolicy.includedVat(n(gross), 0))));
  }

  @ParameterizedTest
  @CsvSource({
    "true,20000000,20000000,1",
    "false,20000000,20000000,1",
    "true,20000000,22000000,1.10",
    "true,0,0,1"
  })
  void purchaseAmountsDistinguishInclusiveAndLegacyAddedTax(
      boolean enabled, String goods, String saved, String factor) {
    var order = DonNhapHang.builder().apDungThue(enabled).tongTien(n(saved)).build();
    assertEquals(0, n(factor).compareTo(VatPolicy.purchaseFactor(order, n(goods))));
  }

  @Test
  void mismatchedPurchaseHistoryIsRejectedRatherThanRepriced() {
    var order = DonNhapHang.builder().apDungThue(true).tongTien(n("23000000")).build();
    assertThrows(AppException.class, () -> VatPolicy.purchaseFactor(order, n("20000000")));
  }

  @ParameterizedTest
  @CsvSource({"false,CHUA_BAO_GOM", "true,CHUA_BAO_GOM", "false,DA_BAO_GOM", "true,DA_BAO_GOM"})
  void oldClientTaxSwitchCannotChangeTheEffectivePolicy(boolean enabled, String mode) {
    var json = new ObjectMapper();
    var request =
        json.readValue(
            "{\"thue\":{\"ap_dung\":" + enabled + ",\"che_do_gia\":\"" + mode + "\"}}",
            AdminSalesRequest.Preview.class);
    assertTrue(request.getThue().getApDung());
    assertEquals("DA_BAO_GOM", request.getThue().getCheDoGia());
    var serialized = json.readTree(json.writeValueAsString(request));
    assertTrue(serialized.path("thue").path("ap_dung").asBoolean());
    assertEquals("DA_BAO_GOM", serialized.path("thue").path("che_do_gia").asText());
  }

  @Test
  void absentOrNullTaxUsesTheFixedInclusivePolicy() {
    var json = new ObjectMapper();
    for (String input : new String[] {"{}", "{\"thue\":null}"}) {
      var request = json.readValue(input, AdminSalesRequest.Preview.class);
      assertTrue(request.getThue().getApDung());
      assertEquals("DA_BAO_GOM", request.getThue().getCheDoGia());
    }
  }

  @ParameterizedTest
  @CsvSource({"0", "5", "10"})
  void currentCatalogResponsesExposeEightEvenForExistingProducts(String oldRate) {
    var product = SanPham.builder().thueVat(n(oldRate)).build();
    var variant = PhienBanSanPham.builder().sanPham(product).giaBanLe(n("20000000")).build();
    assertEquals(
        0,
        n("8")
            .compareTo(Mappers.getMapper(AdminSalesMapper.class).toProduct(variant).getThueVat()));
    assertEquals(
        0,
        n("8")
            .compareTo(
                Mappers.getMapper(SanPhamMapper.class).toDetailResponse(product).getThueVat()));
    assertEquals(
        0, n("8").compareTo(Mappers.getMapper(ComboMapper.class).toDetail(product).getThueVat()));
    assertEquals(0, n(oldRate).compareTo(product.getThueVat()));
  }

  @Test
  void refundStillUsesTheMoneyActuallySavedOnAnOldTenPercentOrder() {
    var line =
        ChiTietDonHang.builder()
            .id(1L)
            .soLuong(1)
            .thanhTien(n("100000"))
            .tienChietKhau(BigDecimal.ZERO)
            .thanhToanDong(n("110000"))
            .laQuaTang(false)
            .build();
    var original = new ReturnMoneySnapshotService(null, new ObjectMapper()).original(line);
    assertEquals(0, n("10000").compareTo(original.vat()));
    assertEquals(0, n("110000").compareTo(original.afterVat()));
  }
}
