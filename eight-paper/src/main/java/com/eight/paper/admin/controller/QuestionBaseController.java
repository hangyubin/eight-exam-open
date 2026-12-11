package com.eight.paper.admin.controller;

import com.alibaba.fastjson2.JSONObject;
import com.eight.common.annotation.Log;
import com.eight.common.constant.ExamConstants;
import com.eight.common.core.controller.BaseController;
import com.eight.common.core.domain.AjaxResult;
import com.eight.common.core.domain.entity.QuestionRepo;
import com.eight.common.core.page.TableDataInfo;
import com.eight.common.core.redis.RedisCache;
import com.eight.common.enums.BusinessType;
import com.eight.common.exception.ServiceException;
import com.eight.common.utils.StringUtils;
import com.eight.common.utils.poi.ExcelUtil;
import com.eight.common.utils.uuid.IdUtils;
import com.eight.paper.admin.domain.model.*;
import com.eight.paper.admin.domain.model.enums.QuestionTypeEnum;
import com.eight.paper.admin.service.IQuestionBaseService;
import com.eight.paper.admin.service.IQuestionRepoService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/**
 * 试题管理Controller
 * 
 * @author 爱考线上考试系统
 * @date 2023-10-04
 */
@Api(value = "试题管理", tags = "试题管理")
@RestController
@RequestMapping("/paper/question")
public class QuestionBaseController extends BaseController
{
    @Autowired
    private IQuestionBaseService questionBaseService;
    @Autowired
    private IQuestionRepoService questionRepoService;
    @Resource
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    @Autowired
    private RedisCache redisCache;

    /**
     * 查询试题管理列表
     */
    @ApiOperation(value = "查询试题管理列表")
    @PreAuthorize("@ss.hasPermi('paper:question:list')")
    @GetMapping("/list")
    public TableDataInfo list(QuestionListBody questionBase)
    {
        startPage();
        List<QuestionListBody> list = questionBaseService.selectQuestionBaseList(questionBase);
        list.stream().forEach(q->{
            String questionType=q.getQuestionType();
            q.setContent("");
            if(StringUtils.isNotNull(questionType)) {
                q.setQuestionTypeName(typeName(questionType));
            }
        });
        return getDataTable(list);
    }

    /**
     * 导出试题管理列表
     */
    @PreAuthorize("@ss.hasPermi('paper:question:export')")
    @Log(title = "试题管理", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, QuestionListBody questionBase)
    {
        List<QuestionListBody> list = questionBaseService.selectQuestionBaseList(questionBase);
        list.stream().forEach(q->{
            String questionType=q.getQuestionType();
            if(StringUtils.isNotNull(questionType)) {
                q.setQuestionTypeName(typeName(questionType));
            }
        });
        ExcelUtil<QuestionListBody> util = new ExcelUtil<QuestionListBody>(QuestionListBody.class);
        util.exportExcel(response, list, "试题基础数据");
    }

    /**
     * 获取试题详细信息
     */
    @ApiOperation(value = "获取试题详细信息")
    @PreAuthorize("@ss.hasAnyPermi('paper:question:list,paper:paper:list')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Integer id)
    {
        return success(questionBaseService.selectQuestionBodyById(id));
    }

    /**
     * 编辑试题
     */
    @ApiOperation(value = "编辑选择题")
    @PreAuthorize("@ss.hasPermi('paper:question:edit')")
    @PostMapping("editChoice")
    public AjaxResult editChoice(@RequestBody QuestionChoiceBody questionChoiceBody)
    {
        if (StringUtils.isNotNull(questionChoiceBody)) {
            return toAjax(questionBaseService.editQuestion(questionChoiceBody, questionChoiceBody.getTitle(),JSONObject.toJSONString(questionChoiceBody)));
        } else {
            throw new ServiceException("试题为空，保存异常");
        }
    }

    /**
     * 编辑主观试题
     */
    @ApiOperation(value = "编辑主观试题")
    @PreAuthorize("@ss.hasPermi('paper:question:edit')")
    @PostMapping("editAnswer")
    public AjaxResult editAnswer(@RequestBody QuestionAnswerBody questionAnswerBody)
    {
        if (StringUtils.isNotNull(questionAnswerBody)) {
            return toAjax(questionBaseService.editQuestion(questionAnswerBody, questionAnswerBody.getTitle(),JSONObject.toJSONString(questionAnswerBody)));
        } else {
            throw new ServiceException("试题为空，保存异常");
        }
    }

    @ApiOperation(value = "编辑B1配伍题")
    @PreAuthorize("@ss.hasPermi('paper:question:edit')")
    @PostMapping("/editB1")
    public AjaxResult editB1(@RequestBody @Validated QuestionB1Body questionB1Body) {
        if (StringUtils.isNotNull(questionB1Body)) {
            return toAjax(questionBaseService.editQuestion(questionB1Body, questionB1Body.getTitle(),JSONObject.toJSONString(questionB1Body)));
        } else {
            throw new ServiceException("试题为空，保存异常");
        }
    }

    @ApiOperation(value = "编辑A3A4题")
    @PreAuthorize("@ss.hasPermi('paper:question:edit')")
    @PostMapping("/editA3A4")
    public AjaxResult editA3A4(@RequestBody @Validated QuestionA3A4Body questionA3A4Body) {
        if (StringUtils.isNotNull(questionA3A4Body)) {
            return toAjax(questionBaseService.editQuestion(questionA3A4Body, questionA3A4Body.getTitle(),JSONObject.toJSONString(questionA3A4Body)));
        } else {
            throw new ServiceException("试题为空，保存异常");
        }
    }

    @ApiOperation(value = "编辑判断题")
    @PreAuthorize("@ss.hasPermi('paper:question:edit')")
    @PostMapping("/editTF")
    public AjaxResult editTF(@RequestBody @Validated QuestionTFBody questionTFBody) {
        if (StringUtils.isNotNull(questionTFBody)) {
            return toAjax(questionBaseService.editQuestion(questionTFBody, questionTFBody.getTitle(),JSONObject.toJSONString(questionTFBody)));
        } else {
            throw new ServiceException("试题为空，保存异常");
        }
    }

    /**
     * 题型编码转显示名称，遇到历史/异常编码时回退原值，避免空指针
     */
    private String typeName(String code) {
        com.eight.paper.admin.domain.model.enums.QuestionTypeEnum type =
                com.eight.paper.admin.domain.model.enums.QuestionTypeEnum.fromCode(code);
        return type == null ? code : type.getName();
    }

    /**
     * 删除试题管理
     */
    @ApiOperation(value = "删除试题管理")
    @PreAuthorize("@ss.hasPermi('paper:question:remove')")
    @Log(title = "试题管理", businessType = BusinessType.DELETE)
	@DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Integer[] ids)
    {
        return toAjax(questionBaseService.deleteQuestionBaseByIds(ids));
    }

    /**
     * 一键清除指定题库章节（含子章节）下的全部试题
     */
    @ApiOperation(value = "一键清除题库试题")
    @PreAuthorize("@ss.hasPermi('paper:question:remove')")
    @Log(title = "试题管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/clear/{sectionId}")
    public AjaxResult clearBySection(@PathVariable Integer sectionId)
    {
        return toAjax(questionBaseService.clearQuestionsBySectionId(sectionId));
    }

    /**
     * 一键清空整个题库（所有章节的试题）
     */
    @ApiOperation(value = "一键清空题库")
    @PreAuthorize("@ss.hasPermi('paper:question:remove')")
    @Log(title = "试题管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/clearAll")
    public AjaxResult clearAll()
    {
        return toAjax(questionBaseService.clearAllQuestions());
    }

    /**
     * 查询清除按钮可用状态所需的试题数量：
     * allCount 整个题库试题数，sectionCount 选中章节（含子章节）试题数
     */
    @ApiOperation(value = "查询题库试题数量")
    @PreAuthorize("@ss.hasPermi('paper:question:list')")
    @GetMapping("/clearStat")
    public AjaxResult clearStat(@RequestParam(value = "sectionId", required = false) Integer sectionId)
    {
        AjaxResult ajax = AjaxResult.success();
        ajax.put("allCount", questionBaseService.countAllQuestions());
        ajax.put("sectionCount", questionBaseService.countQuestionsBySectionId(sectionId));
        return ajax;
    }

    /**
     * 获取题库树列表
     */
    @PreAuthorize("@ss.hasPermi('paper:question:list')")
    @GetMapping("/repoTree")
    public AjaxResult deptTree(QuestionRepo repo)
    {
        return success(questionRepoService.selectRepoTreeList(repo));
    }

    @ApiOperation(value = "试题导入")
    @PreAuthorize("@ss.hasPermi('paper:question:importQuestion')")
    @PostMapping("/importQuestion")
    public AjaxResult importQuestion(MultipartFile file) throws Exception {
        Long userId = getUserId();
        Long deptId = getDeptId();
        String uuid = IdUtils.simpleUUID();
        redisCache.setCacheObject(String.format(ExamConstants.QUESTION_IMPORT_PRESET_AMOUNT,uuid), -1);
        ExcelUtil<QuestionTemplate> util = new ExcelUtil<>(QuestionTemplate.class);
        // 遍历 Excel 所有 sheet 合并解析，解决多工作表批量导入
        List<QuestionTemplate> questions = util.importExcelAllSheets(file.getInputStream());
        HashMap<String,Integer> repoIdMap = questionBaseService.validateRepoName(questions);
        threadPoolTaskExecutor.execute(() -> {
            questionBaseService.importQuestions(questions,uuid, userId,deptId,repoIdMap);
        });

        return AjaxResult.success(uuid);
    }

    @ApiOperation(value = "试题导入进度监测")
    @PreAuthorize("@ss.hasPermi('paper:question:importMonitor')")
    @GetMapping("/importMonitor/{uuid}")
    public AjaxResult importMonitor(@PathVariable String uuid) {
        MonitorResult result = questionBaseService.importMonitor(uuid);
        return AjaxResult.success(result);
    }

    /**
     * 下载试题导入模板（含示例数据，展示多行选择题格式）
     */
    @ApiOperation(value = "下载试题导入模板")
    @PreAuthorize("@ss.hasPermi('paper:question:importQuestion')")
    @PostMapping("/importTemplate")
    public void importTemplate(HttpServletResponse response)
    {
        List<QuestionTemplate> list = new ArrayList<>();
        // 单选题示例：第1行题干（答案列填正确选项字母），后续每行为一个选项（标题列填选项纯内容，答案列填选项字母；系统作答时自动显示"A、"前缀）
        list.add(tpl("三基综合", "单选题", "下列哪项是人体最大的器官？", "A", "2", "皮肤是人体最大的器官。"));
        list.add(tpl("", "", "肝脏", "A", "", ""));
        list.add(tpl("", "", "心脏", "B", "", ""));
        list.add(tpl("", "", "皮肤", "C", "", ""));
        list.add(tpl("", "", "大脑", "D", "", ""));
        // 多选题示例：答案列填多个正确选项字母，如 AB
        list.add(tpl("三基综合", "多选题", "下列哪些属于心血管系统？", "AB", "2", "心脏和血管属于心血管系统。"));
        list.add(tpl("", "", "心脏", "A", "", ""));
        list.add(tpl("", "", "血管", "B", "", ""));
        list.add(tpl("", "", "胃", "C", "", ""));
        list.add(tpl("", "", "肺", "D", "", ""));
        // 判断题示例：单行，答案列填 正确 或 错误
        list.add(tpl("三基综合", "判断题", "标准大气压下水的沸点是100摄氏度。", "正确", "1", "标准大气压下水沸点为100℃。"));
        // 填空题示例：单空题单行录入，空格用连续下划线 ____ 表示，答案列填该空的正确答案
        list.add(tpl("三基综合", "填空题", "中国的首都是____。", "北京", "1", "中国首都是北京。"));
        // 多空填空题示例：题干行写题干（含多个 ____，答案列可留空），其下每行填一个空的答案（答案列依次对应各空）
        list.add(tpl("三基综合", "填空题", "____是中国的首都，____是中国最大的城市。", "", "1", "中国首都为北京，最大城市为上海。"));
        list.add(tpl("", "", "", "北京", "", ""));
        list.add(tpl("", "", "", "上海", "", ""));
        // A3A4单选题示例：第1行为共享题干（病例摘要），其后每个小题以「题型列填1」标记小题开始，小题行下一行为该小题的选项
        // 注意：题型列写「A3/A4单选题」或「A3A4单选题」均可识别；小题行的题型列填1仅用于标记小题开始，不代表题型；选项内容为纯文本，系统自动加"A、"前缀
        list.add(tpl("三基综合", "A3/A4单选题", "（以下2小题共用此题干）男，45岁，突发胸背部撕裂样疼痛2小时，伴大汗。既往高血压病史10年，血压控制不佳。查体：BP 180/100mmHg，双上肢血压不对称。", "", "2", ""));
        list.add(tpl("", "1", "1.该患者最可能的诊断是", "A", "2", "突发撕裂样胸背痛、双上肢血压不对称，提示主动脉夹层。"));
        list.add(tpl("", "", "主动脉夹层", "A", "", ""));
        list.add(tpl("", "", "急性心肌梗死", "B", "", ""));
        list.add(tpl("", "", "急性胰腺炎", "C", "", ""));
        list.add(tpl("", "", "自发性气胸", "D", "", ""));
        list.add(tpl("", "1", "2.为明确诊断，首选的检查是", "B", "2", "CT血管成像（CTA）是主动脉夹层首选的确诊检查。"));
        list.add(tpl("", "", "心电图", "A", "", ""));
        list.add(tpl("", "", "CT血管成像", "B", "", ""));
        list.add(tpl("", "", "腹部超声", "C", "", ""));
        list.add(tpl("", "", "胸部X线片", "D", "", ""));
        // B1配伍题示例：第1行题型列写「B1配伍题」并填第一个共用备选答案（标题列纯内容，答案列填字母），后续备选答案行题型列留空；小题行以「题型列填1」标记
        list.add(tpl("三基综合", "B1配伍题", "疖", "A", "2", ""));
        list.add(tpl("", "", "痈", "B", "", ""));
        list.add(tpl("", "", "丹毒", "C", "", ""));
        list.add(tpl("", "", "蜂窝织炎", "D", "", ""));
        list.add(tpl("", "1", "1.单个毛囊及其所属皮脂腺的急性化脓性感染", "A", "", "疖为单个毛囊的化脓性感染。"));
        list.add(tpl("", "1", "2.多个相邻毛囊及其所属皮脂腺的急性化脓性感染", "B", "", "痈为多个相邻毛囊的化脓性感染。"));
        ExcelUtil<QuestionTemplate> util = new ExcelUtil<>(QuestionTemplate.class);
        util.exportExcel(response, list, "试题导入模板");
    }

    private QuestionTemplate tpl(String repoName, String questionType, String title, String answer, String level, String explain)
    {
        QuestionTemplate t = new QuestionTemplate();
        t.setRepoName(repoName);
        t.setQuestionType(questionType);
        t.setTitle(title);
        t.setAnswer(answer);
        t.setLevel(level);
        t.setExplain(explain);
        return t;
    }

    @ApiOperation(value = "导出试题,type:1-excel,2-word,3-pdf")
    @PreAuthorize("@ss.hasPermi('paper:question:exportQuestion')")
    @PostMapping("/exportQuestion/{type}/{ids}")
    public void exportQuestion(HttpServletResponse response,@PathVariable String type, @PathVariable Integer[] ids) {
        questionBaseService.exportQuestion(response,type,ids);
    }
}
