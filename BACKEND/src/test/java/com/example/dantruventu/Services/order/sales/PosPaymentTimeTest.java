package com.example.dantruventu.Services.order.sales;

import static org.junit.jupiter.api.Assertions.*;

import com.example.dantruventu.DTO.Request.order.AdminSalesRequest;
import jakarta.validation.Validation;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.Test;

class PosPaymentTimeTest {
  @Test
  void allowServerTimeForPosButRejectExplicitFuturePayments() {
    try (var factory = Validation.buildDefaultValidatorFactory()) {
      var validator = factory.getValidator();
      var payment = new AdminSalesRequest.Payment();
      payment.setPhuongThuc("TIEN_MAT");
      payment.setXacNhanDaNhanTien(true);
      assertTrue(validator.validate(payment).isEmpty());
      payment.setNgayThanhToan(OffsetDateTime.now().plusDays(1));
      assertFalse(validator.validate(payment).isEmpty());
    }
  }
}
