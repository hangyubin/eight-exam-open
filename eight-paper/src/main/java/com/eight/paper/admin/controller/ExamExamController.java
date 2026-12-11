package com.eight.paper.admin.controller;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.eight.common.annotation.Log;
import com.eight.common.constant.ExamConstants;
import com.eight.common.core.controller.BaseController;
import com.eight.common.core.domain.AjaxResult;
import com.eight.common.core.domain.model.LoginUser;
import com.eight.common.core.page.TableDataInfo;
import com.eight.common.core.redis.RedisCache;
import com.eight.common.enums.BusinessType;
import com.eight.common.utils.DateUtils;
import com.eight.common.utils.SecurityUtils;
import com.eight.common.utils.StringUtils;
import com.eight.common.utils.bean.BeanUtils;
import com.eight.common.utils.poi.ExcelUtil;
import com.eight.paper.admin.domain.ExamPaper;
import com.eight.paper.admin.domain.ExamPaperExaminee;
import com.eight.paper.admin.domain.model.*;
import com.eight.paper.admin.domain.model.enums.AnswerShowTypeEnum;
import com.eight.paper.admin.domain.model.enums.ComposeTypeEnum;
import com.eight.paper.admin.service.IExamPaperExamineeService;
import com.eight.paper.admin.service.IExamPaperService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 考试试卷Controller
 * 
 * @author eight
 * @date 2023-10-31
 */
@Api(value = "考试管理", tags = "考试试卷")
@RestController
@RequestMapping("/paper/exam")
public class ExamExamController extends BaseController
{
    @Autowired
    private IExamPaperService examPaperService;
    @Autowired
    private IExamPaperExamineeService examPaperExamineeService;
    @Autowired
    private RedisCache redisCache;

    /**
     * 查询考试试卷列表
     */
    @ApiOperation(value = "查询考试试卷列表（考试大厅）")
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/list")
    public TableDataInfo list(ExamPaper examPaper)
    {
        startPage();
        Long deptId = SecurityUtils.getDeptId();
        if (deptId != null) {
            examPaper.setDepts(deptId.toString());
        }
        //当前登录考生，用于查询本人该试卷的答卷状态
        examPaper.getParams().put("userId", getUserId());
        List<ExamPaperBody> list = examPaperService.selectExamineePaperList(examPaper);
        list.stream().forEach(e->{
            //状态取本人答卷记录：无记录或未交卷为0(未交卷)，已交卷为1(已交卷，系统自动判分)，已判分为2；
            //交卷即自动判分，不存在等待人工阅卷的中间状态
            if(StringUtils.isEmpty(e.getGradeStatus())){
                e.setGradeStatus("0");
            }
        });
        return getDataTable(list);
    }

    /**
     * 考试管理：试卷列表（全部试卷，含考生数/平均分/及格率统计，不分部门）
     */
    @ApiOperation(value = "考试管理：试卷列表（含统计）")
    @PreAuthorize("@ss.hasPermi('paper:exam:manage')")
    @GetMapping("/manageList")
    public TableDataInfo manageList(ExamPaper examPaper)
    {
        startPage();
        List<Map<String, Object>> list = examPaperService.selectPaperManageList(examPaper);
        return getDataTable(list);
    }

    /**
     * 查询单个考生答卷列表
     */
    @ApiOperation(value = "查询单个考生答卷列表")
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/record")
    public TableDataInfo record(@RequestParam(value = "paperName",required = false)String paperName,@RequestParam(value = "paperId",required = false)String paperId)
    {
        // 管理员或持有监考权限的用户可查看全部考生答卷记录；考生仅能查看本人记录
        LoginUser loginUser = SecurityUtils.getLoginUser();
        boolean viewAll = loginUser.getPermissions().contains("paper:exam:forceSubmit")
                || loginUser.getPermissions().contains("*:*:*");
        startPage();
        List<ExamPaperExamineeResponse> list = examPaperExamineeService.selectExamPaperExamineeRecord(viewAll ? null : getUserId(),paperName,paperId);
        return getDataTable(list);
    }

    /**
     * 是否允许查看他人答卷：管理员(*)或持有监考权限的用户
     */
    private boolean canViewAll()
    {
        LoginUser loginUser = SecurityUtils.getLoginUser();
        return loginUser.getPermissions().contains("paper:exam:forceSubmit")
                || loginUser.getPermissions().contains("*:*:*");
    }

    /**
     * 导出单个考生答卷（Word 试卷，含作答、正确答案、每题判分）
     */
    @ApiOperation(value = "导出单个考生答卷")
    @PreAuthorize("isAuthenticated()")
    @Log(title = "考生答卷", businessType = BusinessType.EXPORT)
    @PostMapping("/exportAnswerSheet/{paperId}")
    public void exportAnswerSheet(HttpServletResponse response, @PathVariable("paperId") Integer paperId,
                                  @RequestParam(value = "userId", required = false) Long userId)
    {
        examPaperService.exportPaperByExaminee(response, paperId, userId, canViewAll());
    }

    /**
     * 监考：查询某试卷全部考生答卷状态（含未交卷），供强制收卷/退回重答使用
     */
    @ApiOperation(value = "监考：查询某试卷考生答卷状态")
    @PreAuthorize("@ss.hasPermi('paper:exam:forceSubmit')")
    @GetMapping("/monitor/{paperId}")
    public AjaxResult monitor(@PathVariable("paperId") Integer paperId)
    {
        List<ExamPaperExamineeResponse> list = examPaperExamineeService.selectExamineeMonitorList(paperId);
        return AjaxResult.success(list);
    }

    /**
     * 导出考试试卷列表
     */
    @ApiOperation(value = "导出考试试卷列表")
    @PreAuthorize("@ss.hasPermi('paper:exam:export')")
    @Log(title = "考试试卷", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, ExamPaper examPaper)
    {
        List<ExamPaper> list = examPaperService.selectExamPaperList(examPaper);
        ExcelUtil<ExamPaper> util = new ExcelUtil<ExamPaper>(ExamPaper.class);
        util.exportExcel(response, list, "考试试卷数据");
    }

    /**
     * 导出考生答卷列表
     */
    @ApiOperation(value = "导出考生答卷列表")
    @PreAuthorize("@ss.hasPermi('paper:exam:exportExaminee')")
    @Log(title = "导出考生答卷列表", businessType = BusinessType.EXPORT)
    @PostMapping("/exportExaminee")
    public void exportExaminee(HttpServletResponse response, ExamPaperExaminee examPaperExaminee)
    {
        List<ExamPaperExamineeResponse> list = examPaperExamineeService.selectExamPaperExamineeList(examPaperExaminee);
        ExcelUtil<ExamPaperExamineeResponse> util = new ExcelUtil<ExamPaperExamineeResponse>(ExamPaperExamineeResponse.class);
        util.exportExcel(response, list, "考生答卷数据");
    }

    /**
     * 获取考试试卷详细信息
     */
    @ApiOperation(value = "获取考试试卷详细信息")
    @PreAuthorize("isAuthenticated()")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Integer id)
    {
        Long userId = SecurityUtils.getUserId();
        // 1. 试卷必须存在且已发布
        ExamPaper paperEntity = examPaperService.selectExamPaperById(id);
        if (paperEntity == null || !"1".equals(paperEntity.getStatus())) {
            return AjaxResult.error("试卷不存在或未发布");
        }
        // 2. 时间窗校验（任务试卷长期开放，不受时间限制）
        if (!"2".equals(paperEntity.getPaperType())) {
            java.util.Date now = DateUtils.getNowDate();
            if (paperEntity.getBeginTime() != null && now.before(paperEntity.getBeginTime())) {
                return AjaxResult.error("考试尚未开始");
            }
            if (paperEntity.getEndTime() != null && now.after(paperEntity.getEndTime())) {
                return AjaxResult.error("考试已结束");
            }
        }
        // 3. 分配校验：仅被分配到该试卷的部门考生可进入；管理员/监考可预览
        LoginUser loginUser = SecurityUtils.getLoginUser();
        boolean manageUser = loginUser.getPermissions().contains("*:*:*")
                || loginUser.getPermissions().contains("paper:exam:manage");
        if (!manageUser) {
            ExamPaper query = new ExamPaper();
            query.setId(id);
            Long deptId = SecurityUtils.getDeptId();
            if (deptId != null) {
                query.setDepts(deptId.toString());
            }
            query.getParams().put("userId", userId);
            List<ExamPaperBody> allowed = examPaperService.selectExamineePaperList(query);
            if (allowed == null || allowed.isEmpty()) {
                return AjaxResult.error("您不在该考试的参考范围内");
            }
        }
        // 4. 已交卷/已判分禁止再次进入
        ExamPaperExaminee recordQuery = new ExamPaperExaminee();
        recordQuery.setPaperId(id);
        recordQuery.setUserId(userId.intValue());
        List<ExamPaperExamineeResponse> records = examPaperExamineeService.selectExamPaperExamineeList(recordQuery);
        if (!records.isEmpty()) {
            String status = records.get(0).getStatus();
            if ("1".equals(status) || "2".equals(status)) {
                return AjaxResult.error("您已交卷，不能再次进入考试");
            }
        }
        // 5. 命中暂存快照直接返回（但必须验证 groups 不为空，防止缓存空快照）
        String key = String.format("%s:%s:%s", ExamConstants.TEMP_EXAM,id,userId);
        if(redisCache.hasKey(key)){
            JSONObject cached = (JSONObject) redisCache.getCacheObject(key);
            if (cached != null) {
                Object g = cached.get("groups");
                boolean hasGroups = (g instanceof java.util.List) && ((java.util.List<?>) g).size() > 0;
                if (hasGroups) {
                    // 任务试卷的倒计时按服务端当前时间重新计算，避免缓存里的旧结束时间让考生"一进来就结束"
                    if ("2".equals(paperEntity.getPaperType())) {
                        JSONObject timer = examPaperService.resolveTaskPaperTimer(id, userId, paperEntity.getDuration());
                        if (timer != null) {
                            cached.putAll(timer);
                        }
                    }
                    return AjaxResult.success(cached);
                }
                // 空快照 — 删掉，走下面的实时查询
                redisCache.deleteObject(key);
            }
        }
        ExamPaperReponseBody examPaper = examPaperService.selectExamPaperById(id, AnswerShowTypeEnum.False.getCode());
        List<QuestionOrder> groups = JSONArray.parseArray(JSON.toJSONString(examPaper.getGroups()),QuestionOrder.class);
        // 首次进入才创建答卷记录（status=0）；已有记录保持原状态，不清空已作答内容
        examPaperService.ensureExamineeRecord(examPaper.getId(),userId.intValue(), JSON.toJSONString(groups));
        JSONObject data = JSONObject.parseObject(JSON.toJSONString(examPaper));
        // 任务试卷：按"进入时间 + 考试时长"给出本次考试的结束时间与剩余秒数，供前端倒计时与后端定时收卷使用
        if ("2".equals(examPaper.getPaperType())) {
            JSONObject timer = examPaperService.resolveTaskPaperTimer(examPaper.getId(), userId, examPaper.getDuration());
            if (timer != null) {
                data.putAll(timer);
            }
        }
        // 6. 仅当 groups 非空时才缓存，防止旧空快照被复用
        if (examPaper.getGroups() != null && !examPaper.getGroups().isEmpty()) {
            redisCache.setCacheObject(key, data, 24, TimeUnit.HOURS);
        }
        return AjaxResult.success(data);
    }


    /**
     * 提交试卷
     */
    @ApiOperation(value = "提交试卷")
    @PreAuthorize("isAuthenticated()")
    @PostMapping(value = "/submitPaper/{id}")
    public AjaxResult submitPaper(@PathVariable("id") Integer paperId,@RequestBody JSONObject paper)
    {
        examPaperService.tempPaper(paperId,paper);
        examPaperService.submitPaper(paperId,paper);
        return success();
    }

    /**
     * 暂存试卷
     */
    @ApiOperation(value = "暂存试卷")
    @PreAuthorize("isAuthenticated()")
    @PostMapping(value = "/tempPaper/{id}")
    public AjaxResult tempPaper(@PathVariable("id") Integer paperId,@RequestBody JSONObject paper)
    {
        examPaperService.tempPaper(paperId,paper);
        return success();
    }

    /**
     * 考生获取答卷判分后详细信息
     * 与答卷明细页路由权限保持一致：考生角色持有 paper:exam:record 即可查看本人答卷
     */
    @ApiOperation(value = "考生获取答卷判分后详细信息")
    @PreAuthorize("isAuthenticated()")
    @GetMapping(value = "/getExamDetail/{paperId}")
    public AjaxResult getExamDetail(@PathVariable("paperId") Integer paperId)
    {
        // 考试未结束时禁止查看答卷明细（任务试卷无结束时间，交卷后即可查看）
        ExamPaper paperEntity = examPaperService.selectExamPaperById(paperId);
        if (paperEntity != null && paperEntity.getEndTime() != null
                && paperEntity.getEndTime().after(DateUtils.getNowDate())) {
            return AjaxResult.error("考试结束后才能查看答卷明细");
        }
        // 答卷明细页头部需要展示本人总得分
        java.math.BigDecimal totalScore = null;
        ExamPaperExaminee scoreQuery = new ExamPaperExaminee();
        scoreQuery.setPaperId(paperId);
        scoreQuery.setUserId(getUserId().intValue());
        List<ExamPaperExamineeResponse> records = examPaperExamineeService.selectExamPaperExamineeList(scoreQuery);
        if (records.isEmpty()) {
            return AjaxResult.error("您没有该考试的答卷记录");
        }
        // 只有本人已交卷/已判分的答卷才允许查看明细，防止未作答者直接获取标准答案
        if ("0".equals(records.get(0).getStatus())) {
            return AjaxResult.error("交卷后才能查看答卷明细");
        }
        totalScore = records.get(0).getTotalScore();
        String key = String.format("%s:%s:%s", ExamConstants.TEMP_MARK,paperId,getUserId());
        if(redisCache.hasKey(key)){
            JSONObject cached = (JSONObject)redisCache.getCacheObject(key);
            cached.put("totalScore", totalScore);
            return AjaxResult.success(cached);
        }
        ExamPaperReponseBody detail = examPaperService.selectExamPaperById(paperId, AnswerShowTypeEnum.True.getCode());
        detail.setTotalScore(totalScore);
        return success(detail);
    }

    /**
     * 管理员视角：查看指定考生的答卷详情（含题目、作答、正确答案、得分）
     * 跳过 Redis 缓存，直接按 userId 查询答卷数据
     */
    @ApiOperation(value = "管理员查看指定考生答卷详情")
    @PreAuthorize("@ss.hasPermi('paper:exam:forceSubmit')")
    @GetMapping(value = "/viewAnswerSheet/{paperId}/{userId}")
    public AjaxResult viewAnswerSheet(@PathVariable("paperId") Integer paperId, @PathVariable("userId") Long userId)
    {
        return AjaxResult.success(examPaperService.selectExamPaperByIdAndUserId(paperId, userId));
    }


    /**
     * 切屏上报（防作弊）：累加切屏次数与本次切屏时长，超限自动触发强制收卷
     */
    @ApiOperation(value = "切屏上报")
    @PreAuthorize("isAuthenticated()")
    @PostMapping(value = "/reportSwitch/{paperId}")
    public AjaxResult reportSwitch(@PathVariable("paperId") Integer paperId,
                                   @RequestParam(value = "duration", required = false, defaultValue = "0") Integer duration)
    {
        return AjaxResult.success(examPaperService.reportSwitch(paperId, getUserId(), duration));
    }

    /**
     * 强制收卷：替未交卷考生提交并触发异步判分（断网/超时/疑似作弊）
     */
    @ApiOperation(value = "强制收卷")
    @PreAuthorize("@ss.hasPermi('paper:exam:forceSubmit')")
    @Log(title = "强制收卷", businessType = BusinessType.UPDATE)
    @PostMapping(value = "/forceSubmit/{paperId}/{userId}")
    public AjaxResult forceSubmit(@PathVariable("paperId") Integer paperId, @PathVariable("userId") Long userId)
    {
        examPaperService.forceSubmitPaper(paperId, userId);
        return success();
    }

    /**
     * 退回重答：清空答卷与成绩，重置为未交卷（设备故障需重考）
     */
    @ApiOperation(value = "退回重答")
    @PreAuthorize("@ss.hasPermi('paper:exam:rollback')")
    @Log(title = "退回重答", businessType = BusinessType.UPDATE)
    @PostMapping(value = "/rollback/{paperId}/{userId}")
    public AjaxResult rollback(@PathVariable("paperId") Integer paperId, @PathVariable("userId") Long userId)
    {
        examPaperService.rollbackPaper(paperId, userId);
        return success();
    }

}
