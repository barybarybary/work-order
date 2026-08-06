package com.itheima.workorder1.service;

import com.itheima.workorder1.common.PageResult;
import com.itheima.workorder1.dto.*;

import java.util.List;

/**
 * 用户 Service 接口
 */
public interface UserService {

    /** 管理员创建用户 */
    void createUser(CreateUserDTO dto);

    /** 用户自己修改密码 */
    void changePassword(Long userId, String oldPassword, String newPassword);

    /** 管理员重置用户密码 */
    void resetPassword(Long userId, String newPassword);

    /** 用户登录，返回 token + 用户信息 */
    LoginResult login(LoginDTO dto);

    /** 根据 token 获取用户 ID */
    Long getUserIdByToken(String token);

    /** 根据 ID 查询用户 */
    UserVO findById(Long userId);

    /** 根据用户名查询 */
    UserVO findByUsername(String username);

    /** 删除 token（登出） */
    void removeToken(String token);

    // ==================== 管理员用户管理 ====================

    /**
     * 分页查询用户列表（支持按关键字/角色/状态筛选）
     * @param page     页码（0-based）
     * @param size     每页大小
     * @param keyword  搜索关键字（匹配用户名或邮箱）
     * @param role     角色筛选（可选）
     * @param status   账号状态筛选（可选）
     */
    PageResult<UserVO> listUsers(int page, int size, String keyword, String role, String status);

    /** 管理员编辑用户信息 */
    void updateUser(Long userId, UpdateUserDTO dto);

    /** 管理员删除用户 */
    void deleteUser(Long userId);

    /** 管理员切换用户启用/禁用状态 */
    void toggleUserStatus(Long userId);

    // ==================== 用户自助操作 ====================

    /** 用户自行更新个人信息（手机、邮箱、部门、头像） */
    UserVO updateProfile(Long userId, UpdateProfileDTO dto);

    /** 查询所有启用的工程师列表（供工单分配使用） */
    List<UserVO> findEngineers();

    /** 生成图形验证码 */
    CaptchaVO generateCaptcha();
}
