package com.eight.paper.admin.domain;

import com.eight.common.annotation.Excel;
import com.eight.common.core.domain.BaseEntity;
import lombok.Data;

/**
 * 在线学习课程对象 learn_course
 *
 * @author 爱考线上考试系统
 */
@Data
public class Course extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 课程ID */
    private Long courseId;

    /** 课程标题 */
    @Excel(name = "课程标题")
    private String title;

    /** 课程类型 1图文 2文档 3视频 */
    @Excel(name = "课程类型")
    private String courseType;

    /** 图文内容(富文本) */
    private String content;

    /** 文档/视频地址 */
    private String fileUrl;

    /** 封面图 */
    private String coverUrl;

    /** 简介 */
    @Excel(name = "简介")
    private String intro;

    /** 状态 0正常 1停用 */
    @Excel(name = "状态")
    private String status;

}
