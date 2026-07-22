package com.itheima.workorder1.repository;

import com.itheima.workorder1.entity.ApprovalAttachment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 审批附件 Repository
 */
@Repository
public interface ApprovalAttachmentRepository extends JpaRepository<ApprovalAttachment, Long> {

    /** 按目标类型和目标 ID 查询附件列表 */
    List<ApprovalAttachment> findByTargetTypeAndTargetIdOrderByCreatedAtAsc(String targetType, Long targetId);

    /** 删除某业务实体的所有附件 */
    void deleteByTargetTypeAndTargetId(String targetType, Long targetId);
}
