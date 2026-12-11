-- ----------------------------
-- 爱考医院考试系统 - 考试业务表结构
-- 表结构严格对齐 eight-paper 模块 Mapper XML 字段
-- 本脚本不指定数据库：跟随导入命令所选的库（install.sh 已带上库名）
-- ----------------------------

-- ----------------------------
-- 题库章节表（树形结构，参照 sys_dept 的祖级设计）
-- ----------------------------
drop table if exists question_repo;
create table question_repo (
  repo_id           bigint(20)      not null auto_increment    comment '题库章节id',
  parent_id         bigint(20)      default 0                  comment '父题库章节id，0为根节点',
  dept_id           bigint(20)      default null               comment '所属机构id，sys_dept.dept_id',
  ancestors         varchar(500)    default ''                 comment '祖级列表，逗号分隔',
  repo_name         varchar(100)    not null                   comment '题库章节名称',
  order_num         int(4)          default 0                  comment '显示顺序',
  status            char(1)         default '0'                comment '状态（0正常 1停用）',
  del_flag          char(1)         default '0'                comment '删除标志（0存在 2删除）',
  create_by         varchar(64)     default ''                 comment '创建者',
  create_time       datetime                                   comment '创建时间',
  update_by         varchar(64)     default ''                 comment '更新者',
  update_time       datetime                                   comment '更新时间',
  primary key (repo_id),
  key idx_qrepo_parent (parent_id),
  key idx_qrepo_dept   (dept_id)
) engine=innodb auto_increment=100 comment = '题库章节表';

-- ----------------------------
-- 试题基础表（只存试题元数据，题干内容在 question_version 做版本管理）
-- ----------------------------
drop table if exists question_base;
create table question_base (
  id                int(11)         not null auto_increment    comment '主键',
  dept_id           bigint(20)      default null               comment '所属机构id',
  version_no        int(11)         default 1                  comment '最新版本号',
  question_type     char(2)         not null                   comment '题型 0单选 1多选 2填空 3名词解释 4简答 5分析 6论述 7B1配伍 8A3A4单选 9A3A4多选 10判断 11影像',
  repo_id           bigint(20)      default null               comment '所属题库id',
  section_id        bigint(20)      default null               comment '所属章节id，question_repo.repo_id',
  level             int(1)          default null               comment '难度 1简单 2适中 3困难',
  del_flag          char(1)         default '0'                comment '删除标志（0存在 1删除）',
  create_by         varchar(64)     default ''                 comment '创建者',
  create_time       datetime                                   comment '创建时间',
  update_by         varchar(64)     default ''                 comment '更新者',
  update_time       datetime                                   comment '更新时间',
  primary key (id),
  key idx_qb_section_type (section_id, question_type, del_flag),
  key idx_qb_repo          (repo_id),
  key idx_qb_dept          (dept_id)
) engine=innodb auto_increment=100 comment = '试题基础表';

-- ----------------------------
-- 试题版本表（修改试题产生新版本，已组卷试题不受影响）
-- ----------------------------
drop table if exists question_version;
create table question_version (
  id                int(11)         not null auto_increment    comment '主键',
  dept_id           bigint(20)      default null               comment '所属机构id',
  base_id           int(11)         not null                   comment '试题基础表id，question_base.id',
  version_no        int(11)         default 1                  comment '版本号',
  title             varchar(2000)   default null               comment '标题',
  content           longtext                                   comment '试题内容（JSON，含选项/答案/子题）',
  inner_text        longtext                                   comment '标题纯文本（去标签，用于检索）',
  create_by         varchar(64)     default ''                 comment '创建者',
  create_time       datetime                                   comment '创建时间',
  primary key (id),
  key idx_qv_base_version (base_id, version_no)
) engine=innodb auto_increment=100 comment = '试题版本表';

-- ----------------------------
-- 试卷表
-- ----------------------------
drop table if exists exam_paper;
create table exam_paper (
  id                int(11)         not null auto_increment    comment '主键',
  dept_id           bigint(20)      default null               comment '所属机构id（二级节点）',
  depts             varchar(500)    default null               comment '考试部门id集合，逗号分隔',
  paper_name        varchar(200)    not null                   comment '试卷名称',
  begin_time        datetime        default null               comment '考试开始时间',
  end_time          datetime        default null               comment '考试结束时间',
  duration          int(11)         default null               comment '考试时长（分钟）',
  paper_score       bigint(20)      default 0                  comment '试卷总分',
  status            char(1)         default '0'                comment '状态 0未发布 1已发布 2取消发布',
  paper_type        char(1)         default '0'                comment '试卷类型 0固定试卷 1时段试卷 2任务试卷',
  compose_type      char(1)         default '0'                comment '组卷类型 0动态组卷 1抽题组卷 2手动组卷',
  grades            varchar(500)    default null               comment '阅卷人id集合，逗号分隔',
  patterns          varchar(255)    default null               comment '支持模式集合：3切屏限制 4考题乱序 5自动提交 6显示分数',
  switch_limit      int(11)         default 0                   comment '切屏次数上限(0不限,>0超限强制交卷)',
  audit_status      char(1)         default '0'                comment '审核状态 0待审核 1审核通过 2审核驳回',
  audit_by          varchar(64)     default null               comment '审核人',
  audit_time        datetime        default null               comment '审核时间',
  audit_remark      varchar(500)    default null               comment '审核意见（驳回原因）',
  del_flag          char(1)         default '0'                comment '删除标志（1已删除）',
  create_by         varchar(64)     default ''                 comment '创建者',
  create_time       datetime                                   comment '创建时间',
  update_by         varchar(64)     default ''                 comment '更新者',
  update_time       datetime                                   comment '更新时间',
  primary key (id),
  key idx_ep_status_type_time (status, paper_type, begin_time, end_time),
  key idx_ep_audit           (audit_status),
  key idx_ep_dept             (dept_id)
) engine=innodb auto_increment=100 comment = '考试试卷表';

-- ----------------------------
-- 试卷-考试部门关联表
-- ----------------------------
drop table if exists exam_paper_dept;
create table exam_paper_dept (
  paper_id          int(11)         not null                   comment '试卷id',
  dept_id           bigint(20)      not null                   comment '部门id',
  primary key (paper_id, dept_id),
  key idx_epd_dept (dept_id)
) engine=innodb comment = '试卷考试部门关联表';

-- ----------------------------
-- 动态组卷配置表（按题型+章节+难度配置抽题数量和默认分值）
-- ----------------------------
drop table if exists exam_paper_config;
create table exam_paper_config (
  id                int(11)         not null auto_increment    comment '主键',
  paper_id          int(11)         not null                   comment '试卷id',
  question_type     char(2)         not null                   comment '题型',
  sections          varchar(1000)   default null               comment '章节id集合，逗号分隔',
  levels            varchar(100)    default null               comment '难度集合，逗号分隔',
  question_amount   int(11)         default null               comment '出题数量',
  default_score     decimal(10,2)   default null               comment '默认分值',
  primary key (id),
  key idx_epc_paper (paper_id)
) engine=innodb auto_increment=100 comment = '动态组卷配置表';

-- ----------------------------
-- 手动组卷分组表（大题分组，如 X型题组）
-- ----------------------------
drop table if exists exam_paper_group;
create table exam_paper_group (
  id                int(11)         not null auto_increment    comment '主键',
  paper_id          int(11)         not null                   comment '试卷id',
  group_name        varchar(200)    default null               comment '分组名称',
  default_score     decimal(10,2)   default null               comment '默认分值',
  create_time       datetime                                   comment '创建时间',
  primary key (id),
  key idx_epg_paper (paper_id)
) engine=innodb auto_increment=100 comment = '试卷试题分组表';

-- ----------------------------
-- 试卷试题关联表
-- ----------------------------
drop table if exists exam_paper_question;
create table exam_paper_question (
  id                int(11)         not null auto_increment    comment '主键',
  paper_id          int(11)         not null                   comment '试卷id',
  version_id        int(11)         not null                   comment '试题版本id，question_version.id',
  group_id          int(11)         default null               comment '所属分组id，exam_paper_group.id',
  score             decimal(10,2)   default null               comment '该题分值',
  question_count    int(11)         default 1                  comment '子题目数（B1/A3A4等大题），其他默认1',
  sub_scores        varchar(500)    default null               comment '子题分值集合',
  create_time       datetime                                   comment '创建时间',
  primary key (id),
  key idx_epq_paper   (paper_id),
  key idx_epq_version (version_id),
  key idx_epq_group   (group_id)
) engine=innodb auto_increment=100 comment = '试卷试题关联表';

-- ----------------------------
-- 考生答卷总表
-- ----------------------------
drop table if exists exam_paper_examinee;
create table exam_paper_examinee (
  id                int(11)         not null auto_increment    comment '主键',
  paper_id          int(11)         not null                   comment '试卷id',
  user_id           bigint(20)      not null                   comment '考生id，sys_user.user_id',
  status            char(1)         default '0'                comment '阅卷状态 0未交卷 1已答待阅卷 2已阅卷',
  switch_count      int(11)         default 0                  comment '已切屏次数',
  switch_duration   int(11)         default 0                  comment '累计切屏时长（秒）',
  force_submit      char(1)         default '0'                comment '强制交卷标识 0否 1强制收卷 2退回重答',
  submit_time       datetime        default null               comment '答卷提交时间',
  grade_id          bigint(20)      default null               comment '阅卷人id',
  grade_time        datetime        default null               comment '阅卷时间',
  question_order    longtext                                   comment '试卷试题乱序顺序（JSON）',
  total_score       decimal(10,2)   default null               comment '总得分',
  comment           varchar(1000)   default null               comment '评语',
  create_time       datetime                                   comment '创建时间（开始考试时间）',
  primary key (id),
  unique key uk_epe_paper_user (paper_id, user_id),
  key idx_epe_paper_status (paper_id, status),
  key idx_epe_user_status  (user_id, status),
  key idx_epe_grade        (grade_id)
) engine=innodb auto_increment=100 comment = '考生答卷总表';

-- ----------------------------
-- 考生答卷明细表
-- ----------------------------
drop table if exists exam_paper_answer;
create table exam_paper_answer (
  id                int(11)         not null auto_increment    comment '主键',
  examinee_id       int(11)         not null                   comment '考生答卷id，exam_paper_examinee.id',
  paper_question_id int(11)         default null               comment '试卷试题id，动态组卷时为空',
  config_id         int(11)         default null               comment '动态组卷配置id，exam_paper_config.id',
  version_id        int(11)         not null                   comment '试题版本id，question_version.id',
  seq_no            int(11)         default 1                  comment '答题序号（填空/B1等多小题），默认1',
  answer            longtext                                   comment '答题内容',
  correct           tinyint(1)      default null               comment '客观题正确标识 1是 0否',
  score             decimal(10,2)   default null               comment '本小题得分',
  mark              tinyint(1)      default 0                  comment '批卷标记 1是 0否',
  remark            tinyint(1)      default 0                  comment '疑议标记 1是 0否',
  create_time       datetime                                   comment '创建时间',
  primary key (id),
  key idx_epa_examinee       (examinee_id),
  key idx_epa_paperq_seq     (paper_question_id, seq_no),
  key idx_epa_version        (version_id),
  unique key uk_epa_examinee_version_seq (examinee_id, version_id, seq_no)
) engine=innodb auto_increment=100 comment = '考生答卷明细表';

-- ----------------------------
-- 在线学习课程表
-- ----------------------------
drop table if exists learn_course;
create table learn_course (
  course_id   bigint(20)      not null auto_increment    comment '课程ID',
  title       varchar(200)    not null                   comment '课程标题',
  course_type char(1)         not null                   comment '课程类型 1图文 2文档 3视频',
  content     longtext                                   comment '图文内容(富文本)',
  file_url    varchar(500)    default ''                 comment '文档/视频地址',
  cover_url   varchar(500)    default ''                 comment '封面图',
  intro       varchar(500)    default ''                 comment '简介',
  status      char(1)         default '0'                comment '状态（0正常 1停用）',
  create_by   varchar(64)     default ''                 comment '创建者',
  create_time datetime                                   comment '创建时间',
  update_by   varchar(64)     default ''                 comment '更新者',
  update_time datetime                                   comment '更新时间',
  primary key (course_id),
  key idx_learn_status (status)
) engine=innodb auto_increment=100 comment = '在线学习课程表';
