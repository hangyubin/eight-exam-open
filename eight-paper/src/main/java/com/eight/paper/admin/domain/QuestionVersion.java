package com.eight.paper.admin.domain;

import com.eight.common.annotation.Excel;
import com.eight.common.core.domain.BaseEntity;
import lombok.Data;

/**
 * 试题版本信息对象 question_version
 * 
 * @author 爱考线上考试系统
 * @date 2023-10-07
 */
@Data
public class QuestionVersion extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 主键 */
    private Integer id;

    /** 所属机构id，sys_dept.id */
    @Excel(name = "所属机构id，sys_dept.id")
    private Integer deptId;

    /** 试题基础表id，question_base.id */
    @Excel(name = "试题基础表id，question_base.id")
    private Integer baseId;

    /** 版本号 */
    @Excel(name = "版本号")
    private Integer versionNo;

    /** 标题 */
    @Excel(name = "标题")
    private String title;

    /** 试题内容 */
    @Excel(name = "试题内容")
    private String content;

    /** 标题去掉标签 */
    @Excel(name = "标题去掉标签")
    private String innerText;
}
