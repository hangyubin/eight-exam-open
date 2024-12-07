package com.eight.paper.admin.domain.model;

import lombok.Data;
import java.util.List;

/**
 * 试卷题目顺序，用于动态试卷、乱序试卷的回显
 */
@Data
public class QuestionOrder {
    /** 主键 */
    private Integer configId;

    /** 分组名称 */
    private String groupName;

    /** 默认分值 */
    private Integer defaultScore;

    /** 试题版本id信息 */
    private List<Question> questions;
}
