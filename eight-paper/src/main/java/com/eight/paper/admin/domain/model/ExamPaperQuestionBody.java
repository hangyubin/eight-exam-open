package com.eight.paper.admin.domain.model;

import com.eight.paper.admin.domain.ExamPaperQuestion;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * 考试试题对象 exam_paper_question
 * 
 * @author eight
 * @date 2023-10-31
 */
@Data
public class ExamPaperQuestionBody extends ExamPaperQuestion
{
    @ApiModelProperty("题目id")
    private Integer paperQuestionId;
}
