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
     * 阅卷状态：0未答卷，1已答未阅卷 2已阅卷
     */
    String gradeStatus;
}
