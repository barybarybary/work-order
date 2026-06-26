package com.itheima.workorder1.service;

import com.itheima.workorder1.dto.DashboardVO;

/**
 * 数据看板 Service 接口
 */
public interface DashboardService {

    /** 按角色查询看板数据 */
    DashboardVO getDashboard(String role, Long userId);
}
