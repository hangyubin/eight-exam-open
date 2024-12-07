package com.eight.paper.admin.domain.model;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotEmpty;
import java.math.BigDecimal;

@Data
public class QuestionAnswer {

    @ApiModelProperty("顺序号")
    @NotEmpty(message = "顺序号不能为空")
    private String seqCode;

    @ApiModelProperty("参考答案")
    @NotEmpty(message = "参考答案不能为空")
    private String answer;

    @ApiModelProperty("考生答案")
    private String examineeAnswer;

    @ApiModelProperty("小题分值")
    private BigDecimal score;

    @ApiModelProperty("考生得分")
    private BigDecimal examineeScore;

    @ApiModelProperty("正确标志")
    private Integer correct;
}
