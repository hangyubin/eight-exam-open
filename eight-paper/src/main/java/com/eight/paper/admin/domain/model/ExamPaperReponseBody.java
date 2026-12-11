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
public class ExamPaperReponseBody extends ExamPaper
{
    List<ExamPaperConfig> configs;
    List<ExamPaperGroupReponse> groups;
    List<UserInfo> gradeUsers;
    /** 答卷明细：该考生的总得分 */
    private java.math.BigDecimal totalScore;
}
