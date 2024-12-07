package com.eight.paper.admin.domain;

import lombok.Data;

@Data
public class ExamPaperDept {
    private static final long serialVersionUID = 1L;

    /** 考试试卷表ID */
    private Integer paperId;

    /** 部门ID */
    private Integer deptId;
}
