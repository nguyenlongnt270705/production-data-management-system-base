package com.example.demo.excel;

import com.example.demo.exception.AppException;
import com.example.demo.exception.ErrorMessage;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

public final class ExcelUtils {

    private ExcelUtils() {
    }

    /**
     * Đọc sheet đầu (file export chỉ có 1 sheet). {@link RowHeader#colIndex()} là 1-based.
     */
    public static List<Map<String, String>> readFileExcel(MultipartFile file, List<RowHeader> headers) {
        try (InputStream in = file.getInputStream(); Workbook wb = WorkbookFactory.create(in)) {
            if (wb.getNumberOfSheets() == 0) {
                throw AppException.error(ErrorMessage.IMPORT_EXCEL_ERROR, "File không có sheet dữ liệu.");
            }
            Sheet sheet = wb.getSheetAt(0);
            DataFormatter formatter = new DataFormatter();
            List<Map<String, String>> fileData = new ArrayList<>();
            for (int r = 1; r <= sheet.getLastRowNum(); r++) {
                Row row = sheet.getRow(r);
                if (row == null) {
                    continue;
                }
                Map<String, String> rowData = new HashMap<>();
                for (RowHeader header : headers) {
                    rowData.put(header.key(), readString(row, header.colIndex(), formatter));
                }
                if (rowData.values().stream().anyMatch(StringUtils::hasText)) {
                    fileData.add(rowData);
                }
            }
            if (fileData.isEmpty()) {
                throw AppException.error(ErrorMessage.IMPORT_EXCEL_ERROR, "File không có dữ liệu.");
            }
            return fileData;
        } catch (AppException e) {
            throw e;
        } catch (Exception e) {
            throw AppException.error(ErrorMessage.IMPORT_EXCEL_ERROR, "Lỗi xử lý file: " + e.getMessage());
        }
    }

    /** {@code colIndex} 1-based như mẫu. */
    public static String readString(Row row, int colIndex) {
        return readString(row, colIndex, new DataFormatter());
    }

    private static String readString(Row row, int colIndex, DataFormatter formatter) {
        if (row == null || colIndex < 1) {
            return "";
        }
        Cell cell = row.getCell(colIndex - 1);
        if (cell == null) {
            return "";
        }
        String value = formatter.formatCellValue(cell);
        return value == null ? "" : value.trim();
    }

    public static byte[] buildExcelFile(String sheetName, List<RowHeader> headers, List<Map<String, String>> data) {
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet(sheetName);
            CellStyle headerStyle = createHeaderStyle(workbook);
            createHeaderRow(sheet, headerStyle, headers.stream().map(RowHeader::title).toList());

            CellStyle dataStyle = workbook.createCellStyle();
            dataStyle.setAlignment(HorizontalAlignment.LEFT);

            for (int i = 0; i < data.size(); i++) {
                Row row = sheet.createRow(i + 1);
                Map<String, String> rowData = data.get(i);
                for (int j = 0; j < headers.size(); j++) {
                    RowHeader header = headers.get(j);
                    Cell cell = row.createCell(j);
                    String value = rowData.getOrDefault(header.key(), "");
                    cell.setCellValue(value != null ? value : "");
                    cell.setCellStyle(dataStyle);
                }
            }

            IntStream.range(0, headers.size()).forEach(i -> {
                sheet.autoSizeColumn(i);
                sheet.setColumnWidth(i, Math.min(sheet.getColumnWidth(i) + 1200, 255 * 256));
            });

            workbook.write(out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to build Excel file", e);
        }
    }

    private static CellStyle createHeaderStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font bold = workbook.createFont();
        bold.setBold(true);
        style.setFont(bold);
        style.setAlignment(HorizontalAlignment.CENTER);
        return style;
    }

    private static void createHeaderRow(Sheet sheet, CellStyle style, List<String> headers) {
        Row headerRow = sheet.createRow(0);
        IntStream.range(0, headers.size()).forEach(i -> {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers.get(i));
            cell.setCellStyle(style);
        });
    }
}
