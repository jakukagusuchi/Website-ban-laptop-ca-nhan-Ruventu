package com.example.dantruventu.repository.order;

import com.example.dantruventu.entity.ChiTietKhuyenMai;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SalesPromotionDetailRepository extends JpaRepository<ChiTietKhuyenMai, Long> {

  List<ChiTietKhuyenMai> findByKhuyenMai_IdOrderByIdAsc(Long khuyenMaiId);
}
