package com.eight.paper.admin.domain.model;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotBlank;

/**
 * 监测结果，导出、导入异步处理
 *
 * @author 爱考线上考试系统
 * @date 2023-10-04
 */
@Data
public class MonitorResult {

    @ApiModelProperty("处理状态，0处理中，1完成，2失败")
    private String status;

    @ApiModelProperty("处理结果")
    private String result;

    @ApiModelProperty("计划处理总数")
    private int presetAmount;

    @ApiModelProperty("处理成功数")
    private int successAmount;

    @ApiModelProperty("处理失败数")
    private int failAmount;
}
