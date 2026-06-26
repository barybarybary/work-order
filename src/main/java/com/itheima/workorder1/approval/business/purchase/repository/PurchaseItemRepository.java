package com.itheima.workorder1.approval.business.purchase.repository;

import com.itheima.workorder1.approval.business.purchase.entity.PurchaseItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PurchaseItemRepository extends JpaRepository<PurchaseItem, Long> {
    List<PurchaseItem> findByRequestIdOrderByCreatedAtAsc(Long requestId);
}
