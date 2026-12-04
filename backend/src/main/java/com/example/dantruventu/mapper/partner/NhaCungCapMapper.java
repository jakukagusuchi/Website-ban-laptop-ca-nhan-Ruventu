package com.example.dantruventu.mapper.partner;

import com.example.dantruventu.dto.request.partner.AdminSupplierCreateRequest;
import com.example.dantruventu.dto.request.partner.AdminSupplierUpdateRequest;
import com.example.dantruventu.dto.response.partner.AdminSupplierDetailResponse;
import com.example.dantruventu.dto.response.partner.AdminSupplierListItemResponse;
import com.example.dantruventu.dto.response.partner.AdminSupplierResponse;
import com.example.dantruventu.entity.DonNhapHang;
import com.example.dantruventu.entity.NhaCungCap;
import com.example.dantruventu.enums.TrangThaiCoBanEnum;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import org.mapstruct.*;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface NhaCungCapMapper {

  AdminSupplierListItemResponse toListItem(NhaCungCap entity);

  AdminSupplierResponse toResponse(NhaCungCap entity);

  @Mapping(target = "lichSuDonNhap", ignore = true)
  @Mapping(target = "pagination", ignore = true)
  AdminSupplierDetailResponse toDetail(NhaCungCap entity);

  AdminSupplierDetailResponse.PurchaseHistoryData toPurchaseHistory(
      DonNhapHang entity, @Context ZoneId timeZone);

  @Mapping(target = "id", ignore = true)
  @Mapping(target = "danhSachDonNhapHang", ignore = true)
  NhaCungCap toEntity(AdminSupplierCreateRequest request);

  @Mapping(target = "id", ignore = true)
  @Mapping(target = "maNhaCungCap", ignore = true)
  @Mapping(target = "danhSachDonNhapHang", ignore = true)
  void updateEntity(AdminSupplierUpdateRequest request, @MappingTarget NhaCungCap entity);

  default Short map(TrangThaiCoBanEnum value) {
    return value == null ? null : value.getValue();
  }

  default TrangThaiCoBanEnum map(Short value) {
    return value == null ? null : TrangThaiCoBanEnum.fromValue(value);
  }

  default OffsetDateTime map(LocalDateTime value, @Context ZoneId timeZone) {

    return value == null ? null : value.atZone(timeZone).toOffsetDateTime();
  }
}
