package com.example.dantruventu.Repository.warehouse;

import com.example.dantruventu.Services.warehouse.SerialMaintenancePolicy.Counts;
import com.example.dantruventu.Services.warehouse.SerialMaintenancePolicy.Evidence;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class SerialMaintenanceRepository {
  private final JdbcTemplate jdbc;

  public record Target(Long id, Long variantId, Long purchaseId) {}

  public Optional<Target> target(Long id) {
    return jdbc
        .query(
            "SELECT id, phien_ban_id, don_nhap_hang_id FROM so_serial_san_pham WHERE id = ?",
            (rs, row) ->
                new Target(
                    rs.getLong("id"),
                    rs.getLong("phien_ban_id"),
                    rs.getObject("don_nhap_hang_id") == null
                        ? null
                        : rs.getLong("don_nhap_hang_id")),
            id)
        .stream()
        .findFirst();
  }

  public boolean otherCodeExists(Long id, String code) {
    return jdbc.queryForObject(
            "SELECT COUNT(*) FROM so_serial_san_pham WHERE id <> ? AND LOWER(TRIM(so_serial)) = LOWER(?)",
            Long.class,
            id,
            code)
        > 0;
  }

  /** Cả hồ sơ đã hoàn tất cũng là bằng chứng đã phát sinh nghiệp vụ của thiết bị. */
  public Map<Long, Evidence> evidence(Collection<Long> ids) {
    if (ids.isEmpty()) return Map.of();
    String sql =
        """
        SELECT s.id,
          (EXISTS (SELECT 1 FROM thiet_bi_bao_hanh d WHERE d.so_serial_id = s.id)
           OR EXISTS (SELECT 1 FROM phieu_bao_hanh w WHERE w.so_serial_id = s.id)) AS used_device,
          (EXISTS (SELECT 1 FROM ncc_unit u WHERE u.initial_serial_id = s.id OR u.serial_id = s.id)
           OR EXISTS (SELECT 1 FROM ncc_event e WHERE e.old_serial_id = s.id OR e.new_serial_id = s.id)) AS used_supplier,
          EXISTS (SELECT 1 FROM rv_recall_item r WHERE r.serial_id = s.id) AS used_recall,
          EXISTS (
            SELECT 1 FROM phieu_kiem_kho p
            WHERE p.ly_do LIKE CONCAT('UC018 serial_id=', s.id, ' %%')
               OR CASE WHEN JSON_VALID(p.du_lieu_kiem_serial)
                       THEN JSON_CONTAINS(JSON_EXTRACT(p.du_lieu_kiem_serial, '$.he_thong'), JSON_OBJECT('id', s.id))
                       ELSE FALSE END
          ) AS used_inventory
        FROM so_serial_san_pham s WHERE s.id IN (%s)
        """
            .formatted(placeholders(ids.size()));
    Map<Long, Evidence> result = new HashMap<>();
    jdbc.query(
        sql,
        rs -> {
          result.put(
              rs.getLong("id"),
              new Evidence(
                  rs.getBoolean("used_device"),
                  rs.getBoolean("used_supplier"),
                  rs.getBoolean("used_recall"),
                  rs.getBoolean("used_inventory")));
        },
        ids.toArray());
    return result;
  }

  public Map<Long, Counts> counts(Collection<Long> variantIds) {
    if (variantIds.isEmpty()) return Map.of();
    String sql =
        """
        SELECT phien_ban_id, COUNT(*) AS physical_count,
          SUM(CASE WHEN trang_thai = 'TRONG_KHO' AND COALESCE(bi_thu_hoi, FALSE) = FALSE
                   THEN 1 ELSE 0 END) AS healthy_count
        FROM so_serial_san_pham
        WHERE phien_ban_id IN (%s) AND don_hang_id IS NULL
          AND trang_thai IN ('TRONG_KHO', 'LOI', 'GIU_CHO_BAO_HANH')
        GROUP BY phien_ban_id
        """
            .formatted(placeholders(variantIds.size()));
    Map<Long, Counts> result = new HashMap<>();
    jdbc.query(
        sql,
        rs -> {
          result.put(
              rs.getLong("phien_ban_id"),
              new Counts(rs.getLong("physical_count"), rs.getLong("healthy_count")));
        },
        variantIds.toArray());
    return result;
  }

  private static String placeholders(int size) {
    return String.join(",", Collections.nCopies(size, "?"));
  }
}
