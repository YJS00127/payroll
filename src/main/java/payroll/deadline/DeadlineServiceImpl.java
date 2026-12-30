package payroll.deadline;

import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.core.env.Environment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import payroll.common.deadline.PayrollDeadline;
import payroll.common.dto.ResultDTO;
import payroll.common.security.CustomUserDetails;
import payroll.deadline.dto.*;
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
    @Transactional
    public ResultDTO extendDeadline(CustomUserDetails userDetails, DeadlineRequestDTO requestDTO){
        LocalDate afterDeadline = requestDTO.getAfterDeadline();

        Deadline deadline = deadlineRepository.findFirstDeadlineByYearMonth(requestDTO.getYear(), requestDTO.getMonth())
                        .orElse(null);

        validExtendDeadline(afterDeadline, requestDTO, deadline);

        LocalDate beforeDeadline = deadline != null ? deadline.getAfterDeadline()
                : payrollDeadline.getDeadLine(YearMonth.of(requestDTO.getYear(), requestDTO.getMonth()));

        deadlineRepository.save(requestDTO.toEntity(userDetails, beforeDeadline));

        return new ResultDTO("success", "마감 기한 연장: [" + afterDeadline + "]");
    }

    @Override
    @Transactional
    public ResultDTO reconfirmDeadline(CustomUserDetails userDetails, ReconfirmDeadlineRequestDTO requestDTO){
        Deadline deadline = deadlineRepository.findFirstDeadlineByYearMonth(requestDTO.getYear(), requestDTO.getMonth())
                .orElse(null);

        LocalDate reconfirmDeadline = LocalDate.now();

        LocalDate deadlineDate = payrollDeadline.getDeadLine(YearMonth.of(requestDTO.getYear(), requestDTO.getMonth()));

        if(reconfirmDeadline.isBefore(deadlineDate)){
            throw new IllegalArgumentException("기본 마감일 이전에 마감할 수 없습니다");
        }

        if(!payrollDeadline.getStatus(deadlineDate, deadline).equals("마감 연장")){
            throw new IllegalArgumentException("마감 연장 상태에서만 재마감할 수 있습니다");
        }

        LocalDate afterDeadline = deadline.getAfterDeadline();

        deadlineRepository.save(requestDTO.toEntity(userDetails, afterDeadline));

        return new ResultDTO("success", "재마감 완료: " + requestDTO.getYear() + "-" + requestDTO.getMonth());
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

            query.orderBy(cb.desc(root.get("createdAt")));

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private void validExtendDeadline(LocalDate afterDeadline, DeadlineRequestDTO requestDTO, Deadline deadline){
        if(!afterDeadline.isAfter(payrollDeadline.getDeadLine(YearMonth.of(requestDTO.getYear(), requestDTO.getMonth())))){
            throw new IllegalArgumentException("마감 연장일은 최초 마감일 이후여야 합니다");
        }

        if(deadline != null && !afterDeadline.isAfter(deadline.getAfterDeadline())){
            throw new IllegalArgumentException("마감 연장일은 기존 마감일 이후여야합니다");
        }

        if(afterDeadline.isBefore(LocalDate.now())){
            throw new IllegalArgumentException("마감 연장일은 현재 날짜 이전일 수 없습니다");
        }

        int paymentDay = environment.getRequiredProperty("payroll.payment-day", Integer.class);

        LocalDate payDate = LocalDate.of(requestDTO.getYear(), requestDTO.getMonth(), paymentDay).plusMonths(1);

        if(!afterDeadline.isBefore(payDate)){
            throw new IllegalArgumentException("마감 연장 기한은 급여 지급일 이전이어야 합니다");
        }
    }
}
