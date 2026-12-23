package payroll.common.excel;

import jakarta.persistence.EntityExistsException;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class ExcelValidator {

    private final Validator validator;

    // DTO 유효성 검증
    public <T> void validateDTO(T dto) {
        Set<ConstraintViolation<T>> violations = validator.validate(dto);

        if (!violations.isEmpty()) {
            String message = violations.stream()
                    .map(ConstraintViolation::getMessage)
                    .distinct()
                    .sorted()
                    .collect(Collectors.joining(", "));

            throw new IllegalArgumentException(message);
        }
    }

    // 전체 엑셀 행 검증
    public <T> List<T> validateRows(
            List<ExcelRow> rows,
            Function<ExcelRow, T> processor) {

        List<T> results = new ArrayList<>();
        List<String> errors = new ArrayList<>();

        for (ExcelRow row : rows) {
            int rowNum = row.getRowNum();

            try {
                results.add(processor.apply(row));

            } catch (NumberFormatException e) {
                errors.add(rowNum + "행: 숫자 입력 항목을 확인해주세요");

            } catch (DateTimeParseException e){
                errors.add(rowNum + "행: 날짜 또는 시간 입력 형식을 확인해주세요");
            } catch (IllegalArgumentException |
                     EntityNotFoundException |
                     EntityExistsException e) {
                errors.add(rowNum + "행: " + e.getMessage());
            }
        }

        if (!errors.isEmpty()) {
            throw new IllegalArgumentException(String.join("\n", errors));
        }

        return results;
    }
}