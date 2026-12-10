package com.example.demo.service;

import com.example.demo.dto.ExportCandidateDTO;
import com.example.demo.entity.ProductionSession;
import com.example.demo.entity.SessionHour;
import com.example.demo.enums.ApprovalStatus;
import com.example.demo.enums.ProductionLine;
import com.example.demo.enums.ProductionStage;
import com.example.demo.enums.Shift;
import com.example.demo.exception.AppException;
import com.example.demo.exception.ErrorMessage;
import com.example.demo.repository.ApprovalRequestRepository;
import com.example.demo.repository.ProductionSessionRepository;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.PrintSetup;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.ss.util.CellReference;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Xuất file "Theo dõi tiến độ SX" (theo mẫu Excel của nhà máy) từ 3 phiếu của 3 line cùng ngày, cùng ca.
 * <p>
 * Mỗi dòng dữ liệu = 1 công đoạn (cột SL đã chọn) của 1 line; 12 khung giờ x (SL/h, Lỗi);
 * Tổng, Tổng lỗi, % lỗi = Tổng lỗi / Tổng, % hoàn thành = Tổng / KH ngày (công thức Excel, mẫu số 0 → 0).
 */
@Service
@RequiredArgsConstructor
public class ProgressExportService {

    private static final Set<ProductionLine> REQUIRED_LINES = EnumSet.allOf(ProductionLine.class);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FILE_DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final List<String> DAY_SLOTS = List.of("07:30–08:30", "08:30–09:30", "09:30–10:30",
            "10:30–11:30", "11:30–12:30", "12:30–13:30", "13:30–14:30", "14:30–15:30", "15:30–16:30",
            "16:30–17:30", "17:30–18:30", "18:30–19:30");
    private static final List<String> NIGHT_SLOTS = List.of("19:30–20:30", "20:30–21:30", "21:30–22:30",
            "22:30–23:30", "23:30–00:30", "00:30–01:30", "01:30–02:30", "02:30–03:30", "03:30–04:30",
            "04:30–05:30", "05:30–06:30", "06:30–07:30");

    // Cột theo mẫu (0-based): A..F thông tin, G.. 12 cặp giờ, AE Tổng, AF % lỗi, AG Tổng lỗi, AH KH ngày, AI Ghi chú, AJ % HT.
    private static final int COL_HOUR = 6;
    private static final int SLOT_COUNT = 12;
    private static final int COL_TOTAL = COL_HOUR + SLOT_COUNT * 2; // AE
    private static final int COL_DEFECT_RATE = COL_TOTAL + 1;       // AF
    private static final int COL_DEFECT_TOTAL = COL_TOTAL + 2;      // AG
    private static final int COL_DAILY_PLAN = COL_TOTAL + 3;        // AH
    private static final int COL_NOTE = COL_TOTAL + 4;              // AI
    private static final int COL_DONE_RATE = COL_TOTAL + 5;         // AJ
    private static final int FIRST_DATA_ROW = 7;

    private final ProductionSessionRepository productionSessionRepository;
    private final ApprovalRequestRepository approvalRequestRepository;

    public record ExportFile(String fileName, byte[] content) {
    }

    /** Phiếu của ngày + ca (tối đa 1 phiếu / line) để chọn trong popup xuất file. */
    @Transactional(readOnly = true)
    public List<ExportCandidateDTO> candidates(LocalDate productionDate, Shift shift) {
        return productionSessionRepository.findAllByProductionDateAndShift(productionDate, shift).stream()
                .sorted(Comparator.comparing(ProductionSession::getLineCode))
                .map(s -> new ExportCandidateDTO(s.getId(), s.getLineCode(), s.getLineName(), s.getProductName(),
                        s.getOrderCode(), s.getStatus(), hasPendingEdit(s)))
                .toList();
    }

    /**
     * Bắt buộc đúng 3 phiếu của đủ 3 line, cùng ngày + ca, không phiếu nào còn yêu cầu sửa chờ duyệt
     * (data entry duyệt xong cả 3 mới xuất).
     */
    @Transactional(readOnly = true)
    public ExportFile export(List<Long> sessionIds) {
        Set<Long> ids = new LinkedHashSet<>(sessionIds);
        List<ProductionSession> sessions = ids.stream()
                .map(id -> productionSessionRepository.findWithHoursById(id)
                        .orElseThrow(() -> AppException.error(ErrorMessage.PRODUCTION_SESSION_NOT_FOUND)))
                .toList();
        Set<ProductionLine> lines = sessions.stream().map(ProductionSession::getLineCode).collect(Collectors.toSet());
        boolean sameSlot = sessions.stream()
                .map(s -> s.getProductionDate() + ":" + s.getShift())
                .distinct().count() == 1;
        if (sessions.size() != REQUIRED_LINES.size() || !lines.equals(REQUIRED_LINES) || !sameSlot) {
            throw AppException.error(ErrorMessage.PRODUCTION_SESSION_EXPORT_INVALID);
        }
        if (sessions.stream().anyMatch(this::hasPendingEdit)) {
            throw AppException.error(ErrorMessage.PRODUCTION_SESSION_EXPORT_PENDING);
        }

        ProductionSession first = sessions.get(0);
        String shiftLabel = first.getShift() == Shift.NIGHT ? "Ca đêm" : "Ca ngày";
        String fileName = "Theo dõi tiến độ SX " + first.getProductionDate().format(FILE_DATE) + " - " + shiftLabel
                + ".xlsx";
        return new ExportFile(fileName, build(sessions, first.getProductionDate(), first.getShift(), shiftLabel));
    }

    private boolean hasPendingEdit(ProductionSession s) {
        return approvalRequestRepository.existsByLineCodeAndProductionDateAndShiftAndStatus(
                s.getLineCode(), s.getProductionDate(), s.getShift(), ApprovalStatus.PENDING);
    }

    /** 1 công đoạn (cột SL) của 1 phiếu. */
    private record StageRow(ProductionStage stage, int col, Integer dailyPlan) {
    }

    private static List<StageRow> stageRows(ProductionSession s) {
        List<StageRow> rows = new ArrayList<>();
        ProductionStage[] stages = {s.getStage1(), s.getStage2(), s.getStage3()};
        Integer[] plans = {s.getDailyPlan1(), s.getDailyPlan2(), s.getDailyPlan3()};
        for (int i = 0; i < 3; i++) {
            if (stages[i] != null) {
                rows.add(new StageRow(stages[i], i + 1, plans[i]));
            }
        }
        rows.sort(Comparator.comparing(StageRow::stage));
        return rows;
    }

    private byte[] build(List<ProductionSession> sessions, LocalDate date, Shift shift, String shiftLabel) {
        // Line theo thứ tự quy trình: công đoạn sớm nhất đứng trước (BOT/TOP → ... → PKG).
        Function<ProductionSession, ProductionStage> firstStage = s -> stageRows(s).stream()
                .map(StageRow::stage).min(Comparator.naturalOrder()).orElse(ProductionStage.TEST);
        List<ProductionSession> ordered = sessions.stream()
                .sorted(Comparator.comparing(firstStage).thenComparing(ProductionSession::getLineCode))
                .toList();

        try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Styles st = new Styles(wb);
            Sheet sheet = wb.createSheet(date.format(FILE_DATE) + " - " + (shift == Shift.NIGHT ? "Ca dem" : "Ca ngay"));
            sheet.setDisplayGridlines(false);
            sheet.setZoom(80);
            sheet.getPrintSetup().setLandscape(true);
            sheet.getPrintSetup().setPaperSize(PrintSetup.A3_PAPERSIZE);
            sheet.setFitToPage(true);
            sheet.getPrintSetup().setFitWidth((short) 1);
            sheet.getPrintSetup().setFitHeight((short) 0);
            setWidths(sheet);

            // Tiêu đề (hàng 1-2)
            row(sheet, 0, 31.5f);
            row(sheet, 1, 19.5f);
            merge(sheet, 0, 1, 0, 1, "VNPT Technology", st.brand);
            merge(sheet, 0, 0, 2, 5, "BẢNG THEO DÕI TIẾN ĐỘ SX", st.title);
            merge(sheet, 1, 1, 2, 5, "Nhà máy sản xuất điện tử   |   Báo cáo ngày: " + date.format(DATE), st.subtitle);

            // Thông tin chung (hàng 3-4)
            row(sheet, 2, 27.75f);
            row(sheet, 3, 21.75f);
            String[] infoLabels = {"Bộ phận", "Sản Phẩm", "Kế hoạch", "Lệnh sx", "Ngày bắt đầu", "Ca"};
            String[] infoValues = {"SX", joinDistinct(ordered, ProductionSession::getProductName), "",
                    joinDistinct(ordered, ProductionSession::getOrderCode), date.format(DATE), shiftLabel};
            for (int c = 0; c < infoLabels.length; c++) {
                set(sheet, 2, c, infoLabels[c], st.header);
                set(sheet, 3, c, infoValues[c], st.cellCenter);
            }

            // Header bảng (hàng 5-7)
            row(sheet, 4, 30.75f);
            row(sheet, 5, 19.5f);
            row(sheet, 6, 28.5f);
            merge(sheet, 4, 4, 0, 5, "", st.header);
            merge(sheet, 4, 4, COL_HOUR, COL_TOTAL - 1, "Sản lượng theo giờ - " + date.format(DATE) + " - " + shiftLabel,
                    st.header);
            merge(sheet, 4, 6, COL_TOTAL, COL_TOTAL, "Tổng", st.header);
            merge(sheet, 4, 6, COL_DEFECT_RATE, COL_DEFECT_RATE, "Tỷ lệ lỗi =< 1%", st.header);
            merge(sheet, 4, 6, COL_DEFECT_TOTAL, COL_DEFECT_TOTAL, "Tổng Lỗi", st.header);
            merge(sheet, 4, 6, COL_DAILY_PLAN, COL_DAILY_PLAN, "Kế hoạch ngày", st.header);
            merge(sheet, 4, 6, COL_NOTE, COL_NOTE, "Ghi chú", st.header);
            merge(sheet, 4, 6, COL_DONE_RATE, COL_DONE_RATE, "% Hoàn thành", st.header);
            String[] rowLabels = {"Ngày bắt đầu lệnh", "Kế hoạch tổng lệnh", "Workorder", "Sản phẩm", "Ngày báo cáo",
                    "Công đoạn"};
            for (int c = 0; c < rowLabels.length; c++) {
                merge(sheet, 5, 6, c, c, rowLabels[c], st.header);
            }
            List<String> slots = shift == Shift.NIGHT ? NIGHT_SLOTS : DAY_SLOTS;
            for (int i = 0; i < SLOT_COUNT; i++) {
                int col = COL_HOUR + i * 2;
                merge(sheet, 5, 5, col, col + 1, slots.get(i), st.header);
                set(sheet, 6, col, "SL/h", st.header);
                set(sheet, 6, col + 1, "Lỗi", st.header);
            }

            // Dữ liệu: mỗi line 1 nhóm dòng (A-E và Ghi chú gộp theo nhóm), mỗi dòng 1 công đoạn.
            int r = FIRST_DATA_ROW;
            for (ProductionSession s : ordered) {
                List<StageRow> stages = stageRows(s);
                if (stages.isEmpty()) {
                    continue;
                }
                Map<Integer, SessionHour> bySlot = s.getHours().stream()
                        .collect(Collectors.toMap(SessionHour::getHourSlot, Function.identity(), (a, b) -> a));
                int groupStart = r;
                for (StageRow stage : stages) {
                    row(sheet, r, 33f);
                    set(sheet, r, 5, stage.stage().name(), st.cellBold);
                    StringBuilder slSum = new StringBuilder();
                    StringBuilder defectSum = new StringBuilder();
                    for (int i = 0; i < SLOT_COUNT; i++) {
                        int col = COL_HOUR + i * 2;
                        SessionHour hour = bySlot.get(i);
                        setNumber(sheet, r, col, hour == null ? null : sl(hour, stage.col()), st.number);
                        setNumber(sheet, r, col + 1, hour == null ? null : defect(hour, stage.col()), st.defect);
                        slSum.append(i == 0 ? "" : "+").append(ref(r, col));
                        defectSum.append(i == 0 ? "" : "+").append(ref(r, col + 1));
                    }
                    String total = ref(r, COL_TOTAL);
                    String defects = ref(r, COL_DEFECT_TOTAL);
                    String plan = ref(r, COL_DAILY_PLAN);
                    formula(sheet, r, COL_TOTAL, slSum.toString(), st.numberBold);
                    formula(sheet, r, COL_DEFECT_TOTAL, defectSum.toString(), st.defectBold);
                    // % lỗi = Tổng lỗi / Tổng; % hoàn thành = Tổng / KH ngày (mẫu số 0 → 0, mẫu gốc bị #DIV/0!).
                    formula(sheet, r, COL_DEFECT_RATE, "IF(" + total + "=0,0," + defects + "/" + total + ")", st.percent);
                    setNumber(sheet, r, COL_DAILY_PLAN, stage.dailyPlan(), st.number);
                    formula(sheet, r, COL_DONE_RATE, "IF(" + plan + "=0,0," + total + "/" + plan + ")", st.percent);
                    r++;
                }
                int groupEnd = r - 1;
                String reportDate = s.getProductionDate().format(DATE);
                merge(sheet, groupStart, groupEnd, 0, 0, reportDate, st.cellCenter);
                mergeNumber(sheet, groupStart, groupEnd, 1, s.getOrderPlan(), st.cellCenter);
                merge(sheet, groupStart, groupEnd, 2, 2, s.getOrderCode(), st.cellCenter);
                merge(sheet, groupStart, groupEnd, 3, 3, s.getProductName(), st.cellCenter);
                merge(sheet, groupStart, groupEnd, 4, 4, reportDate, st.cellCenter);
                merge(sheet, groupStart, groupEnd, COL_NOTE, COL_NOTE, note(s, slots), st.note);
            }

            wb.getCreationHelper().createFormulaEvaluator().evaluateAll();
            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Integer sl(SessionHour h, int col) {
        return switch (col) {
            case 1 -> h.getSl1();
            case 2 -> h.getSl2();
            default -> h.getSl3();
        };
    }

    private static Integer defect(SessionHour h, int col) {
        return switch (col) {
            case 1 -> h.getDefectQty1();
            case 2 -> h.getDefectQty2();
            default -> h.getDefectQty3();
        };
    }

    /** Ghi chú của line: tên line + vấn đề phát sinh theo giờ. */
    private static String note(ProductionSession s, List<String> slots) {
        StringBuilder note = new StringBuilder("Line: ").append(s.getLineName()).append(" (").append(s.getLineCode())
                .append(")");
        s.getHours().stream()
                .filter(h -> StringUtils.hasText(h.getIssue()))
                .sorted(Comparator.comparing(SessionHour::getHourSlot))
                .forEach(h -> note.append('\n').append(slots.get(h.getHourSlot())).append(": ").append(h.getIssue()));
        return note.toString();
    }

    private static String joinDistinct(List<ProductionSession> sessions, Function<ProductionSession, String> getter) {
        Set<String> seen = new HashSet<>();
        return sessions.stream().map(getter).filter(seen::add).collect(Collectors.joining(" / "));
    }

    private static void setWidths(Sheet sheet) {
        int[] info = {11, 11, 11, 11, 13, 10};
        for (int c = 0; c < info.length; c++) {
            sheet.setColumnWidth(c, info[c] * 256);
        }
        for (int i = 0; i < SLOT_COUNT; i++) {
            sheet.setColumnWidth(COL_HOUR + i * 2, 8 * 256);
            sheet.setColumnWidth(COL_HOUR + i * 2 + 1, 6 * 256);
        }
        sheet.setColumnWidth(COL_TOTAL, 9 * 256);
        sheet.setColumnWidth(COL_DEFECT_RATE, 10 * 256);
        sheet.setColumnWidth(COL_DEFECT_TOTAL, 8 * 256);
        sheet.setColumnWidth(COL_DAILY_PLAN, 10 * 256);
        sheet.setColumnWidth(COL_NOTE, 34 * 256);
        sheet.setColumnWidth(COL_DONE_RATE, 11 * 256);
    }

    private static String ref(int row, int col) {
        return new CellReference(row, col).formatAsString();
    }

    private static Row row(Sheet sheet, int r, float height) {
        Row row = sheet.getRow(r) != null ? sheet.getRow(r) : sheet.createRow(r);
        row.setHeightInPoints(height);
        return row;
    }

    private static Cell cell(Sheet sheet, int r, int c) {
        Row row = sheet.getRow(r) != null ? sheet.getRow(r) : sheet.createRow(r);
        return row.getCell(c) != null ? row.getCell(c) : row.createCell(c);
    }

    private static void set(Sheet sheet, int r, int c, String value, CellStyle style) {
        Cell cell = cell(sheet, r, c);
        cell.setCellValue(value);
        cell.setCellStyle(style);
    }

    private static void setNumber(Sheet sheet, int r, int c, Integer value, CellStyle style) {
        Cell cell = cell(sheet, r, c);
        if (value != null) {
            cell.setCellValue(value);
        }
        cell.setCellStyle(style);
    }

    private static void formula(Sheet sheet, int r, int c, String formula, CellStyle style) {
        Cell cell = cell(sheet, r, c);
        cell.setCellFormula(formula);
        cell.setCellStyle(style);
    }

    /** Gộp ô và kẻ viền cho cả vùng (ô trong vùng gộp cũng cần style để có viền). */
    private static void merge(Sheet sheet, int r1, int r2, int c1, int c2, String value, CellStyle style) {
        for (int r = r1; r <= r2; r++) {
            for (int c = c1; c <= c2; c++) {
                cell(sheet, r, c).setCellStyle(style);
            }
        }
        cell(sheet, r1, c1).setCellValue(value);
        if (r1 != r2 || c1 != c2) {
            sheet.addMergedRegion(new CellRangeAddress(r1, r2, c1, c2));
        }
    }

    /** Gộp ô dọc theo nhóm dòng, ghi số (null = để trống). */
    private static void mergeNumber(Sheet sheet, int r1, int r2, int c, Integer value, CellStyle style) {
        merge(sheet, r1, r2, c, c, "", style);
        Cell cell = cell(sheet, r1, c);
        if (value != null) {
            cell.setCellValue(value);
        } else {
            cell.setBlank();
        }
    }

    /** Style dùng chung (tạo 1 lần / workbook). */
    private static final class Styles {
        final CellStyle brand;
        final CellStyle title;
        final CellStyle subtitle;
        final CellStyle header;
        final CellStyle cellCenter;
        final CellStyle cellBold;
        final CellStyle number;
        final CellStyle numberBold;
        final CellStyle defect;
        final CellStyle defectBold;
        final CellStyle percent;
        final CellStyle note;

        Styles(XSSFWorkbook wb) {
            short percentFormat = wb.createDataFormat().getFormat("0.00%");
            short numberFormat = wb.createDataFormat().getFormat("#,##0");

            brand = base(wb, font(wb, 14, true, IndexedColors.DARK_BLUE.getIndex()), false);
            title = base(wb, font(wb, 18, true, IndexedColors.DARK_BLUE.getIndex()), false);
            subtitle = base(wb, font(wb, 11, false, IndexedColors.GREY_80_PERCENT.getIndex()), false);

            header = base(wb, font(wb, 11, true, IndexedColors.DARK_BLUE.getIndex()), true);
            header.setFillForegroundColor(IndexedColors.PALE_BLUE.getIndex());
            header.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            Font plain = font(wb, 11, false, IndexedColors.BLACK.getIndex());
            Font bold = font(wb, 11, true, IndexedColors.BLACK.getIndex());
            Font red = font(wb, 11, false, IndexedColors.RED.getIndex());
            Font redBold = font(wb, 11, true, IndexedColors.RED.getIndex());

            cellCenter = base(wb, plain, true);
            cellBold = base(wb, bold, true);
            number = base(wb, plain, true);
            number.setDataFormat(numberFormat);
            numberBold = base(wb, bold, true);
            numberBold.setDataFormat(numberFormat);
            defect = base(wb, red, true);
            defect.setDataFormat(numberFormat);
            defectBold = base(wb, redBold, true);
            defectBold.setDataFormat(numberFormat);
            percent = base(wb, bold, true);
            percent.setDataFormat(percentFormat);
            note = base(wb, plain, true);
            note.setAlignment(HorizontalAlignment.LEFT);
            note.setVerticalAlignment(VerticalAlignment.TOP);
        }

        private static Font font(XSSFWorkbook wb, int size, boolean bold, short color) {
            Font font = wb.createFont();
            font.setFontName("Times New Roman");
            font.setFontHeightInPoints((short) size);
            font.setBold(bold);
            font.setColor(color);
            return font;
        }

        private static CellStyle base(XSSFWorkbook wb, Font font, boolean bordered) {
            CellStyle style = wb.createCellStyle();
            style.setFont(font);
            style.setAlignment(HorizontalAlignment.CENTER);
            style.setVerticalAlignment(VerticalAlignment.CENTER);
            style.setWrapText(true);
            if (bordered) {
                style.setBorderTop(BorderStyle.THIN);
                style.setBorderBottom(BorderStyle.THIN);
                style.setBorderLeft(BorderStyle.THIN);
                style.setBorderRight(BorderStyle.THIN);
            }
            return style;
        }
    }
}
