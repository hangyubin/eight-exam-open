package com.eight.paper.admin.mapper;

import com.eight.paper.admin.domain.ExamPaperExaminee;
import com.eight.paper.admin.domain.model.ExamPaperExamineeResponse;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

/**
 * 考生答卷总Mapper接口
 * 
 * @author eight
 * @date 2023-10-31
 */
public interface ExamPaperExamineeMapper 
{
    /**
     * 查询考生答卷总列表
     * 
     * @param examPaperExaminee 考生答卷总
     * @return 考生答卷总集合
     */
    public List<ExamPaperExamineeResponse> selectExamPaperExamineeList(ExamPaperExaminee examPaperExaminee);

    /**
     * 新增考生答卷总
     * 
     * @param examPaperExaminee 考生答卷总
     * @return 结果
     */
    public int insertExamPaperExaminee(ExamPaperExaminee examPaperExaminee);

    /**
     * 修改考生答卷总
     * 
     * @param examPaperExaminee 考生答卷总
     * @return 结果
     */
    public int updateExamPaperExaminee(ExamPaperExaminee examPaperExaminee);

    /**
     * 查询单个考试所有考生答卷列表
     * @param userId
     * @param paperName
     * @param paperId
     * @return
     */
    List<ExamPaperExamineeResponse> selectExamPaperExamineeRecord(@Param("userId") Long userId, @Param("paperName") String paperName, @Param("paperId") String paperId);

    /**
     * 监考：查询某试卷全部考生答卷状态（含未交卷，供强制收卷/退回重答使用）
     * @param paperId 试卷ID
     * @return
     */
    List<ExamPaperExamineeResponse> selectExamineeMonitorList(@Param("paperId") Integer paperId);

    /**
     * 获取试卷的题型
     * @param id
     * @return
     */
    List<Integer> selectExamineeQuestionTypes(Integer id);

    /**
     * 按试卷+考生查询单条答卷(不限状态)
     */
    ExamPaperExamineeResponse selectExamPaperExamineeByPaperUser(@Param("paperId") Integer paperId, @Param("userId") Long userId);

    /**
     * 切屏次数+1，并累加本次切屏时长（秒）
     */
    int incrementSwitchCount(@Param("paperId") Integer paperId, @Param("userId") Long userId, @Param("duration") Integer duration);

    /**
     * 退回重答：清空答卷、重置状态；createTime 为新的进入时间
     */
    int rollbackExaminee(@Param("examineeId") Integer examineeId, @Param("createTime") Date createTime);

    /**
     * 首页看板：考试选择器选项（答卷表驱动，历史试卷兜底）
     */
    List<java.util.Map<String, Object>> selectDashboardPapers();

    /**
     * 首页看板：单场考试概况（应考/实考/缺考/交卷/未交卷/平均/最高/最低/及格人数/及格线）
     */
    java.util.Map<String, Object> selectExamOverviewByPaper(@Param("paperId") Integer paperId);

    /**
     * 首页看板：单场分数段分布（按总分/满分*100 百分比折算）
     */
    java.util.Map<String, Object> selectScoreSegments(@Param("paperId") Integer paperId);

    /**
     * 首页看板：单场考生排名（分数降序，同分先交卷靠前）
     */
    List<java.util.Map<String, Object>> selectExamRankByPaper(@Param("paperId") Integer paperId, @Param("limit") int limit);

    /**
     * 首页看板：题目正确率排行（order=desc）/ 易错题（order=asc）
     */
    List<java.util.Map<String, Object>> selectQuestionStats(@Param("paperId") Integer paperId, @Param("order") String order, @Param("limit") int limit);

    /**
     * 首页看板：单场科室平均分对比
     */
    List<java.util.Map<String, Object>> selectDeptCompare(@Param("paperId") Integer paperId);

    /**
     * 统计报表：人员历史成绩汇总（跨考试）
     */
    List<java.util.Map<String, Object>> selectUserStats(@Param("sort") String sort);

    /**
     * 统计报表：考试趋势（每场平均分/及格率）
     */
    List<java.util.Map<String, Object>> selectTrend();

    /**
     * 统计报表：跨考试科室对比
     */
    List<java.util.Map<String, Object>> selectDeptHistory();

    /**
     * 查询已过考试结束时间但仍未交卷的答卷（供定时任务自动收卷使用）
     * 固定/时段试卷(paper_type!=2)：exam_paper.end_time < now
     * 任务试卷(paper_type=2)：exam_paper_examinee.create_time + duration分钟 < now
     * 未生成答卷记录的考生不在此范围
     * @param now 应用当前时间，避免数据库与应用时区不一致导致误收/晚收
     */
    List<ExamPaperExamineeResponse> selectTimeoutExaminees(@Param("now") java.util.Date now);
}
