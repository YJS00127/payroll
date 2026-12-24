package payroll.deadline.dto;

import lombok.Getter;

import java.time.LocalDate;

@Getter
public class DeadlineResponseDTO {
    private int year;
    private int month;
    private LocalDate deadlineDate;
    private String deadlineStatus;
}
