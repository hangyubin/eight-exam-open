-- ----------------------------
-- 爱考医院考试系统 - 种子数据
-- 默认账号：admin / admin123（超级管理员，拥有全部权限）
-- 业务角色：paper 出卷员、examinee 考生、auditor 审题员
-- 本脚本不指定数据库：跟随导入命令所选的库（install.sh 已带上库名）
-- ----------------------------

-- ----------------------------
-- 一、部门数据
-- ----------------------------
insert into sys_dept values(100, 0,    '0',       '爱考医院',   0, '若依', '15888888888', 'ry@qq.com', '0', '0', 'admin', sysdate(), '', null, '顶级机构');
insert into sys_dept values(101, 100,  '0,100',   '总院',       1, '若依', '15888888888', 'ry@qq.com', '0', '0', 'admin', sysdate(), '', null, '总院');
insert into sys_dept values(102, 100,  '0,100',   '分院',       2, '若依', '15888888888', 'ry@qq.com', '0', '0', 'admin', sysdate(), '', null, '分院');
insert into sys_dept values(103, 101,  '0,100,101','内科',      1, '若依', '15666666666', 'ry@qq.com', '0', '0', 'admin', sysdate(), '', null, '内科');
insert into sys_dept values(104, 101,  '0,100,101','外科',      2, '若依', '15666666666', 'ry@qq.com', '0', '0', 'admin', sysdate(), '', null, '外科');
insert into sys_dept values(105, 101,  '0,100,101','行政部',    3, '若依', '15666666666', 'ry@qq.com', '0', '0', 'admin', sysdate(), '', null, '行政部');
insert into sys_dept values(106, 102,  '0,100,102','门诊部',    1, '若依', '15666666666', 'ry@qq.com', '0', '0', 'admin', sysdate(), '', null, '门诊部');
insert into sys_dept values(107, 102,  '0,100,102','住院部',    2, '若依', '15666666666', 'ry@qq.com', '0', '0', 'admin', sysdate(), '', null, '住院部');

-- ----------------------------
-- 二、用户数据（密码均为 admin123 的 BCrypt 密文）
-- ----------------------------
insert into sys_user values(1, NULL, 'admin', '爱考管理员', '00', 'admin@qq.com',  '15888888888', '0', '', null, '$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2', '0', '0', '127.0.0.1', sysdate(), 'admin', sysdate(), '', null, '超级管理员');

-- ----------------------------
-- 三、岗位数据
-- ----------------------------
insert into sys_post values(1, 'dean',   '院长',     1, '0', 'admin', sysdate(), '', null, '');
insert into sys_post values(2, 'doctor', '医生',     2, '0', 'admin', sysdate(), '', null, '');
insert into sys_post values(3, 'hr',     '人事专员', 3, '0', 'admin', sysdate(), '', null, '');
insert into sys_post values(4, 'user',   '普通员工', 4, '0', 'admin', sysdate(), '', null, '');

-- ----------------------------
-- 四、角色数据
-- ----------------------------
insert into sys_role values(1, '超级管理员', 'admin',    1, 1, 1, 1, '0', '0', 'admin', sysdate(), '', null, '超级管理员（拥有全部权限）');
insert into sys_role values(3, '出卷员',     'paper',    3, 2, 1, 1, '0', '0', 'admin', sysdate(), '', null, '题库/试题/试卷管理');
insert into sys_role values(4, '考生',       'examinee', 4, 2, 1, 1, '0', '0', 'admin', sysdate(), '', null, '在线考试、查看本人考试记录');
insert into sys_role values(5, '监考',       'invigilator', 5, 1, 1, 1, '0', '0', 'admin', sysdate(), '', null, '查看考试情况、强制收卷、退回重答');
insert into sys_role values(6, '审题员',     'auditor',  6, 2, 1, 1, '0', '0', 'admin', sysdate(), '', null, '试卷审核：通过/驳回');

insert into sys_user_role values (1, 1);
insert into sys_user_post values (1, 1);

-- ----------------------------
-- 五、参数配置
-- ----------------------------
insert into sys_config values(1, '主框架-默认首页风格',  'sys.index.themeVersion',       'inner',     'Y', 'admin', sysdate(), '', null, '登录后首页的展示页面');
insert into sys_config values(2, '主框架-账号初始密码',  'sys.user.initPassword',        '123456',    'Y', 'admin', sysdate(), '', null, '用户管理-新增用户的初始密码');
insert into sys_config values(3, '主框架-验证码开关',    'sys.account.captchaEnabled',   'true',      'Y', 'admin', sysdate(), '', null, '是否开启验证码功能（true开启 false关闭）');
insert into sys_config values(4, '主框架-注册功能开关',  'sys.account.registerUser',     'true',      'Y', 'admin', sysdate(), '', null, '是否开启注册用户功能（true开启 false关闭）');
insert into sys_config values(5, '主框架-验证码类型',    'sys.account.captchaType',      'math',      'Y', 'admin', sysdate(), '', null, '验证码类型 math数字计算 char字符验证');

-- ----------------------------
-- 六、字典类型与数据
-- ----------------------------
insert into sys_dict_type values(1,  '用户性别',   'sys_user_sex',      '0', 'admin', sysdate(), '', null, '用户性别列表');
insert into sys_dict_type values(2,  '菜单状态',   'sys_show_hide',     '0', 'admin', sysdate(), '', null, '菜单状态列表');
insert into sys_dict_type values(3,  '系统开关',   'sys_normal_disable','0', 'admin', sysdate(), '', null, '系统开关列表');
insert into sys_dict_type values(4,  '通知类型',   'sys_notice_type',   '0', 'admin', sysdate(), '', null, '通知类型列表');
insert into sys_dict_type values(5,  '通知状态',   'sys_notice_status', '0', 'admin', sysdate(), '', null, '通知状态列表');
insert into sys_dict_type values(6,  '是否',       'sys_yes_no',        '0', 'admin', sysdate(), '', null, '系统是否列表');
insert into sys_dict_type values(10, '考试题型',   'question_type',     '0', 'admin', sysdate(), '', null, '考试支持的题型');
insert into sys_dict_type values(11, '试题难度',   'question_level',    '0', 'admin', sysdate(), '', null, '试题难度列表');
insert into sys_dict_type values(12, '试卷类型',   'paper_type',   '0', 'admin', sysdate(), '', null, '固定/时段/任务试卷');
insert into sys_dict_type values(13, '组卷类型',   'paper_compose',     '0', 'admin', sysdate(), '', null, '动态/抽题/手动组卷（前端 paper/index 使用）');
insert into sys_dict_type values(14, '答卷状态',   'grade_status',      '0', 'admin', sysdate(), '', null, '考生答卷状态');
insert into sys_dict_type values(15, '试卷状态',   'paper_status',      '0', 'admin', sysdate(), '', null, '试卷发布状态');
insert into sys_dict_type values(16, '组卷策略',   'compose_strategy',  '0', 'admin', sysdate(), '', null, '组卷页使用的组卷类型字典');
insert into sys_dict_type values(17, '考试模式',   'paper_pattern',     '0', 'admin', sysdate(), '', null, '切屏限制/考题乱序等考试模式');
insert into sys_dict_type values(18, '答题结果',   'answer_correct',    '0', 'admin', sysdate(), '', null, '客观题判题结果');
insert into sys_dict_type values(19, '试卷审核状态','paper_audit',      '0', 'admin', sysdate(), '', null, '试卷审题审核流程状态');

insert into sys_dict_data values(1,  1, '男',     '0', 'sys_user_sex',       '', 'primary', 'Y', '0', 'admin', sysdate(), '', null, '性别男');
insert into sys_dict_data values(2,  2, '女',     '1', 'sys_user_sex',       '', 'danger',  1, '0', 'admin', sysdate(), '', null, '性别女');
insert into sys_dict_data values(3,  3, '未知',   '2', 'sys_user_sex',       '', 'info',    1, '0', 'admin', sysdate(), '', null, '性别未知');
insert into sys_dict_data values(4,  1, '显示',   '0', 'sys_show_hide',      '', 'primary', 'Y', '0', 'admin', sysdate(), '', null, '显示菜单');
insert into sys_dict_data values(5,  2, '隐藏',   '1', 'sys_show_hide',      '', 'danger',  1, '0', 'admin', sysdate(), '', null, '隐藏菜单');
insert into sys_dict_data values(6,  1, '正常',   '0', 'sys_normal_disable', '', 'primary', 'Y', '0', 'admin', sysdate(), '', null, '正常状态');
insert into sys_dict_data values(7,  2, '停用',   '1', 'sys_normal_disable', '', 'danger',  1, '0', 'admin', sysdate(), '', null, '停用状态');
insert into sys_dict_data values(8,  1, '通知',   '1', 'sys_notice_type',    '', 'warning', 'Y', '0', 'admin', sysdate(), '', null, '通知');
insert into sys_dict_data values(9,  2, '公告',   '2', 'sys_notice_type',    '', 'success', 'Y', '0', 'admin', sysdate(), '', null, '公告');
insert into sys_dict_data values(97, 3, '考场纪律', '3', 'sys_notice_type',    '', 'danger',  'Y', '0', 'admin', sysdate(), '', null, '进入正式考试前强制阅读');
insert into sys_dict_data values(10, 1, '正常',   '0', 'sys_notice_status',  '', 'primary', 'Y', '0', 'admin', sysdate(), '', null, '正常状态');
insert into sys_dict_data values(11, 2, '关闭',   '1', 'sys_notice_status',  '', 'danger',  1, '0', 'admin', sysdate(), '', null, '关闭状态');
insert into sys_dict_data values(12, 1, '是',     'Y', 'sys_yes_no',         '', 'primary', 'Y', '0', 'admin', sysdate(), '', null, '是');
insert into sys_dict_data values(13, 2, '否',     'N', 'sys_yes_no',         '', 'danger',  1, '0', 'admin', sysdate(), '', null, '否');

insert into sys_dict_data values(20, 1,  '单选题',       '0',  'question_type',  '', 'primary', 0, '0', 'admin', sysdate(), '', null, 'A1/A2型单选题');
insert into sys_dict_data values(21, 2,  '多选题',       '1',  'question_type',  '', 'primary', 0, '0', 'admin', sysdate(), '', null, '');
insert into sys_dict_data values(22, 3,  '填空题',       '2',  'question_type',  '', 'info',    0, '0', 'admin', sysdate(), '', null, '');
insert into sys_dict_data values(23, 4,  '名词解释',     '3',  'question_type',  '', 'info',    0, '0', 'admin', sysdate(), '', null, '');
insert into sys_dict_data values(24, 5,  '简答题',       '4',  'question_type',  '', 'info',    0, '0', 'admin', sysdate(), '', null, '');
insert into sys_dict_data values(25, 6,  '病例分析题',   '5',  'question_type',  '', 'info',    0, '0', 'admin', sysdate(), '', null, '');
insert into sys_dict_data values(26, 7,  '论述题',       '6',  'question_type',  '', 'info',    0, '0', 'admin', sysdate(), '', null, '');
insert into sys_dict_data values(27, 8,  'B1配伍题',     '7',  'question_type',  '', 'warning', 0, '0', 'admin', sysdate(), '', null, '');
insert into sys_dict_data values(28, 9,  'A3/A4单选题',  '8',  'question_type',  '', 'warning', 0, '0', 'admin', sysdate(), '', null, '病例串单选题');
insert into sys_dict_data values(29, 10, 'A3/A4多选题',  '9',  'question_type',  '', 'warning', 0, '0', 'admin', sysdate(), '', null, '病例串多选题');
insert into sys_dict_data values(30, 11, '判断题',       '10', 'question_type',  '', 'success', 0, '0', 'admin', sysdate(), '', null, '');
insert into sys_dict_data values(31, 12, '影像题',       '11', 'question_type',  '', 'danger',  0, '0', 'admin', sysdate(), '', null, '');
insert into sys_dict_data values(40, 1, '简单', '1', 'question_level',  '', 'success', 'Y', '0', 'admin', sysdate(), '', null, '一级难度');
insert into sys_dict_data values(41, 2, '适中', '2', 'question_level',  '', 'primary', 'Y', '0', 'admin', sysdate(), '', null, '二级难度');
insert into sys_dict_data values(42, 3, '困难', '3', 'question_level',  '', 'danger',  1, '0', 'admin', sysdate(), '', null, '三级难度');
insert into sys_dict_data values(50, 1, '固定试卷', '0', 'paper_type', '', 'primary', 'Y', '0', 'admin', sysdate(), '', null, '');
insert into sys_dict_data values(51, 2, '时段试卷', '1', 'paper_type', '', 'info',    1, '0', 'admin', sysdate(), '', null, '');
insert into sys_dict_data values(52, 3, '任务试卷', '2', 'paper_type', '', 'warning', 'Y', '0', 'admin', sysdate(), '', null, '');
insert into sys_dict_data values(60, 1, '动态组卷', '0', 'paper_compose', '', 'primary', 'Y', '0', 'admin', sysdate(), '', null, '');
insert into sys_dict_data values(61, 2, '抽题组卷', '1', 'paper_compose', '', 'primary', 1, '0', 'admin', sysdate(), '', null, '');
insert into sys_dict_data values(62, 3, '手动组卷', '2', 'paper_compose', '', 'warning', 'Y', '0', 'admin', sysdate(), '', null, '');
insert into sys_dict_data values(63, 1, '动态组卷', '0', 'compose_strategy', '', 'primary', 'Y', '0', 'admin', sysdate(), '', null, '');
insert into sys_dict_data values(64, 2, '抽题组卷', '1', 'compose_strategy', '', 'info',    1, '0', 'admin', sysdate(), '', null, '');
insert into sys_dict_data values(65, 3, '手动组卷', '2', 'compose_strategy', '', 'warning', 'Y', '0', 'admin', sysdate(), '', null, '');
-- 考试模式（code 与前端 examInfo.vue 判断一致：3切屏限制；人脸/定时抓拍已移除）
insert into sys_dict_data values(68, 1, '切屏限制',     '3', 'paper_pattern', '', 'danger',  0, '0', 'admin', sysdate(), '', null, '检测切出考试页面并记录时长，超限自动交卷');
insert into sys_dict_data values(69, 4, '考题乱序',     '4', 'paper_pattern', '', 'info',    0, '0', 'admin', sysdate(), '', null, '考生题目顺序随机');
insert into sys_dict_data values(90, 5, '结束自动提交', '5', 'paper_pattern', '', 'info',    0, '0', 'admin', sysdate(), '', null, '考试时间结束自动交卷');
insert into sys_dict_data values(91, 6, '提交显示分数', '6', 'paper_pattern', '', 'success', 0, '0', 'admin', sysdate(), '', null, '交卷后立即显示得分');
insert into sys_dict_data values(92, 1, '正确', '1', 'answer_correct', '', 'success', 'Y', '0', 'admin', sysdate(), '', null, '');
insert into sys_dict_data values(93, 2, '错误', '0', 'answer_correct', '', 'danger',  1, '0', 'admin', sysdate(), '', null, '');
insert into sys_dict_data values(70, 1, '未交卷',   '0', 'grade_status',  '', 'info',    1, '0', 'admin', sysdate(), '', null, '');
insert into sys_dict_data values(71, 2, '已交卷',   '1', 'grade_status',  '', 'warning', 'Y', '0', 'admin', sysdate(), '', null, '已交卷，系统自动判分');
insert into sys_dict_data values(72, 3, '已判分',   '2', 'grade_status',  '', 'success', 'Y', '0', 'admin', sysdate(), '', null, '');
insert into sys_dict_data values(80, 1, '未发布',   '0', 'paper_status',  '', 'info',    1, '0', 'admin', sysdate(), '', null, '');
insert into sys_dict_data values(81, 2, '已发布',   '1', 'paper_status',  '', 'success', 'Y', '0', 'admin', sysdate(), '', null, '');
insert into sys_dict_data values(82, 3, '取消发布', '2', 'paper_status',  '', 'danger',  1, '0', 'admin', sysdate(), '', null, '');
insert into sys_dict_data values(94, 1, '待审核',   '0', 'paper_audit',  '', 'warning', 'Y', '0', 'admin', sysdate(), '', null, '');
insert into sys_dict_data values(95, 2, '审核通过', '1', 'paper_audit',  '', 'success', 'Y', '0', 'admin', sysdate(), '', null, '');
insert into sys_dict_data values(96, 3, '审核驳回', '2', 'paper_audit',  '', 'danger',  1, '0', 'admin', sysdate(), '', null, '');

-- ----------------------------
-- 七、菜单 - 若依系统管理/监控/工具（菜单ID 1-999）
-- ----------------------------
-- 一级目录
insert into sys_menu values('1', '系统管理', '0', '1', 'system',           null, '', 1, 0, 'M', '0', '0', '', 'system',   'admin', sysdate(), '', null, '系统管理目录');
-- 系统监控菜单（在线用户/服务监控/缓存监控/缓存列表）已移除：相关内容并入系统概况首页

-- 系统管理子菜单
insert into sys_menu values('100', '用户管理', '1', '1', 'user',   'system/user/index',   '', 1, 0, 'C', '0', '0', 'system:user:list',   'user',    'admin', sysdate(), '', null, '用户管理菜单');
insert into sys_menu values('101', '角色管理', '1', '2', 'role',   'system/role/index',   '', 1, 0, 'C', '0', '0', 'system:role:list',   'peoples', 'admin', sysdate(), '', null, '角色管理菜单');
insert into sys_menu values('102', '菜单管理', '1', '3', 'menu',   'system/menu/index',   '', 1, 0, 'C', '0', '0', 'system:menu:list',   'tree-table', 'admin', sysdate(), '', null, '菜单管理菜单');
insert into sys_menu values('103', '部门管理', '1', '4', 'dept',   'system/dept/index',   '', 1, 0, 'C', '0', '0', 'system:dept:list',   'tree',    'admin', sysdate(), '', null, '部门管理菜单');
insert into sys_menu values('104', '岗位管理', '1', '5', 'post',   'system/post/index',   '', 1, 0, 'C', '0', '0', 'system:post:list',   'post',    'admin', sysdate(), '', null, '岗位管理菜单');
insert into sys_menu values('105', '字典管理', '1', '6', 'dict',   'system/dict/index',   '', 1, 0, 'C', '0', '0', 'system:dict:list',   'dict',    'admin', sysdate(), '', null, '字典管理菜单');
insert into sys_menu values('106', '参数设置', '1', '7', 'config', 'system/config/index', '', 1, 0, 'C', '0', '0', 'system:config:list', 'edit',    'admin', sysdate(), '', null, '参数设置菜单');
insert into sys_menu values('107', '通知公告', '1', '8', 'notice', 'system/notice/index', '', 1, 0, 'C', '0', '0', 'system:notice:list', 'message', 'admin', sysdate(), '', null, '通知公告菜单');
insert into sys_menu values('108', '日志管理', '1', '9', 'log',    '', '', 1, 0, 'M', '1', '0', '', 'log', 'admin', sysdate(), '', null, '日志管理目录');
-- 系统概况菜单（原独立首页已移除，/ 会跳转到 /system/home）
insert into sys_menu values('110', '系统概况', '1', '0', 'home',   'index',               '', 1, 0, 'C', '0', '0', '',                    'dashboard','admin', sysdate(), '', null, '系统概况首页');

-- 日志管理子菜单
insert into sys_menu values('500', '操作日志', '108', '1', 'operlog',   'monitor/operlog/index',   '', 1, 0, 'C', '0', '0', 'monitor:operlog:list',   'form',        'admin', sysdate(), '', null, '操作日志菜单');
insert into sys_menu values('501', '登录日志', '108', '2', 'logininfor','monitor/logininfor/index','', 1, 0, 'C', '0', '0', 'monitor:logininfor:list','logininfor',  'admin', sysdate(), '', null, '登录日志菜单');

-- 用户管理按钮
insert into sys_menu values('1000', '用户查询', '100', '1', '', '', '', 1, 0, 'F', '0', '0', 'system:user:query',     '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('1001', '用户新增', '100', '2', '', '', '', 1, 0, 'F', '0', '0', 'system:user:add',       '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('1002', '用户修改', '100', '3', '', '', '', 1, 0, 'F', '0', '0', 'system:user:edit',      '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('1003', '用户删除', '100', '4', '', '', '', 1, 0, 'F', '0', '0', 'system:user:remove',    '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('1004', '用户导出', '100', '5', '', '', '', 1, 0, 'F', '0', '0', 'system:user:export',    '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('1005', '用户导入', '100', '6', '', '', '', 1, 0, 'F', '0', '0', 'system:user:import',    '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('1006', '重置密码', '100', '7', '', '', '', 1, 0, 'F', '0', '0', 'system:user:resetPwd',  '#', 'admin', sysdate(), '', null, '');
-- 角色管理按钮
insert into sys_menu values('1011', '角色查询', '101', '1', '', '', '', 1, 0, 'F', '0', '0', 'system:role:query',     '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('1012', '角色新增', '101', '2', '', '', '', 1, 0, 'F', '0', '0', 'system:role:add',       '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('1013', '角色修改', '101', '3', '', '', '', 1, 0, 'F', '0', '0', 'system:role:edit',      '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('1014', '角色删除', '101', '4', '', '', '', 1, 0, 'F', '0', '0', 'system:role:remove',    '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('1015', '角色导出', '101', '5', '', '', '', 1, 0, 'F', '0', '0', 'system:role:export',    '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('1016', '数据权限', '101', '6', '', '', '', 1, 0, 'F', '0', '0', 'system:role:dataScope', '#', 'admin', sysdate(), '', null, '');
-- 菜单管理按钮
insert into sys_menu values('1021', '菜单查询', '102', '1', '', '', '', 1, 0, 'F', '0', '0', 'system:menu:query',  '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('1022', '菜单新增', '102', '2', '', '', '', 1, 0, 'F', '0', '0', 'system:menu:add',    '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('1023', '菜单修改', '102', '3', '', '', '', 1, 0, 'F', '0', '0', 'system:menu:edit',   '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('1024', '菜单删除', '102', '4', '', '', '', 1, 0, 'F', '0', '0', 'system:menu:remove', '#', 'admin', sysdate(), '', null, '');
-- 部门管理按钮
insert into sys_menu values('1027', '部门查询', '103', '1', '', '', '', 1, 0, 'F', '0', '0', 'system:dept:query',  '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('1028', '部门新增', '103', '2', '', '', '', 1, 0, 'F', '0', '0', 'system:dept:add',    '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('1029', '部门修改', '103', '3', '', '', '', 1, 0, 'F', '0', '0', 'system:dept:edit',   '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('1030', '部门删除', '103', '4', '', '', '', 1, 0, 'F', '0', '0', 'system:dept:remove', '#', 'admin', sysdate(), '', null, '');
-- 岗位管理按钮
insert into sys_menu values('1031', '岗位查询', '104', '1', '', '', '', 1, 0, 'F', '0', '0', 'system:post:query',  '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('1032', '岗位新增', '104', '2', '', '', '', 1, 0, 'F', '0', '0', 'system:post:add',    '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('1033', '岗位修改', '104', '3', '', '', '', 1, 0, 'F', '0', '0', 'system:post:edit',   '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('1034', '岗位删除', '104', '4', '', '', '', 1, 0, 'F', '0', '0', 'system:post:remove', '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('1035', '岗位导出', '104', '5', '', '', '', 1, 0, 'F', '0', '0', 'system:post:export', '#', 'admin', sysdate(), '', null, '');
-- 字典管理按钮
insert into sys_menu values('1036', '字典类型查询', '105', '1', '', '', '', 1, 0, 'F', '0', '0', 'system:dict:query',  '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('1037', '字典类型新增', '105', '2', '', '', '', 1, 0, 'F', '0', '0', 'system:dict:add',    '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('1038', '字典类型修改', '105', '3', '', '', '', 1, 0, 'F', '0', '0', 'system:dict:edit',   '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('1039', '字典类型删除', '105', '4', '', '', '', 1, 0, 'F', '0', '0', 'system:dict:remove', '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('1040', '字典类型导出', '105', '5', '', '', '', 1, 0, 'F', '0', '0', 'system:dict:export', '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('1041', '字典数据查询', '105', '6', '', '', '', 1, 0, 'F', '0', '0', 'system:dict:query',  '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('1042', '字典数据新增', '105', '7', '', '', '', 1, 0, 'F', '0', '0', 'system:dict:add',    '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('1043', '字典数据修改', '105', '8', '', '', '', 1, 0, 'F', '0', '0', 'system:dict:edit',   '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('1044', '字典数据删除', '105', '9', '', '', '', 1, 0, 'F', '0', '0', 'system:dict:remove', '#', 'admin', sysdate(), '', null, '');
-- 参数设置按钮
insert into sys_menu values('1046', '参数查询', '106', '1', '', '', '', 1, 0, 'F', '0', '0', 'system:config:query',  '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('1047', '参数新增', '106', '2', '', '', '', 1, 0, 'F', '0', '0', 'system:config:add',    '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('1048', '参数修改', '106', '3', '', '', '', 1, 0, 'F', '0', '0', 'system:config:edit',   '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('1049', '参数删除', '106', '4', '', '', '', 1, 0, 'F', '0', '0', 'system:config:remove', '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('1050', '参数导出', '106', '5', '', '', '', 1, 0, 'F', '0', '0', 'system:config:export', '#', 'admin', sysdate(), '', null, '');
-- 通知公告按钮
insert into sys_menu values('1051', '通知查询', '107', '1', '', '', '', 1, 0, 'F', '0', '0', 'system:notice:query',  '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('1052', '通知新增', '107', '2', '', '', '', 1, 0, 'F', '0', '0', 'system:notice:add',    '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('1053', '通知修改', '107', '3', '', '', '', 1, 0, 'F', '0', '0', 'system:notice:edit',   '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('1054', '通知删除', '107', '4', '', '', '', 1, 0, 'F', '0', '0', 'system:notice:remove', '#', 'admin', sysdate(), '', null, '');
-- 日志按钮
insert into sys_menu values('1055', '操作日志删除', '500', '1', '', '', '', 1, 0, 'F', '0', '0', 'monitor:operlog:remove',    '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('1056', '操作日志导出', '500', '2', '', '', '', 1, 0, 'F', '0', '0', 'monitor:operlog:export',    '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('1057', '登录日志删除', '501', '1', '', '', '', 1, 0, 'F', '0', '0', 'monitor:logininfor:remove', '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('1058', '登录日志导出', '501', '2', '', '', '', 1, 0, 'F', '0', '0', 'monitor:logininfor:export', '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('1059', '账户解锁',   '501', '3', '', '', '', 1, 0, 'F', '0', '0', 'monitor:logininfor:unlock', '#', 'admin', sysdate(), '', null, '');
-- 在线用户强退按钮已随系统监控菜单移除（强退入口在系统概况首页）

-- ----------------------------
-- 八、菜单 - 考试业务（菜单ID 2000+，权限标识与后端 @PreAuthorize 完全对应）
-- ----------------------------
insert into sys_menu values('2000', '考务管理', '0', '4', '/paper', null, '', 1, 0, 'M', '0', '0', '', 'education', 'admin', sysdate(), '', null, '题库/试题/试卷/考试管理目录');

-- 考务管理
insert into sys_menu values('2001', '题库管理', '2000', '1', 'repo',     'paper/repo/index',     '', 1, 0, 'C', '0', '0', 'paper:repo:list',     'tree',       'admin', sysdate(), '', null, '题库章节管理');
insert into sys_menu values('2002', '试题管理', '2000', '2', 'question', 'paper/question/index', '', 1, 0, 'C', '0', '0', 'paper:question:list', 'documentation','admin', sysdate(), '', null, '试题库管理');
insert into sys_menu values('2003', '试卷管理', '2000', '3', 'paper',    'paper/paper/index',    '', 1, 0, 'C', '0', '0', 'paper:paper:list',    'form',       'admin', sysdate(), '', null, '组卷与发布管理');

insert into sys_menu values('2011', '题库查询', '2001', '1', '', '', '', 1, 0, 'F', '0', '0', 'paper:repo:query',  '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('2012', '题库新增', '2001', '2', '', '', '', 1, 0, 'F', '0', '0', 'paper:repo:add',    '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('2013', '题库修改', '2001', '3', '', '', '', 1, 0, 'F', '0', '0', 'paper:repo:edit',   '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('2014', '题库删除', '2001', '4', '', '', '', 1, 0, 'F', '0', '0', 'paper:repo:remove', '#', 'admin', sysdate(), '', null, '');

insert into sys_menu values('2021', '试题查询', '2002', '1', '', '', '', 1, 0, 'F', '0', '0', 'paper:question:list',           '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('2022', '试题删除', '2002', '2', '', '', '', 1, 0, 'F', '0', '0', 'paper:question:remove',         '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('2023', '试题导出', '2002', '3', '', '', '', 1, 0, 'F', '0', '0', 'paper:question:export',         '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('2024', '试题导入', '2002', '4', '', '', '', 1, 0, 'F', '0', '0', 'paper:question:importQuestion',   '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('2025', '导出试题', '2002', '5', '', '', '', 1, 0, 'F', '0', '0', 'paper:question:exportQuestion',   '#', 'admin', sysdate(), '', null, '');

insert into sys_menu values('2031', '试卷查询', '2003', '1', '', '', '', 1, 0, 'F', '0', '0', 'paper:paper:query',  '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('2032', '试卷新增', '2003', '2', '', '', '', 1, 0, 'F', '0', '0', 'paper:paper:add',    '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('2033', '试卷修改', '2003', '3', '', '', '', 1, 0, 'F', '0', '0', 'paper:paper:edit',   '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('2034', '试卷删除', '2003', '4', '', '', '', 1, 0, 'F', '0', '0', 'paper:paper:remove', '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('2035', '试卷复制', '2003', '5', '', '', '', 1, 0, 'F', '0', '0', 'paper:paper:copy',   '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('2036', '试卷导出', '2003', '6', '', '', '', 1, 0, 'F', '0', '0', 'paper:paper:export', '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('2037', '试卷审核', '2003', '7', '', '', '', 1, 0, 'F', '0', '0', 'paper:paper:audit',  '#', 'admin', sysdate(), '', null, '审核通过/驳回试卷');

-- 考试功能（并入考务管理；考生统一从「考试大厅」参加考试，不再提供管理端我的考试菜单）
insert into sys_menu values('2102', '考试记录', '2000', '5', 'record', 'paper/record/index', '', 1, 0, 'C', '0', '0', 'paper:exam:record', 'log',   'admin', sysdate(), '', null, '本人历史考试记录');
insert into sys_menu values('2103', '考试管理', '2000', '6', 'manage', 'paper/exam/manage',  '', 1, 0, 'C', '0', '0', 'paper:exam:manage', 'monitor','admin', sysdate(), '', null, '管理端查看全部考试、统计、监考与成绩导出');
insert into sys_menu values('2104', '统计报表', '2000', '7', 'report', 'paper/report/index', '', 1, 0, 'C', '0', '0', 'paper:report:list', 'chart', 'admin', sysdate(), '', null, '考试统计报表（仅管理员）');

-- 考生端考试操作权限（挂在考务管理目录下，不显示为菜单，仅作 paper:exam:* 接口授权来源）
insert into sys_menu values('2111', '进入考试', '2000', '1', '', '', '', 1, 0, 'F', '0', '0', 'paper:exam:query',            '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('2112', '提交试卷', '2000', '2', '', '', '', 1, 0, 'F', '0', '0', 'paper:exam:submitPaper',      '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('2113', '暂存试卷', '2000', '3', '', '', '', 1, 0, 'F', '0', '0', 'paper:exam:tempPaper',        '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('2114', '切屏上报', '2000', '4', '', '', '', 1, 0, 'F', '0', '0', 'paper:exam:reportSwitch',     '#', 'admin', sysdate(), '', null, '防作弊切屏上报');
insert into sys_menu values('2121', '记录导出', '2102', '1', '', '', '', 1, 0, 'F', '0', '0', 'paper:exam:exportExaminee',   '#', 'admin', sysdate(), '', null, '');

-- 考务操作（原阅卷中心下的答卷管理功能，非阅卷，随试卷管理保留）
insert into sys_menu values('2215', '强制收卷', '2003', '8', '', '', '', 1, 0, 'F', '0', '0', 'paper:exam:forceSubmit',         '#', 'admin', sysdate(), '', null, '替未交卷考生提交');
insert into sys_menu values('2216', '退回重答', '2003', '9', '', '', '', 1, 0, 'F', '0', '0', 'paper:exam:rollback',            '#', 'admin', sysdate(), '', null, '清空答卷重置未交卷');


-- ----------------------------
-- 学习管理（在线学习）菜单
-- ----------------------------
insert into sys_menu values('2300', '学习管理', '0', '6', '/learn',        null, '', 1, 0, 'M', '0', '0', '',                    'education',     'admin', sysdate(), '', null, '在线学习管理目录');
insert into sys_menu values('2301', '课程管理', '2300', '1', 'course',    'learn/course/index', '', 1, 0, 'C', '0', '0', 'learn:course:list',   'documentation', 'admin', sysdate(), '', null, '课程管理菜单');
insert into sys_menu values('2311', '课程查询', '2301', '1', '', '', '', 1, 0, 'F', '0', '0', 'learn:course:query',  '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('2312', '课程新增', '2301', '2', '', '', '', 1, 0, 'F', '0', '0', 'learn:course:add',    '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('2313', '课程修改', '2301', '3', '', '', '', 1, 0, 'F', '0', '0', 'learn:course:edit',   '#', 'admin', sysdate(), '', null, '');
insert into sys_menu values('2314', '课程删除', '2301', '4', '', '', '', 1, 0, 'F', '0', '0', 'learn:course:remove', '#', 'admin', sysdate(), '', null, '');

-- ----------------------------
-- 九、角色-菜单授权
-- 出卷员(3)：考务管理全部；考生(4)：考试功能（已并入考务管理）
-- 超级管理员(1) 由代码直接授予 *:*:*，无需维护关联
-- ----------------------------
-- 出卷员
insert into sys_role_menu (role_id, menu_id)
select 3, menu_id from sys_menu
where menu_id in (110,2000,2001,2002,2003,2011,2012,2013,2014,2021,2022,2023,2024,2025,2031,2032,2033,2034,2035,2036,2103,2121);
-- 监考：试卷管理可见 + 强制收卷 + 退回重答
insert into sys_role_menu (role_id, menu_id)
select 5, menu_id from sys_menu
where menu_id in (110,2000,2003,2103,2121,2215,2216);
-- 考生：考试菜单=考生端接口权限来源（paper:exam:*）；考生端走 portal 布局（无侧边栏），不授予考务管理目录避免看到题库/试卷管理
insert into sys_role_menu (role_id, menu_id)
select 4, menu_id from sys_menu
where menu_id in (2102,2111,2112,2113,2114,2121);
-- 审题员：试卷管理列表可见（只读）+ 审核操作
insert into sys_role_menu (role_id, menu_id)
select 6, menu_id from sys_menu
where menu_id in (110,2000,2003,2031,2037);
