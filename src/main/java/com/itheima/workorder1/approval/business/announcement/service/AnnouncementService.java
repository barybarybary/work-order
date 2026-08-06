package com.itheima.workorder1.approval.business.announcement.service;

import com.itheima.workorder1.approval.business.announcement.dto.AnnouncementDTO;
import com.itheima.workorder1.approval.business.announcement.dto.AnnouncementVO;
import com.itheima.workorder1.common.PageResult;
import org.springframework.data.domain.Pageable;

public interface AnnouncementService {
    /** 保存草稿 */
    AnnouncementVO saveDraft(AnnouncementDTO dto, Long publisherId);
    /** 更新草稿 */
    AnnouncementVO updateDraft(Long id, AnnouncementDTO dto, Long publisherId);
    /** 提交审批（从草稿提交，或直接提交） */
    AnnouncementVO submitForApproval(Long id, Long templateId, Long publisherId);
    /** 发布（审批通过后回调或手动发布） */
    AnnouncementVO publish(Long id);
    /** 归档 */
    AnnouncementVO archive(Long id);
    /** 全员公告列表 */
    PageResult<AnnouncementVO> listPublished(Pageable pageable);
    /** 我的公告列表 */
    PageResult<AnnouncementVO> findMyAnnouncements(Long publisherId, Pageable pageable);
    /** 详情 */
    AnnouncementVO findById(Long id, Long currentUserId);
}
