package com.pasti_bisa.backend.modules.content.adapter.out.excel;

import static com.pasti_bisa.backend.modules.content.adapter.out.excel.WorkbookV3Layout.*;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Row.MissingCellPolicy;
import org.apache.poi.xssf.usermodel.XSSFCell;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFColor;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import com.pasti_bisa.backend.modules.content.application.dto.WorkbookDtos.CandidateIssues;
import com.pasti_bisa.backend.modules.content.domain.SkdContentRules;
import com.pasti_bisa.backend.modules.content.domain.WorkbookIssueCatalog;

/** Menandai sel bermasalah di salinan file staff. File hasilnya bisa diperbaiki lalu diunggah lagi. */
final class WorkbookV3Annotator {
    private static final XSSFColor ERROR_FILL = new XSSFColor(new byte[] {(byte) 0xFF, (byte) 0xC7, (byte) 0xCE});
    private static final XSSFColor INPUT_FILL = new XSSFColor(new byte[] {(byte) 0xFF, (byte) 0xFA, (byte) 0xE1});
    private static final Set<String> CELL_CODES = Set.of("FORMULA_NOT_ALLOWED", "CELL_ERROR", "DATE_CELL", "SUPERSCRIPT_UNSUPPORTED");
    /** Untuk masalah ini cukup sel yang masih kosong yang ditandai. */
    private static final Set<String> EMPTY_CELL_CODES = Set.of("OPTIONS_INCOMPLETE", "MULTIPLE_OPTIONS_INCOMPLETE",
            "THREE_OPTIONS_REQUIRED", "STATEMENTS_INCOMPLETE", "OPTIONS_GAP");
    private static final int NOTE_WIDTH = 60 * 256;

    private final XSSFWorkbook workbook;
    private final DataFormatter formatter = new DataFormatter();
    private final Map<Integer, XSSFCellStyle> errorStyles = new HashMap<>();
    private final Map<Integer, XSSFCellStyle> inputStyles = new HashMap<>();

    WorkbookV3Annotator(XSSFWorkbook workbook) {
        this.workbook = workbook;
    }

    void annotate(List<CandidateIssues> rows) {
        var bySheet = rows.stream().collect(Collectors.groupingBy(CandidateIssues::sheetName));
        for (int index = 0; index < workbook.getNumberOfSheets(); index++) {
            if (!SYSTEM_SHEETS.contains(workbook.getSheetName(index))) {
                annotate(workbook.getSheetAt(index), bySheet.getOrDefault(workbook.getSheetName(index), List.of()));
            }
        }
        int first = rows.isEmpty() ? 0 : workbook.getSheetIndex(rows.getFirst().sheetName());
        for (int index = 0; index < workbook.getNumberOfSheets(); index++) {
            workbook.getSheetAt(index).setSelected(index == first);
        }
        workbook.setActiveSheet(first);
    }

    private void annotate(XSSFSheet sheet, List<CandidateIssues> rows) {
        var columns = columns(sheet);
        int noteColumn = columns.getOrDefault(SYSTEM_NOTE, StreamSupport.stream(sheet.spliterator(), false).mapToInt(Row::getLastCellNum).max().orElse(0));
        clearPreviousMarks(sheet, noteColumn);
        if (rows.isEmpty()) {
            return;
        }
        Cell title = sheet.getRow(0).getCell(noteColumn, MissingCellPolicy.CREATE_NULL_AS_BLANK);
        title.setCellValue(SYSTEM_NOTE);
        title.setCellStyle(sheet.getRow(0).getCell(columns.get(STEM)).getCellStyle());
        sheet.setColumnWidth(noteColumn, NOTE_WIDTH);
        for (var issues : rows) {
            Row row = sheet.getRow(issues.sourceRow() - 1);
            if (row == null) {
                row = sheet.createRow(issues.sourceRow() - 1);
            }
            for (int column : problemColumns(row, columns, issues.codes())) {
                mark(row, column);
            }
            row.getCell(noteColumn, MissingCellPolicy.CREATE_NULL_AS_BLANK)
                    .setCellStyle(row.getCell(columns.get(STEM), MissingCellPolicy.CREATE_NULL_AS_BLANK).getCellStyle());
            mark(row, noteColumn).setCellValue(issues.codes().stream()
                    .map(code -> "- " + WorkbookIssueCatalog.describe(code).message())
                    .collect(Collectors.joining("\n")));
        }
    }

    private Map<String, Integer> columns(XSSFSheet sheet) {
        var columns = new HashMap<String, Integer>();
        for (Cell cell : sheet.getRow(0)) {
            String title = text(cell).replaceAll("\\s+", " ");
            WorkbookV3Layout.columns(sheet.getSheetName()).stream()
                    .filter(name -> name.equalsIgnoreCase(title))
                    .findFirst()
                    .ifPresent(name -> columns.put(name, cell.getColumnIndex()));
            if (SYSTEM_NOTE.equalsIgnoreCase(title)) {
                columns.put(SYSTEM_NOTE, cell.getColumnIndex());
            }
        }
        return columns;
    }

    private void clearPreviousMarks(XSSFSheet sheet, int noteColumn) {
        for (Row row : sheet) {
            if (row.getRowNum() == 0) {
                continue;
            }
            for (Cell cell : row) {
                var style = ((XSSFCell) cell).getCellStyle();
                var fill = style.getFillForegroundColorColor();
                if (fill != null && ERROR_FILL.getARGBHex().equals(fill.getARGBHex())) {
                    cell.setCellStyle(inputStyles.computeIfAbsent((int) style.getIndex(), key -> filled(style, INPUT_FILL)));
                }
            }
            Cell note = row.getCell(noteColumn);
            if (note != null) {
                note.setBlank();
            }
        }
    }

    private Set<Integer> problemColumns(Row row, Map<String, Integer> columns, List<String> codes) {
        var result = new HashSet<Integer>();
        result.add(columns.get(NUMBER));
        for (String code : codes) {
            WorkbookIssueCatalog.describe(code).columns().stream()
                    .flatMap(group -> expand(group).stream())
                    .filter(columns::containsKey)
                    .filter(name -> !EMPTY_CELL_CODES.contains(code) || text(row.getCell(columns.get(name))).isEmpty())
                    .forEach(name -> result.add(columns.get(name)));
        }
        for (Cell cell : row) {
            boolean automatic = columns.entrySet().stream()
                    .anyMatch(entry -> entry.getValue() == cell.getColumnIndex() && IGNORED_COLUMNS.contains(entry.getKey()));
            if (automatic || cell.getCellType() == CellType.BLANK) {
                continue;
            }
            boolean cellProblem = cellIssues(cell).stream().anyMatch(code -> CELL_CODES.contains(code) && codes.contains(code));
            boolean symbolProblem = codes.contains("SCAN_SYMBOLS") && SkdContentRules.hasScanSymbol(text(cell));
            if (cellProblem || symbolProblem) {
                result.add(cell.getColumnIndex());
            }
        }
        return result;
    }

    private Cell mark(Row row, int column) {
        Cell cell = row.getCell(column, MissingCellPolicy.CREATE_NULL_AS_BLANK);
        var style = ((XSSFCell) cell).getCellStyle();
        cell.setCellStyle(errorStyles.computeIfAbsent((int) style.getIndex(), key -> filled(style, ERROR_FILL)));
        return cell;
    }

    private XSSFCellStyle filled(XSSFCellStyle source, XSSFColor color) {
        XSSFCellStyle style = workbook.createCellStyle();
        style.cloneStyleFrom(source);
        style.setFillForegroundColor(color);
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setWrapText(true);
        return style;
    }

    private String text(Cell cell) {
        return cell == null || cell.getCellType() == CellType.FORMULA ? "" : formatter.formatCellValue(cell).strip();
    }
}
