package com.example.dantruventu.DTO.Response.promotion;

import com.example.dantruventu.Enum.LoaiChietKhau;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;

public record AdminPromotionCriteria(
    @JsonProperty("loai_chiet_khau") LoaiChietKhau loaiChietKhau,
    @JsonProperty("muc_giam_toi_da") BigDecimal mucGiamToiDa,
    @JsonProperty("gia_tri_hang_toi_thieu") BigDecimal giaTriHangToiThieu,
    @JsonProperty("so_luong_mua_toi_thieu") Integer soLuongMuaToiThieu,
    @JsonProperty("danh_muc_id") Long danhMucId,
    @JsonProperty("ten_danh_muc") String tenDanhMuc,
    @JsonProperty("thuong_hieu_id") Long thuongHieuId,
    @JsonProperty("ten_thuong_hieu") String tenThuongHieu,
    @JsonProperty("phien_ban_cau_hinh") Integer phienBanCauHinh) {}
