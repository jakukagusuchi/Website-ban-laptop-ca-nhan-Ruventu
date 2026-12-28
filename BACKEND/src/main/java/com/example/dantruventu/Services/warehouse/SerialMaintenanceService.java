package com.example.dantruventu.Services.warehouse;

import com.example.dantruventu.DTO.Request.warehouse.AdminSerialMaintenanceRequest;
import com.example.dantruventu.DTO.Response.PaginationResponse;
import com.example.dantruventu.DTO.Response.warehouse.AdminSerialMaintenanceResponse.*;
import com.example.dantruventu.Entity.*;
import com.example.dantruventu.Enum.TrangThaiSerial;
import com.example.dantruventu.Error.AppException;
import com.example.dantruventu.Error.ErrorCode;
import com.example.dantruventu.Repository.warehouse.*;
import com.example.dantruventu.Services.order.sales.SalesContext;
import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.Predicate;
import java.time.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SerialMaintenanceService {
  private final SoSerialSanPhamRepository serials;
  private final DonNhapHangRepository purchases;
  private final TonKhoRepository stocks;
  private final SerialMaintenanceRepository maintenance;
  private final LichSuSerialRepository history;
  private final WarehouseSupport support;
  private final SalesContext context;
  private final EntityManager entityManager;

  @Value("${ruventu.inventory.time-zone:Asia/Ho_Chi_Minh}")
  private String timeZone = "Asia/Ho_Chi_Minh";

  @Transactional(isolation = Isolation.READ_COMMITTED)
  public Mutation rename(Long id, String key, AdminSerialMaintenanceRequest.Rename request) {
    validateId(id);
    validateRequest(request);
    code(request.getSoSerialMoi(), "so_serial_moi");
    var actor = context.actor();
    context.warehouse(context.defaultWarehouseId());
    return support.once(
        "SERIAL_RENAME",
        id,
        key,
        request,
        actor.getId(),
        Mutation.class,
        () -> mutate(id, request, actor, false));
  }

  @Transactional(isolation = Isolation.READ_COMMITTED)
  public Mutation cancel(Long id, String key, AdminSerialMaintenanceRequest.Cancel request) {
    validateId(id);
    validateRequest(request);
    var actor = context.actor();
    context.warehouse(context.defaultWarehouseId());
    return support.once(
        "SERIAL_CANCEL",
        id,
        key,
        request,
        actor.getId(),
        Mutation.class,
        () -> mutate(id, request, actor, true));
  }

  private record Locked(SoSerialSanPham serial, TonKho stock) {}

  /** Thứ tự cùng luồng nhập/thu hồi: đơn nhập -> phiên bản -> tồn -> serial. */
  private Locked lock(Long id) {
    var target = maintenance.target(id).orElseThrow(() -> notFound("Không tìm thấy serial"));
    if (target.purchaseId() != null) {
      var purchase =
          purchases
              .findByIdForUpdate(target.purchaseId())
              .orElseThrow(() -> notFound("Không tìm thấy đơn nhập của serial"));
      entityManager.refresh(purchase);
    }
    support.lockVariant(target.variantId());
    var rows = stocks.findForSerialUpdate(context.defaultWarehouseId(), target.variantId());
    if (rows.size() != 1) throw conflict("Cần đúng một bản ghi tồn kho để đối chiếu serial");
    var stock = rows.getFirst();
    entityManager.refresh(stock);
    WarehouseSupport.numbers(stock);
    var serial = serials.findByIdForUpdate(id).orElseThrow(() -> notFound("Không tìm thấy serial"));
    entityManager.refresh(serial);
    Long purchaseId = serial.getDonNhapHang() == null ? null : serial.getDonNhapHang().getId();
    if (!Objects.equals(target.variantId(), serial.getPhienBan().getId())
        || !Objects.equals(target.purchaseId(), purchaseId))
      throw conflict("Liên kết serial vừa thay đổi; vui lòng tải lại dữ liệu");
    return new Locked(serial, stock);
  }

  private Mutation mutate(
      Long id, AdminSerialMaintenanceRequest.Cancel request, NguoiDung actor, boolean cancel) {
    var locked = lock(id);
    var serial = locked.serial();
    String old = serial.getSoSerial();
    if (!Objects.equals(old.strip(), request.getSoSerialHienTai().strip()))
      throw conflict("Mã serial vừa được thay đổi; vui lòng tải lại trước khi thao tác");
    var evidence = maintenance.evidence(List.of(id)).get(id);
    if (evidence == null) throw conflict("Không đủ căn cứ kiểm tra lịch sử serial");
    String blocked = SerialMaintenancePolicy.commonReason(serial, evidence);
    if (blocked != null) throw conflict(blocked);
    if (cancel) {
      var counts =
          maintenance
              .counts(List.of(serial.getPhienBan().getId()))
              .get(serial.getPhienBan().getId());
      blocked = SerialMaintenancePolicy.cancelReason(locked.stock(), counts);
      if (blocked != null) throw conflict(blocked);
    }
    String next =
        cancel
            ? null
            : code(
                ((AdminSerialMaintenanceRequest.Rename) request).getSoSerialMoi(), "so_serial_moi");
    if (!cancel && old.equalsIgnoreCase(next))
      throw invalid("so_serial_moi", "Mã serial chưa thay đổi");
    if (!cancel && maintenance.otherCodeExists(id, next))
      throw conflict("Mã serial đã tồn tại, kể cả mã đã hủy");
    String sourceState = serial.getTrangThai().name();
    if (cancel) serial.setTrangThai(TrangThaiSerial.DA_HUY);
    else serial.setSoSerial(next);
    try {
      serials.saveAndFlush(serial);
    } catch (DataIntegrityViolationException exception) {
      throw conflict("Mã serial bị trùng hoặc vừa được giao dịch khác sử dụng");
    }
    var variant = serial.getPhienBan();
    var product = variant.getSanPham();
    var purchase = serial.getDonNhapHang();
    var now = LocalDateTime.now(ZoneId.of(timeZone));
    var audit =
        LichSuSerial.builder()
            .serial(serial)
            .donNhapHang(purchase)
            .maDonNhap(purchase == null ? null : purchase.getMaDonNhap())
            .phienBan(variant)
            .maSanPham(product.getMaSanPham())
            .tenSanPham(product.getTenSanPham())
            .tenPhienBan(variant.getTenPhienBan())
            .hanhDong(cancel ? "HUY_MA" : "SUA_MA")
            .soSerialCu(old)
            .soSerialMoi(next)
            .trangThaiCu(sourceState)
            .trangThaiMoi(serial.getTrangThai().name())
            .lyDo(request.getLyDo().strip())
            .nguoiThucHien(actor)
            .tenNguoiThucHien(actor.getHoTen())
            .ngayThucHien(now.withNano(now.getNano() / 1000 * 1000))
            .build();
    // Lỗi ghi nhật ký làm rollback cả serial và kết quả idempotency.
    audit = history.saveAndFlush(audit);
    return new Mutation(id, serial.getSoSerial(), serial.getTrangThai(), item(audit));
  }

  public Map<Long, Permissions> permissions(Collection<Long> ids) {
    if (ids.isEmpty()) return Map.of();
    var rows = serials.findMaintenanceByIds(ids);
    String warehouseReason = null;
    try {
      context.warehouse(context.defaultWarehouseId());
    } catch (AppException exception) {
      warehouseReason = exception.getMessage();
    }
    var evidence = maintenance.evidence(ids);
    var variantIds = rows.stream().map(s -> s.getPhienBan().getId()).distinct().toList();
    var counts = maintenance.counts(variantIds);
    Map<Long, List<TonKho>> stockCache = new HashMap<>();
    Map<Long, Permissions> result = new HashMap<>();
    for (var serial : rows) {
      var proof = evidence.get(serial.getId());
      String common =
          warehouseReason != null
              ? warehouseReason
              : proof == null
                  ? "Không đủ căn cứ kiểm tra lịch sử serial"
                  : SerialMaintenancePolicy.commonReason(serial, proof);
      String cancel = common;
      if (common == null) {
        var stockRows =
            stockCache.computeIfAbsent(
                serial.getPhienBan().getId(),
                variant ->
                    stocks.findByKhoHang_IdAndPhienBan_IdOrderByIdAsc(
                        context.defaultWarehouseId(), variant));
        if (stockRows.size() != 1) {
          common = "Cần đúng một bản ghi tồn kho để đối chiếu serial";
          cancel = common;
        } else {
          try {
            cancel =
                SerialMaintenancePolicy.cancelReason(
                    stockRows.getFirst(), counts.get(serial.getPhienBan().getId()));
          } catch (AppException exception) {
            common = exception.getMessage();
            cancel = common;
          }
        }
      }
      result.put(serial.getId(), new Permissions(common == null, cancel == null, common, cancel));
    }
    return result;
  }

  public HistoryPage purchaseHistory(
      Long id,
      String keyword,
      String action,
      Long actorId,
      LocalDate from,
      LocalDate to,
      int page,
      int limit) {
    validateId(id);
    if (!purchases.existsById(id)) throw notFound("Không tìm thấy đơn nhập hàng");
    return readHistory(id, null, keyword, action, actorId, from, to, page, limit);
  }

  public HistoryPage serialHistory(
      Long id,
      String keyword,
      String action,
      Long actorId,
      LocalDate from,
      LocalDate to,
      int page,
      int limit) {
    validateId(id);
    if (!serials.existsById(id)) throw notFound("Không tìm thấy serial");
    return readHistory(null, id, keyword, action, actorId, from, to, page, limit);
  }

  private HistoryPage readHistory(
      Long purchaseId,
      Long serialId,
      String keyword,
      String action,
      Long actorId,
      LocalDate from,
      LocalDate to,
      int page,
      int limit) {
    if (page < 0 || limit < 1 || limit > 100 || (long) page * limit > Integer.MAX_VALUE)
      throw invalid("page", "Phân trang không hợp lệ: page từ 0, limit từ 1 đến 100");
    if (actorId != null) validateId(actorId);
    if (from != null && to != null && from.isAfter(to))
      throw invalid("tu_ngay", "Ngày bắt đầu không được sau ngày kết thúc");
    String query = keyword == null ? null : keyword.strip();
    if (query != null && query.length() > 200) throw invalid("keyword", "Từ khóa tối đa 200 ký tự");
    String operation =
        action == null || action.isBlank() ? null : action.strip().toUpperCase(Locale.ROOT);
    if (operation != null && !Set.of("SUA_MA", "HUY_MA").contains(operation))
      throw invalid("hanh_dong", "Chỉ hỗ trợ SUA_MA hoặc HUY_MA");
    LocalDateTime until;
    try {
      until = to == null ? null : to.plusDays(1).atStartOfDay();
    } catch (DateTimeException exception) {
      throw invalid("den_ngay", "Ngày kết thúc không hợp lệ");
    }
    Specification<LichSuSerial> filter =
        (root, criteria, cb) -> {
          List<Predicate> predicates = new ArrayList<>();
          if (purchaseId != null)
            predicates.add(cb.equal(root.get("donNhapHang").get("id"), purchaseId));
          if (serialId != null) predicates.add(cb.equal(root.get("serial").get("id"), serialId));
          if (actorId != null)
            predicates.add(cb.equal(root.get("nguoiThucHien").get("id"), actorId));
          if (operation != null) predicates.add(cb.equal(root.get("hanhDong"), operation));
          if (from != null)
            predicates.add(cb.greaterThanOrEqualTo(root.get("ngayThucHien"), from.atStartOfDay()));
          if (until != null) predicates.add(cb.lessThan(root.get("ngayThucHien"), until));
          if (query != null && !query.isBlank()) {
            String pattern =
                "%"
                    + query
                        .toLowerCase(Locale.ROOT)
                        .replace("!", "!!")
                        .replace("%", "!%")
                        .replace("_", "!_")
                    + "%";
            predicates.add(
                cb.or(
                    cb.like(cb.lower(root.get("soSerialCu")), pattern, '!'),
                    cb.like(cb.lower(root.get("soSerialMoi")), pattern, '!')));
          }
          return cb.and(predicates.toArray(Predicate[]::new));
        };
    var result =
        history.findAll(
            filter,
            PageRequest.of(page, limit, Sort.by(Sort.Direction.DESC, "ngayThucHien", "id")));
    return new HistoryPage(
        result.getContent().stream().map(this::item).toList(),
        PaginationResponse.builder()
            .page(result.getNumber())
            .limit(result.getSize())
            .totalElements(result.getTotalElements())
            .totalPages(result.getTotalPages())
            .build());
  }

  private HistoryItem item(LichSuSerial row) {
    String text =
        "HUY_MA".equals(row.getHanhDong())
            ? "Hủy mã " + row.getSoSerialCu()
            : "Đổi mã " + row.getSoSerialCu() + " thành " + row.getSoSerialMoi();
    return new HistoryItem(
        row.getId(),
        row.getSerial().getId(),
        row.getDonNhapHang() == null ? null : row.getDonNhapHang().getId(),
        row.getMaDonNhap(),
        row.getPhienBan().getId(),
        row.getMaSanPham(),
        row.getTenSanPham(),
        row.getTenPhienBan(),
        row.getHanhDong(),
        text,
        row.getSoSerialCu(),
        row.getSoSerialMoi(),
        row.getTrangThaiCu(),
        row.getTrangThaiMoi(),
        row.getLyDo(),
        row.getNguoiThucHien().getId(),
        row.getTenNguoiThucHien(),
        row.getNgayThucHien().atZone(ZoneId.of(timeZone)).toOffsetDateTime());
  }

  private void validateRequest(AdminSerialMaintenanceRequest.Cancel request) {
    if (request == null) throw invalid("body", "Thiếu nội dung yêu cầu");
    code(request.getSoSerialHienTai(), "so_serial_hien_tai");
    String reason = request.getLyDo();
    if (reason == null
        || reason.isBlank()
        || reason.strip().length() > 150
        || reason.strip().codePoints().anyMatch(Character::isISOControl))
      throw invalid("ly_do", "Lý do bắt buộc, tối đa 150 ký tự và không chứa ký tự điều khiển");
  }

  private String code(String input, String field) {
    if (input == null
        || input.isBlank()
        || input.strip().length() > 100
        || input.strip().codePoints().anyMatch(Character::isISOControl))
      throw invalid(field, "Serial bắt buộc, tối đa 100 ký tự và không chứa ký tự điều khiển");
    return input.strip();
  }

  private void validateId(Long id) {
    if (id == null || id <= 0) throw invalid("id", "ID phải là số nguyên dương");
  }

  private AppException invalid(String field, String message) {
    return new AppException(ErrorCode.INVALID_DATA, field, "SERIAL_MAINTENANCE_INVALID", message);
  }

  private AppException conflict(String message) {
    return new AppException(ErrorCode.CONFLICT, message);
  }

  private AppException notFound(String message) {
    return new AppException(ErrorCode.NOT_FOUND, message);
  }
}
