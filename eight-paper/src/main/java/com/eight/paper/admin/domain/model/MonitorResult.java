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

    @ApiModelProperty("处理状态，0处理中，1完成")
    private String status;

    @ApiModelProperty("处理结果")
    private String result;
}
