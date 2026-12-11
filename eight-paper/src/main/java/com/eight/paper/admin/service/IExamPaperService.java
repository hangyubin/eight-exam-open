package com.eight.paper.admin.service;

import com.alibaba.fastjson2.JSONObject;
import com.eight.paper.admin.domain.ExamPaper;
import com.eight.paper.admin.domain.ExamPaperExaminee;
import com.eight.paper.admin.domain.model.ExamPaperBody;
import com.eight.paper.admin.domain.model.ExamPaperReponseBody;
import com.eight.paper.admin.domain.model.MonitorResult;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 考试试卷Service接口
 * 
 * @author eight
 * @date 2023-10-31
 */
public interface IExamPaperService 
{
    /**
     * 查询考试试卷
     * 
     * @param id 考试试卷主键
     * @return 考试试卷
     */
    public ExamPaper selectExamPaperById(Integer id);

    /**
     * 查询考试试卷列表
     * 
     * @param examPaper 考试试卷
     * @return 考试试卷集合
     */
    public List<ExamPaper> selectExamPaperList(ExamPaper examPaper);

    /**
     * 修改考试试卷
     *
     * @param examPaper 考试试卷
     * @return 结果
     */
    public int updateExamPaper(ExamPaper examPaper);

    /**
     * 试卷审题审核（通过/驳回），审核通过后才允许发布
     *
     * @param id          试卷id
     * @param auditStatus 审核结果 1通过 2驳回
     * @param auditRemark 审核意见（驳回时必填）
     * @return 结果
     */
    public int auditPaper(Integer id, String auditStatus, String auditRemark);

    /**
     * 批量删除考试试卷
     * 
     * @param ids 需要删除的考试试卷主键集合
     * @return 结果
     */
    public int deleteExamPaperByIds(Integer[] ids);

    /**
     * 删除考试试卷信息
     * 
     * @param id 考试试卷主键
     * @return 结果
     */
    public int deleteExamPaperById(Integer id);

    /**
     * 创建考试试卷
     *
     * @param examPaperBody 考试试卷
     * @return 结果
     */
    void createExamPaper(ExamPaperBody examPaperBody);
    /**
     * 修改考试试卷
     *
     * @param examPaperBody 考试试卷
     * @return 结果
     */
    void updatePaper(ExamPaperBody examPaperBody);

    /**
     * 根据tupe获取是否带答案的试卷
     * @param id
     * @param type
     * @return
     */
    ExamPaperReponseBody selectExamPaperById(Integer id, String type);

    /**
     * 提交试卷
     * @param paperId 试卷id
     * @param paper 答题信息
     */
    void submitPaper(Integer paperId, JSONObject paper);

    /**
     * 暂存试卷
     * @param paperId
     * @param paper
     */
    void tempPaper(Integer paperId, JSONObject paper);

    /**
     * 暂存考生批卷信息
     * @param paperId
     * @param examineeId
     * @param paper
     */
    void tempMark(Integer paperId, Integer examineeId, JSONObject paper);

    /**
     * 提交阅卷
     * @param paperId
     * @param examineeId
     * @param paper
     */
    void submitMark(Integer paperId, Integer examineeId, JSONObject paper,Integer userId);

    /**
     * 查询单个考生试卷列表
     *
     * @param examPaper 考试试卷
     * @return 考试试卷集合
     */
    List<ExamPaperBody> selectExamineePaperList(ExamPaper examPaper);

    /**
     * 考试管理：全部试卷列表（含考生数/已交卷/平均分/最高分/及格数统计，不分部门）
     *
     * @param examPaper 考试试卷
     * @return 统计结果集合
     */
    List<java.util.Map<String, Object>> selectPaperManageList(ExamPaper examPaper);

    /**
     * 动态获取试题
     * @param examPaperBody
     * @param type 是否显示答案，1是0否
     * @return
     */
    ExamPaperReponseBody getQuestions(ExamPaperBody examPaperBody,String type);

    /**
     * 抽题组卷前预览各题型可用题量与预计总分
     * @param examPaperBody
     * @return 每种题型：available可用/requested需求/defaultScore小题分/subtotal小计
     */
    List<Map<String, Object>> countQuestions(ExamPaperBody examPaperBody);

    /**
     * 初始化考生答卷总表信息，如果已存在答卷明细则清空
     * @param paperId
     * @param userId
     * @param nowDate
     * @return
     */
    ExamPaperExaminee initExamPaperExaminee(Integer paperId, Integer userId, Date nowDate, String questionOrder);

    /**
     * 初始化考生答卷记录（指定目标状态）
     * @param status 0=作答中（进入考试），1=已交卷（提交）
     */
    ExamPaperExaminee initExamPaperExaminee(Integer paperId, Integer userId, Date nowDate, String questionOrder, String status);

    /**
     * 确保考生答卷记录存在（首次进入创建 status=0；已存在则原样返回，不清空已作答内容）
     * @param paperId 试卷id
     * @param userId 考生id
     * @param questionOrder 试题顺序快照
     */
    ExamPaperExaminee ensureExamineeRecord(Integer paperId, Integer userId, String questionOrder);

    /**
     * 导出对应试卷所有考生考试列表
     * @param id
     * @param uuid
     */
    void exportPapersById(Integer id, String uuid);

    /**
     * 导出对应试卷所有考生考试进度监测
     * @param uuid
     * @return
     */
    MonitorResult exportMonitor(String uuid);

    /**
     * 下载导出文件
     * @param response
     * @param uuid
     */
    void downLoadExport(HttpServletResponse response, String uuid);

    /**
     * 导出单个考生答卷（Word 试卷，含作答、正确答案、每题判分）
     *
     * @param response     响应对象
     * @param paperId      试卷ID
     * @param targetUserId 目标考生ID（为空时导出当前登录人本人答卷）
     * @param viewAll      是否允许查看他人答卷（管理员/监考权限）
     */
    void exportPaperByExaminee(HttpServletResponse response, Integer paperId, Long targetUserId, boolean viewAll);

    /**
     * 标记导出任务整体失败（异步线程异常时调用）
     * @param uuid
     * @param message
     */
    void markExportFailed(String uuid, String message);

    /**
     * 从数据库获取考试答卷信息
     * @param id
     * @param userId
     * @return
     */
    ExamPaperReponseBody selectExamPaperByIdAndUserId(Integer id, Long userId);

    /**
     * 复制试卷
     * @param id
     */
    void copyPaper(Integer id);

    /**
     * 切屏上报：累加切屏次数与本次切屏时长（秒），超限时触发强制收卷
     * @return 切屏次数/时长/上限/是否超限
     */
    Map<String, Object> reportSwitch(Integer paperId, Long userId, Integer duration);

    /**
     * 强制收卷：替未交卷考生提交并触发异步阅卷
     */
    void forceSubmitPaper(Integer paperId, Long userId);

    /**
     * 退回重答：清空答卷与成绩，重置为未交卷
     */
    void rollbackPaper(Integer paperId, Long userId);

    /**
     * 任务试卷计时：返回本次考试的结束时间(endTime)与服务端剩余秒数(remainSeconds)
     */
    JSONObject resolveTaskPaperTimer(Integer paperId, Long userId, Integer duration);
}
