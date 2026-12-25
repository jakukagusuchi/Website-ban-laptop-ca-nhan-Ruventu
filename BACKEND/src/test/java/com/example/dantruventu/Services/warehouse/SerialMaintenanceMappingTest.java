package com.example.dantruventu.Services.warehouse;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.example.dantruventu.Entity.LichSuSerial;
import com.example.dantruventu.Entity.SoSerialSanPham;
import com.example.dantruventu.Repository.warehouse.*;
import jakarta.persistence.Entity;
import java.time.LocalDate;
import java.util.List;
import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.Query;

class SerialMaintenanceMappingTest {
  @Test
  void historyMappingFetchQueryAndRealHistoryPredicatesCompileWithoutConnectingToADatabase()
      throws Exception {
    var registry =
        new StandardServiceRegistryBuilder()
            .applySetting("hibernate.dialect", "org.hibernate.dialect.MySQLDialect")
            .applySetting("hibernate.boot.allow_jdbc_metadata_access", false)
            .applySetting("hibernate.hbm2ddl.auto", "none")
            .applySetting("jakarta.persistence.validation.mode", "none")
            .build();
    try {
      var metadata = new MetadataSources(registry);
      var scanner = new ClassPathScanningCandidateComponentProvider(false);
      scanner.addIncludeFilter(new AnnotationTypeFilter(Entity.class));
      var beans = scanner.findCandidateComponents("com.example.dantruventu.Entity");
      assertFalse(beans.isEmpty());
      for (var bean : beans) metadata.addAnnotatedClass(Class.forName(bean.getBeanClassName()));
      try (var factory = metadata.buildMetadata().buildSessionFactory();
          var session = factory.openSession()) {
        var source =
            SoSerialSanPhamRepository.class
                .getMethod("findMaintenanceByIds", java.util.Collection.class)
                .getAnnotation(Query.class)
                .value();
        assertDoesNotThrow(() -> session.createQuery(source, SoSerialSanPham.class));
        var purchases = mock(DonNhapHangRepository.class);
        var histories = mock(LichSuSerialRepository.class);
        when(purchases.existsById(7L)).thenReturn(true);
        when(histories.findAll(any(Specification.class), any(Pageable.class)))
            .thenAnswer(
                call -> {
                  Specification<LichSuSerial> spec = call.getArgument(0);
                  var cb = session.getCriteriaBuilder();
                  var criteria = cb.createQuery(LichSuSerial.class);
                  var root = criteria.from(LichSuSerial.class);
                  criteria.select(root).where(spec.toPredicate(root, criteria, cb));
                  assertDoesNotThrow(() -> session.createQuery(criteria));
                  return new PageImpl<LichSuSerial>(List.of());
                });
        var service =
            new SerialMaintenanceService(
                null, purchases, null, null, histories, null, null, session);
        var result =
            service.purchaseHistory(
                7L,
                "SN_%",
                "HUY_MA",
                1L,
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 25),
                0,
                20);
        assertTrue(result.items().isEmpty());
        verify(histories).findAll(any(Specification.class), any(Pageable.class));
      }
    } finally {
      StandardServiceRegistryBuilder.destroy(registry);
    }
  }
}
