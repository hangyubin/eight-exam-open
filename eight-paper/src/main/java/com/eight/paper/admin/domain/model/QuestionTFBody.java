package com.eight.paper.admin.domain.model;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * 试题管理对象，处理判断题类型：10:判断题题
 * 
 * @author 爱考线上考试系统
 * @date 2023-10-04
 */
@Data
public class QuestionTFBody extends QuestionListBody
{
    @ApiModelProperty("答案标识，1：正确，0：错误")
    @NotNull(message = "答案标识不能为空")
    private String answerFlag;

    @ApiModelProperty("试题答案")
    private String answer;
}
