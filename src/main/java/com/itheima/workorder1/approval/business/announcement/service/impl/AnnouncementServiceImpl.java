package com.itheima.workorder1.approval.business.announcement.service.impl;

import com.itheima.workorder1.approval.business.announcement.dto.AnnouncementDTO;
import com.itheima.workorder1.approval.business.announcement.dto.AnnouncementVO;
import com.itheima.workorder1.approval.business.announcement.entity.Announcement;
import com.itheima.workorder1.approval.business.announcement.repository.AnnouncementRepository;
import com.itheima.workorder1.approval.business.announcement.service.AnnouncementService;
import com.itheima.workorder1.approval.dto.SubmitApprovalDTO;
import com.itheima.workorder1.approval.service.ApprovalService;
import com.itheima.workorder1.common.PageResult;
import com.itheima.workorder1.entity.User;
import com.itheima.workorder1.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j @Service @RequiredArgsConstructor
public class AnnouncementServiceImpl implements AnnouncementService {

    private final AnnouncementRepository repository;
    private final ApprovalService approvalService;
    private final UserRepository userRepository;

    @Override @Transactional
    public AnnouncementVO saveDraft(AnnouncementDTO dto, Long publisherId) {
        Announcement a = Announcement.builder()
                .publisherId(publisherId).title(dto.getTitle())
                .content(dto.getContent()).status("DRAFT")
                .isTop(dto.getIsTop() != null ? dto.getIsTop() : false).build();
        a = repository.save(a);
        AnnouncementVO vo = AnnouncementVO.fromEntity(a);
        vo.setPublisherName(getName(publisherId));
        return vo;
    }

    @Override @Transactional
    public AnnouncementVO updateDraft(Long id, AnnouncementDTO dto, Long publisherId) {
        Announcement a = repository.findById(id).orElseThrow(() -> new RuntimeException("公告不存在"));
        if (!"DRAFT".equals(a.getStatus()) && !"REJECTED".equals(a.getStatus())) {
            throw new RuntimeException("只能修改草稿或已驳回的公告");
        }
        if (dto.getTitle() != null) a.setTitle(dto.getTitle());
        if (dto.getContent() != null) a.setContent(dto.getContent());
        if (dto.getIsTop() != null) a.setIsTop(dto.getIsTop());
        a = repository.save(a);
        AnnouncementVO vo = AnnouncementVO.fromEntity(a);
        vo.setPublisherName(getName(publisherId));
        return vo;
    }

    @Override @Transactional
    public AnnouncementVO submitForApproval(Long id, Long templateId, Long publisherId) {
        Announcement a = repository.findById(id).orElseThrow(() -> new RuntimeException("公告不存在"));
        if (!"DRAFT".equals(a.getStatus())) throw new RuntimeException("只能从草稿状态提交审批");

        String publisherName = getName(publisherId);
        SubmitApprovalDTO dto = new SubmitApprovalDTO();
        dto.setTemplateId(templateId);
        dto.setTitle("公告发布审批: " + a.getTitle());
        dto.setFormData(String.format("{\"announcementId\":%d,\"title\":\"%s\"}", a.getId(), a.getTitle()));
        var approval = approvalService.submit(dto, publisherId);

        a.setApprovalInstanceId(approval.getId());
        a.setStatus("PENDING_APPROVAL");
        a = repository.save(a);

        AnnouncementVO vo = AnnouncementVO.fromEntity(a);
        vo.setPublisherName(publisherName);
        vo.setApproval(approval);
        return vo;
    }

    @Override @Transactional
    public AnnouncementVO publish(Long id) {
        Announcement a = repository.findById(id).orElseThrow(() -> new RuntimeException("公告不存在"));
        a.setStatus("PUBLISHED");
        a.setPublishedAt(LocalDateTime.now());
        a = repository.save(a);
        AnnouncementVO vo = AnnouncementVO.fromEntity(a);
        vo.setPublisherName(getName(a.getPublisherId()));
        return vo;
    }

    @Override @Transactional
    public AnnouncementVO archive(Long id) {
        Announcement a = repository.findById(id).orElseThrow(() -> new RuntimeException("公告不存在"));
        if (!"PUBLISHED".equals(a.getStatus())) throw new RuntimeException("只能归档已发布的公告");
        a.setStatus("ARCHIVED");
        a = repository.save(a);
        AnnouncementVO vo = AnnouncementVO.fromEntity(a);
        vo.setPublisherName(getName(a.getPublisherId()));
        return vo;
    }

    @Override
    public PageResult<AnnouncementVO> listPublished(Pageable pageable) {
        Page<Announcement> page = repository.findByStatusOrderByIsTopDescCreatedAtDesc("PUBLISHED", pageable);
        Map<Long, String> names = userRepository.findAllById(
                page.map(Announcement::getPublisherId).toSet()).stream()
                .collect(Collectors.toMap(User::getId, User::getUsername, (a, b) -> a));
        return PageResult.of(page.map(a -> { AnnouncementVO vo = AnnouncementVO.fromEntity(a); vo.setPublisherName(names.get(a.getPublisherId())); return vo; }));
    }

    @Override
    public PageResult<AnnouncementVO> findMyAnnouncements(Long publisherId, Pageable pageable) {
        Page<Announcement> page = repository.findByPublisherIdOrderByCreatedAtDesc(publisherId, pageable);
        String name = getName(publisherId);
        return PageResult.of(page.map(a -> { AnnouncementVO vo = AnnouncementVO.fromEntity(a); vo.setPublisherName(name); return vo; }));
    }

    @Override
    public AnnouncementVO findById(Long id, Long currentUserId) {
        Announcement a = repository.findById(id).orElseThrow(() -> new RuntimeException("公告不存在"));
        AnnouncementVO vo = AnnouncementVO.fromEntity(a);
        vo.setPublisherName(getName(a.getPublisherId()));
        if (a.getApprovalInstanceId() != null) {
            vo.setApproval(approvalService.findById(a.getApprovalInstanceId(), currentUserId));
        }
        return vo;
    }

    private String getName(Long id) { return userRepository.findById(id).map(User::getUsername).orElse("未知"); }
}
