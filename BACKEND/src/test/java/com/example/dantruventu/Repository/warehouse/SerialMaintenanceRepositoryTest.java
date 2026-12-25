package com.example.dantruventu.Repository.warehouse;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.example.dantruventu.Services.warehouse.SerialMaintenancePolicy.Evidence;
import java.sql.ResultSet;
import java.util.List;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowCallbackHandler;

class SerialMaintenanceRepositoryTest {
  @ParameterizedTest
  @ValueSource(ints = {1, 3})
  void evidencePreservesLikeWildcardAndBindsSerialIds(int size) throws Exception {
    JdbcTemplate jdbc = mock(JdbcTemplate.class);
    ResultSet row = mock(ResultSet.class);
    List<Long> ids = List.of(41L, 42L, 43L).subList(0, size);
    when(row.getLong("id")).thenReturn(41L);
    when(row.getBoolean("used_device")).thenReturn(true);
    when(row.getBoolean("used_inventory")).thenReturn(true);
    doAnswer(
            invocation -> {
              String sql = invocation.getArgument(0);
              assertTrue(sql.contains("LIKE CONCAT('UC018 serial_id=', s.id, ' %')"));
              assertFalse(sql.contains("%%"));
              assertTrue(
                  sql.contains(
                      "WHERE s.id IN ("
                          + String.join(",", java.util.Collections.nCopies(size, "?"))
                          + ")"));
              assertArrayEquals(ids.toArray(), (Object[]) invocation.getRawArguments()[2]);
              RowCallbackHandler handler = invocation.getArgument(1);
              handler.processRow(row);
              return null;
            })
        .when(jdbc)
        .query(anyString(), any(RowCallbackHandler.class), any(Object[].class));

    var result = assertDoesNotThrow(() -> new SerialMaintenanceRepository(jdbc).evidence(ids));

    assertEquals(new Evidence(true, false, false, true), result.get(41L));
    verify(jdbc).query(anyString(), any(RowCallbackHandler.class), any(Object[].class));
  }
}
