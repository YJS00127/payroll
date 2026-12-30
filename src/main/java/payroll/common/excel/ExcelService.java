package payroll.common.excel;

import jakarta.servlet.http.HttpServletResponse;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
public class ExcelService {
    // 엑셀 양식 다운로드
    public void downloadExcel(String sheetName, List<String> headers, HttpServletResponse response) {
        try (Workbook workbook = new XSSFWorkbook()) {

            Sheet sheet = workbook.createSheet(sheetName);

            createHeaderRow(sheet, headers);

            workbook.write(response.getOutputStream());
        } catch(IOException e){
            throw new IllegalArgumentException("엑셀 파일을 다운로드할 수 없습니다");
        }
    }


    // 급여 등록 양식 다운로드 (사번, 사원명, 연월 입력된 양식 다운로드)
    public void downloadExcel(String sheetName, List<String> headers, List<List<String>> rows, HttpServletResponse response) {
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet(sheetName);

            createHeaderRow(sheet, headers);

            for(int i = 0; i < rows.size(); i++){
                Row row = sheet.createRow(i + 1);
                List<String> values = rows.get(i);

                for(int j = 0; j < values.size(); j++) {
                    row.createCell(j).setCellValue(values.get(j));
                }
            }

            workbook.write(response.getOutputStream());
        } catch(IOException e) {
            throw new IllegalArgumentException("엑셀 파일을 다운로드할 수 없습니다");
        }
    }

    private void createHeaderRow(Sheet sheet, List<String> headers){
        Workbook workbook = sheet.getWorkbook();

        Font font = workbook.createFont();
        font.setBold(true);
//        font.setColor(IndexedColors.WHITE.getIndex());
        font.setFontHeightInPoints((short) 11);

        CellStyle headerStyle = workbook.createCellStyle();

        headerStyle.setFont(font);

        headerStyle.setFillForegroundColor(IndexedColors.LIGHT_CORNFLOWER_BLUE.getIndex());
        headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

        headerStyle.setAlignment(HorizontalAlignment.CENTER);
        headerStyle.setVerticalAlignment(VerticalAlignment.CENTER);

        headerStyle.setBorderTop(BorderStyle.THIN);
        headerStyle.setBorderBottom(BorderStyle.THIN);
        headerStyle.setBorderLeft(BorderStyle.THIN);
        headerStyle.setBorderRight(BorderStyle.THIN);

        Row headerRow = sheet.createRow(0);
        headerRow.setHeightInPoints(28);

        for(int i = 0; i<headers.size(); i++){
            Cell cell = headerRow.createCell(i);

            cell.setCellValue(headers.get(i));
            cell.setCellStyle(headerStyle);

            sheet.setColumnWidth(i, 20*256);
        }

        sheet.createFreezePane(0, 1);
    }

    // 엑셀 업로드
    public List<ExcelRow> readExcel(MultipartFile file, List<String> headers) {
        List<ExcelRow> rows = new ArrayList<>();

        try (Workbook workbook = new XSSFWorkbook(file.getInputStream())) {

            Sheet sheet = workbook.getSheetAt(0);
            DataFormatter formatter = new DataFormatter();

            Row headerRow = sheet.getRow(0);

            if (headerRow == null ||
                    headerRow.getLastCellNum() != headers.size()) {
                throw new IllegalArgumentException("엑셀 양식이 일치하지 않습니다");
            }

            for (int i = 0; i < headers.size(); i++) {
                String value = formatter.formatCellValue(headerRow.getCell(i));

                if (!headers.get(i).equals(value)) {
                    throw new IllegalArgumentException("엑셀 헤더가 일치하지 않습니다: " + headers.get(i));
                }
            }

            // 데이터 읽기
            for (int i = 1; i <= sheet.getLastRowNum(); i++) {

                Row row = sheet.getRow(i);

                if (row == null) {
                    continue;
                }

                List<String> values = new ArrayList<>();

                for (int j = 0; j < headers.size(); j++) {
                    Cell cell = row.getCell(j);
                    String value;

                    if (cell != null
                            && cell.getCellType() == CellType.NUMERIC
                            && DateUtil.isCellDateFormatted(cell)) {
                        if (cell.getNumericCellValue() < 1) {
                            value = cell.getLocalDateTimeCellValue()
                                    .toLocalTime()
                                    .format(DateTimeFormatter.ofPattern("HH:mm"));
                        } else {
                            value = cell.getLocalDateTimeCellValue()
                                    .toLocalDate()
                                    .toString();
                        }
                    } else {
                        value = formatter.formatCellValue(cell);
                    }
                    values.add(value);
                }

                // 모든 셀이 비어 있는 행은 제외
                if (values.stream().allMatch(String::isBlank)) {
                    continue;
                }

                rows.add(new ExcelRow(i + 1, values));
            }
        } catch (IOException e){
            throw new IllegalArgumentException("엑셀 파일을 읽을 수 없습니다", e);
        }

        return rows;
    }
}