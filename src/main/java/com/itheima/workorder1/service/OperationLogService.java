package com.itheima.workorder1.service;

import com.itheima.workorder1.common.PageResult;
import com.itheima.workorder1.dto.OperationLogVO;
import org.springframework.data.domain.Pageable;

/**
 * 操作日志 Service 接口
 */
public interface OperationLogService {

    /** 分页查询日志（支持筛选） */
    PageResult<OperationLogVO> findAll(Pageable pageable, String module, String action, String keyword);

    /** 记录一条操作日志 */
    void log(Long userId, String username, String action, String module, Long targetId, String detail);
}
