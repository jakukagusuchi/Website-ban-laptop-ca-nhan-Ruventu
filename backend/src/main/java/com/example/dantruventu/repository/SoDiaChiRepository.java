package com.example.dantruventu.repository;

import com.example.dantruventu.entity.SoDiaChi;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SoDiaChiRepository extends JpaRepository<SoDiaChi, Long> {

  List<SoDiaChi> findByNguoiDungId(Long nguoiDungId);

  Optional<SoDiaChi> findFirstByNguoiDungIdAndLaMacDinhTrue(Long nguoiDungId);

  Optional<SoDiaChi> findByNguoiDungIdAndLaMacDinhTrue(Long nguoiDungId);

  Optional<SoDiaChi> findByIdAndNguoiDungId(Long id, Long nguoiDungId);
}
