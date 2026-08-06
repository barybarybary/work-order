-- ============================================================
-- 企协 OfficeHub - 完整测试数据
-- 组织架构: 高层(ADMIN) → 中层(ENGINEER) → 基层(USER)
-- 所有密码: 123456
-- ============================================================

SET NAMES utf8mb4;
USE `work_order_db`;

-- 清除旧数据（保留表结构）
DELETE FROM `operation_log`;
DELETE FROM `knowledge_like`;
DELETE FROM `knowledge_attachment`;
DELETE FROM `knowledge_article`;
DELETE FROM `notification`;
DELETE FROM `work_order_attachment`;
DELETE FROM `work_order_history`;
DELETE FROM `comment`;
DELETE FROM `work_order`;
DELETE FROM `work_order_type`;
DELETE FROM `user`;
ALTER TABLE `user` AUTO_INCREMENT = 1;
ALTER TABLE `work_order` AUTO_INCREMENT = 1;
ALTER TABLE `comment` AUTO_INCREMENT = 1;
ALTER TABLE `work_order_history` AUTO_INCREMENT = 1;
ALTER TABLE `notification` AUTO_INCREMENT = 1;
ALTER TABLE `knowledge_article` AUTO_INCREMENT = 1;
ALTER TABLE `knowledge_like` AUTO_INCREMENT = 1;
ALTER TABLE `operation_log` AUTO_INCREMENT = 1;
ALTER TABLE `work_order_type` AUTO_INCREMENT = 1;
ALTER TABLE `work_order_attachment` AUTO_INCREMENT = 1;
ALTER TABLE `knowledge_attachment` AUTO_INCREMENT = 1;

-- ============================================================
-- 1. 用户表 (12条) — 按组织架构
-- ============================================================
-- 密码统一: $2b$10$RbhXBgCaJZVgDNuVMCRiReck4esIMs1nFYAxcUuhhWhDXAQAguhA. (123456)
INSERT INTO `user` (`id`, `username`, `password`, `email`, `phone`, `department`, `role`, `account_status`) VALUES
-- 高层部门（管理者）
(1,  'admin',    '$2b$10$RbhXBgCaJZVgDNuVMCRiReck4esIMs1nFYAxcUuhhWhDXAQAguhA.', 'admin@company.com',       '13800000000', '管理层', 'ADMIN',    'ENABLED'),

-- 中层部门（服务专员/工程师）
(2,  'engineer_it',  '$2b$10$RbhXBgCaJZVgDNuVMCRiReck4esIMs1nFYAxcUuhhWhDXAQAguhA.', 'eng_it@company.com',    '13800000001', 'IT部门',  'ENGINEER', 'ENABLED'),
(3,  'engineer_ops', '$2b$10$RbhXBgCaJZVgDNuVMCRiReck4esIMs1nFYAxcUuhhWhDXAQAguhA.', 'eng_ops@company.com',   '13800000002', '运维部',  'ENGINEER', 'ENABLED'),
(4,  'engineer_dev', '$2b$10$RbhXBgCaJZVgDNuVMCRiReck4esIMs1nFYAxcUuhhWhDXAQAguhA.', 'eng_dev@company.com',   '13800000003', '研发部',  'ENGINEER', 'ENABLED'),
(5,  'engineer_pm',  '$2b$10$RbhXBgCaJZVgDNuVMCRiReck4esIMs1nFYAxcUuhhWhDXAQAguhA.', 'eng_pm@company.com',    '13800000004', '产品部',  'ENGINEER', 'ENABLED'),

-- 基层部门（业务人员）
(6,  'user_mkt',  '$2b$10$RbhXBgCaJZVgDNuVMCRiReck4esIMs1nFYAxcUuhhWhDXAQAguhA.', 'mkt@company.com',       '13800000010', '市场部',  'USER',     'ENABLED'),
(7,  'user_hr',   '$2b$10$RbhXBgCaJZVgDNuVMCRiReck4esIMs1nFYAxcUuhhWhDXAQAguhA.', 'hr@company.com',        '13800000011', '人事部',  'USER',     'ENABLED'),
(8,  'user_fin',  '$2b$10$RbhXBgCaJZVgDNuVMCRiReck4esIMs1nFYAxcUuhhWhDXAQAguhA.', 'fin@company.com',       '13800000012', '财务部',  'USER',     'ENABLED'),
(9,  'user_adm',  '$2b$10$RbhXBgCaJZVgDNuVMCRiReck4esIMs1nFYAxcUuhhWhDXAQAguhA.', 'adm@company.com',       '13800000013', '行政部',  'USER',     'ENABLED'),
(10, 'user_mkt2', '$2b$10$RbhXBgCaJZVgDNuVMCRiReck4esIMs1nFYAxcUuhhWhDXAQAguhA.', 'mkt2@company.com',      '13800000014', '市场部',  'USER',     'ENABLED'),
(11, 'user_fin2', '$2b$10$RbhXBgCaJZVgDNuVMCRiReck4esIMs1nFYAxcUuhhWhDXAQAguhA.', 'fin2@company.com',      '13800000015', '财务部',  'USER',     'ENABLED'),
(12, 'user_hr2',  '$2b$10$RbhXBgCaJZVgDNuVMCRiReck4esIMs1nFYAxcUuhhWhDXAQAguhA.', 'hr2@company.com',       '13800000016', '人事部',  'USER',     'DISABLED');

-- ============================================================
-- 2. 工单类型表 — visible_dept=可见部门, engineer_dept=处理工程师部门
-- ============================================================
INSERT INTO `work_order_type` (`name`, `description`, `status`, `visible_dept`, `engineer_dept`, `sort_order`) VALUES
-- 市场部专属
('营销系统',   'CRM、营销自动化、数据分析工具',     'ENABLED', '市场部',     '产品部', 1),
('销售工具',   '销售合同系统、客户管理系统',        'ENABLED', '市场部',     '产品部', 2),
('活动IT支持', '市场活动设备、直播、展厅技术支持',   'ENABLED', '市场部',     'IT部门', 3),
-- 人事部专属
('招聘系统',   '招聘平台、简历解析、面试安排',      'ENABLED', '人事部',     '研发部', 4),
('HRIS',       '人事信息系统、员工档案、组织架构',   'ENABLED', '人事部',     '运维部', 5),
('入职IT',     '新员工入职账号开通、设备申请',      'ENABLED', '人事部',     'IT部门', 6),
-- 财务部专属
('财务软件',   '用友、金蝶等财务系统',              'ENABLED', '财务部',     '运维部', 7),
('报销系统',   '差旅报销、费用审批系统',            'ENABLED', '财务部',     '运维部', 8),
('ERP权限',    'ERP系统账号及权限管理',             'ENABLED', '财务部',     '运维部', 9),
-- 行政部专属
('设备报修',   '电脑、打印机、投影仪等设备维修',    'ENABLED', '行政部',     'IT部门', 10),
('会议室',     '会议设备、视频会议系统',            'ENABLED', '行政部',     'IT部门', 11),
('门禁打卡',   '门禁卡、考勤打卡、企业微信',        'ENABLED', '行政部',     '研发部', 12),
-- 通用（全部部门可见）
('办公网络',   'WiFi、VPN、有线网络问题',           'ENABLED', 'ALL',        '运维部', 50),
('账号权限',   '域账号、邮箱、各系统权限申请',      'ENABLED', 'ALL',        'IT部门', 51),
('软件安装',   '办公软件、设计软件、开发工具安装',   'ENABLED', 'ALL',        'IT部门', 52),
('其他',       '其他不属于以上分类的工单',          'ENABLED', 'ALL',        'IT部门', 99);

-- ============================================================
-- 3. 工单表 (8条) — 基层USER提 → 中层ENGINEER处理
-- ============================================================
INSERT INTO `work_order` (`order_no`, `title`, `content`, `status`, `priority`, `type`, `creator_id`, `assignee_id`, `resolution`, `rating`, `rating_comment`, `rated_at`, `completed_at`) VALUES

-- ── 待处理 ──
-- 市场部提 → 自动分配给产品部
('WO20260618001', '市场部电脑频繁蓝屏，急需处理',
 '市场部3台电脑近期频繁蓝屏重启，已影响活动策划工作，请尽快排查解决。',
 'PENDING', 'URGENT', '活动IT支持', 6, 5, NULL, NULL, NULL, NULL, NULL),

-- 财务部提 → 自动分配给运维部
('WO20260618002', '财务软件无法生成报表',
 '用友财务软件在生成月度报表时一直报错"数据源连接失败"，已尝试重启软件无效。',
 'PENDING', 'HIGH', '财务软件', 8, 3, NULL, NULL, NULL, NULL, NULL),

-- 行政部提 → 自动分配给IT部门
('WO20260618003', '会议室投影仪不清晰',
 '三楼大会议室的投影仪画面模糊，明天有重要客户来访需要使用，请尽快检修。',
 'PENDING', 'HIGH', '会议室', 9, 2, NULL, NULL, NULL, NULL, NULL),

-- ── 处理中 ──
-- 人事部提 → HRIS类型 → 自动分配运维部
('WO20260618004', '人事系统无法导入新员工数据',
 '招聘季新入职员工信息批量导入HR系统时提示"格式校验失败"，Excel模板已按规范填写。',
 'PROCESSING', 'HIGH', 'HRIS', 7, 3, NULL, NULL, NULL, NULL, NULL),

-- 市场部提 → 营销系统 → 自动分配产品部
('WO20260618005', '外网访问公司OA速度极慢',
 '市场部同事在外办公时访问公司OA系统加载很慢，平均等待超过30秒，急需优化远程访问体验。',
 'PROCESSING', 'MEDIUM', '营销系统', 10, 5, NULL, NULL, NULL, NULL, NULL),

-- 行政部提 → 门禁打卡 → 自动分配研发部
('WO20260618006', '企业微信打卡功能异常',
 '行政部多名员工企业微信打卡显示"定位失败"，已尝试更新App、重启手机均无效。',
 'PROCESSING', 'MEDIUM', '门禁打卡', 9, 4, NULL, NULL, NULL, NULL, NULL),

-- ── 已完成 ──
-- 财务部提 → 软件安装类型 → IT部门
('WO20260618007', '财务部新电脑安装办公软件',
 '财务部新入职同事需要安装 Office365、用友财务客户端、Adobe Reader、企业微信。',
 'COMPLETED', 'MEDIUM', '软件安装', 8, 2,
 '上午10点已完成财务部新电脑软件安装，包括Office365、用友客户端、Adobe Reader、企业微信，已确认均可正常使用。',
 5, 'IT工程师上门很快，所有软件一次性搞定，特别满意！', '2026-06-16 15:30:00', '2026-06-16 11:00:00'),

-- 人事部提 → ERP权限类型 → 运维部
('WO20260618008', 'HR系统账号权限配置',
 '新入职HR同事需要开通HR系统管理员权限，以及门禁系统和打印机的使用权限。',
 'COMPLETED', 'LOW', 'ERP权限', 7, 3,
 '已联系系统管理员完成HR系统权限配置，门禁卡已发放，打印机权限已在域控中添加。',
 4, '运维工程师处理及时，各项权限都已开通，谢谢！', '2026-06-15 10:00:00', '2026-06-15 09:30:00');

-- ============================================================
-- 4. 工单沟通留言表
-- ============================================================
INSERT INTO `comment` (`work_order_id`, `user_id`, `content`) VALUES
-- WO20260618004 沟通
(4, 7, '补充：Excel文件我发到企业微信了，麻烦帮忙看一下格式。'),
(4, 2, '收到Excel文件，初步排查是模板版本过旧，我更新一下模板发给你。'),
(4, 2, '新模板已发你企业微信，用新模板导入应该就可以了。'),
(4, 7, '好的收到，我用新模板试一下。'),

-- WO20260618005 沟通
(5, 10, '补充说明：我们是市场部在外出差的同事都反映这个问题，不是个别现象。'),
(5, 3, '收到，我先检查一下OA服务器的外网带宽和CDN配置。'),
(5, 3, '初步发现是CDN节点异常，已经切换备用节点，麻烦再试一下。'),
(5, 10, '刚才试了，速度快了很多，感谢！'),

-- WO20260618006 沟通
(6, 9, '目前已经有5个同事反映了同样的问题，影响日常考勤。'),
(6, 4, '收到，我先排查一下企业微信的接口调用日志。'),

-- WO20260618007 已完成
(7, 8, '请问大概什么时候能来安装？我们新同事明天就要正式上班了。'),
(7, 2, '明天上午10点过来，预计1小时内搞定。'),
(7, 8, '好的，到时候我在财务部等你。'),

-- WO20260618008 已完成
(8, 7, '补充：还需要开通3楼文印室的权限。'),
(8, 3, '好的，文印室权限一并处理。');

-- ============================================================
-- 5. 工单流转记录表
-- ============================================================
INSERT INTO `work_order_history` (`work_order_id`, `operator_id`, `from_status`, `to_status`, `remark`) VALUES
-- WO20260618004 (HRIS → 运维部自动分配)
(4, 7,  NULL,        'PENDING',    '人事部员工提交工单'),
(4, 3,  'PENDING',   'PROCESSING', '系统自动分配运维部处理'),
(4, 3,  'PROCESSING', 'PROCESSING', '运维工程师已接单，正在排查'),

-- WO20260618005 (营销系统 → 产品部自动分配)
(5, 10, NULL,        'PENDING',    '市场部员工提交工单'),
(5, 5,  'PENDING',   'PROCESSING', '系统自动分配产品部处理'),
(5, 5,  'PROCESSING', 'PROCESSING', '产品工程师已接单'),

-- WO20260618006 (门禁打卡 → 研发部自动分配)
(6, 9,  NULL,        'PENDING',    '行政部员工提交工单'),
(6, 4,  'PENDING',   'PROCESSING', '系统自动分配研发部处理'),
(6, 4,  'PROCESSING', 'PROCESSING', '研发工程师已接单'),

-- WO20260618007 (软件安装 → IT部门)
(7, 8,  NULL,        'PENDING',    '财务部员工提交工单'),
(7, 2,  'PENDING',   'PROCESSING', '系统自动分配IT部门处理'),
(7, 2,  'PROCESSING', 'COMPLETED', '软件安装完成，工单完结'),

-- WO20260618008 (ERP权限 → 运维部)
(8, 7,  NULL,        'PENDING',    '人事部员工提交工单'),
(8, 3,  'PENDING',   'PROCESSING', '系统自动分配运维部处理'),
(8, 3,  'PROCESSING', 'COMPLETED', '权限配置完成，工单完结');

-- ============================================================
-- 6. 消息通知表
-- ============================================================
INSERT INTO `notification` (`user_id`, `title`, `content`, `type`, `is_read`, `related_id`) VALUES
-- 管理员
(1, '待分配提醒', '目前有3个待处理工单等待分配。', 'SYSTEM_NOTICE', 0, NULL),
(1, '紧急工单',   '市场部提交了紧急工单【电脑频繁蓝屏】，请尽快分配。', 'SYSTEM_NOTICE', 0, 1),

-- IT部门工程师
(2, '新工单分配', '工单【人事系统无法导入新员工数据】已分配给您。', 'ORDER_ASSIGNED', 1, 4),
(2, '工单完成',   '工单【财务部新电脑安装办公软件】已完成，获5星评价。', 'ORDER_COMPLETED', 1, 7),

-- 运维部工程师
(3, '新工单分配', '工单【外网访问OA速度极慢】已分配给您。', 'ORDER_ASSIGNED', 0, 5),
(3, '工单完成',   '工单【HR系统账号权限配置】已完成，获4星评价。', 'ORDER_COMPLETED', 1, 8),

-- 研发部工程师
(4, '新工单分配', '工单【企业微信打卡功能异常】已分配给您。', 'ORDER_ASSIGNED', 0, 6),

-- 市场部
(6,  '工单已提交', '您的工单【市场部电脑频繁蓝屏】已提交成功。', 'SYSTEM_NOTICE', 0, 1),
(10, '进度更新',   '您的工单【外网访问OA速度极慢】已有运维工程师接单。', 'SYSTEM_NOTICE', 1, 5),

-- 人事部
(7,  '进度更新',   '您的工单【人事系统无法导入新员工数据】已有IT工程师接单。', 'SYSTEM_NOTICE', 1, 4),
(7,  '工单已解决', '您的工单【HR系统账号权限配置】已处理完成，请评价。', 'ORDER_COMPLETED', 1, 8),

-- 财务部
(8,  '工单已提交', '您的工单【财务软件无法生成报表】已提交成功。', 'SYSTEM_NOTICE', 0, 2),
(8,  '工单已解决', '您的工单【财务部新电脑安装办公软件】已处理完成，请评价。', 'ORDER_COMPLETED', 1, 7),

-- 行政部
(9,  '工单已提交', '您的工单【会议室投影仪不清晰】已提交成功。', 'SYSTEM_NOTICE', 0, 3),
(9,  '进度更新',   '您的工单【企业微信打卡功能异常】已有研发工程师接单。', 'SYSTEM_NOTICE', 0, 6);

-- ============================================================
-- 7. 知识库文章表
-- ============================================================
INSERT INTO `knowledge_article` (`title`, `content`, `summary`, `category`, `author_id`, `status`, `view_count`, `like_count`) VALUES
('【IT指南】Outlook 邮箱配置与常见问题',
 '## 邮箱配置步骤\n1. 打开Outlook → 文件 → 添加账户\n2. 收件服务器: imap.company.com\n3. 发件服务器: smtp.company.com\n\n### 常见错误\n- 连接失败: 检查VPN是否连接\n- 密码错误: 每90天需更换密码',
 'Outlook邮箱完整配置步骤及常见错误排查。',
 'TECH', 2, 'PUBLISHED', 230, 18),

('【操作指南】VPN 远程办公连接教程',
 '## Windows\n1. 安装AnyConnect客户端\n2. 服务器: vpn.company.com\n3. 输入域账号密码\n\n## 常见问题\n- Token过期需联系IT重置\n- 连接超时请重启路由器',
 'VPN连接完整教程，含常见问题解决。',
 'GUIDE', 3, 'PUBLISHED', 315, 28),

('【FAQ】新员工入职 IT 资源开通指引',
 '## 必开项目\n- 域账号（电脑/VPN）\n- 企业邮箱\n- 企业微信\n\n## 按需申请\n- ERP权限(财务/采购)\n- Jira(研发)\n- 设计软件(设计)\n\n申请发至 it-support@company.com',
 '新员工入职IT账号开通清单及流程。',
 'FAQ', 2, 'PUBLISHED', 420, 35),

('【技术手册】公司内网故障快速排查',
 '## 自查步骤\n1. 检查网线/WiFi连接\n2. ping test.company.com\n3. 检查浏览器代理设置\n\n如仍无法解决请提交工单，附上ipconfig截图。',
 '网络故障自查步骤，快速定位减少等待。',
 'TECH', 3, 'PUBLISHED', 175, 22),

('【运维文档】常见系统问题处理手册',
 '## 财务软件\n- 报表生成失败: 检查数据源连接\n- 凭证无法保存: 清缓存重试\n\n## HR系统\n- 导入失败: 确认模板版本\n- 权限异常: 联系系统管理员',
 '各业务系统常见问题处理方案汇总。',
 'TECH', 2, 'PUBLISHED', 142, 15);

-- ============================================================
-- 8. 知识库文章点赞记录表
-- ============================================================
INSERT INTO `knowledge_like` (`article_id`, `user_id`) VALUES
(1, 6), (1, 7), (1, 8), (1, 9), (1, 10),
(2, 6), (2, 7), (2, 8), (2, 10),
(3, 6), (3, 7), (3, 9),
(4, 6), (4, 8), (4, 9), (4, 10),
(5, 8), (5, 7);

-- ============================================================
-- 9. 系统操作日志表
-- ============================================================
INSERT INTO `operation_log` (`user_id`, `username`, `action`, `module`, `target_id`, `detail`, `ip_address`) VALUES
-- 登录
(1,  'admin',        'USER_LOGIN',   'SYSTEM', NULL, '管理员登录',       '192.168.0.1'),
(2,  'engineer_it',  'USER_LOGIN',   'SYSTEM', NULL, 'IT工程师登录',     '192.168.0.10'),
(3,  'engineer_ops', 'USER_LOGIN',   'SYSTEM', NULL, '运维工程师登录',    '192.168.0.11'),
(4,  'engineer_dev', 'USER_LOGIN',   'SYSTEM', NULL, '研发工程师登录',    '192.168.0.12'),
(6,  'user_mkt',     'USER_LOGIN',   'SYSTEM', NULL, '市场部员工登录',    '192.168.0.20'),

-- 创建工单
(6,  'user_mkt',  'CREATE_ORDER', 'ORDER', 1, '创建工单【市场部电脑频繁蓝屏】',           '192.168.0.20'),
(8,  'user_fin',  'CREATE_ORDER', 'ORDER', 2, '创建工单【财务软件无法生成报表】',           '192.168.0.22'),
(9,  'user_adm',  'CREATE_ORDER', 'ORDER', 3, '创建工单【会议室投影仪不清晰】',              '192.168.0.23'),
(7,  'user_hr',   'CREATE_ORDER', 'ORDER', 4, '创建工单【人事系统无法导入新员工数据】',       '192.168.0.21'),
(10, 'user_mkt2', 'CREATE_ORDER', 'ORDER', 5, '创建工单【外网访问公司OA速度极慢】',          '192.168.0.24'),
(9,  'user_adm',  'CREATE_ORDER', 'ORDER', 6, '创建工单【企业微信打卡功能异常】',             '192.168.0.23'),
(8,  'user_fin',  'CREATE_ORDER', 'ORDER', 7, '创建工单【财务部新电脑安装办公软件】',         '192.168.0.22'),
(7,  'user_hr',   'CREATE_ORDER', 'ORDER', 8, '创建工单【HR系统账号权限配置】',             '192.168.0.21'),

-- 管理员分配
(1, 'admin', 'ASSIGN_ORDER', 'ORDER', 4, '分配工单给IT部门(engineer_it)',    '192.168.0.1'),
(1, 'admin', 'ASSIGN_ORDER', 'ORDER', 5, '分配工单给运维部(engineer_ops)',    '192.168.0.1'),
(1, 'admin', 'ASSIGN_ORDER', 'ORDER', 6, '分配工单给研发部(engineer_dev)',    '192.168.0.1'),
(1, 'admin', 'ASSIGN_ORDER', 'ORDER', 7, '分配工单给IT部门(engineer_it)',    '192.168.0.1'),
(1, 'admin', 'ASSIGN_ORDER', 'ORDER', 8, '分配工单给运维部(engineer_ops)',    '192.168.0.1'),

-- 工程师接单
(2, 'engineer_it',  'ACCEPT_ORDER', 'ORDER', 4, 'IT工程师接单，开始排查',   '192.168.0.10'),
(3, 'engineer_ops', 'ACCEPT_ORDER', 'ORDER', 5, '运维工程师接单，开始排查',  '192.168.0.11'),
(4, 'engineer_dev', 'ACCEPT_ORDER', 'ORDER', 6, '研发工程师接单，开始排查',  '192.168.0.12'),

-- 工单完成
(2, 'engineer_it',  'COMPLETE_ORDER', 'ORDER', 7, '完成工单：已安装全套办公软件', '192.168.0.10'),
(3, 'engineer_ops', 'COMPLETE_ORDER', 'ORDER', 8, '完成工单：已配置HR系统权限',   '192.168.0.11'),

-- 评价
(8, 'user_fin', 'UPDATE_ORDER', 'ORDER', 7, '评价5星：工程师上门很快，特别满意',    '192.168.0.22'),
(7, 'user_hr',  'UPDATE_ORDER', 'ORDER', 8, '评价4星：处理及时，权限都开通了',       '192.168.0.21'),

-- 留言
(7, 'user_hr',      'ADD_COMMENT', 'ORDER', 4, '在工单中添加留言', '192.168.0.21'),
(2, 'engineer_it',  'ADD_COMMENT', 'ORDER', 4, '在工单中回复留言', '192.168.0.10'),
(10, 'user_mkt2',   'ADD_COMMENT', 'ORDER', 5, '在工单中添加留言', '192.168.0.24'),
(3, 'engineer_ops', 'ADD_COMMENT', 'ORDER', 5, '在工单中回复留言', '192.168.0.11'),

-- 知识库
(2, 'engineer_it',  'CREATE_ARTICLE', 'KNOWLEDGE', 1, '发布文章【Outlook邮箱配置指南】',  '192.168.0.10'),
(3, 'engineer_ops', 'CREATE_ARTICLE', 'KNOWLEDGE', 2, '发布文章【VPN远程办公连接教程】',   '192.168.0.11');

-- ============================================================
-- 10. 工单附件表
-- ============================================================
INSERT INTO `work_order_attachment` (`work_order_id`, `file_name`, `file_url`, `file_size`) VALUES
-- WO20260618004 (人事系统无法导入新员工数据)
(4, '新员工导入模板.xlsx',               '/uploads/order/2026/06/a1b2c3d4e5f6.xlsx',       245760),
(4, 'HR系统错误截图.png',                 '/uploads/order/2026/06/b2c3d4e5f6a7.png',        512000),
-- WO20260618005 (外网访问OA速度极慢)
(5, '外网访问速度测试结果.pdf',            '/uploads/order/2026/06/c3d4e5f6a7b8.pdf',        368640),
-- WO20260618007 (财务部新电脑安装办公软件)
(7, '软件安装清单.xlsx',                  '/uploads/order/2026/06/d4e5f6a7b8c9.xlsx',       102400),
(7, '安装完成确认单.pdf',                 '/uploads/order/2026/06/e5f6a7b8c9d0.pdf',        204800),
-- WO20260618008 (HR系统账号权限配置)
(8, '权限申请表.pdf',                     '/uploads/order/2026/06/f6a7b8c9d0e1.pdf',        307200);

-- ============================================================
-- 11. 知识库文章附件表
-- ============================================================
INSERT INTO `knowledge_attachment` (`article_id`, `file_name`, `file_url`, `file_size`) VALUES
(1, 'Outlook配置步骤图解.pdf',            '/uploads/knowledge/2026/06/g7b8c9d0e1f2.pdf',    512000),
(2, 'AnyConnect客户端安装包指南.pdf',      '/uploads/knowledge/2026/06/h8c9d0e1f2g3.pdf',    409600),
(4, '常见网络故障排查清单.xlsx',           '/uploads/knowledge/2026/06/i9d0e1f2g3h4.xlsx',   153600);

-- ============================================================
-- 数据统计
-- ============================================================
SELECT '用户表' AS `表名`, COUNT(*) AS `记录数` FROM `user`
UNION ALL SELECT '工单类型表', COUNT(*) FROM `work_order_type`
UNION ALL SELECT '工单表', COUNT(*) FROM `work_order`
UNION ALL SELECT '留言表', COUNT(*) FROM `comment`
UNION ALL SELECT '流转记录表', COUNT(*) FROM `work_order_history`
UNION ALL SELECT '通知表', COUNT(*) FROM `notification`
UNION ALL SELECT '知识库文章表', COUNT(*) FROM `knowledge_article`
UNION ALL SELECT '点赞记录表', COUNT(*) FROM `knowledge_like`
UNION ALL SELECT '操作日志表', COUNT(*) FROM `operation_log`
UNION ALL SELECT '工单附件表', COUNT(*) FROM `work_order_attachment`
UNION ALL SELECT '知识库附件表', COUNT(*) FROM `knowledge_attachment`;
