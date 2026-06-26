package com.itheima.workorder1.approval.service;

import com.itheima.workorder1.approval.dto.*;
import com.itheima.workorder1.common.PageResult;
import org.springframework.data.domain.Pageable;

import java.util.List;

/**
 * 审批管理服务接口（管理端）
 */
public interface ApprovalAdminService {

    /** 模板列表（分页，可按类别和状态筛选） */
    PageResult<ApprovalTemplateVO> listTemplates(Pageable pageable, String category, String status);

    /** 模板详情（含节点列表） */
    ApprovalTemplateVO getTemplateDetail(Long templateId);

    /** 创建模板 */
    ApprovalTemplateVO createTemplate(ApprovalTemplateDTO dto);

    /** 更新模板 */
    ApprovalTemplateVO updateTemplate(Long templateId, ApprovalTemplateDTO dto);

    /** 删除模板（级联软删除节点） */
    void deleteTemplate(Long templateId);

    /** 查询模板下的节点列表 */
    List<ApprovalNodeVO> listNodes(Long templateId);

    /** 添加节点 */
    ApprovalNodeVO createNode(Long templateId, ApprovalNodeDTO dto);

    /** 编辑节点 */
    ApprovalNodeVO updateNode(Long templateId, Long nodeId, ApprovalNodeDTO dto);

    /** 删除节点（软删除） */
    void deleteNode(Long templateId, Long nodeId);
}
