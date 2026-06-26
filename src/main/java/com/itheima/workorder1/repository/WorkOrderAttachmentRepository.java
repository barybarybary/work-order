package com.itheima.workorder1.repository;

import com.itheima.workorder1.entity.WorkOrderAttachment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface WorkOrderAttachmentRepository extends JpaRepository<WorkOrderAttachment, Long> {

    List<WorkOrderAttachment> findByWorkOrderIdOrderByCreatedAtAsc(Long workOrderId);

    void deleteByWorkOrderId(Long workOrderId);
}
