package com.eight.paper.admin.domain.model;

import com.eight.common.annotation.Excel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 考生答题结果
 */
@Data
public class ExamineeAnswer {

    @ApiModelProperty("考生id，exam_paper_examinee.id")
    private Integer examineeId;

    @ApiModelProperty("试题版本id，question_version.id")
    private Integer versionId;

    @ApiModelProperty("答题序号")
    private String seqNo;

    @ApiModelProperty("答案")
    private String answer;

    @ApiModelProperty("正确标志")
    private Integer correct;

    @ApiModelProperty("得分")
    private BigDecimal score;

    @ApiModelProperty("批改")
    private  Integer mark;

    @ApiModelProperty("标记")
    private  Integer remark;

}
