package com.example.dantruventu.Repository.warehouse;

import com.example.dantruventu.Entity.LichSuSerial;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface LichSuSerialRepository
    extends JpaRepository<LichSuSerial, Long>, JpaSpecificationExecutor<LichSuSerial> {}
