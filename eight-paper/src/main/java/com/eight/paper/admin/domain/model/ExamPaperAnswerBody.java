package com.eight.paper.admin.domain.model;

import com.eight.paper.admin.domain.ExamPaperAnswer;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * 考生答卷得分明细对象 exam_paper_answer
 * 
 * @author eight
 * @date 2023-10-31
 */
@Data
public class ExamPaperAnswerBody extends ExamPaperAnswer
{
    @ApiModelProperty("题型")
    private String questionType;
}
