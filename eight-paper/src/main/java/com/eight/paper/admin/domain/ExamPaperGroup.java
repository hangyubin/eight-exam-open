package com.eight.paper.admin.domain;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import org.apache.poi.hpsf.Decimal;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 考试试题分组对象 exam_paper_group
 * 
 * @author eight
 * @date 2023-10-31
 */
@Data
public class ExamPaperGroup
{
    private static final long serialVersionUID = 1L;

    /** 主键 */
    private Integer id;

    /** 考试试卷表id，exam_paper.id */
    private Integer paperId;

    /** 分组名称 */
    private String groupName;

    /** 默认分值 */
    private BigDecimal defaultScore;

    /** 创建时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;

}
