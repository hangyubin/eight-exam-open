package com.eight.paper.admin.service;

import com.eight.paper.admin.domain.ExamPaperExaminee;
import com.eight.paper.admin.domain.model.ExamPaperExamineeResponse;

import java.util.List;

/**
 * 考生答卷总Service接口
 * 
 * @author eight
 * @date 2023-10-31
 */
public interface IExamPaperExamineeService 
{
    /**
     * 查询考生答卷总列表
     * 
     * @param examPaperExaminee 考生答卷总
     * @return 考生答卷总集合
     */
    public List<ExamPaperExamineeResponse> selectExamPaperExamineeList(ExamPaperExaminee examPaperExaminee);

    /**
     * 查询单个考生答卷列表
     * @param userId
     * @param paperName
     * @param paperId
     * @return
     */
    List<ExamPaperExamineeResponse> selectExamPaperExamineeRecord(Long userId, String paperName, String paperId);

    /**
     * 监考：查询某试卷全部考生答卷状态（含未交卷）
     * @param paperId 试卷ID
     * @return
     */
    List<ExamPaperExamineeResponse> selectExamineeMonitorList(Integer paperId);

    /**
     * 首页看板：考试选择器选项（答卷表驱动，历史试卷兜底）
     */
    List<java.util.Map<String, Object>> selectDashboardPapers();

    /**
     * 首页看板：单场考试概况（应考/实考/缺考/交卷/未交卷/平均/最高/最低/及格人数/及格线）
     */
    java.util.Map<String, Object> selectExamOverviewByPaper(Integer paperId);

    /**
     * 首页看板：单场分数段分布（按总分/满分*100 百分比折算）
     */
    java.util.Map<String, Object> selectScoreSegments(Integer paperId);

    /**
     * 首页看板：单场考生排名（分数降序，同分先交卷靠前）
     */
    List<java.util.Map<String, Object>> selectExamRankByPaper(Integer paperId, int limit);

    /**
     * 首页看板：题目正确率排行（order=desc）/ 易错题（order=asc）
     */
    List<java.util.Map<String, Object>> selectQuestionStats(Integer paperId, String order, int limit);

    /**
     * 首页看板：单场科室平均分对比
     */
    List<java.util.Map<String, Object>> selectDeptCompare(Integer paperId);

    /**
     * 统计报表：人员历史成绩汇总（跨考试）
     */
    List<java.util.Map<String, Object>> selectUserStats(String sort);

    /**
     * 统计报表：考试趋势（每场平均分/及格率）
     */
    List<java.util.Map<String, Object>> selectTrend();

    /**
     * 统计报表：跨考试科室对比
     */
    List<java.util.Map<String, Object>> selectDeptHistory();
}