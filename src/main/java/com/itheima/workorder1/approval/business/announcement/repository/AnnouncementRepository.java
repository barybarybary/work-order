package com.itheima.workorder1.approval.business.announcement.repository;

import com.itheima.workorder1.approval.business.announcement.entity.Announcement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AnnouncementRepository extends JpaRepository<Announcement, Long> {
    /** 已发布公告（供全员查看） */
    Page<Announcement> findByStatusOrderByIsTopDescCreatedAtDesc(String status, Pageable pageable);
    /** 我的草稿/待审批 */
    Page<Announcement> findByPublisherIdOrderByCreatedAtDesc(Long publisherId, Pageable pageable);
    /** 置顶公告 */
    List<Announcement> findByStatusAndIsTopTrueOrderByCreatedAtDesc(String status);
}
