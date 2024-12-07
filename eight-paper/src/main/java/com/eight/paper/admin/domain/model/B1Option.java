package com.eight.paper.admin.domain.model;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

/**
 * 选项
 *
 * @author 爱考线上考试系统
 * @date 2023-10-04
 */
@Data
public class B1Option {

    @ApiModelProperty("选项编号，A-Z")
    @NotBlank(message = "选项编号不能为空")
    @Pattern(regexp = "^[A-Z]$", message = "选项编号可选字母为大写[A-Z]")
    private String seqCode;

    @ApiModelProperty("选项内容")
    @Size(min = 0, max = 255, message = "选项内容长度不能超过255个字符")
    private String content;
}
