package payroll.entity;

import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Comment;

@Getter
@Entity
@Table(name = "leave_usage_attachment")
@NoArgsConstructor
public class LeaveUsageAttachment {
    @Id
    @Column(name = "leave_usage_id")
    private Long leaveUsageId;

    @Comment("원본 파일명")
    @Column(name = "file_name")
    private String fileName;

    @Comment("파일 저장 경로")
    @Column(name = "storage_path")
    private String storagePath;

    @Comment("파일 타입")
    @Column(name = "content_type")
    private String contentType;

    @Comment("파일 크기")
    @Column(name = "file_size")
    private Long fileSize;

    @Builder
    public LeaveUsageAttachment(Long leaveUsageId, String fileName, String storagePath,
                                String contentType, Long fileSize){
        this.leaveUsageId = leaveUsageId;
        this.fileName = fileName;
        this.storagePath = storagePath;
        this.contentType = contentType;
        this.fileSize = fileSize;
    }
}
