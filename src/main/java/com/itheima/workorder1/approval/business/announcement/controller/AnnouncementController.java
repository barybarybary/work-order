package com.itheima.workorder1.approval.business.announcement.controller;

import com.itheima.workorder1.approval.business.announcement.dto.AnnouncementDTO;
import com.itheima.workorder1.approval.business.announcement.dto.AnnouncementVO;
import com.itheima.workorder1.approval.business.announcement.service.AnnouncementService;
import com.itheima.workorder1.common.PageResult;
import com.itheima.workorder1.common.Result;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@Slf4j @RestController @RequestMapping("/api/announcements") @RequiredArgsConstructor
public class AnnouncementController {
    private final AnnouncementService service;
    private Long uid(Authentication a) { return (Long) a.getPrincipal(); }

    /** 全员可见 - 已发布公告列表 */
    @GetMapping("/published")
    public Result<PageResult<AnnouncementVO>> published(@RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.ok(service.listPublished(PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"))));
    }

    /** 我的公告列表 */
    @GetMapping("/mine")
    public Result<PageResult<AnnouncementVO>> mine(@RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size, Authentication a) {
        return Result.ok(service.findMyAnnouncements(uid(a), PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"))));
    }

    /** 公告详情 */
    @GetMapping("/{id}")
    public Result<AnnouncementVO> detail(@PathVariable Long id, Authentication a) {
        return Result.ok(service.findById(id, uid(a)));
    }

    /** 保存草稿 */
    @PostMapping
    public Result<AnnouncementVO> saveDraft(@Valid @RequestBody AnnouncementDTO dto, Authentication a) {
        return Result.ok(service.saveDraft(dto, uid(a)));
    }

    /** 更新草稿 */
    @PutMapping("/{id}")
    public Result<AnnouncementVO> updateDraft(@PathVariable Long id,
            @Valid @RequestBody AnnouncementDTO dto, Authentication a) {
        return Result.ok(service.updateDraft(id, dto, uid(a)));
    }

    /** 提交审批 */
    @PutMapping("/{id}/submit")
    public Result<AnnouncementVO> submit(@PathVariable Long id,
            @RequestParam Long templateId, Authentication a) {
        return Result.ok(service.submitForApproval(id, templateId, uid(a)));
    }

    /** 发布（审批通过后调用） */
    @PutMapping("/{id}/publish")
    public Result<AnnouncementVO> publish(@PathVariable Long id) {
        return Result.ok(service.publish(id));
    }

    /** 归档 */
    @PutMapping("/{id}/archive")
    public Result<AnnouncementVO> archive(@PathVariable Long id) {
        return Result.ok(service.archive(id));
    }
}
