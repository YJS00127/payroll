package payroll.deadline;

import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.core.env.Environment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import payroll.common.deadline.PayrollDeadline;
import payroll.common.dto.ResultDTO;
import payroll.common.security.CustomUserDetails;
import payroll.deadline.dto.DeadlineHistoryResponseDTO;
import payroll.deadline.dto.DeadlineHistorySearchDTO;
import payroll.deadline.dto.DeadlineRequestDTO;
import payroll.deadline.dto.DeadlineResponseDTO;
import payroll.entity.Deadline;
import payroll.repository.DeadlineRepository;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

@Service
@RequiredArgsConstructor
public class DeadlineServiceImpl implements DeadlineService{

    private final DeadlineRepository deadlineRepository;
    private final PayrollDeadline payrollDeadline;
    private final Environment environment;

    @Override
    public List<DeadlineResponseDTO> findDeadline(int year) {
        YearMonth currentYearMonth = YearMonth.now();

        if (year > currentYearMonth.getYear()) {
            throw new IllegalArgumentException("미래 연도는 조회할 수 없습니다");
        }

        int lastMonth = year == currentYearMonth.getYear() ? currentYearMonth.getMonthValue() : 12;

        List<Deadline> deadlines = deadlineRepository.findAllByYear(year);

        return IntStream.rangeClosed(1, lastMonth)
                .mapToObj(month -> {
                    LocalDate deadlineDate = payrollDeadline.getDeadLine(YearMonth.of(year, month));

                    Deadline deadline = deadlines.stream()
                            .filter(d -> d.getMonth() == month)
                            .findFirst()
                            .orElse(null);

                    String status = payrollDeadline.getStatus(deadlineDate, deadline);

                    return new DeadlineResponseDTO(year, month, status, deadlineDate, deadline);
                })
                .toList();
    }

    @Override
    public ResultDTO extendDeadline(CustomUserDetails userDetails, DeadlineRequestDTO requestDTO){
        LocalDate afterDeadline = requestDTO.getAfterDeadline();

        validExtendDeadline(afterDeadline, requestDTO);

        LocalDate beforeDeadline = deadlineRepository.findRecentDeadlineByYearMonth(requestDTO.getYear(), requestDTO.getMonth())
                        .orElse(payrollDeadline.getDeadLine(YearMonth.of(requestDTO.getYear(), requestDTO.getMonth())));

        deadlineRepository.save(requestDTO.toEntity(userDetails, beforeDeadline));

        return new ResultDTO("success", afterDeadline + "까지 마감 기한 연장");
    }

    @Override
    public ResultDTO reconfirmDeadline(CustomUserDetails userDetails, DeadlineRequestDTO requestDTO){

        LocalDate reconfirmDeadline = requestDTO.getAfterDeadline();

        LocalDate beforeDeadline = deadlineRepository.findRecentDeadlineByYearMonth(requestDTO.getYear(), requestDTO.getMonth())
                .orElse(payrollDeadline.getDeadLine(YearMonth.of(requestDTO.getYear(), requestDTO.getMonth())));

        if(reconfirmDeadline.isAfter(beforeDeadline)){
            throw new IllegalArgumentException("이미 마감된 연월입니다");
        }

        deadlineRepository.save(requestDTO.toEntity(userDetails, beforeDeadline));

        return new ResultDTO("success", "재마감 완료");
    }

    @Override
    public Page<DeadlineHistoryResponseDTO> findDeadlineHistory(Pageable pageable, DeadlineHistorySearchDTO searchDTO){
        Specification<Deadline> spec = createSpec(searchDTO);

        return deadlineRepository.findAll(spec, pageable)
                .map(DeadlineHistoryResponseDTO::new);
    }

    private Specification<Deadline> createSpec(DeadlineHistorySearchDTO searchDTO){
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if(searchDTO.getYear() != null){
                predicates.add(cb.equal(root.get("year"), searchDTO.getYear()));
            }

            if(searchDTO.getMonth() != null){
                predicates.add(cb.equal(root.get("month"), searchDTO.getMonth()));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private void validExtendDeadline(LocalDate afterDeadline, DeadlineRequestDTO requestDTO){
        if(afterDeadline.isBefore(payrollDeadline.getDeadLine(YearMonth.of(requestDTO.getYear(), requestDTO.getMonth())))){
            throw new IllegalArgumentException("마감 연장일은 최초 마감일 이전일 수 없습니다");
        }

        if(afterDeadline.isBefore(LocalDate.now())){
            throw new IllegalArgumentException("마감 연장일은 현재 날짜 이전일 수 없습니다");
        }

        int paymentDay = environment.getRequiredProperty("payroll.payment-day", Integer.class);

        LocalDate payDate = LocalDate.of(requestDTO.getYear(), requestDTO.getMonth(), paymentDay);

        if(!afterDeadline.isBefore(payDate)){
            throw new IllegalArgumentException("마감 연장 기한은 급여 지급일 이전이어야 합니다");
        }
    }
}
