package com.example.dantruventu.Entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.*;

/** Nhật ký bất biến; các tên/mã được chụp tại thời điểm thao tác. */
@Entity
@Table(name = "lich_su_serial")
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LichSuSerial {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "serial_id", nullable = false, updatable = false)
  private SoSerialSanPham serial;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "don_nhap_hang_id", updatable = false)
  private DonNhapHang donNhapHang;

  @Column(name = "ma_don_nhap", length = 50, updatable = false)
  private String maDonNhap;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "phien_ban_id", nullable = false, updatable = false)
  private PhienBanSanPham phienBan;

  @Column(name = "ma_san_pham", nullable = false, length = 255, updatable = false)
  private String maSanPham;

  @Column(name = "ten_san_pham", nullable = false, length = 255, updatable = false)
  private String tenSanPham;

  @Column(name = "ten_phien_ban", nullable = false, length = 255, updatable = false)
  private String tenPhienBan;

  @Column(name = "hanh_dong", nullable = false, length = 20, updatable = false)
  private String hanhDong;

  @Column(name = "so_serial_cu", nullable = false, length = 100, updatable = false)
  private String soSerialCu;

  @Column(name = "so_serial_moi", length = 100, updatable = false)
  private String soSerialMoi;

  @Column(name = "trang_thai_cu", nullable = false, length = 50, updatable = false)
  private String trangThaiCu;

  @Column(name = "trang_thai_moi", nullable = false, length = 50, updatable = false)
  private String trangThaiMoi;

  @Column(name = "ly_do", nullable = false, length = 150, updatable = false)
  private String lyDo;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "nguoi_thuc_hien_id", nullable = false, updatable = false)
  private NguoiDung nguoiThucHien;

  @Column(name = "ten_nguoi_thuc_hien", nullable = false, length = 255, updatable = false)
  private String tenNguoiThucHien;

  @Column(
      name = "ngay_thuc_hien",
      nullable = false,
      columnDefinition = "DATETIME(6)",
      updatable = false)
  private LocalDateTime ngayThucHien;
}
