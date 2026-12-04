package com.example.dantruventu.repository.promotion;

import com.example.dantruventu.entity.ChiTietKhuyenMai;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdminPromotionDetailRepository extends JpaRepository<ChiTietKhuyenMai, Long> {

  @EntityGraph(attributePaths = {"phienBan", "phienBan.sanPham"})
  List<ChiTietKhuyenMai> findByKhuyenMai_IdOrderByIdAsc(Long promotionId);
}
