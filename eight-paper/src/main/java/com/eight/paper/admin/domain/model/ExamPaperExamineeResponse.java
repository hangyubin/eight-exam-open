package com.eight.paper.admin.domain.model;

import com.eight.common.annotation.Excel;
import com.eight.paper.admin.domain.ExamPaperExaminee;
import lombok.Data;

/**
 * 考生答卷汇总响应对象
 * 
 * @author eight
 * @date 2023-10-31
 */
@Data
public class ExamPaperExamineeResponse extends ExamPaperExaminee
{
    /** 考号 */
    @Excel(name = "考号",sort = 3)
    private String userName;

    /** 考生姓名 */
    @Excel(name = "考生姓名",sort = 3)
    private String nickName;


    /** 答卷人（历史「阅卷人」字段，取值实为考生本人昵称，阅卷模块已移除，不再导出） */
    private String gradeName;

    /** 试卷名称 */
    @Excel(name = "试卷名称",sort = 1)
    private String paperName;

    /** 部门名称 */
    @Excel(name = "部门名称",sort = 1)
    private String deptName;

    /** 试卷满分 */
    private java.math.BigDecimal paperScore;

    /** 试卷类型 */
    private String paperType;

    /** 考试结束时间 */
    private java.util.Date endTime;

    /** 及格线（满分60%） */
    private java.math.BigDecimal passLine;
}
