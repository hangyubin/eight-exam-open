package com.eight.paper.admin.controller;

import com.eight.common.core.controller.BaseController;
import com.eight.common.core.domain.AjaxResult;
import com.eight.common.core.domain.TreeSelect;
import com.eight.common.core.domain.entity.QuestionRepo;
import com.eight.paper.admin.domain.model.QuestionListBody;
import com.eight.paper.admin.service.IQuestionBaseService;
import com.eight.paper.admin.service.IQuestionRepoService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 题库练习Controller（考生端，免鉴权，登录即可用）
 *
 * @author 爱考线上考试系统
 */
@Api(value = "题库练习", tags = "题库练习")
@RestController
@RequestMapping("/paper/practice")
public class PracticeController extends BaseController
{
    @Autowired
    private IQuestionRepoService questionRepoService;

    @Autowired
    private IQuestionBaseService questionBaseService;

    /**
     * 获取题库树（供考生选择章节）
     */
    @ApiOperation(value = "获取题库树")
    @GetMapping("/repoTree")
    public AjaxResult repoTree()
    {
        List<TreeSelect> list = questionRepoService.selectRepoTreeList(new QuestionRepo());
        return success(list);
    }

    /** 练习单次最大题量，避免一次拉取过多试题造成响应过重 */
    private static final int PRACTICE_LIMIT = 200;

    /**
     * 按章节/题型/难度查询练习试题列表（最多返回 200 题）
     * mode=random 时按 rand() 排序，从符合筛选条件的全量试题中随机抽取 200 题（完全随机，非最新200题内洗牌）；
     * 其余情况按 id 倒序取最新 200 题（顺序练习）
     */
    @ApiOperation(value = "查询练习试题列表")
    @GetMapping("/list")
    public AjaxResult list(QuestionListBody questionBase)
    {
        // 在 SQL 层限制条数，避免大题库全表 rand() 排序后只在 Java 端截断
        questionBase.setLimit(PRACTICE_LIMIT);
        List<QuestionListBody> list = questionBaseService.selectQuestionBaseList(questionBase);
        if (list != null && list.size() > PRACTICE_LIMIT)
        {
            list = new java.util.ArrayList<>(list.subList(0, PRACTICE_LIMIT));
        }
        return success(list);
    }

    /**
     * 获取试题详情（含答案解析）
     */
    @ApiOperation(value = "获取试题详情")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable("id") Integer id)
    {
        return success(questionBaseService.selectQuestionBodyById(id));
    }
}
