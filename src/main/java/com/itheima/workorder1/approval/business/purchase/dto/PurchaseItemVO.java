package com.itheima.workorder1.approval.business.purchase.dto;

import com.itheima.workorder1.approval.business.purchase.entity.PurchaseItem;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data @NoArgsConstructor @AllArgsConstructor
public class PurchaseItemVO {
    private Long id;
    private Long requestId;
    private String itemName;
    private String specification;
    private Integer quantity;
    private BigDecimal unitPrice;
    private LocalDateTime createdAt;

    public static PurchaseItemVO fromEntity(PurchaseItem item) {
        PurchaseItemVO vo = new PurchaseItemVO();
        vo.setId(item.getId()); vo.setRequestId(item.getRequestId());
        vo.setItemName(item.getItemName()); vo.setSpecification(item.getSpecification());
        vo.setQuantity(item.getQuantity()); vo.setUnitPrice(item.getUnitPrice());
        vo.setCreatedAt(item.getCreatedAt());
        return vo;
    }
}
