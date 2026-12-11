package com.eight.paper.admin.service.impl;

import com.eight.common.utils.DateUtils;
import com.eight.paper.admin.domain.ExamPaperExaminee;
import com.eight.paper.admin.domain.model.ExamPaperExamineeResponse;
import com.eight.paper.admin.mapper.ExamPaperExamineeMapper;
import com.eight.paper.admin.service.IExamPaperExamineeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 考生答卷总Service业务层处理
 * 
 * @author eight
 * @date 2023-10-31
 */
@Service
public class ExamPaperExamineeServiceImpl implements IExamPaperExamineeService 
{
    @Autowired
    private ExamPaperExamineeMapper examPaperExamineeMapper;

    /**
     * 查询考生答卷总列表
     * 
     * @param examPaperExaminee 考生答卷总
     * @return 考生答卷总
     */
    @Override
    public List<ExamPaperExamineeResponse> selectExamPaperExamineeList(ExamPaperExaminee examPaperExaminee)
    {
        return examPaperExamineeMapper.selectExamPaperExamineeList(examPaperExaminee);
    }


    /**
     * 查询单个考生答卷列表，支持过滤
     * @param userId
     * @param paperName
     * @param paperId
     * @return
     */
    @Override
    public List<ExamPaperExamineeResponse> selectExamPaperExamineeRecord(Long userId, String paperName, String paperId) {
        return examPaperExamineeMapper.selectExamPaperExamineeRecord(userId,paperName,paperId);
    }

    /**
     * 监考：查询某试卷全部考生答卷状态（含未交卷）
     */
    @Override
    public List<ExamPaperExamineeResponse> selectExamineeMonitorList(Integer paperId) {
        return examPaperExamineeMapper.selectExamineeMonitorList(paperId);
    }

    /**
     * 首页看板：考试选择器选项（答卷表驱动，历史试卷兜底）
     */
    @Override
    public List<java.util.Map<String, Object>> selectDashboardPapers() {
        return examPaperExamineeMapper.selectDashboardPapers();
    }

    /**
     * 首页看板：单场考试概况
     */
    @Override
    public java.util.Map<String, Object> selectExamOverviewByPaper(Integer paperId) {
        return examPaperExamineeMapper.selectExamOverviewByPaper(paperId);
    }

    /**
     * 首页看板：单场分数段分布
     */
    @Override
    public java.util.Map<String, Object> selectScoreSegments(Integer paperId) {
        return examPaperExamineeMapper.selectScoreSegments(paperId);
    }

    /**
     * 首页看板：单场考生排名
     */
    @Override
    public List<java.util.Map<String, Object>> selectExamRankByPaper(Integer paperId, int limit) {
        return examPaperExamineeMapper.selectExamRankByPaper(paperId, limit);
    }

    /**
     * 首页看板：题目正确率排行 / 易错题
     */
    @Override
    public List<java.util.Map<String, Object>> selectQuestionStats(Integer paperId, String order, int limit) {
        return examPaperExamineeMapper.selectQuestionStats(paperId, order, limit);
    }

    /**
     * 首页看板：单场科室平均分对比
     */
    @Override
    public List<java.util.Map<String, Object>> selectDeptCompare(Integer paperId) {
        return examPaperExamineeMapper.selectDeptCompare(paperId);
    }

    /**
     * 统计报表：人员历史成绩汇总（跨考试）
     */
    @Override
    public List<java.util.Map<String, Object>> selectUserStats(String sort) {
        return examPaperExamineeMapper.selectUserStats(sort);
    }

    /**
     * 统计报表：考试趋势（每场平均分/及格率）
     */
    @Override
    public List<java.util.Map<String, Object>> selectTrend() {
        return examPaperExamineeMapper.selectTrend();
    }

    /**
     * 统计报表：跨考试科室对比
     */
    @Override
    public List<java.util.Map<String, Object>> selectDeptHistory() {
        return examPaperExamineeMapper.selectDeptHistory();
    }
}
