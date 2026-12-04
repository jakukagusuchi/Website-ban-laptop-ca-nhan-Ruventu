package com.example.dantruventu.repository.order;

import com.example.dantruventu.entity.LichSuXuLyDonHang;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LichSuXuLyDonHangRepository extends JpaRepository<LichSuXuLyDonHang, Long> {
  @EntityGraph(attributePaths = "nguoiThucHien")
  List<LichSuXuLyDonHang> findByDonHang_IdOrderByNgayThucHienAscIdAsc(Long orderId);
}
