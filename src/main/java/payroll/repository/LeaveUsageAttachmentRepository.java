package payroll.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import payroll.entity.LeaveUsageAttachment;

public interface LeaveUsageAttachmentRepository extends JpaRepository<LeaveUsageAttachment, Long> {
}
