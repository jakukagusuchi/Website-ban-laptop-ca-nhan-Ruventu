package com.example.dantruventu.Services.warehouse;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

import com.example.dantruventu.Config.*;
import com.example.dantruventu.Controller.warehouse.*;
import com.example.dantruventu.DTO.Request.warehouse.AdminSerialMaintenanceRequest;
import com.example.dantruventu.DTO.Response.PaginationResponse;
import com.example.dantruventu.DTO.Response.warehouse.*;
import com.example.dantruventu.DTO.Response.warehouse.AdminSerialMaintenanceResponse.*;
import com.example.dantruventu.Enum.TrangThaiSerial;
import com.example.dantruventu.Error.*;
import com.example.dantruventu.Repository.NguoiDungRepository;
import com.example.dantruventu.Services.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.context.annotation.*;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockServletContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import tools.jackson.databind.ObjectMapper;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class SerialMaintenanceHttpTest {
  @Configuration
  @EnableWebMvc
  @org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
  @Import(SecurityConfig.class)
  static class Web {
    @Bean
    JwtService jwt() {
      return mock(JwtService.class);
    }

    @Bean
    NguoiDungRepository users() {
      return mock(NguoiDungRepository.class);
    }

    @Bean
    JwtAuthFilter filter(JwtService jwt, NguoiDungRepository users) {
      return new JwtAuthFilter(jwt, users);
    }

    @Bean
    JwtAuthenticationEntryPoint entry() {
      return new JwtAuthenticationEntryPoint(new ObjectMapper());
    }

    @Bean
    JwtAccessDeniedHandler denied() {
      return new JwtAccessDeniedHandler(new ObjectMapper());
    }

    @Bean
    GlobalExceptionHandler errors() {
      return new GlobalExceptionHandler();
    }

    @Bean
    SerialMaintenanceService maintenance() {
      return mock(SerialMaintenanceService.class);
    }

    @Bean
    AdminSerialService serials() {
      return mock(AdminSerialService.class);
    }

    @Bean
    AdminPurchaseOrderService purchases() {
      return mock(AdminPurchaseOrderService.class);
    }

    @Bean
    WarehouseOperations warehouse() {
      return mock(WarehouseOperations.class);
    }

    @Bean
    AdminSerialController serialController(
        AdminSerialService s, WarehouseOperations w, SerialMaintenanceService m) {
      return new AdminSerialController(s, w, m);
    }

    @Bean
    AdminPurchaseOrderController purchaseController(
        AdminPurchaseOrderService p, WarehouseOperations w, SerialMaintenanceService m) {
      return new AdminPurchaseOrderController(p, w, m);
    }
  }

  AnnotationConfigWebApplicationContext app;
  MockMvc mvc;
  SerialMaintenanceService maintenance;
  AdminSerialService serials;
  AdminPurchaseOrderService purchases;
  ObjectMapper json = new ObjectMapper();
  final String key = "bd290dbb-a803-4fdc-b0a1-3a214e12bd6d";
  final String renameBody =
      "{\"so_serial_hien_tai\":\"SN-OLD\",\"so_serial_moi\":\"SN-NEW\",\"ly_do\":\"Nhập nhầm mã\"}";
  final String cancelBody = "{\"so_serial_hien_tai\":\"SN-OLD\",\"ly_do\":\"Mã dư\"}";

  @BeforeAll
  void start() {
    app = new AnnotationConfigWebApplicationContext();
    app.setServletContext(new MockServletContext());
    app.getEnvironment()
        .getPropertySources()
        .addFirst(
            new org.springframework.core.env.MapPropertySource(
                "serial-test-offline",
                Map.of(
                    "jwt.secret",
                    "serial-test-only-not-a-real-secret",
                    "jwt.access-token-expiration",
                    "3600000",
                    "jwt.refresh-token-expiration",
                    "86400000",
                    "jwt.refresh-token-remember-expiration",
                    "172800000")));
    app.register(Web.class);
    app.refresh();
    mvc =
        MockMvcBuilders.webAppContextSetup(app)
            .apply(SecurityMockMvcConfigurers.springSecurity())
            .build();
    maintenance = app.getBean(SerialMaintenanceService.class);
    serials = app.getBean(AdminSerialService.class);
    purchases = app.getBean(AdminPurchaseOrderService.class);
  }

  @BeforeEach
  void resetMocks() {
    reset(maintenance, serials, purchases);
  }

  @AfterEach
  void clear() {
    SecurityContextHolder.clearContext();
  }

  @AfterAll
  void close() {
    app.close();
  }

  MockHttpServletRequestBuilder rename() {
    return patch("/api/v1/admin/serials/501")
        .contentType(MediaType.APPLICATION_JSON)
        .content(renameBody)
        .header("Idempotency-Key", key);
  }

  MockHttpServletRequestBuilder cancel() {
    return delete("/api/v1/admin/serials/501")
        .contentType(MediaType.APPLICATION_JSON)
        .content(cancelBody)
        .header("Idempotency-Key", key);
  }

  @Test
  void anonymousUsersCannotRenameOrCancel() throws Exception {
    assertEquals(401, mvc.perform(rename()).andReturn().getResponse().getStatus());
    assertEquals(401, mvc.perform(cancel()).andReturn().getResponse().getStatus());
    verifyNoInteractions(maintenance);
  }

  @ParameterizedTest
  @ValueSource(strings = {"USER", "NHAN_VIEN"})
  void nonAdminsCannotRenameCancelOrReadHistory(String role) throws Exception {
    assertEquals(
        403,
        mvc.perform(rename().with(user("other").roles(role)))
            .andReturn()
            .getResponse()
            .getStatus());
    assertEquals(
        403,
        mvc.perform(cancel().with(user("other").roles(role)))
            .andReturn()
            .getResponse()
            .getStatus());
    assertEquals(
        403,
        mvc.perform(
                get("/api/v1/admin/purchase-orders/7/serial-history")
                    .with(user("other").roles(role)))
            .andReturn()
            .getResponse()
            .getStatus());
    verifyNoInteractions(maintenance);
  }

  @Test
  void adminRenameAndCancelUseTheExpectedServiceAndPreserveIdentity() throws Exception {
    when(maintenance.rename(eq(501L), eq(key), any()))
        .thenReturn(new Mutation(501L, "SN-NEW", TrangThaiSerial.TRONG_KHO, null));
    when(maintenance.cancel(eq(501L), eq(key), any()))
        .thenReturn(new Mutation(501L, "SN-OLD", TrangThaiSerial.DA_HUY, null));
    var renamed =
        mvc.perform(rename().with(user("admin").roles("ADMIN"))).andReturn().getResponse();
    var cancelled =
        mvc.perform(cancel().with(user("admin").roles("ADMIN"))).andReturn().getResponse();
    assertEquals(200, renamed.getStatus());
    assertEquals(200, cancelled.getStatus());
    assertEquals(
        "SN-NEW",
        json.readTree(renamed.getContentAsString()).path("data").path("so_serial").asText());
    assertEquals(
        "DA_HUY",
        json.readTree(cancelled.getContentAsString()).path("data").path("trang_thai").asText());
    verify(maintenance).rename(eq(501L), eq(key), any(AdminSerialMaintenanceRequest.Rename.class));
    verify(maintenance).cancel(eq(501L), eq(key), any(AdminSerialMaintenanceRequest.Cancel.class));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "{}",
        "{\"so_serial_hien_tai\":\"SN-OLD\"}",
        "{\"so_serial_hien_tai\":\"SN-OLD\",\"ly_do\":\" \"}"
      })
  void cancellationRequiresTheCurrentSerialAndANonBlankReason(String body) throws Exception {
    assertEquals(
        400,
        mvc.perform(
                delete("/api/v1/admin/serials/501")
                    .with(user("admin").roles("ADMIN"))
                    .header("Idempotency-Key", key)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(body))
            .andReturn()
            .getResponse()
            .getStatus());
    verifyNoInteractions(maintenance);
  }

  @Test
  void renameRequiresANewCodeAndRejectsClientSuppliedActorFields() throws Exception {
    for (String body :
        List.of(
            cancelBody,
            renameBody.substring(0, renameBody.length() - 1) + ",\"nguoi_thuc_hien_id\":999}")) {
      assertEquals(
          400,
          mvc.perform(
                  patch("/api/v1/admin/serials/501")
                      .with(user("admin").roles("ADMIN"))
                      .header("Idempotency-Key", key)
                      .contentType(MediaType.APPLICATION_JSON)
                      .content(body))
              .andReturn()
              .getResponse()
              .getStatus());
    }
    verifyNoInteractions(maintenance);
  }

  @Test
  void idempotencyHeaderIsRequired() throws Exception {
    assertEquals(
        400,
        mvc.perform(
                patch("/api/v1/admin/serials/501")
                    .with(user("admin").roles("ADMIN"))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(renameBody))
            .andReturn()
            .getResponse()
            .getStatus());
    verifyNoInteractions(maintenance);
  }

  @Test
  void businessConflictRemains409RatherThanPretendingTheCodeWasRemoved() throws Exception {
    when(maintenance.cancel(anyLong(), anyString(), any()))
        .thenThrow(new AppException(ErrorCode.CONFLICT, "Serial đang đóng gói"));
    assertEquals(
        409,
        mvc.perform(cancel().with(user("admin").roles("ADMIN")))
            .andReturn()
            .getResponse()
            .getStatus());
  }

  @Test
  void historyIsScopedToTheRequestedPurchaseAndAcceptsFilters() throws Exception {
    when(maintenance.purchaseHistory(
            eq(7L), eq("OLD"), eq("HUY_MA"), eq(1L), any(), any(), eq(0), eq(20)))
        .thenReturn(
            new HistoryPage(
                List.of(),
                PaginationResponse.builder()
                    .page(0)
                    .limit(20)
                    .totalElements(0)
                    .totalPages(0)
                    .build()));
    var response =
        mvc.perform(
                get("/api/v1/admin/purchase-orders/7/serial-history")
                    .with(user("admin").roles("ADMIN"))
                    .param("keyword", "OLD")
                    .param("hanh_dong", "HUY_MA")
                    .param("nguoi_thuc_hien_id", "1")
                    .param("tu_ngay", "2026-12-01")
                    .param("den_ngay", "2026-12-25"))
            .andReturn()
            .getResponse();
    assertEquals(200, response.getStatus());
    assertTrue(json.readTree(response.getContentAsString()).path("data").path("items").isArray());
  }

  @Test
  void permissionFieldsAreFlatAndKeepTheLegacyProductFields() throws Exception {
    when(serials.getDetail(501L))
        .thenReturn(
            AdminSerialDetailResponse.builder()
                .id(501L)
                .soSerial("SN-OLD")
                .trangThai(TrangThaiSerial.TRONG_KHO)
                .tenSanPham("SSD")
                .build());
    when(maintenance.permissions(anyCollection()))
        .thenReturn(Map.of(501L, new Permissions(true, false, null, "Thiếu serial sau hủy")));
    var response =
        mvc.perform(get("/api/v1/admin/serials/501").with(user("admin").roles("ADMIN")))
            .andReturn()
            .getResponse();
    assertEquals(200, response.getStatus());
    var data = json.readTree(response.getContentAsString()).path("data");
    assertEquals("SSD", data.path("ten_san_pham").asText());
    assertTrue(data.path("co_the_sua").asBoolean());
    assertFalse(data.path("co_the_xoa").asBoolean());
    assertFalse(data.has("thaoTac"));
  }

  @Test
  void purchaseDetailsExposePerRowPermissionsWithoutRenamingSerialDaNhan() throws Exception {
    when(purchases.getDetail(7L))
        .thenReturn(
            AdminPurchaseOrderDetailResponse.builder()
                .id(7L)
                .serialDaNhan(
                    List.of(
                        AdminPurchaseOrderDetailResponse.ReceivedSerial.builder()
                            .id(501L)
                            .soSerial("SN-OLD")
                            .build()))
                .build());
    when(maintenance.permissions(anyCollection()))
        .thenReturn(Map.of(501L, new Permissions(false, false, "Đang đóng gói", "Đang đóng gói")));
    var response =
        mvc.perform(get("/api/v1/admin/purchase-orders/7").with(user("admin").roles("ADMIN")))
            .andReturn()
            .getResponse();
    assertEquals(200, response.getStatus());
    var row =
        json.readTree(response.getContentAsString()).path("data").path("serial_da_nhan").get(0);
    assertEquals("SN-OLD", row.path("so_serial").asText());
    assertFalse(row.path("co_the_sua").asBoolean());
    assertEquals("Đang đóng gói", row.path("ly_do_khong_the_xoa").asText());
  }
}
