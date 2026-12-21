package payroll.entity;

import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Comment;
import payroll.leave.dto.LeaveRequestDTO;
import payroll.leave.dto.LeaveUpdateRequestDTO;

@Getter
@Entity
@Table(name = "leave_record")
@NoArgsConstructor
public class LeaveRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "leave_record_seq")
    @SequenceGenerator(name = "leave_record_seq", sequenceName = "leave_record_seq", allocationSize = 1)
    private Long id;

    @Column(name = "emp_id")
    private Long empId;

    @Column(name = "year")
    private int year;

    @Column(name = "month")
    private int month;

    @Comment("발생 월차")
    @Column(name = "accrued_leave")
    private double accruedLeave;

    @Comment("총 월차")
    @Column(name = "total_leave")
    private double totalLeave;

    @Comment("사용 월차")
    @Column(name = "used_leave")
    private double usedLeave;

    @Comment("남은 월차")
    @Column(name = "remaining_leave")
    private double remainingLeave;

    @Comment("삭제 여부")
    @Column(name = "delete_yn", insertable = false)
    private String deleteYn;

    @Builder
    public LeaveRecord(Long empId, int year, int month, double totalLeave,
                       double usedLeave, double accruedLeave){
        this.empId = empId;
        this.year = year;
        this.month = month;
        this.totalLeave = totalLeave;
        this.accruedLeave = accruedLeave;
        this.usedLeave = usedLeave;
        this.remainingLeave = totalLeave - usedLeave;
    }

    public void addLeave(LeaveRequestDTO requestDTO){
        this.accruedLeave += requestDTO.getAccruedLeave();
        this.totalLeave += requestDTO.getAccruedLeave();
        this.remainingLeave = this.totalLeave - this.usedLeave;
    }

    public void update(LeaveUpdateRequestDTO requestDTO){
        this.totalLeave = calcTotalLeave(requestDTO);
        this.year = requestDTO.getYear();
        this.month = requestDTO.getMonth();
        this.usedLeave = requestDTO.getUsedLeave();
        this.accruedLeave = requestDTO.getAccruedLeave();
        this.remainingLeave = this.totalLeave - this.usedLeave;
    }

    private double calcTotalLeave(LeaveUpdateRequestDTO requestDTO){
        double totalLeave = requestDTO.getTotalLeave();

        if(requestDTO.getTotalLeave() - this.totalLeave !=
                requestDTO.getAccruedLeave() - this.accruedLeave &&
                this.accruedLeave != requestDTO.getAccruedLeave()){

            totalLeave = requestDTO.getTotalLeave() +
                    (requestDTO.getAccruedLeave() - this.accruedLeave);
        }

        return totalLeave;
    }

    public void delete(){
        this.deleteYn = "Y";
    }

    public void useLeave(double usedLeave){
        this.usedLeave += usedLeave;
        this.remainingLeave = this.totalLeave - this.usedLeave;
    }

    public void updateLeave(double previousUsedDays, double newUsedDays){
        this.usedLeave = this.usedLeave - previousUsedDays + newUsedDays;
        this.remainingLeave = this.totalLeave - this.usedLeave;
    }

    public void cancelLeave(double usedLeaveDays){
        this.usedLeave -= usedLeaveDays;
        this.remainingLeave = this.totalLeave - this.usedLeave;
    }
}