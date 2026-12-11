package com.eight.paper.admin.controller;

import com.eight.common.core.controller.BaseController;
import com.eight.common.core.domain.AjaxResult;
import com.eight.paper.admin.service.IExamPaperExamineeService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * 首页看板Controller
 * 首页统计（登录用户均可查看）+ 统计报表（仅管理员）
 *
 * @author eight
 * @date 2026-10-19
 */
@Api(value = "首页看板", tags = "首页看板")
@RestController
@RequestMapping("/paper/dashboard")
public class ExamDashboardController extends BaseController
{
    @Autowired
    private IExamPaperExamineeService examPaperExamineeService;

    /**
     * 考试选择器选项（答卷表驱动，含历史试卷兜底）
     */
    @ApiOperation(value = "考试选择器选项")
    @PreAuthorize("@ss.hasPermi('paper:report:list')")
    @GetMapping("/papers")
    public AjaxResult papers()
    {
        return success(examPaperExamineeService.selectDashboardPapers());
    }

    /**
     * 单场考试概况（应考/实考/缺考/交卷/未交卷/平均/最高/最低/及格人数/及格线）+ 分数段分布
     */
    @ApiOperation(value = "单场考试概况与分数段")
    @PreAuthorize("@ss.hasPermi('paper:report:list')")
    @GetMapping("/examOverview")
    public AjaxResult examOverview(@RequestParam("paperId") Integer paperId)
    {
        Map<String, Object> data = new HashMap<>();
        data.put("overview", examPaperExamineeService.selectExamOverviewByPaper(paperId));
        data.put("segments", examPaperExamineeService.selectScoreSegments(paperId));
        return success(data);
    }

    /**
     * 单场考生排名（分数降序，同分先交卷靠前）
     */
    @ApiOperation(value = "单场考生排名")
    @PreAuthorize("@ss.hasPermi('paper:report:list')")
    @GetMapping("/examRank")
    public AjaxResult examRank(@RequestParam("paperId") Integer paperId,
                               @RequestParam(value = "limit", defaultValue = "100") int limit)
    {
        return success(examPaperExamineeService.selectExamRankByPaper(paperId, limit));
    }

    /**
     * 题目正确率排行（order=desc）/ 易错题排行（order=asc），仅统计客观题
     */
    @ApiOperation(value = "题目正确率/易错题排行")
    @PreAuthorize("@ss.hasPermi('paper:report:list')")
    @GetMapping("/questionStats")
    public AjaxResult questionStats(@RequestParam("paperId") Integer paperId,
                                    @RequestParam(value = "order", defaultValue = "desc") String order,
                                    @RequestParam(value = "limit", defaultValue = "10") int limit)
    {
        return success(examPaperExamineeService.selectQuestionStats(paperId, order, limit));
    }

    /**
     * 单场科室平均分对比
     */
    @ApiOperation(value = "单场科室平均分对比")
    @PreAuthorize("@ss.hasPermi('paper:report:list')")
    @GetMapping("/deptCompare")
    public AjaxResult deptCompare(@RequestParam("paperId") Integer paperId)
    {
        return success(examPaperExamineeService.selectDeptCompare(paperId));
    }

    /**
     * 统计报表：人员历史成绩汇总（跨考试，仅管理员）
     */
    @ApiOperation(value = "统计报表：人员历史成绩")
    @PreAuthorize("@ss.hasPermi('paper:report:list')")
    @GetMapping("/userStats")
    public AjaxResult userStats(@RequestParam(value = "sort", defaultValue = "avg") String sort)
    {
        return success(examPaperExamineeService.selectUserStats(sort));
    }

    /**
     * 统计报表：考试趋势（每场平均分/及格率，仅管理员）
     */
    @ApiOperation(value = "统计报表：考试趋势")
    @PreAuthorize("@ss.hasPermi('paper:report:list')")
    @GetMapping("/trend")
    public AjaxResult trend()
    {
        return success(examPaperExamineeService.selectTrend());
    }

    /**
     * 统计报表：跨考试科室对比（仅管理员）
     */
    @ApiOperation(value = "统计报表：跨考试科室对比")
    @PreAuthorize("@ss.hasPermi('paper:report:list')")
    @GetMapping("/deptHistory")
    public AjaxResult deptHistory()
    {
        return success(examPaperExamineeService.selectDeptHistory());
    }
}
