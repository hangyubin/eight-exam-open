package com.eight.paper.admin.domain.model;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotEmpty;
import java.math.BigDecimal;
import java.util.List;

/**
 * 试题管理对象 question_base
 * 
 * @author 爱考线上考试系统
 * @date 2023-10-04
 */
@Data
public class QuestionChoiceBody extends QuestionListBody
{
    @ApiModelProperty("选项")
    @NotEmpty(message = "选项不能为空")
    private List<QuestionOption> options;

    @ApiModelProperty("答案")
    private String answer;
}
