package com.eight.paper.admin.domain.model;

import com.eight.paper.admin.domain.ExamPaper;
import com.eight.paper.admin.domain.ExamPaperConfig;
import lombok.Data;

import java.util.List;

/**
 * 考试试卷对象 exam_paper
 * 
 * @author eight
 * @date 2023-10-31
 */
@Data
public class ExamPaperBody extends ExamPaper
{
    List<ExamPaperConfig> configs;
    List<ExamPaperGroupBoby> groups;
    /**
     * 答卷状态：0未交卷，1已交卷，2已判分
     */
    String gradeStatus;
    /**
     * 当前登录考生本人的总得分（未交卷/未判分时为 null）
     */
    java.math.BigDecimal myScore;
}
