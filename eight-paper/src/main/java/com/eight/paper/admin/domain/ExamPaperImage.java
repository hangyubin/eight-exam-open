package com.eight.paper.admin.domain;

import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.eight.common.annotation.Excel;
import lombok.Data;
import com.eight.common.core.domain.BaseEntity;

/**
 * 考生镜像采集明细对象 exam_paper_image
 * 
 * @author eight
 * @date 2024-05-04
 */
@Data
public class ExamPaperImage extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 主键 */
    private Integer id;

    /** 考试试卷表id */
    @Excel(name = "考试试卷表id")
    private Integer paperId;

    /** 考生id */
    @Excel(name = "考生id")
    private Integer userId;

    /** 用户镜像 */
    @Excel(name = "用户镜像")
    private String image;

    /** 镜像类型 */
    @Excel(name = "镜像类型")
    private String imageType;

    /** 识别结果 */
    @Excel(name = "识别结果")
    private String result;

}
