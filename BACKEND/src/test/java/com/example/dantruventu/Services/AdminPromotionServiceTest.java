package com.example.dantruventu.Services;

import static org.junit.jupiter.api.Assertions.*;

import com.example.dantruventu.DTO.Request.promotion.AdminPromotionCreateRequest;
import com.example.dantruventu.Entity.DanhMuc;
import com.example.dantruventu.Entity.KhuyenMai;
import com.example.dantruventu.Entity.ThuongHieu;
import com.example.dantruventu.Enum.DoiTuongKhuyenMai;
import com.example.dantruventu.Enum.LoaiChietKhau;
import com.example.dantruventu.Enum.PhuongThucKhuyenMai;
import com.example.dantruventu.Error.AppException;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@Transactional
class AdminPromotionServiceTest {
  @Autowired AdminPromotionService service;
  @Autowired EntityManager em;

  private AdminPromotionCreateRequest request() {
    var request = new AdminPromotionCreateRequest();
    request.setMaChuongTrinh(UUID.randomUUID().toString());
    request.setTenChuongTrinh("Giảm 10.000đ");
    request.setPhuongThucKhuyenMai(PhuongThucKhuyenMai.CHIET_KHAU);
    request.setDoiTuongKhuyenMai(DoiTuongKhuyenMai.TONG_DON);
    request.setGiaTriKhuyenMai(BigDecimal.valueOf(10000));
    request.setNgayBatDau(OffsetDateTime.now().withNano(0).minusDays(1));
    request.setNgayKetThuc(OffsetDateTime.now().withNano(0).plusDays(1));
    return request;
  }

  @ParameterizedTest
  @NullSource
  @ValueSource(ints = 5)
  void createsFixedDiscountWithAndWithoutUsageLimit(Integer limit) {
    var request = request();
    request.setSoLuongApDung(limit);
    Long id = service.createPromotion(request).getId();
    em.clear();
    var saved = em.find(KhuyenMai.class, id);
    assertEquals(LoaiChietKhau.SO_TIEN, saved.getLoaiChietKhau());
    assertEquals(0, saved.getGiaTriKhuyenMai().compareTo(request.getGiaTriKhuyenMai()));
    assertEquals(limit, saved.getSoLuongApDung());
    assertEquals(0, saved.getSoLuongMuaToiThieu());
    assertEquals(0, saved.getGiaTriHangToiThieu().signum());
  }

  @Autowired ObjectMapper mapper;

  @Test
  void savesCriteriaAcrossScopesAndProtectsUsedPromotions() {
    String key = UUID.randomUUID().toString();
    var brand = ThuongHieu.builder().tenThuongHieu(key).duongDanUrl(key).build();
    var category = DanhMuc.builder().tenDanhMuc(key).duongDanUrl(key).build();
    em.persist(brand);
    em.persist(category);
    var input =
        mapper.readValue(
            """
        {"loai_chiet_khau":"PHAN_TRAM","gia_tri_khuyen_mai":10,"muc_giam_toi_da":1500000,
        "so_luong_mua_toi_thieu":2,"gia_tri_hang_toi_thieu":20000000,
        "doi_tuong_khuyen_mai":"THUONG_HIEU","thuong_hieu_id":%d}
        """
                .formatted(brand.getId()),
            AdminPromotionCreateRequest.class);
    input.setMaChuongTrinh(key);
    input.setTenChuongTrinh(key);
    input.setPhuongThucKhuyenMai(PhuongThucKhuyenMai.CHIET_KHAU);
    input.setNgayBatDau(OffsetDateTime.now().withNano(0).minusDays(1));
    input.setNgayKetThuc(OffsetDateTime.now().withNano(0).plusDays(1));
    var response = service.createPromotion(input);
    Long id = response.getId();
    em.clear();
    for (Object result : java.util.List.of(response, service.getPromotionDetail(id))) {
      var json = mapper.valueToTree(result);
      assertEquals("PHAN_TRAM", json.path("loai_chiet_khau").asString());
      assertEquals(brand.getId().longValue(), json.path("thuong_hieu_id").asLong());
      assertEquals(1500000, json.path("muc_giam_toi_da").asInt());
      assertEquals(2, json.path("so_luong_mua_toi_thieu").asInt());
      assertEquals(20000000, json.path("gia_tri_hang_toi_thieu").asInt());
    }
    var next =
        mapper.readValue(
            """
        {"loai_chiet_khau":"PHAN_TRAM","danh_muc_id":%d,"doi_tuong_khuyen_mai":"DANH_MUC"}
        """
                .formatted(category.getId()),
            AdminPromotionCreateRequest.class);
    next.setTenChuongTrinh(key);
    next.setMaChuongTrinh(key);
    next.setPhuongThucKhuyenMai(input.getPhuongThucKhuyenMai());
    next.setGiaTriKhuyenMai(input.getGiaTriKhuyenMai());
    next.setNgayBatDau(input.getNgayBatDau());
    next.setNgayKetThuc(input.getNgayKetThuc());
    service.updatePromotion(id, next);
    em.clear();
    var saved = em.find(KhuyenMai.class, id);
    assertNull(saved.getThuongHieu());
    assertEquals(category.getId(), saved.getDanhMuc().getId());
    assertEquals(2, saved.getPhienBanCauHinh());
    saved.setSoLuongDaDung(1);
    em.flush();
    next.setTenChuongTrinh("Tên mới");
    service.updatePromotion(id, next);
    assertEquals(2, saved.getPhienBanCauHinh());
    assertThrows(AppException.class, () -> service.updatePromotion(id, input));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "{\"so_luong_mua_toi_thieu\":1.5}",
        "{\"so_luong_mua_toi_thieu\":-1}",
        "{\"gia_tri_hang_toi_thieu\":-1}",
        "{\"loai_chiet_khau\":\"PHAN_TRAM\",\"gia_tri_khuyen_mai\":101}",
        "{\"loai_chiet_khau\":\"PHAN_TRAM\",\"gia_tri_khuyen_mai\":0}",
        "{\"loai_chiet_khau\":\"PHAN_TRAM\",\"gia_tri_khuyen_mai\":10,\"muc_giam_toi_da\":0}",
        "{\"doi_tuong_khuyen_mai\":\"THUONG_HIEU\"}",
        "{\"doi_tuong_khuyen_mai\":\"DANH_MUC\",\"danh_muc_id\":999999999}",
        "{\"thuong_hieu_id\":1}"
      })
  void rejectsMalformedOffers(String json) {
    AdminPromotionCreateRequest input = mapper.readerForUpdating(request()).readValue(json);
    assertThrows(AppException.class, () -> service.createPromotion(input));
  }
}
