package com.eight.paper.admin.domain.model;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

@Data
public class QuestionOption {

    @ApiModelProperty("选项编号，A-Z")
    @NotBlank(message = "选项编号不能为空")
    @Pattern(regexp = "^[A-Z]$", message = "选项编号可选字母为大写[A-Z]")
    private String seqCode;

    @ApiModelProperty("选项内容")
    @NotBlank(message = "选项内容不能为空")
    @Size(min = 0, max = 255, message = "选项内容长度不能超过255个字符")
    private String content;

    @ApiModelProperty("选中状态，true：选中，false：未选中")
    @NotNull(message = "选中状态")
    private Boolean answerFlag;
}
