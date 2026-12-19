package com.example.dantruventu.Services.pricing;

import com.example.dantruventu.Entity.ChiTietDonHang;
import com.example.dantruventu.Entity.DonNhapHang;
import com.example.dantruventu.Error.AppException;
import com.example.dantruventu.Error.ErrorCode;
import java.math.BigDecimal;
import java.math.RoundingMode;

/** Giá niêm yết và giá nhập mới là giá trọn gói. Không cộng VAT vào giá này. */
public final class VatPolicy {
  public static final BigDecimal RATE = new BigDecimal("8");
  public static final String INCLUDED = "DA_BAO_GOM";
  private static final BigDecimal FACTOR = new BigDecimal("1.08");
  private static final BigDecimal LEGACY_PURCHASE_FACTOR = new BigDecimal("1.10");

  private VatPolicy() {}

  public static BigDecimal beforeVat(BigDecimal gross, int scale) {
    return gross.divide(FACTOR, scale, RoundingMode.HALF_UP);
  }

  public static BigDecimal includedVat(BigDecimal gross, int scale) {
    return gross.setScale(scale, RoundingMode.HALF_UP).subtract(beforeVat(gross, scale));
  }

  /** Nhận biết đơn nhập cũ cộng riêng 10% từ tổng đã lưu, không áp giá mới lên lịch sử. */
  public static BigDecimal purchaseFactor(DonNhapHang order, BigDecimal goods) {
    if (goods == null || goods.signum() < 0 || order.getTongTien() == null) {
      throw invalidPurchase();
    }
    if (order.getTongTien().compareTo(goods.setScale(2, RoundingMode.HALF_UP)) == 0) {
      return BigDecimal.ONE;
    }
    if (Boolean.TRUE.equals(order.getApDungThue())
        && order
                .getTongTien()
                .compareTo(goods.multiply(LEGACY_PURCHASE_FACTOR).setScale(2, RoundingMode.HALF_UP))
            == 0) {
      return LEGACY_PURCHASE_FACTOR;
    }
    throw invalidPurchase();
  }

  /** Căn cứ giá đã lưu cho phép làm tròn một lần trên tổng dòng, không nới lỏng đối soát. */
  public static boolean validIncludedLine(ChiTietDonHang line) {
    if (line == null
        || line.getPhienBan() == null
        || line.getPhienBan().getId() == null
        || line.getSoLuong() == null
        || line.getSoLuong() <= 0
        || line.getDonGia() == null
        || line.getThanhTien() == null) return false;
    try {
      var saved = new tools.jackson.databind.ObjectMapper().readTree(line.getCauHinhDaBan());
      BigDecimal gross = new BigDecimal(saved.path("don_gia_da_gom_vat").asText());
      return saved.path("phien_ban_snapshot").asInt() == 1
          && saved.path("phien_ban_id").asLong() == line.getPhienBan().getId()
          && saved.path("so_luong").asInt() == line.getSoLuong()
          && saved.path("ap_dung_vat").asBoolean()
          && INCLUDED.equals(saved.path("che_do_gia").asText())
          && new BigDecimal(saved.path("thue_vat").asText()).compareTo(RATE) == 0
          && gross.signum() >= 0
          && beforeVat(gross, 0).compareTo(line.getDonGia()) == 0
          && beforeVat(gross.multiply(BigDecimal.valueOf(line.getSoLuong())), 0)
                  .compareTo(line.getThanhTien())
              == 0;
    } catch (Exception exception) {
      return false;
    }
  }

  private static AppException invalidPurchase() {
    return new AppException(ErrorCode.CONFLICT, "Tổng tiền đơn nhập không khớp giá đã lưu");
  }
}
