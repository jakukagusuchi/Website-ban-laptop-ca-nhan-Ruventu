package com.example.dantruventu.Services;

import com.example.dantruventu.Config.SalesProperties;
import com.example.dantruventu.DTO.Request.promotion.AdminPromotionCreateRequest;
import com.example.dantruventu.DTO.Request.promotion.AdminPromotionStatusRequest;
import com.example.dantruventu.DTO.Response.PaginationResponse;
import com.example.dantruventu.DTO.Response.promotion.AdminPromotionCriteria;
import com.example.dantruventu.DTO.Response.promotion.AdminPromotionDeleteResponse;
import com.example.dantruventu.DTO.Response.promotion.AdminPromotionDetailLineResponse;
import com.example.dantruventu.DTO.Response.promotion.AdminPromotionDetailResponse;
import com.example.dantruventu.DTO.Response.promotion.AdminPromotionListItemResponse;
import com.example.dantruventu.DTO.Response.promotion.AdminPromotionListResponse;
import com.example.dantruventu.DTO.Response.promotion.AdminPromotionMutationDetailResponse;
import com.example.dantruventu.DTO.Response.promotion.AdminPromotionMutationResponse;
import com.example.dantruventu.DTO.Response.promotion.AdminPromotionStatusResponse;
import com.example.dantruventu.DTO.Response.promotion.AdminPromotionVariantItemResponse;
import com.example.dantruventu.DTO.Response.promotion.AdminPromotionVariantListResponse;
import com.example.dantruventu.Entity.ChiTietKhuyenMai;
import com.example.dantruventu.Entity.DanhMuc;
import com.example.dantruventu.Entity.KhuyenMai;
import com.example.dantruventu.Entity.PhienBanSanPham;
import com.example.dantruventu.Entity.ThuongHieu;
import com.example.dantruventu.Enum.DoiTuongKhuyenMai;
import com.example.dantruventu.Enum.LoaiApDungKhuyenMai;
import com.example.dantruventu.Enum.LoaiChietKhau;
import com.example.dantruventu.Enum.PhuongThucKhuyenMai;
import com.example.dantruventu.Enum.TrangThaiCoBanEnum;
import com.example.dantruventu.Error.AppException;
import com.example.dantruventu.Error.ErrorCode;
import com.example.dantruventu.Repository.DanhMucRepository;
import com.example.dantruventu.Repository.ThuongHieuRepository;
import com.example.dantruventu.Repository.product.PhienBanSanPhamRepository;
import com.example.dantruventu.Repository.promotion.AdminPromotionDetailRepository;
import com.example.dantruventu.Repository.promotion.AdminPromotionRepository;
import com.example.dantruventu.Specification.KhuyenMaiSpecification;
import com.example.dantruventu.Specification.PhienBanKhuyenMaiSpecification;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminPromotionService {

  private record PromotionLineSignature(
      Long variantId, LoaiApDungKhuyenMai applicationType, Integer quantity) {}

  private final AdminPromotionRepository adminPromotionRepository;
  private final AdminPromotionDetailRepository adminPromotionDetailRepository;
  private final PhienBanSanPhamRepository variantRepository;
  private final SalesProperties salesProperties;
  private final DanhMucRepository categories;
  private final ThuongHieuRepository brands;

  @Transactional
  public AdminPromotionMutationResponse createPromotion(AdminPromotionCreateRequest request) {

    String code =
        requireText(request.getMaChuongTrinh(), "Mã chương trình không được để trống")
            .toUpperCase(Locale.ROOT);
    String name = requireText(request.getTenChuongTrinh(), "Tên chương trình không được để trống");

    if (code.length() > 50) {
      throw invalid("Mã chương trình tối đa 50 ký tự");
    }
    if (name.length() > 150) {
      throw invalid("Tên chương trình tối đa 150 ký tự");
    }

    Integer usageLimit = request.getSoLuongApDung();
    if (usageLimit != null && usageLimit <= 0) {
      throw invalid("Số lượng áp dụng phải là số nguyên dương");
    }

    if (request.getNgayBatDau() == null || request.getNgayKetThuc() == null) {
      throw invalid("Ngày bắt đầu và ngày kết thúc không được để trống");
    }

    LocalDateTime start =
        request.getNgayBatDau().atZoneSameInstant(salesProperties.zone()).toLocalDateTime();
    LocalDateTime end =
        request.getNgayKetThuc().atZoneSameInstant(salesProperties.zone()).toLocalDateTime();

    if (!start.isBefore(end)) {
      throw invalid("Ngày bắt đầu phải trước ngày kết thúc");
    }

    List<AdminPromotionCreateRequest.PromotionLine> requestedLines = request.getChiTietKhuyenMai();

    var criteria = validateConfiguration(request, null);

    Map<Long, PhienBanSanPham> variants = loadActiveVariants(requestedLines);

    if (adminPromotionRepository.existsByMaChuongTrinhIgnoreCase(code)) {
      throw conflict("Mã chương trình đã tồn tại");
    }

    KhuyenMai promotion =
        KhuyenMai.builder()
            .maChuongTrinh(code)
            .tenChuongTrinh(name)
            .phuongThucKhuyenMai(request.getPhuongThucKhuyenMai())
            .doiTuongKhuyenMai(request.getDoiTuongKhuyenMai())
            .soLuongApDung(usageLimit)
            .soLuongDaDung(0)
            .giaTriKhuyenMai(request.getGiaTriKhuyenMai())
            .moTa(normalizeOptional(request.getMoTa()))
            .ngayBatDau(start)
            .ngayKetThuc(end)
            .trangThai(TrangThaiCoBanEnum.HOAT_DONG)
            .build();

    criteria.applyTo(promotion);
    promotion = savePromotion(promotion);

    List<ChiTietKhuyenMai> details = new ArrayList<>();
    for (AdminPromotionCreateRequest.PromotionLine line : requestedLines) {
      details.add(
          ChiTietKhuyenMai.builder()
              .khuyenMai(promotion)
              .phienBan(variants.get(line.getPhienBanId()))
              .loaiApDung(line.getLoaiApDung())
              .soLuong(line.getSoLuong())
              .build());
    }

    if (!details.isEmpty()) {
      details = adminPromotionDetailRepository.saveAllAndFlush(details);
    }

    return toMutationResponse(promotion, details);
  }

  @Transactional
  public AdminPromotionMutationResponse updatePromotion(
      Long id, AdminPromotionCreateRequest request) {

    validateId(id);

    KhuyenMai promotion =
        adminPromotionRepository
            .findByIdForUpdate(id)
            .orElseThrow(() -> notFound("Chương trình khuyến mại không tồn tại"));
    List<ChiTietKhuyenMai> existingDetails =
        adminPromotionDetailRepository.findByKhuyenMai_IdOrderByIdAsc(id);

    String code =
        requireText(request.getMaChuongTrinh(), "Mã chương trình không được để trống")
            .toUpperCase(Locale.ROOT);
    String name = requireText(request.getTenChuongTrinh(), "Tên chương trình không được để trống");

    if (code.length() > 50) {
      throw invalid("Mã chương trình tối đa 50 ký tự");
    }
    if (name.length() > 150) {
      throw invalid("Tên chương trình tối đa 150 ký tự");
    }

    Integer usageLimit = request.getSoLuongApDung();
    if (usageLimit != null && usageLimit <= 0) {
      throw invalid("Số lượng áp dụng phải là số nguyên dương");
    }

    if (request.getNgayBatDau() == null || request.getNgayKetThuc() == null) {
      throw invalid("Ngày bắt đầu và ngày kết thúc không được để trống");
    }

    LocalDateTime start =
        request.getNgayBatDau().atZoneSameInstant(salesProperties.zone()).toLocalDateTime();
    LocalDateTime end =
        request.getNgayKetThuc().atZoneSameInstant(salesProperties.zone()).toLocalDateTime();

    if (!start.isBefore(end)) {
      throw invalid("Ngày bắt đầu phải trước ngày kết thúc");
    }

    List<AdminPromotionCreateRequest.PromotionLine> requestedLines = request.getChiTietKhuyenMai();
    var criteria = validateConfiguration(request, promotion);

    int used = promotion.getSoLuongDaDung() == null ? 0 : promotion.getSoLuongDaDung();
    if (used < 0) {
      throw conflict("Số lượt khuyến mại đã dùng không hợp lệ");
    }
    if (usageLimit != null && usageLimit < used) {
      throw conflict("Số lượng áp dụng mới không được thấp hơn số lượng đã dùng");
    }

    if (adminPromotionRepository.existsByMaChuongTrinhIgnoreCaseAndIdNot(code, id)) {
      throw conflict("Mã chương trình đã tồn tại");
    }

    boolean changed =
        !criteria.matches(promotion)
            || configurationChanged(
                promotion, existingDetails, code, start, request, requestedLines);
    if (used > 0 && changed) {
      throw conflict(
          "Khuyến mại đã được sử dụng, không thể sửa mã, giá trị " + "hoặc điều kiện áp dụng");
    }

    Map<Long, PhienBanSanPham> variants = loadActiveVariants(requestedLines);

    if (changed) {
      promotion.setPhienBanCauHinh(promotion.getPhienBanCauHinh() + 1);
    }
    promotion.setMaChuongTrinh(code);
    promotion.setTenChuongTrinh(name);
    promotion.setPhuongThucKhuyenMai(request.getPhuongThucKhuyenMai());
    promotion.setDoiTuongKhuyenMai(request.getDoiTuongKhuyenMai());
    promotion.setSoLuongApDung(usageLimit);
    promotion.setGiaTriKhuyenMai(request.getGiaTriKhuyenMai());
    promotion.setMoTa(normalizeOptional(request.getMoTa()));
    promotion.setNgayBatDau(start);
    promotion.setNgayKetThuc(end);

    criteria.applyTo(promotion);
    promotion = savePromotion(promotion);

    List<ChiTietKhuyenMai> responseDetails = existingDetails;
    if (used == 0 && changed) {
      if (!existingDetails.isEmpty()) {
        adminPromotionDetailRepository.deleteAll(existingDetails);
        adminPromotionDetailRepository.flush();
      }

      responseDetails = new ArrayList<>();
      for (AdminPromotionCreateRequest.PromotionLine line : requestedLines) {
        responseDetails.add(
            ChiTietKhuyenMai.builder()
                .khuyenMai(promotion)
                .phienBan(variants.get(line.getPhienBanId()))
                .loaiApDung(line.getLoaiApDung())
                .soLuong(line.getSoLuong())
                .build());
      }

      if (!responseDetails.isEmpty()) {
        responseDetails = adminPromotionDetailRepository.saveAllAndFlush(responseDetails);
      }
    }

    return toMutationResponse(promotion, responseDetails);
  }

  @Transactional
  public AdminPromotionStatusResponse updatePromotionStatus(
      Long id, AdminPromotionStatusRequest request) {

    validateId(id);
    Integer requestedStatus = request.getTrangThai();
    if (requestedStatus == null) {
      throw invalid("Trạng thái khuyến mại không được để trống");
    }
    if (requestedStatus != 0 && requestedStatus != 1) {
      throw invalid("Trạng thái khuyến mại chỉ nhận 0 hoặc 1");
    }

    KhuyenMai promotion =
        adminPromotionRepository
            .findByIdForUpdate(id)
            .orElseThrow(() -> notFound("Chương trình khuyến mại không tồn tại"));
    TrangThaiCoBanEnum targetStatus =
        requestedStatus == 1 ? TrangThaiCoBanEnum.HOAT_DONG : TrangThaiCoBanEnum.NGUNG_HOAT_DONG;

    if (promotion.getTrangThai() == targetStatus) {
      return toStatusResponse(promotion);
    }

    if (targetStatus == TrangThaiCoBanEnum.HOAT_DONG) {
      LocalDateTime now = LocalDateTime.now(salesProperties.zone());
      int used = promotion.getSoLuongDaDung() == null ? 0 : promotion.getSoLuongDaDung();

      if (now.isAfter(promotion.getNgayKetThuc())) {
        throw conflict("Không thể khôi phục khuyến mại đã hết hạn");
      }
      if (promotion.getSoLuongApDung() != null && used >= promotion.getSoLuongApDung()) {
        throw conflict("Không thể khôi phục khuyến mại đã hết lượt");
      }
    }

    promotion.setTrangThai(targetStatus);
    promotion = adminPromotionRepository.saveAndFlush(promotion);
    return toStatusResponse(promotion);
  }

  @Transactional
  public AdminPromotionDeleteResponse deletePromotion(Long id) {
    validateId(id);

    KhuyenMai promotion =
        adminPromotionRepository
            .findByIdForUpdate(id)
            .orElseThrow(() -> notFound("Chương trình khuyến mại không tồn tại"));
    int used = promotion.getSoLuongDaDung() == null ? 0 : promotion.getSoLuongDaDung();

    if (used != 0) {
      throw conflict("Chương trình đã được sử dụng, không thể xóa");
    }

    AdminPromotionDeleteResponse response =
        AdminPromotionDeleteResponse.builder()
            .id(promotion.getId())
            .maChuongTrinh(promotion.getMaChuongTrinh())
            .build();

    List<ChiTietKhuyenMai> details =
        adminPromotionDetailRepository.findByKhuyenMai_IdOrderByIdAsc(id);
    if (!details.isEmpty()) {
      adminPromotionDetailRepository.deleteAll(details);
      adminPromotionDetailRepository.flush();
    }

    adminPromotionRepository.delete(promotion);
    adminPromotionRepository.flush();
    return response;
  }

  public AdminPromotionDetailResponse getPromotionDetail(Long id) {
    validateId(id);

    KhuyenMai promotion =
        adminPromotionRepository
            .findById(id)
            .orElseThrow(() -> notFound("Chương trình khuyến mại không tồn tại"));
    List<ChiTietKhuyenMai> details =
        adminPromotionDetailRepository.findByKhuyenMai_IdOrderByIdAsc(id);

    return toDetailResponse(promotion, details);
  }

  public AdminPromotionVariantListResponse getVariants(String keyword, int page, int limit) {

    validatePagination(page, limit);

    String normalizedKeyword = normalizeOptional(keyword);
    if (normalizedKeyword != null && normalizedKeyword.length() > 200) {
      throw invalid("Từ khóa tìm kiếm tối đa 200 ký tự");
    }

    var result =
        variantRepository.findAll(
            PhienBanKhuyenMaiSpecification.activeVariants(normalizedKeyword),
            PageRequest.of(page, limit, Sort.by(Sort.Direction.ASC, "id")));

    return AdminPromotionVariantListResponse.builder()
        .items(
            result.getContent().stream()
                .map(
                    variant ->
                        AdminPromotionVariantItemResponse.builder()
                            .id(variant.getId())
                            .sanPhamId(variant.getSanPham().getId())
                            .danhMucId(
                                variant.getSanPham().getDanhMuc() == null
                                    ? null
                                    : variant.getSanPham().getDanhMuc().getId())
                            .thuongHieuId(
                                variant.getSanPham().getThuongHieu() == null
                                    ? null
                                    : variant.getSanPham().getThuongHieu().getId())
                            .maSanPham(variant.getSanPham().getMaSanPham())
                            .tenSanPham(variant.getSanPham().getTenSanPham())
                            .tenPhienBan(variant.getTenPhienBan())
                            .maVach(variant.getMaVach())
                            .giaBanLe(variant.getGiaBanLe())
                            .build())
                .toList())
        .pagination(
            PaginationResponse.builder()
                .page(result.getNumber())
                .limit(result.getSize())
                .totalElements(result.getTotalElements())
                .totalPages(result.getTotalPages())
                .build())
        .build();
  }

  public AdminPromotionListResponse getPromotions(
      String keyword, String promotionMethod, Integer status, int page, int limit) {

    validatePagination(page, limit);

    String normalizedKeyword = normalizeOptional(keyword);
    if (normalizedKeyword != null && normalizedKeyword.length() > 200) {
      throw invalid("Từ khóa tìm kiếm tối đa 200 ký tự");
    }

    PhuongThucKhuyenMai parsedMethod = parsePromotionMethod(promotionMethod);
    TrangThaiCoBanEnum parsedStatus = parseStatus(status);

    Page<KhuyenMai> result =
        adminPromotionRepository.findAll(
            KhuyenMaiSpecification.build(normalizedKeyword, parsedMethod, parsedStatus),
            PageRequest.of(page, limit, Sort.by(Sort.Direction.DESC, "id")));

    LocalDateTime now = LocalDateTime.now(salesProperties.zone());

    return AdminPromotionListResponse.builder()
        .items(result.getContent().stream().map(item -> toListItem(item, now)).toList())
        .pagination(
            PaginationResponse.builder()
                .page(result.getNumber())
                .limit(result.getSize())
                .totalElements(result.getTotalElements())
                .totalPages(result.getTotalPages())
                .build())
        .build();
  }

  private KhuyenMai savePromotion(KhuyenMai promotion) {
    try {
      return adminPromotionRepository.saveAndFlush(promotion);
    } catch (DataIntegrityViolationException exception) {
      if (exception.getMostSpecificCause() instanceof java.sql.SQLException sql
          && sql.getErrorCode() == 1062) {
        throw conflict("Mã chương trình đã tồn tại");
      }
      throw exception;
    }
  }

  private record Criteria(
      LoaiChietKhau kind,
      BigDecimal cap,
      BigDecimal minimum,
      int quantity,
      DanhMuc category,
      ThuongHieu brand) {
    void applyTo(KhuyenMai promotion) {
      promotion.setLoaiChietKhau(kind);
      promotion.setMucGiamToiDa(cap);
      promotion.setGiaTriHangToiThieu(minimum);
      promotion.setSoLuongMuaToiThieu(quantity);
      promotion.setDanhMuc(category);
      promotion.setThuongHieu(brand);
    }

    boolean matches(KhuyenMai promotion) {
      return kind == promotion.getLoaiChietKhau()
          && sameMoney(cap, promotion.getMucGiamToiDa())
          && sameMoney(minimum, promotion.getGiaTriHangToiThieu())
          && Objects.equals(quantity, promotion.getSoLuongMuaToiThieu())
          && Objects.equals(
              category == null ? null : category.getId(),
              promotion.getDanhMuc() == null ? null : promotion.getDanhMuc().getId())
          && Objects.equals(
              brand == null ? null : brand.getId(),
              promotion.getThuongHieu() == null ? null : promotion.getThuongHieu().getId());
    }
  }

  private Criteria validateConfiguration(AdminPromotionCreateRequest request, KhuyenMai current) {
    var method = request.getPhuongThucKhuyenMai();
    var target = request.getDoiTuongKhuyenMai();
    var discountValue = request.getGiaTriKhuyenMai();
    var lines = request.getChiTietKhuyenMai();
    var kind = request.getLoaiChietKhau();
    var cap = request.getMucGiamToiDa();
    var minimum = request.getGiaTriHangToiThieu();
    var minUnits = request.getSoLuongMuaToiThieu();
    boolean discount = method == PhuongThucKhuyenMai.CHIET_KHAU;
    // Các client cũ chỉ gửi số tiền. Khi sửa, giữ nguyên cấu hình đã lưu.
    if (discount && kind == null) {
      kind = current == null ? LoaiChietKhau.SO_TIEN : current.getLoaiChietKhau();
      if (kind == null) throw invalid("Vui lòng chọn loại chiết khấu");
      if (current != null && cap == null) cap = current.getMucGiamToiDa();
    }
    if (minimum == null)
      minimum = current == null ? BigDecimal.ZERO : current.getGiaTriHangToiThieu();
    int quantity;
    try {
      quantity =
          minUnits == null
              ? (current == null ? 0 : current.getSoLuongMuaToiThieu())
              : minUnits.intValueExact();
    } catch (ArithmeticException ex) {
      throw invalid("Số lượng mua tối thiểu phải là số nguyên hợp lệ");
    }
    if (quantity < 0 || minimum.signum() < 0) throw invalid("Ngưỡng mua tối thiểu không được âm");
    if (!discount && kind != null) throw invalid("Quà tặng không nhận loại chiết khấu");
    if (kind == LoaiChietKhau.PHAN_TRAM
        && discountValue != null
        && discountValue.compareTo(BigDecimal.valueOf(100)) > 0)
      throw invalid("Tỷ lệ giảm không được vượt quá 100%");
    if (cap != null && (kind != LoaiChietKhau.PHAN_TRAM || cap.signum() <= 0))
      throw invalid("Mức giảm tối đa phải dương và chỉ dùng cho chiết khấu phần trăm");
    if ((target == DoiTuongKhuyenMai.DANH_MUC) != (request.getDanhMucId() != null)
        || (target == DoiTuongKhuyenMai.THUONG_HIEU) != (request.getThuongHieuId() != null))
      throw invalid("Danh mục hoặc thương hiệu không khớp với phạm vi áp dụng");
    var category =
        request.getDanhMucId() == null
            ? null
            : categories
                .findById(request.getDanhMucId())
                .filter(c -> c.getTrangThai() == TrangThaiCoBanEnum.HOAT_DONG)
                .orElseThrow(() -> invalid("Danh mục không tồn tại hoặc đã ngừng hoạt động"));
    var brand =
        request.getThuongHieuId() == null
            ? null
            : brands
                .findById(request.getThuongHieuId())
                .filter(b -> b.getTrangThai() == TrangThaiCoBanEnum.HOAT_DONG)
                .orElseThrow(() -> invalid("Thương hiệu không tồn tại hoặc đã ngừng hoạt động"));
    validateLines(method, target, discountValue, lines);
    return new Criteria(kind, cap, minimum, quantity, category, brand);
  }

  private void validateLines(
      PhuongThucKhuyenMai method,
      DoiTuongKhuyenMai target,
      BigDecimal discountValue,
      List<AdminPromotionCreateRequest.PromotionLine> lines) {

    if (method == null) {
      throw invalid("Phương thức khuyến mại không được để trống");
    }
    if (target == null) {
      throw invalid("Đối tượng khuyến mại không được để trống");
    }
    if (lines == null) {
      throw invalid("Chi tiết khuyến mại không được để trống");
    }
    if (lines.size() > 1000) {
      throw invalid("Tối đa 1000 dòng chi tiết khuyến mại");
    }

    Set<Long> variantIds = new LinkedHashSet<>();
    boolean hasPurchase = false;
    boolean hasGift = false;

    for (AdminPromotionCreateRequest.PromotionLine line : lines) {
      if (line == null) {
        throw invalid("Chi tiết khuyến mại không hợp lệ");
      }
      if (line.getPhienBanId() == null || line.getPhienBanId() <= 0) {
        throw invalid("Phiên bản sản phẩm không hợp lệ");
      }
      if (line.getLoaiApDung() == null) {
        throw invalid("Loại áp dụng không được để trống");
      }
      if (line.getSoLuong() == null || line.getSoLuong() <= 0) {
        throw invalid("Số lượng chi tiết phải là số nguyên dương");
      }
      if (!variantIds.add(line.getPhienBanId())) {
        throw invalid("Phiên bản không được lặp trong chi tiết khuyến mại");
      }

      hasPurchase |= line.getLoaiApDung() == LoaiApDungKhuyenMai.SAN_PHAM_MUA;
      hasGift |= line.getLoaiApDung() == LoaiApDungKhuyenMai.SAN_PHAM_TANG;
    }

    if (method == PhuongThucKhuyenMai.CHIET_KHAU) {
      if (discountValue == null || discountValue.signum() <= 0) {
        throw invalid("Khuyến mại chiết khấu yêu cầu giá trị dương");
      }

      if (target == DoiTuongKhuyenMai.TONG_DON
          || target == DoiTuongKhuyenMai.DANH_MUC
          || target == DoiTuongKhuyenMai.THUONG_HIEU) {
        if (!lines.isEmpty()) {
          throw invalid("Phạm vi này không nhận chi tiết phiên bản");
        }
        return;
      }

      if (target == DoiTuongKhuyenMai.TUNG_SAN_PHAM) {
        if (lines.isEmpty()) {
          throw invalid("Phải chọn ít nhất một phiên bản được giảm giá");
        }
        if (hasGift) {
          throw invalid("Khuyến mại giảm giá chỉ nhận loại SAN_PHAM_MUA");
        }
        return;
      }

      throw invalid("Đối tượng khuyến mại chưa được hỗ trợ");
    }

    if (method == PhuongThucKhuyenMai.TANG_SAN_PHAM) {
      if (target != DoiTuongKhuyenMai.TUNG_SAN_PHAM) {
        throw invalid("Khuyến mại tặng sản phẩm chỉ hỗ trợ TUNG_SAN_PHAM");
      }
      if (discountValue != null) {
        throw invalid("Khuyến mại tặng sản phẩm phải để gia_tri_khuyen_mai là null");
      }
      if (!hasPurchase || !hasGift) {
        throw invalid("Khuyến mại tặng sản phẩm cần cả SAN_PHAM_MUA và SAN_PHAM_TANG");
      }
      return;
    }

    throw invalid("Phương thức khuyến mại chưa được hỗ trợ");
  }

  private boolean configurationChanged(
      KhuyenMai promotion,
      List<ChiTietKhuyenMai> existingDetails,
      String requestedCode,
      LocalDateTime requestedStart,
      AdminPromotionCreateRequest request,
      List<AdminPromotionCreateRequest.PromotionLine> requestedLines) {

    if (!promotion.getMaChuongTrinh().equals(requestedCode)
        || promotion.getPhuongThucKhuyenMai() != request.getPhuongThucKhuyenMai()
        || promotion.getDoiTuongKhuyenMai() != request.getDoiTuongKhuyenMai()
        || !sameMoney(promotion.getGiaTriKhuyenMai(), request.getGiaTriKhuyenMai())
        || !promotion.getNgayBatDau().equals(requestedStart)
        || existingDetails.size() != requestedLines.size()) {
      return true;
    }

    Set<PromotionLineSignature> existingSignatures = new LinkedHashSet<>();
    for (ChiTietKhuyenMai detail : existingDetails) {
      existingSignatures.add(
          new PromotionLineSignature(
              detail.getPhienBan().getId(), detail.getLoaiApDung(), detail.getSoLuong()));
    }

    Set<PromotionLineSignature> requestedSignatures = new LinkedHashSet<>();
    for (AdminPromotionCreateRequest.PromotionLine line : requestedLines) {
      requestedSignatures.add(
          new PromotionLineSignature(
              line.getPhienBanId(), line.getLoaiApDung(), line.getSoLuong()));
    }

    return existingSignatures.size() != existingDetails.size()
        || requestedSignatures.size() != requestedLines.size()
        || !existingSignatures.equals(requestedSignatures);
  }

  private static boolean sameMoney(BigDecimal first, BigDecimal second) {
    if (first == null || second == null) {
      return first == null && second == null;
    }
    return first.compareTo(second) == 0;
  }

  private Map<Long, PhienBanSanPham> loadActiveVariants(
      List<AdminPromotionCreateRequest.PromotionLine> lines) {

    Set<Long> requestedIds = new LinkedHashSet<>();
    for (AdminPromotionCreateRequest.PromotionLine line : lines) {
      requestedIds.add(line.getPhienBanId());
    }

    if (requestedIds.isEmpty()) {
      return Map.of();
    }

    Map<Long, PhienBanSanPham> variants = new LinkedHashMap<>();
    for (PhienBanSanPham variant : variantRepository.findAllById(requestedIds)) {
      variants.put(variant.getId(), variant);
    }

    for (Long variantId : requestedIds) {
      PhienBanSanPham variant = variants.get(variantId);
      if (variant == null) {
        throw notFound("Phiên bản sản phẩm không tồn tại: " + variantId);
      }
      if (variant.getTrangThai() != TrangThaiCoBanEnum.HOAT_DONG
          || variant.getSanPham().getTrangThai() != TrangThaiCoBanEnum.HOAT_DONG) {
        throw conflict("Sản phẩm hoặc phiên bản đã ngừng hoạt động: " + variantId);
      }
    }

    return variants;
  }

  private AdminPromotionCriteria criteriaResponse(KhuyenMai promotion) {
    var category = promotion.getDanhMuc();
    var brand = promotion.getThuongHieu();
    return new AdminPromotionCriteria(
        promotion.getLoaiChietKhau(),
        promotion.getMucGiamToiDa(),
        promotion.getGiaTriHangToiThieu(),
        promotion.getSoLuongMuaToiThieu(),
        category == null ? null : category.getId(),
        category == null ? null : category.getTenDanhMuc(),
        brand == null ? null : brand.getId(),
        brand == null ? null : brand.getTenThuongHieu(),
        promotion.getPhienBanCauHinh());
  }

  private AdminPromotionMutationResponse toMutationResponse(
      KhuyenMai promotion, List<ChiTietKhuyenMai> details) {

    int used = promotion.getSoLuongDaDung() == null ? 0 : promotion.getSoLuongDaDung();
    Integer remaining =
        promotion.getSoLuongApDung() == null
            ? null
            : Math.max(0, promotion.getSoLuongApDung() - used);
    LocalDateTime now = LocalDateTime.now(salesProperties.zone());

    return AdminPromotionMutationResponse.builder()
        .id(promotion.getId())
        .maChuongTrinh(promotion.getMaChuongTrinh())
        .tenChuongTrinh(promotion.getTenChuongTrinh())
        .phuongThucKhuyenMai(promotion.getPhuongThucKhuyenMai())
        .doiTuongKhuyenMai(promotion.getDoiTuongKhuyenMai())
        .criteria(criteriaResponse(promotion))
        .soLuongApDung(promotion.getSoLuongApDung())
        .soLuongDaDung(used)
        .soLuongConLai(remaining)
        .giaTriKhuyenMai(promotion.getGiaTriKhuyenMai())
        .moTa(promotion.getMoTa())
        .ngayBatDau(toOffsetDateTime(promotion.getNgayBatDau()))
        .ngayKetThuc(toOffsetDateTime(promotion.getNgayKetThuc()))
        .trangThai(promotion.getTrangThai().getValue())
        .trangThaiHienThi(displayStatus(promotion, now, used))
        .chiTietKhuyenMai(
            details.stream()
                .map(
                    detail ->
                        AdminPromotionMutationDetailResponse.builder()
                            .id(detail.getId())
                            .phienBanId(detail.getPhienBan().getId())
                            .loaiApDung(detail.getLoaiApDung())
                            .soLuong(detail.getSoLuong())
                            .build())
                .toList())
        .build();
  }

  private AdminPromotionDetailResponse toDetailResponse(
      KhuyenMai promotion, List<ChiTietKhuyenMai> details) {

    int used = promotion.getSoLuongDaDung() == null ? 0 : promotion.getSoLuongDaDung();
    Integer remaining =
        promotion.getSoLuongApDung() == null
            ? null
            : Math.max(0, promotion.getSoLuongApDung() - used);
    LocalDateTime now = LocalDateTime.now(salesProperties.zone());
    long remainingSeconds =
        now.isBefore(promotion.getNgayKetThuc())
            ? Math.max(0, Duration.between(now, promotion.getNgayKetThuc()).getSeconds())
            : 0;

    return AdminPromotionDetailResponse.builder()
        .id(promotion.getId())
        .maChuongTrinh(promotion.getMaChuongTrinh())
        .tenChuongTrinh(promotion.getTenChuongTrinh())
        .phuongThucKhuyenMai(promotion.getPhuongThucKhuyenMai())
        .doiTuongKhuyenMai(promotion.getDoiTuongKhuyenMai())
        .criteria(criteriaResponse(promotion))
        .soLuongApDung(promotion.getSoLuongApDung())
        .soLuongDaDung(used)
        .soLuongConLai(remaining)
        .giaTriKhuyenMai(promotion.getGiaTriKhuyenMai())
        .moTa(promotion.getMoTa())
        .ngayBatDau(toOffsetDateTime(promotion.getNgayBatDau()))
        .ngayKetThuc(toOffsetDateTime(promotion.getNgayKetThuc()))
        .thoiGianConLaiGiay(remainingSeconds)
        .trangThai(promotion.getTrangThai().getValue())
        .trangThaiHienThi(displayStatus(promotion, now, used))
        .chiTietKhuyenMai(
            details.stream()
                .map(
                    detail ->
                        AdminPromotionDetailLineResponse.builder()
                            .id(detail.getId())
                            .phienBanId(detail.getPhienBan().getId())
                            .maSanPham(detail.getPhienBan().getSanPham().getMaSanPham())
                            .tenSanPham(detail.getPhienBan().getSanPham().getTenSanPham())
                            .tenPhienBan(detail.getPhienBan().getTenPhienBan())
                            .loaiApDung(detail.getLoaiApDung())
                            .soLuong(detail.getSoLuong())
                            .build())
                .toList())
        .build();
  }

  private AdminPromotionStatusResponse toStatusResponse(KhuyenMai promotion) {
    int used = promotion.getSoLuongDaDung() == null ? 0 : promotion.getSoLuongDaDung();
    LocalDateTime now = LocalDateTime.now(salesProperties.zone());

    return AdminPromotionStatusResponse.builder()
        .id(promotion.getId())
        .maChuongTrinh(promotion.getMaChuongTrinh())
        .trangThai(promotion.getTrangThai().getValue())
        .trangThaiHienThi(displayStatus(promotion, now, used))
        .build();
  }

  private AdminPromotionListItemResponse toListItem(KhuyenMai promotion, LocalDateTime now) {

    int used = promotion.getSoLuongDaDung() == null ? 0 : promotion.getSoLuongDaDung();
    Integer remaining =
        promotion.getSoLuongApDung() == null
            ? null
            : Math.max(0, promotion.getSoLuongApDung() - used);

    return AdminPromotionListItemResponse.builder()
        .giaTriKhuyenMai(promotion.getGiaTriKhuyenMai())
        .id(promotion.getId())
        .maChuongTrinh(promotion.getMaChuongTrinh())
        .tenChuongTrinh(promotion.getTenChuongTrinh())
        .phuongThucKhuyenMai(promotion.getPhuongThucKhuyenMai())
        .doiTuongKhuyenMai(promotion.getDoiTuongKhuyenMai())
        .criteria(criteriaResponse(promotion))
        .soLuongApDung(promotion.getSoLuongApDung())
        .soLuongDaDung(used)
        .soLuongConLai(remaining)
        .ngayBatDau(toOffsetDateTime(promotion.getNgayBatDau()))
        .ngayKetThuc(toOffsetDateTime(promotion.getNgayKetThuc()))
        .trangThai(promotion.getTrangThai().getValue())
        .trangThaiHienThi(displayStatus(promotion, now, used))
        .build();
  }

  private String displayStatus(KhuyenMai promotion, LocalDateTime now, int used) {
    if (promotion.getTrangThai() == TrangThaiCoBanEnum.NGUNG_HOAT_DONG) {
      return "TAM_DUNG";
    }

    if (now.isBefore(promotion.getNgayBatDau())) {
      return "CHUA_BAT_DAU";
    }

    if (now.isAfter(promotion.getNgayKetThuc())) {
      return "HET_HAN";
    }

    if (promotion.getSoLuongApDung() != null && used >= promotion.getSoLuongApDung()) {
      return "HET_LUOT";
    }

    return "DANG_AP_DUNG";
  }

  private OffsetDateTime toOffsetDateTime(LocalDateTime value) {
    return value == null ? null : value.atZone(salesProperties.zone()).toOffsetDateTime();
  }

  private PhuongThucKhuyenMai parsePromotionMethod(String value) {
    String normalized = normalizeOptional(value);
    if (normalized == null) {
      return null;
    }

    try {
      return PhuongThucKhuyenMai.valueOf(normalized.toUpperCase(Locale.ROOT));
    } catch (IllegalArgumentException exception) {
      throw invalid("Phương thức khuyến mại không hợp lệ");
    }
  }

  private TrangThaiCoBanEnum parseStatus(Integer value) {
    if (value == null) {
      return null;
    }

    if (value == 1) {
      return TrangThaiCoBanEnum.HOAT_DONG;
    }

    if (value == 0) {
      return TrangThaiCoBanEnum.NGUNG_HOAT_DONG;
    }

    throw invalid("Trạng thái khuyến mại chỉ nhận 0 hoặc 1");
  }

  private void validatePagination(int page, int limit) {
    if (page < 0 || limit < 1 || limit > 100) {
      throw invalid("Phân trang không hợp lệ: page từ 0, limit từ 1 đến 100");
    }
  }

  private void validateId(Long id) {
    if (id == null || id <= 0) {
      throw invalid("ID khuyến mại phải là số nguyên dương");
    }
  }

  private String normalizeOptional(String value) {
    if (value == null) {
      return null;
    }

    String normalized = value.trim();
    return normalized.isEmpty() ? null : normalized;
  }

  private String requireText(String value, String message) {
    String normalized = normalizeOptional(value);
    if (normalized == null) {
      throw invalid(message);
    }
    return normalized;
  }

  private AppException invalid(String message) {
    return new AppException(ErrorCode.INVALID_DATA, message);
  }

  private AppException notFound(String message) {
    return new AppException(ErrorCode.NOT_FOUND, message);
  }

  private AppException conflict(String message) {
    return new AppException(ErrorCode.CONFLICT, message);
  }
}
