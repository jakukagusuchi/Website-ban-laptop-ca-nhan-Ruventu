package com.example.dantruventu.service;

import com.example.dantruventu.dto.request.product.AdminProductCreateRequest;
import com.example.dantruventu.dto.request.product.ProductImageRequest;
import com.example.dantruventu.dto.request.product.ProductVariantCreateRequest;
import com.example.dantruventu.enums.LoaiSanPham;
import com.example.dantruventu.error.AppException;
import com.example.dantruventu.error.ErrorCode;
import com.example.dantruventu.repository.DanhMucRepository;
import com.example.dantruventu.repository.ThuongHieuRepository;
import jakarta.validation.Validator;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import tools.jackson.databind.node.BooleanNode;
import tools.jackson.databind.node.IntNode;

@Service
@RequiredArgsConstructor
public class ProductExcelImport {
  private static final String SHEET = "Sản phẩm";
  private static final int MAX_ROWS = 100;
  private static final int MAX_BYTES = 2 * 1024 * 1024;
  private static final List<String> HEADERS = List.of(
      "Mã sản phẩm", "Tên sản phẩm", "Slug danh mục", "Slug thương hiệu", "Giá bán",
      "Giá nhập", "Bảo hành (tháng)", "Quản lý serial (0/1)", "Mã vạch", "VAT (%)", "URL ảnh");

  private final DanhMucRepository categories;
  private final ThuongHieuRepository brands;
  private final AdminProductService products;
  private final Validator validator;

  @Transactional(readOnly = true)
  public byte[] template() throws IOException {
    try (var workbook = new XSSFWorkbook(); var output = new ByteArrayOutputStream()) {
      var sheet = workbook.createSheet(SHEET);
      writeRow(sheet, 0, HEADERS.toArray(String[]::new));
      sheet.createFreezePane(0, 1);
      var text = workbook.createCellStyle();
      text.setDataFormat(workbook.createDataFormat().getFormat("@"));
      for (int column = 0; column < HEADERS.size(); column++) {
        sheet.setColumnWidth(column, (column == 1 || column == 10 ? 40 : 24) * 256);
      }
      sheet.setDefaultColumnStyle(0, text);
      sheet.setDefaultColumnStyle(8, text);

      var categorySheet = workbook.createSheet("Danh mục");
      writeRow(categorySheet, 0, "Slug danh mục", "Tên danh mục");
      for (var category : categories.findAll(Sort.by("tenDanhMuc"))) {
        writeRow(categorySheet, categorySheet.getLastRowNum() + 1,
            category.getDuongDanUrl(), category.getTenDanhMuc());
      }

      var brandSheet = workbook.createSheet("Thương hiệu");
      writeRow(brandSheet, 0, "Slug thương hiệu", "Tên thương hiệu");
      for (var brand : brands.findAll(Sort.by("tenThuongHieu"))) {
        writeRow(brandSheet, brandSheet.getLastRowNum() + 1,
            brand.getDuongDanUrl(), brand.getTenThuongHieu());
      }
      for (var lookup : List.of(categorySheet, brandSheet)) {
        lookup.setColumnWidth(0, 36 * 256);
        lookup.setColumnWidth(1, 40 * 256);
        lookup.createFreezePane(0, 1);
      }
      workbook.write(output);
      return output.toByteArray();
    }
  }

  @Transactional
  public Map<String, Integer> importFile(MultipartFile file) {
    var filename = file.getOriginalFilename();
    if (file.isEmpty() || file.getSize() > MAX_BYTES || filename == null
        || !filename.toLowerCase(Locale.ROOT).endsWith(".xlsx")) {
      throw invalid("Chọn tệp .xlsx có dung lượng tối đa 2 MB.");
    }

    var categoryIds = categories.findAll().stream().collect(
        Collectors.toMap(category -> category.getDuongDanUrl(), category -> category.getId()));
    var brandIds = brands.findAll().stream().collect(
        Collectors.toMap(brand -> brand.getDuongDanUrl(), brand -> brand.getId()));
    var formatter = new DataFormatter(Locale.ROOT);

    try (var input = file.getInputStream(); var workbook = new XSSFWorkbook(input)) {
      var sheet = workbook.getSheet(SHEET);
      if (sheet == null || sheet.getRow(0) == null) throw invalid("Thiếu trang tính Sản phẩm.");
      for (int column = 0; column < HEADERS.size(); column++) {
        if (!HEADERS.get(column).equals(value(sheet.getRow(0), column, formatter))) {
          throw invalid("Tiêu đề cột không khớp. Hãy dùng tệp mẫu của Ruventu.");
        }
      }
      if (sheet.getLastRowNum() > MAX_ROWS) throw invalid("Mỗi tệp được nhập tối đa 100 dòng.");

      int created = 0;
      for (int index = 1; index <= sheet.getLastRowNum(); index++) {
        var row = sheet.getRow(index);
        if (row == null) continue;
        try {
          var values = new String[HEADERS.size()];
          boolean hasContent = false;
          for (int column = 0; column < values.length; column++) {
            values[column] = value(row, column, formatter);
            hasContent |= !values[column].isEmpty();
          }
          if (!hasContent) continue;

          var request = product(values, categoryIds, brandIds);
          var violations = validator.validate(request);
          if (!violations.isEmpty()) throw invalid(violations.iterator().next().getMessage());
          products.createProduct(request);
          created++;
        } catch (AppException exception) {
          if (exception.getErrorCode().getStatus().is5xxServerError()) throw exception;
          throw new AppException(exception.getErrorCode(),
              "Dòng " + (index + 1) + " – " + exception.getMessage());
        }
      }
      if (created == 0) throw invalid("Tệp chưa có dòng sản phẩm nào.");
      return Map.of("da_them", created);
    } catch (IOException | org.apache.poi.openxml4j.exceptions.NotOfficeXmlFileException
        | org.apache.poi.ooxml.POIXMLException exception) {
      throw invalid("Không đọc được tệp Excel. Hãy tải và dùng lại tệp mẫu.");
    }
  }

  private static AdminProductCreateRequest product(String[] row, Map<String, Long> categories,
      Map<String, Long> brands) {
    if (row[0].isEmpty() || row[0].length() > 50 || row[1].isEmpty() || row[1].length() > 255) {
      throw invalid("Nhập mã sản phẩm tối đa 50 và tên sản phẩm tối đa 255 ký tự.");
    }
    var category = categories.get(row[2]);
    if (category == null) throw invalid("Slug danh mục không tồn tại.");
    var brand = brands.get(row[3]);
    if (!row[3].isEmpty() && brand == null) throw invalid("Slug thương hiệu không tồn tại.");
    if (!row[7].equals("0") && !row[7].equals("1")) {
      throw invalid("Cột quản lý serial phải là 0 hoặc 1.");
    }
    if (!row[6].matches("[0-9]{1,9}")) throw invalid("Số tháng bảo hành phải là số nguyên không âm.");
    var variant = ProductVariantCreateRequest.builder()
        .tenPhienBan(row[1].length() <= 150 ? row[1] : "Mặc định")
        .maVach(row[8].isEmpty() ? null : row[8])
        .giaBanLe(number(row, 4)).giaNhap(number(row, 5)).trangThai((short) 1).build();
    variant.readSerialMode(BooleanNode.valueOf(row[7].equals("1")));
    var request = AdminProductCreateRequest.builder()
        .maSanPham(row[0]).tenSanPham(row[1]).danhMucId(category).thuongHieuId(brand)
        .loaiSanPham(LoaiSanPham.DON).trangThai((short) 1)
        .thueVat(row[9].isEmpty() ? BigDecimal.ZERO : number(row, 9))
        .anhSanPham(row[10].isEmpty() ? List.of() : List.of(ProductImageRequest.builder()
            .duongDanAnh(row[10]).laAnhChinh(true).build()))
        .danhSachPhienBan(List.of(variant)).build();
    request.readWarranty(IntNode.valueOf(Integer.parseInt(row[6])));
    return request;
  }

  private static BigDecimal number(String[] row, int column) {
    if (!row[column].matches("[0-9]{1,13}(\\.[0-9]{1,2})?")) {
      throw invalid("Cột " + HEADERS.get(column) + " phải là số không âm, tối đa hai chữ số thập phân.");
    }
    return new BigDecimal(row[column]);
  }

  private static String value(Row row, int column, DataFormatter formatter) {
    var cell = row.getCell(column);
    if (cell != null && cell.getCellType() == CellType.FORMULA) {
      throw invalid("Không dùng công thức trong cột " + HEADERS.get(column) + ".");
    }
    if (row.getRowNum() > 0 && cell != null && cell.getCellType() == CellType.NUMERIC
        && ((column >= 4 && column <= 7) || column == 9)) {
      if (DateUtil.isCellDateFormatted(cell)) {
        throw invalid("Cột " + HEADERS.get(column) + " phải có giá trị số.");
      }
      return BigDecimal.valueOf(cell.getNumericCellValue()).stripTrailingZeros().toPlainString();
    }
    return formatter.formatCellValue(cell).strip();
  }

  private static void writeRow(Sheet sheet, int index, String... values) {
    var row = sheet.createRow(index);
    for (int column = 0; column < values.length; column++) {
      row.createCell(column).setCellValue(values[column]);
    }
  }

  private static AppException invalid(String message) {
    return new AppException(ErrorCode.INVALID_DATA, message);
  }
}
