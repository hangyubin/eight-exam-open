package com.eight.paper.admin.service.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.deepoove.poi.XWPFTemplate;
import com.deepoove.poi.data.DocumentRenderData;
import com.deepoove.poi.data.Documents;
import com.eight.common.config.EightConfig;
import com.eight.common.constant.ExamConstants;
import com.eight.common.core.redis.RedisCache;
import com.eight.common.exception.ServiceException;
import com.eight.common.utils.*;
import com.eight.common.utils.bean.BeanUtils;
import com.eight.paper.admin.domain.*;
import com.eight.paper.admin.domain.model.*;
import com.eight.paper.admin.domain.model.enums.*;
import com.eight.paper.admin.mapper.*;
import com.eight.paper.admin.service.IExamPaperExamineeService;
import com.eight.paper.admin.service.IExamPaperService;
import com.eight.paper.admin.service.IQuestionBaseService;
import com.eight.paper.admin.util.FileUtil;
import com.eight.paper.admin.util.NumUtil;
import com.eight.paper.admin.util.PoitlUtil;
import com.eight.paper.admin.util.QuestionUtil;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static com.eight.common.utils.SecurityUtils.getUserId;
import static com.eight.paper.admin.domain.model.enums.QuestionTypeEnum.*;

/**
 * 考试试卷Service业务层处理
 * 
 * @author eight
 * @date 2023-10-31
 */
@Service
public class ExamPaperServiceImpl implements IExamPaperService 
{
    private static final Logger log = LoggerFactory.getLogger(ExamPaperServiceImpl.class);
    @Autowired
    private ExamPaperMapper examPaperMapper;
    @Autowired
    private ExamPaperGroupMapper examPaperGroupMapper;
    @Autowired
    private ExamPaperQuestionMapper examPaperQuestionMapper;
    @Autowired
    private ExamPaperConfigMapper examPaperConfigMapper;
    @Autowired
    private QuestionVersionMapper questionVersionMapper;
    @Autowired
    private ExamPaperExamineeMapper examPaperExamineeMapper;
    @Autowired
    private ExamPaperAnswerMapper examPaperAnswerMapper;
    @Autowired
    private QuestionBaseMapper questionBaseMapper;
    @Autowired
    private IQuestionBaseService questionBaseService;
    @Autowired
    private IExamPaperExamineeService examPaperExamineeService;
    @Autowired
    private RedisCache redisCache;
    @Resource
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    @Autowired
    private org.springframework.transaction.PlatformTransactionManager transactionManager;
    private org.springframework.transaction.support.TransactionTemplate transactionTemplate;

    @javax.annotation.PostConstruct
    public void initTransactionTemplate() {
        this.transactionTemplate = new org.springframework.transaction.support.TransactionTemplate(transactionManager);
    }


    /**
     * 查询考试试卷
     * 
     * @param id 考试试卷主键
     * @return 考试试卷
     */
    @Override
    public ExamPaper selectExamPaperById(Integer id)
    {
        return selectExamPaperById(id, AnswerShowTypeEnum.True.getCode());
    }

    /**
     * 根据type获取是否带答案的试卷
     * @param id
     * @param type
     * @return
     */
    @Override
    public ExamPaperReponseBody selectExamPaperById(Integer id,String type)
    {
        ExamPaper paper = examPaperMapper.selectExamPaperById(id);
        if (paper == null) {
            throw new ServiceException("试卷不存在");
        }
        if(ComposeTypeEnum.Dynamics.getCode().equals(paper.getComposeType())){
             return selectDynamicsExamPaper(paper,type);
        }else {
            return selectConfigExamPaper(paper,type);
        }
    }

    /**
     * 获取动态组卷
     * @param paper
     * @param type
     * @return
     */
    public ExamPaperReponseBody selectDynamicsExamPaper(ExamPaper paper,String type)
    {
        ExamPaperConfig config = new ExamPaperConfig();
        config.setPaperId(paper.getId());
        ExamPaperBody examPaperBody = new ExamPaperBody();
        BeanUtils.copyProperties(paper,examPaperBody);
        List<ExamPaperConfig> configs = examPaperConfigMapper.selectExamPaperConfigList(config);
        configs.stream().forEach(cg->{
            if(StringUtils.isNotBlank(cg.getLevels())){
                cg.setLevelList(cg.getLevels().split(", "));
            }
            if(StringUtils.isNotBlank(cg.getSections())){
                cg.setSectionList(cg.getSections().split(", "));
            }
        });
        examPaperBody.setConfigs(configs);
        ExamPaperReponseBody body = getQuestions(examPaperBody,type);
        if(StringUtils.isNotBlank(paper.getGrades())) {
            Integer[] ids = Arrays.stream(paper.getGrades().split(",")).map(Integer::valueOf).toArray(Integer[]::new);
            List<UserInfo> users = examPaperMapper.selectExamUserList(ids);
            body.setGradeUsers(users);
        }
        return body;
    }

    /**
     * 获取抽题组卷、手动组卷
     * @param paper
     * @param type
     * @return
     */
    public ExamPaperReponseBody selectConfigExamPaper(ExamPaper paper,String type)
    {
        ExamPaperReponseBody body = new ExamPaperReponseBody();
        ExamPaperConfig config = new ExamPaperConfig();
        config.setPaperId(paper.getId());
        List<ExamPaperConfig> configs = examPaperConfigMapper.selectExamPaperConfigList(config);
        body.setConfigs(configs);

        ExamPaperGroup group = new ExamPaperGroup();
        group.setPaperId(paper.getId());
        List<ExamPaperGroupBoby> groupBodyList = examPaperGroupMapper.selectExamPaperGroupBodyList(group);
        List<ExamPaperGroupReponse> groups = new ArrayList<>();
        groupBodyList.stream().forEach(g->{
            ExamPaperGroupReponse groupReponseBoby=new ExamPaperGroupReponse();
            BeanUtils.copyProperties(g, groupReponseBoby);
            List<QuestionBase> questions=new ArrayList<>();
            g.getQuestions().stream().forEach(q->{
                QuestionVersion version=questionVersionMapper.selectQuestionVersionById(q.getVersionId());
                if(version!=null){
                    QuestionBase questionBase = questionBaseService.selectQuestionBody(version.getBaseId(),q.getScore(),type,version.getId(),q.getPaperQuestionId(),q.getSubScores());
                    questions.add(questionBase);
                }
            });
            if(paper.getPatterns().contains("4")){
                Collections.shuffle(questions);
            }
            groupReponseBoby.setQuestions(questions);
            groups.add(groupReponseBoby);
        });
        if(StringUtils.isNotBlank(paper.getGrades())) {
            Integer[] ids = Arrays.stream(paper.getGrades().split(",")).map(Integer::valueOf).toArray(Integer[]::new);
            List<UserInfo> users = examPaperMapper.selectExamUserList(ids);
            body.setGradeUsers(users);
        }
        body.setGroups(groups);
        BeanUtils.copyProperties(paper, body);
        return body;
    }

    /**
     * 固定试卷、任务试卷，提交后自动完成阅卷
     * 时段试卷，提交后客观题自动完成阅卷，状态为待阅卷
     * @param paperId 试卷id
     * @param paper 答题信息
     */
    @Override
    public void submitPaper(Integer paperId, JSONObject paper) {
        doSubmitPaper(paperId, SecurityUtils.getUserId(), paper);
    }

    /**
     * 提交试卷核心逻辑（考生提交与管理员强制收卷共用）
     * 交卷、写答题明细、判分在同一事务内完成，避免异步线程读取未提交的答卷记录
     */
    private void doSubmitPaper(final Integer paperId, final Long userId, final JSONObject paper) {
        transactionTemplate.execute(status -> {
            Date nowDate = DateUtils.getNowDate();
            // 已交卷/已判分不允许重复作答（退回重答后状态回到0，可再次提交）
            ExamPaperExamineeResponse existingExaminee = examPaperExamineeMapper.selectExamPaperExamineeByPaperUser(paperId, userId);
            if (existingExaminee != null && ("1".equals(existingExaminee.getStatus()) || "2".equals(existingExaminee.getStatus()))) {
                throw new ServiceException("已交卷，不能重复作答");
            }
            // 交卷：初始化/推进答卷记录为已交卷(status=1)
            ExamPaperExaminee examPaperExaminee = initExamPaperExaminee(paperId,userId.intValue(),nowDate,"","1");

            ExamPaperGroup group = new ExamPaperGroup();
            group.setPaperId(paperId);
            List<ExamPaperGroupBoby> groupBodyList = examPaperGroupMapper.selectExamPaperGroupBodyList(group);
            HashMap questionMap = new HashMap();
            groupBodyList.stream().forEach(g->{
                g.getQuestions().stream().forEach(q->{
                    questionMap.put(q.getPaperQuestionId(),q);
                });
            });

            ExamPaperConfig query = new ExamPaperConfig();
            query.setPaperId(paperId);
            List<ExamPaperConfig> configs = examPaperConfigMapper.selectExamPaperConfigList(query);
            // 计分口径以库中试卷为准，避免前端传入错误的 composeType 改变判分规则
            ExamPaper paperEntity = examPaperMapper.selectExamPaperById(paperId);
            String composeCode = (paperEntity != null && StringUtils.isNotBlank(paperEntity.getComposeType()))
                    ? paperEntity.getComposeType() : paper.getString("composeType");
            ComposeTypeEnum composeTypeEnum = ComposeTypeEnum.fromCode(composeCode);
            if (composeTypeEnum == null) {
                composeTypeEnum = ComposeTypeEnum.Artificial;
            }

            JSONArray groups = paper.getJSONArray(ExamConstants.PAPER_GROUPS);
            List<ExamPaperAnswerBody> paperAnswers = new ArrayList<>();
            Integer examineeId = examPaperExaminee.getId();
            BigDecimal totalScore = BigDecimal.ZERO;
            if(StringUtils.isNotNull(groups)&&groups.size()>0){
               for(int i=0;i<groups.size();i++){
                   BigDecimal defaultScore = BigDecimal.ZERO;
                   if(composeTypeEnum.equals(ComposeTypeEnum.Dynamics)){
                       for(ExamPaperConfig config:configs){
                           if(groups.getJSONObject(i).getInteger("configId").equals(config.getId())){
                               defaultScore = config.getDefaultScore();
                           }
                       }
                   }
                   JSONObject groupJson = groups.getJSONObject(i);
                   JSONArray questions =groupJson.getJSONArray(ExamConstants.PAPER_QUESTIONS);
                   if(StringUtils.isNotNull(questions)&&questions.size()>0){
                       for(int j=0;j<questions.size();j++) {
                           JSONObject question = questions.getJSONObject(j);
                           String questionType = question.getString(ExamConstants.QUESTIONTYPE);
                           BigDecimal questionTotelScore = buildExamineeAnswers(examineeId,questionType,question,paperAnswers,nowDate,questionMap,composeTypeEnum,defaultScore);
                           totalScore = totalScore.add(questionTotelScore);
                       }
                   }
               }
            }
            //交卷即由系统自动判分：无论试卷是否含试题都在交卷后写入答卷并触发判分（无试题时分数为0）
            paper.put("totalScore",totalScore);
            // 幂等：先清理该考生旧明细再写入，避免重复提交导致明细重复、总分翻倍
            examPaperAnswerMapper.deleteExamPaperAnswerByExamineeId(examineeId);
            if(!paperAnswers.isEmpty()){
                examPaperAnswerMapper.insertExamPaperAnswers(paperAnswers);
            }
            submitMark(paperId,examineeId,paper,null);
            return null;
        });
        // 事务提交后再维护缓存：保留判分快照供答卷明细页使用，清理暂存快照避免旧题长期驻留
        redisCache.setCacheObject(String.format("%s:%s:%s", ExamConstants.TEMP_MARK,paperId,userId),paper,7,TimeUnit.DAYS);
        redisCache.deleteObject(String.format("%s:%s:%s", ExamConstants.TEMP_EXAM,paperId,userId));
    }

    /**
     * 暂存试卷
     * @param paperId
     * @param paper
     */
    @Override
    public void tempPaper(Integer paperId, JSONObject paper) {
        Long userId = SecurityUtils.getUserId();
        // 判分前先校验作答状态，避免已交卷考生改写暂存
        ExamPaperExamineeResponse ex = examPaperExamineeMapper.selectExamPaperExamineeByPaperUser(paperId, userId);
        if (ex != null && ("1".equals(ex.getStatus()) || "2".equals(ex.getStatus()))) {
            throw new ServiceException("已交卷，不能继续作答");
        }
        if (ex != null && "1".equals(ex.getForceSubmit())) {
            throw new ServiceException("考试已因切换屏幕超限被强制收卷，不能继续作答");
        }
        String key = String.format("%s:%s:%s", ExamConstants.TEMP_EXAM,paperId,userId);
        // 暂存 24 小时过期，避免作答快照与答案长期驻留 Redis
        redisCache.setCacheObject(key,paper,24,TimeUnit.HOURS);
    }

    /**
     * 暂存考生批卷信息
     * @param paperId
     * @param userId
     * @param paper
     */
    @Override
    public void tempMark(Integer paperId, Integer userId, JSONObject paper) {
        String key = String.format("%s:%s:%s", ExamConstants.TEMP_MARK,paperId,userId);
        redisCache.setCacheObject(key,paper,7,TimeUnit.DAYS);
    }

    /**
     * 阅卷提交处理
     * @param paperId
     * @param examineeId
     * @param paper
     */
    @Override
    public void submitMark(Integer paperId, Integer examineeId, JSONObject paper, Integer userId) {
       /* ExamPaperGroup group = new ExamPaperGroup();
        group.setPaperId(paperId);
        List<ExamPaperGroupBoby> groupBodyList = examPaperGroupMapper.selectExamPaperGroupBodyList(group);
        HashMap questionMap = new HashMap();
        groupBodyList.stream().forEach(g->{
            g.getQuestions().stream().forEach(q->{
                questionMap.put(q.getPaperQuestionId(),q);
            });
        });
*/
        JSONArray groups = paper.getJSONArray(ExamConstants.PAPER_GROUPS);
        if(StringUtils.isNotNull(groups)&&groups.size()>0){
            for(int i=0;i<groups.size();i++){
                JSONObject groupJson = groups.getJSONObject(i);
                JSONArray questions =groupJson.getJSONArray(ExamConstants.PAPER_QUESTIONS);
                if(StringUtils.isNotNull(questions)&&questions.size()>0){
                    for(int j=0;j<questions.size();j++) {
                        JSONObject question = questions.getJSONObject(j);
                        question.put(ExamConstants.MARK,1);
                        String questionType = question.getString(ExamConstants.QUESTIONTYPE);
                        if(GapFilling.getCode().equals(questionType)||Explain.getCode().equals(questionType)||ShortAnswer.getCode().equals(questionType)||Analysis.getCode().equals(questionType)||Discuss.getCode().equals(questionType)) {
                            QuestionAnswerBody submitBody = JSONObject.parseObject(question.toJSONString(), QuestionAnswerBody.class);
                            submitBody.getAnswers().stream().forEach(answer -> {
                                ExamPaperAnswerBody examPaperAnswer = new ExamPaperAnswerBody();
                                examPaperAnswer.setExamineeId(examineeId);
                                examPaperAnswer.setSeqNo(Integer.parseInt(answer.getSeqCode()));
                                examPaperAnswer.setPaperQuestionId(submitBody.getPaperQuestionId());
                                examPaperAnswer.setScore(answer.getExamineeScore());
                                BigDecimal examineeScore = answer.getExamineeScore();
                                int mark =1;
                                if(examineeScore==null){
                                    examineeScore = BigDecimal.ZERO;
                                    mark = 0;
                                }
                                examPaperAnswer.setCorrect(examineeScore.compareTo(BigDecimal.ZERO)>0?1:0);
                                examPaperAnswer.setMark(mark);
                                examPaperAnswerMapper.updateExamPaperAnswerByMark(examPaperAnswer);
                            });
                        }
                    }
                }
            }
        }
        String comment = paper.getString(ExamConstants.COMMENT);
        BigDecimal totalScore = examPaperAnswerMapper.sumExamineeScore(examineeId);
        if (totalScore == null) {
            totalScore = BigDecimal.ZERO;
        }
        // 存在主观题尚未人工阅卷(mark=0)时置为待阅卷(1)，全部阅完才置为已判分(2)，避免未判主观题被当成已判分
        Integer unmarked = examPaperAnswerMapper.countUnmarked(examineeId);
        boolean markedAll = unmarked == null || unmarked == 0;
        ExamPaperExaminee examPaperExaminee = new ExamPaperExaminee();
        examPaperExaminee.setId(examineeId);
        examPaperExaminee.setTotalScore(totalScore);
        examPaperExaminee.setGradeId(userId);
        examPaperExaminee.setGradeTime(DateUtils.getNowDate());
        examPaperExaminee.setStatus(markedAll ? "2" : "1");
        examPaperExaminee.setComment(comment);
        examPaperExamineeMapper.updateExamPaperExaminee(examPaperExaminee);
    }

    /**
     * 查询单个考生试卷列表
     *
     * @param examPaper 考试试卷
     * @return 考试试卷集合
     */
    @Override
    public List<ExamPaperBody> selectExamineePaperList(ExamPaper examPaper) {
        return examPaperMapper.selectExamineePaperList(examPaper);
    }

    /**
     * 考试管理：全部试卷列表（含考生数/已交卷/平均分/最高分/及格数统计，不分部门）
     */
    @Override
    public List<java.util.Map<String, Object>> selectPaperManageList(ExamPaper examPaper) {
        return examPaperMapper.selectPaperManageList(examPaper);
    }

    /**
     * 动态获取试题
     * @param examPaperBody
     * @param type 是否显示答案，1是0否
     * @return
     */
    @Override
    public ExamPaperReponseBody getQuestions(ExamPaperBody examPaperBody,String type) {
        String[] levelList = examPaperBody.getLevelList();
        String[] sectionList = examPaperBody.getSectionList();
        ExamPaperReponseBody body = new ExamPaperReponseBody();
        List<ExamPaperGroupReponse> groups = new ArrayList<>();
        examPaperBody.getConfigs().stream().forEach(config->{
            String questionType = config.getQuestionType();
            if(StringUtils.isNotNull(config.getQuestionAmount())&&config.getQuestionAmount()>0){
                ExamPaperGroupReponse groupReponseBoby=new ExamPaperGroupReponse();
                //存储config表id
                groupReponseBoby.setConfigId(config.getId());
                groupReponseBoby.setGroupName(QuestionTypeEnum.fromCode(questionType).getName());
                groupReponseBoby.setDefaultScore(config.getDefaultScore());
                String[] configLevelList = config.getLevelList();
                String[] configSectionList = config.getSectionList();
                if(StringUtils.isNotEmpty(levelList)){
                    configLevelList =levelList;
                }
                if(StringUtils.isNotEmpty(sectionList)){
                    configSectionList =sectionList;
                }
                if(StringUtils.isEmpty(configSectionList)){
                    throw new ServiceException(String.format("‘%s’未选择题库",groupReponseBoby.getGroupName()));
                }
                List<QuestionBase> questions = new ArrayList<>();
                List<QuestionBase> list = questionBaseMapper.selectQuestionBaseListRandom(questionType,config.getQuestionAmount(),configSectionList,configLevelList);
                if(list.size()<config.getQuestionAmount()){
                    throw new ServiceException(String.format("%s:所选条件下，最多只能获取%s条试题,组卷失败！",groupReponseBoby.getGroupName(),list.size()));
                }
                for(QuestionBase questionBase:list){
                    QuestionBase question = questionBaseService.selectQuestionBody(questionBase,config.getDefaultScore(),type,null,null,"");
                    questions.add(question);
                }
                groupReponseBoby.setQuestions(questions);
                groups.add(groupReponseBoby);
            }
        });
        BeanUtils.copyProperties(examPaperBody, body);
        body.setGroups(groups);
        return body;
    }

    /**
     * 抽题组卷前预览各题型可用题量与预计总分
     */
    @Override
    public List<Map<String, Object>> countQuestions(ExamPaperBody examPaperBody) {
        String[] levelList = examPaperBody.getLevelList();
        String[] sectionList = examPaperBody.getSectionList();
        List<Map<String, Object>> result = new ArrayList<>();
        if (examPaperBody.getConfigs() == null) {
            return result;
        }
        examPaperBody.getConfigs().forEach(config -> {
            String questionType = config.getQuestionType();
            if (StringUtils.isNotNull(config.getQuestionAmount()) && config.getQuestionAmount() > 0) {
                String[] configLevelList = config.getLevelList();
                String[] configSectionList = config.getSectionList();
                if (StringUtils.isNotEmpty(levelList)) {
                    configLevelList = levelList;
                }
                if (StringUtils.isNotEmpty(sectionList)) {
                    configSectionList = sectionList;
                }
                BigDecimal defaultScore = config.getDefaultScore() == null ? BigDecimal.ZERO : config.getDefaultScore();
                Map<String, Object> item = new HashMap<>();
                item.put("questionType", questionType);
                item.put("label", QuestionTypeEnum.fromCode(questionType).getName());
                item.put("requested", config.getQuestionAmount());
                item.put("defaultScore", defaultScore);
                int available = 0;
                if (StringUtils.isNotEmpty(configSectionList)) {
                    available = questionBaseMapper.countQuestionBaseListRandom(questionType, configSectionList, configLevelList);
                }
                item.put("available", available);
                item.put("subtotal", defaultScore.multiply(new BigDecimal(config.getQuestionAmount())));
                result.add(item);
            }
        });
        return result;
    }

    /**
     * 初始化考生答卷总表信息，如果已存在答卷明细则清空
     * @param paperId
     * @param userId
     * @param nowDate
     * @return
     */
    @Override
    public ExamPaperExaminee initExamPaperExaminee(Integer paperId,Integer userId,Date nowDate,String questionOrder){
        return initExamPaperExaminee(paperId, userId, nowDate, questionOrder, "1");
    }

    /**
     * 初始化考生答卷记录
     * @param status 目标状态：0=作答中（进入考试时），1=已交卷（提交时）
     */
    @Override
    public ExamPaperExaminee initExamPaperExaminee(Integer paperId,Integer userId,Date nowDate,String questionOrder,String status){
        ExamPaperExamineeResponse examinee = examPaperExamineeMapper.selectExamPaperExamineeByPaperUser(paperId, userId.longValue());
        if(examinee != null){
            // 已交卷/已判分的答卷不允许被“进入考试”重置，防止绕过交卷限制重新作答
            if ("0".equals(status) && ("1".equals(examinee.getStatus()) || "2".equals(examinee.getStatus()))) {
                throw new ServiceException("已交卷，不能重复作答");
            }
            // 已有记录时按目标状态推进：进入考试保持作答中，交卷置为已交卷；不在此处清空已作答内容
            if (StringUtils.isNotBlank(status) && !status.equals(examinee.getStatus())) {
                ExamPaperExaminee upd = new ExamPaperExaminee();
                upd.setId(examinee.getId());
                upd.setStatus(status);
                if ("1".equals(status)) {
                    // 交卷时才写入交卷时间
                    upd.setSubmitTime(nowDate);
                }
                examPaperExamineeMapper.updateExamPaperExaminee(upd);
                examinee.setStatus(status);
            }
            return examinee;
        }else {
            ExamPaperExaminee examPaperExaminee = new ExamPaperExaminee();
            examPaperExaminee.setPaperId(paperId);
            examPaperExaminee.setUserId(userId);
            examPaperExaminee.setStatus(status);
            // 进入考试(0)时 submit_time 为空；交卷(1)时才记录交卷时间
            examPaperExaminee.setSubmitTime("1".equals(status) ? nowDate : null);
            examPaperExaminee.setQuestionOrder(questionOrder);
            examPaperExaminee.setTotalScore(BigDecimal.ZERO);
            examPaperExaminee.setCreateTime(nowDate);
            examPaperExamineeMapper.insertExamPaperExaminee(examPaperExaminee);
            return examPaperExaminee;
        }
    }

    @Override
    public ExamPaperExaminee ensureExamineeRecord(Integer paperId, Integer userId, String questionOrder) {
        ExamPaperExamineeResponse examinee = examPaperExamineeMapper.selectExamPaperExamineeByPaperUser(paperId, userId.longValue());
        if (examinee != null) {
            return examinee;
        }
        return initExamPaperExaminee(paperId, userId, DateUtils.getNowDate(), questionOrder, "0");
    }

    /**
     * 导出对应试卷所有考生考试列表
     * @param id
     * @param uuid
     */
    @Override
    public void exportPapersById(Integer id, String uuid) {
        ExamPaperReponseBody examPaper = selectExamPaperById(id, AnswerShowTypeEnum.True.getCode());
        //查询考生成绩
        ExamPaperExaminee examPaperExaminee = new ExamPaperExaminee();
        examPaperExaminee.setPaperId(id);
        List<ExamPaperExamineeResponse> list = examPaperExamineeService.selectExamPaperExamineeList(examPaperExaminee);
        redisCache.setCacheObject(String.format(ExamConstants.EXAM_EXPORT_PRESET_AMOUNT,uuid), list.size()+2);
        AtomicInteger successAmount = new AtomicInteger();
        redisCache.setCacheObject(String.format(ExamConstants.EXAM_EXPORT_SUCCESS_AMOUNT,uuid), successAmount);

        List<Integer> questionTypes = getQuestionTypes(id);
        Map<String, Object> allData = new HashMap<>();
        String examineeInfo = String.format("科室：%s姓名：%s考号：%s成绩：%s", formatExamineeInfo(""), formatExamineeInfo(""), formatExamineeInfo(""), formatExamineeInfo(""));
        allData.put("examineeInfo", examineeInfo);
        // 本地资源路径
        String localPath = EightConfig.getProfile();
        String dirPath = localPath+ File.separator +uuid;
        Path directory = Paths.get(dirPath);
        if (!Files.exists(directory)) {
            try {
                Files.createDirectories(directory);
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        List<File> files = new ArrayList<>();
        String filePath = "";
        filePath = createWord(examPaper,questionTypes,examPaper.getPaperName(),false,false,"空白试卷"+System.currentTimeMillis(),allData,dirPath);
        files.add(new File(filePath));
        redisCache.setCacheObject(String.format(ExamConstants.EXAM_EXPORT_SUCCESS_AMOUNT,uuid), successAmount.incrementAndGet());
        filePath = createWord(examPaper,questionTypes,examPaper.getPaperName(),false,true,"答案试卷"+System.currentTimeMillis(),allData,dirPath);
        files.add(new File(filePath));
        redisCache.setCacheObject(String.format(ExamConstants.EXAM_EXPORT_SUCCESS_AMOUNT,uuid), successAmount.incrementAndGet());

        //导出所有考生试卷
        List<ExamineeAnswer> examineeAnswers = examPaperAnswerMapper.selectExamineeAnswers(examPaper.getId());
        for (ExamPaperExamineeResponse examinee:list){
            allData = new HashMap<>();
            String userName = formatExamineeInfo(examinee.getUserName());
            String nickName = formatExamineeInfo(examinee.getNickName());
            String dptName = formatExamineeInfo(examinee.getDeptName());
            String totalScore = formatExamineeInfo(examinee.getTotalScore() == null ? "" : examinee.getTotalScore().toString());
            examineeInfo = String.format("科室：%s姓名：%s考号：%s成绩：%s", dptName, nickName, userName,totalScore);
            allData.put("examineeInfo", examineeInfo);
            List<ExamineeAnswer> currentExamineeAnswers = examineeAnswers.stream().filter(a->examinee.getId().equals(a.getExamineeId())).collect(Collectors.toList());
            ExamPaperReponseBody examineePaper;
            if(ComposeTypeEnum.Dynamics.getCode().equals(examPaper.getComposeType())){
                //动态组卷：每个考生的题目在开考时随机生成并记录在 question_order 中，需按该记录重建其本人试卷
                if(StringUtils.isNotBlank(examinee.getQuestionOrder())){
                    examineePaper = selectDynamicsExamPaperFromDB(examPaper,examinee.getQuestionOrder(),AnswerShowTypeEnum.True.getCode());
                }else {
                    examineePaper = selectDynamicsExamPaper(examPaper,AnswerShowTypeEnum.True.getCode());
                }
                getExamineePaperFromDB(examineePaper,currentExamineeAnswers);
            }else {
                examineePaper = getExamineePaperFromDB(examPaper,currentExamineeAnswers);
            }
            try{
                filePath = createWord(examineePaper,questionTypes,examPaper.getPaperName(),true,true,examinee.getUserName()+System.currentTimeMillis(),allData,dirPath);
                files.add(new File(filePath));
                redisCache.setCacheObject(String.format(ExamConstants.EXAM_EXPORT_SUCCESS_AMOUNT,uuid), successAmount.incrementAndGet());
            }catch (Exception e){
                String failInfo = String.format("%s导出异常:%s",examinee.getUserName(),e.getMessage());
                redisCache.setCacheLeftPush(String.format(ExamConstants.EXAM_EXPORT_FAIL_INFO,uuid), failInfo);
            }
        }
        String zipFileName = "exam_" + uuid + ".zip";
        String zipPath = localPath + File.separator+"zip";
        Path zipDirectory = Paths.get(zipPath);
        if (!Files.exists(zipDirectory)) {
            try {
                Files.createDirectories(zipDirectory);
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        String zipFilePath = zipPath + File.separator + zipFileName;
        try (OutputStream out = Files.newOutputStream(Paths.get(zipFilePath))) {
            ZipUtils.toZip(files, out, zipPath);
        } catch (Exception e) {
            log.error("导出试卷失败：", e);
            throw new ServiceException("导出试卷失败");
        } finally {
            // 压缩完成后清理生成的 docx 临时目录，避免磁盘堆积
            try {
                org.apache.commons.io.FileUtils.deleteDirectory(new File(dirPath));
            } catch (Exception e) {
                log.warn("清理导出临时目录失败: {}", dirPath);
            }
        }
    }

    /**
     * 格式化考生信息，用于试卷导出
     * @param text
     * @return
     */
    private String formatExamineeInfo(String text) {
        text = StringUtils.isBlank(text) ? "" : text.trim();
        if (text.length() < 15) {
            text = " " + text;
        }
        while (text.length() < 15) {
            text = text + " ";
        }
        return text.substring(0, 15).replace("%", "%%");
    }

    /**
     * 从数据库获取考生答题信息
     * @param examPaper
     * @return
     */
    private ExamPaperReponseBody getExamineePaperFromDB(ExamPaperReponseBody examPaper,List<ExamineeAnswer> currentExamineeAnswers) {
        for(int i=0;i<examPaper.getGroups().size();i++){
            for(QuestionBase question:examPaper.getGroups().get(i).getQuestions()){
                buildExamineeAnswersFromDB(question.getQuestionType(),question,currentExamineeAnswers);
                //System.out.println(JSONObject.toJSONString(question));
            }
        }
        return examPaper;
    }

    /**
     * 生成word内容
     *
     * @param examPaper
     * @param paperName 导出试卷名称
     */
    private String createWord(ExamPaperReponseBody examPaper,List<Integer> questionTypes,String paperName,Boolean showScoreAndExamineeAnswer, Boolean showAnswer,String fileName,Map<String, Object> allData,String dirPath) {
        String filePath = "";
        Documents.DocumentBuilder of = Documents.of();
        PoitlUtil.createHeader(of, questionTypes);
        allData.put("paperName",paperName);
        List<QuestionTemplate> questions = new ArrayList<>();
        HashMap<Integer,String> groups = new HashMap<>();
        Integer groupIndex = 0;
        for(int i=0;i<examPaper.getGroups().size();i++){
            String groupInfo = examPaper.getGroups().get(i).getGroupName();
            //动态组卷特殊处理，非动态组卷可通过前端维护
            /*if(!ComposeTypeEnum.Artificial.getCode().equals(examPaper.getComposeType())) {
                groupInfo = String.format("%s、%s", NumUtil.convert(i + 1), groupInfo);
            }*/
            groupInfo = String.format("%s、%s", NumUtil.convert(i + 1), groupInfo);
            List groupQuestions = examPaper.getGroups().get(i).getQuestions();
            groups.put(groupIndex,groupInfo);
            groupIndex = groupIndex +groupQuestions.size();
            List<QuestionTemplate> templates = questionBaseService.buildQuestionTemplate(groupQuestions,QuestionSourceEnum.PAPER);
            questions.addAll(templates);
        }
        int[] array = IntStream.range(0, questions.size())
                .filter(i -> questions.get(i).getRepoName() != null).toArray();
        AtomicInteger questionNo = new AtomicInteger();
        for (int i = 0; i < array.length; i++) {
            try {
                for(Map.Entry<Integer,String>group:groups.entrySet()){
                    if(group.getKey()==i){
                        PoitlUtil.createGroupInfo(of,group.getValue());
                        break;
                    }
                }
                int fromIndex = array[i];
                int toIndex = i<array.length-1?array[i+1]:questions.size();
                List<QuestionTemplate> templates = questions.subList(fromIndex,toIndex);
                //System.out.println(templates);
                Map<String, Object> datas = PoitlUtil.createQuestion(of,templates, questionNo, ImportQuestionTypeEnum.试卷,showScoreAndExamineeAnswer,showAnswer);
                allData.putAll(datas);
            } catch (Exception e) {
                log.error("导出word:", e);
                throw new ServiceException("导出word:" + e.getMessage());
            }
        }

        DocumentRenderData data = of.create();
        XWPFTemplate template = XWPFTemplate.create(data);
        try {
            String docPath = dirPath + File.separator + String.format("%s.docx", UUID.randomUUID());
            template.writeToFile(docPath);
            //渲染图片处理
            XWPFTemplate templateRender = XWPFTemplate.compile(docPath);
            handleA4(templateRender);
            templateRender.render(allData);
            filePath = dirPath + File.separator + String.format("%s.docx", fileName);
            templateRender.writeToFile(filePath);
            templateRender.close();
            // 清理渲染中间文件，避免导出目录不断堆积临时 docx
            try {
                java.nio.file.Files.deleteIfExists(java.nio.file.Paths.get(docPath));
            } catch (IOException ignored) {
                log.warn("清理导出临时文件失败: {}", docPath);
            }
        } catch (Exception e) {
            log.error("导出word", e);
            // 导出失败必须抛出，避免返回空路径被加入 zip 造成空包
            throw new ServiceException("导出word:" + e.getMessage());
        }
        return filePath;
    }

    /**
     * 生成A4试卷（A4 纵向、单栏排版，便于普通 A4 打印机直接打印）
     * @param templateRender
     */
    private void handleA4(XWPFTemplate templateRender){
        CTBody body = templateRender.getXWPFDocument().getDocument().getBody();
        if (!body.isSetSectPr()) {
            body.addNewSectPr();
        }
        CTSectPr section = body.getSectPr();
        if (!section.isSetPgSz()) {
            section.addNewPgSz();
        }
        if (!section.isSetCols()) {
            section.addNewCols();
        }
        CTColumns cols = section.getCols();
        //单栏排版
        cols.setSpace(BigInteger.ZERO);
        cols.setNum(BigInteger.ONE);
        CTPageSz pageSize = section.getPgSz();
        //A4 纵向：210mm × 297mm
        pageSize.setW(BigInteger.valueOf(11906));
        pageSize.setH(BigInteger.valueOf(16838));
        pageSize.setOrient(STPageOrientation.PORTRAIT);
    }

    /**
     * 获取试卷的题型
     * @param id
     * @return
     */
    private List<Integer> getQuestionTypes(Integer id){
        List<Integer> questionTypes = examPaperExamineeMapper.selectExamineeQuestionTypes(id);
        return questionTypes;
    }

    @Override
    public void markExportFailed(String uuid, String message) {
        String errorMsg = StringUtils.isBlank(message) ? "导出任务异常，请查看后台日志" : message;
        redisCache.setCacheObject(String.format(ExamConstants.EXAM_EXPORT_ERROR, uuid), errorMsg);
        // 解除"试卷加载中"的-1状态，使进度检测进入可结束分支
        redisCache.setCacheObject(String.format(ExamConstants.EXAM_EXPORT_PRESET_AMOUNT, uuid), 0);
    }

    @Override
    public MonitorResult exportMonitor(String uuid) {
        MonitorResult result = new MonitorResult();
        int failAmount = 0;
        int successAmount = 0;
        int presetAmount = 0;
        // 异步导出整体失败：直接返回失败终态，避免前端无限轮询
        String errorKey = String.format(ExamConstants.EXAM_EXPORT_ERROR, uuid);
        if (redisCache.hasKey(errorKey)) {
            result.setStatus("2");
            result.setResult("导出失败：" + redisCache.getCacheObject(errorKey));
            return result;
        }
        if (redisCache.hasKey(String.format(ExamConstants.EXAM_EXPORT_PRESET_AMOUNT,uuid))) {
            presetAmount = redisCache.getCacheObject(String.format(ExamConstants.EXAM_EXPORT_PRESET_AMOUNT,uuid));
            if (presetAmount <0) {
                result.setStatus("0");
                result.setResult("试卷加载中");
            }
        } else {
            throw new ServiceException("导出处理流水号不存在！");
        }

        List<String> failInfoList = redisCache.getCacheList(String.format(ExamConstants.EXAM_EXPORT_FAIL_INFO,uuid));
        if (redisCache.hasKey(String.format(ExamConstants.EXAM_EXPORT_SUCCESS_AMOUNT,uuid))) {
            successAmount = redisCache.getCacheObject(String.format(ExamConstants.EXAM_EXPORT_SUCCESS_AMOUNT,uuid));;
        }

        StringBuilder importInfo = new StringBuilder();
        if (failInfoList != null) {
            failAmount = failInfoList.size();
            int i = failAmount;
            for (String failInfo : failInfoList) {
                importInfo.insert(0, String.format("<br/>%s、%s",i--, failInfo));
            }
        }
        int currentAmount = failAmount + successAmount;
        if (failAmount > 0) {
            importInfo.insert(0, String.format("导出失败%s条数据，错误如下：",failAmount));
        }
        if (currentAmount == presetAmount) {
            result.setStatus("1");
            if(successAmount==presetAmount) {
                importInfo.insert(0, String.format("恭喜您，数据已全部导出成功！共%s条。", presetAmount));
            }else {
                importInfo.insert(0,  String.format("导出结束，共%s条，导出成功%s条。<br/>",presetAmount,successAmount));
            }
        } else {
            result.setStatus("0");
            importInfo.insert(0,  String.format("导出中，共%s条，已处理%s条,导出成功%s条。<br/>",presetAmount,currentAmount,successAmount));
        }
        result.setResult(importInfo.toString());
        return result;
    }

    /**
     *
     * @param response
     * @param uuid
     */
    @Override
    public void downLoadExport(HttpServletResponse response, String uuid) {
        String dirPath = EightConfig.getProfile()+ File.separator +"zip";
        String zipFileName = "exam_" + uuid + ".zip";
        String zipFilePath = dirPath + File.separator + zipFileName;
        //直接下载
            File zipFile = new File(zipFilePath);
            if (!zipFile.exists()) {
                throw new ServiceException("导出文件不存在");
            }
            try {
                FileUtil.downloadFile(zipFilePath, zipFileName, response);
                zipFile.delete();
            } catch (Exception e) {
                e.printStackTrace();
                throw new ServiceException("导出文件异常");
            }
    }

    /**
     * 导出单个考生答卷（Word 试卷，含作答、正确答案、每题判分）
     */
    @Override
    public void exportPaperByExaminee(HttpServletResponse response, Integer paperId, Long targetUserId, boolean viewAll) {
        Long currentUserId = SecurityUtils.getUserId();
        Long userId = targetUserId != null ? targetUserId : currentUserId;
        if (!userId.equals(currentUserId) && !viewAll) {
            throw new ServiceException("无权限导出其他考生答卷");
        }
        // 校验考生答卷记录（已交卷才能导出）
        ExamPaperExaminee query = new ExamPaperExaminee();
        query.setPaperId(paperId);
        query.setUserId(userId.intValue());
        List<ExamPaperExamineeResponse> examinees = examPaperExamineeService.selectExamPaperExamineeList(query);
        if (examinees == null || examinees.isEmpty()) {
            throw new ServiceException("该考生暂无答卷记录");
        }
        ExamPaperExamineeResponse examinee = examinees.get(0);
        if (!"2".equals(examinee.getStatus())) {
            throw new ServiceException("该考生尚未交卷，暂无法导出答卷");
        }
        // 构建考生试卷（含本人作答与判分结果）
        ExamPaperReponseBody examPaper = selectExamPaperByIdAndUserId(paperId, userId);
        List<Integer> questionTypes = getQuestionTypes(paperId);
        Map<String, Object> allData = new HashMap<>();
        String examineeInfo = String.format("科室：%s姓名：%s考号：%s成绩：%s",
                formatExamineeInfo(examinee.getDeptName()),
                formatExamineeInfo(examinee.getNickName()),
                formatExamineeInfo(examinee.getUserName()),
                formatExamineeInfo(examinee.getTotalScore() == null ? "" : examinee.getTotalScore().toString()));
        allData.put("examineeInfo", examineeInfo);
        String dirPath = EightConfig.getProfile() + File.separator + "answer_" + System.currentTimeMillis();
        try {
            Path directory = Paths.get(dirPath);
            if (!Files.exists(directory)) {
                Files.createDirectories(directory);
            }
            String filePath = createWord(examPaper, questionTypes, examPaper.getPaperName(), true, true,
                    examinee.getUserName() + "_答卷", allData, dirPath);
            if (StringUtils.isEmpty(filePath) || !Files.exists(Paths.get(filePath))) {
                throw new ServiceException("答卷导出失败，请稍后重试");
            }
            File file = new File(filePath);
            FileUtil.downloadFile(filePath, file.getName(), response);
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            log.error("导出考生答卷失败：", e);
            throw new ServiceException("导出考生答卷失败");
        } finally {
            try {
                FileUtil.deleteAllFile(dirPath);
            } catch (Exception ignore) {
            }
        }
    }

    /**
     * 从数据库获取考试答卷信息
     * @param id
     * @param userId
     * @return
     */
    @Override
    public ExamPaperReponseBody selectExamPaperByIdAndUserId(Integer id, Long userId) {
        ExamPaper paper = examPaperMapper.selectExamPaperById(id);
        List<ExamineeAnswer> examineeAnswers = examPaperAnswerMapper.selectExamineeAnswersByUserId(id,userId);
        // 答卷明细页需要展示该考生的总得分
        ExamPaperExamineeResponse examineeRecord = examPaperExamineeMapper.selectExamPaperExamineeByPaperUser(id, userId);
        java.math.BigDecimal totalScore = examineeRecord != null ? examineeRecord.getTotalScore() : null;
        if(ComposeTypeEnum.Dynamics.getCode().equals(paper.getComposeType())){
            ExamPaperExaminee examPaperExaminee = new ExamPaperExaminee();
            examPaperExaminee.setPaperId(id);
            examPaperExaminee.setUserId(userId.intValue());
            List<ExamPaperExamineeResponse> list = examPaperExamineeService.selectExamPaperExamineeList(examPaperExaminee);
            ExamPaperReponseBody examPaper;
            if(list.size()==1){
                examPaper = selectDynamicsExamPaperFromDB(paper,list.get(0).getQuestionOrder(),"0");
                getExamineePaperFromDB(examPaper,examineeAnswers);
            }else {
                examPaper = selectDynamicsExamPaper(paper,"1");
            }
            examPaper.setTotalScore(totalScore);
            return examPaper;
        }else {
            ExamPaperReponseBody examPaper = selectConfigExamPaper(paper,"1");
            getExamineePaperFromDB(examPaper,examineeAnswers);
            examPaper.setTotalScore(totalScore);
            return examPaper;
        }
    }

    /**
     * 复制试卷
     * @param id
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void copyPaper(Integer id) {
        ExamPaper paper = examPaperMapper.selectExamPaperById(id);
        //默认未发布
        paper.setStatus("0");
        ComposeTypeEnum composeTypeEnum = ComposeTypeEnum.fromCode(paper.getComposeType());
        if(composeTypeEnum.equals(ComposeTypeEnum.Dynamics)){
            ExamPaperConfig config = new ExamPaperConfig();
            config.setPaperId(paper.getId());
            List<ExamPaperConfig> configs = examPaperConfigMapper.selectExamPaperConfigList(config);
            ExamPaperBody examPaperBody = new ExamPaperBody();
            BeanUtils.copyProperties(paper,examPaperBody);
            examPaperBody.setId(null);
            configs.stream().forEach(cg->{
                if(StringUtils.isNotBlank(cg.getLevels())){
                    cg.setLevelList(cg.getLevels().split(", "));
                }
                if(StringUtils.isNotBlank(cg.getSections())){
                    cg.setSectionList(cg.getSections().split(", "));
                }
            });
            examPaperBody.setConfigs(configs);
            createExamPaper(examPaperBody);
        }else {
            ExamPaperBody examPaperBody = new ExamPaperBody();
            BeanUtils.copyProperties(paper,examPaperBody);
            examPaperBody.setId(null);

            ExamPaperGroup query = new ExamPaperGroup();
            query.setPaperId(paper.getId());
            List<ExamPaperGroupBoby> groups = examPaperGroupMapper.selectExamPaperGroupBodyList(query);
            examPaperBody.setGroups(groups);
            createExamPaper(examPaperBody);
        }
    }

    /**
     * 从数据库读取考生动态组卷答题信息
     * @param questionOrder
     * @param type
     * @return
     */
    private ExamPaperReponseBody selectDynamicsExamPaperFromDB(ExamPaper paper,String questionOrder, String type) {
        ExamPaperConfig config = new ExamPaperConfig();
        config.setPaperId(paper.getId());
        ExamPaperBody examPaperBody = new ExamPaperBody();
        BeanUtils.copyProperties(paper,examPaperBody);
        List<ExamPaperConfig> configs = examPaperConfigMapper.selectExamPaperConfigList(config);
        examPaperBody.setConfigs(configs);
        ExamPaperReponseBody body = getQuestionsByQuestionOrder(examPaperBody,questionOrder,type);
        if(StringUtils.isNotBlank(paper.getGrades())) {
            Integer[] ids = Arrays.stream(paper.getGrades().split(",")).map(Integer::valueOf).toArray(Integer[]::new);
            List<UserInfo> users = examPaperMapper.selectExamUserList(ids);
            body.setGradeUsers(users);
        }
        return body;
    }

    private ExamPaperReponseBody getQuestionsByQuestionOrder(ExamPaperBody examPaperBody, String questionOrder, String type) {
        ExamPaperReponseBody body = new ExamPaperReponseBody();
        List<ExamPaperGroupReponse> groups = new ArrayList<>();
        List<QuestionOrder> questionOrders = JSONArray.parseArray(questionOrder,QuestionOrder.class);
        examPaperBody.getConfigs().stream().forEach(config->{
            String questionType = config.getQuestionType();
            if(StringUtils.isNotNull(config.getQuestionAmount())&&config.getQuestionAmount()>0){
                ExamPaperGroupReponse groupReponseBoby=new ExamPaperGroupReponse();
                groupReponseBoby.setGroupName(QuestionTypeEnum.fromCode(questionType).getName());
                groupReponseBoby.setDefaultScore(config.getDefaultScore());
                groupReponseBoby.setConfigId(config.getId());
                List<QuestionBase> questions = new ArrayList<>();
                for(int i=0;i<questionOrders.size();i++) {
                    if (groupReponseBoby.getGroupName().equals(questionOrders.get(i).getGroupName())) {
                        Integer[] ids =  questionOrders.get(i).getQuestions().stream().map(a->a.getVersionId()).toArray(Integer[]::new);
                        if(ids.length>0) {
                            List<QuestionVersion> vlist = questionVersionMapper.selectQuestionVersionListByIds(ids);
                            //IN 查询不保证顺序，需按 question_order 记录的考生实际题目顺序还原
                            Map<Integer,QuestionVersion> versionMap = vlist.stream().collect(Collectors.toMap(QuestionVersion::getId, v->v, (a,b)->a));
                            Arrays.stream(ids).map(versionMap::get).filter(Objects::nonNull).forEach(version -> {
                                QuestionBase questionBase = questionBaseService.selectQuestionBodyFromVersion(version.getBaseId(), config.getDefaultScore(), type, version, version.getId());
                                questions.add(questionBase);
                            });
                        }
                    }
                }
                groupReponseBoby.setQuestions(questions);
                groups.add(groupReponseBoby);
            }
        });
        BeanUtils.copyProperties(examPaperBody, body);
        body.setGroups(groups);
        return body;
    }

    /**
     * 获取B1、A3A4题型每小题分值
     * @return
     */
    private BigDecimal getSubQuestionScore(String subScores,BigDecimal score, Integer  questionCount,Integer index){
        String[] scores = getScores(subScores);
        if(scores.length==questionCount){
            return new BigDecimal(scores[index]);
        }
        return getSubQuestionScoreByDivide(score,questionCount,index);
    }

    /**
     * 获取B1、A3A4题型每小题分值，按照平均计算。
     * 前 n-1 个小题按两位小数四舍五入，最后一个小题取剩余值，
     * 保证各小题分值之和等于题目总分，避免 double 运算出现 9.899999 这类误差。
     */
    private BigDecimal getSubQuestionScoreByDivide(BigDecimal score, Integer questionCount, Integer index){
        if(StringUtils.isNull(score) || questionCount == null || questionCount <= 0){
            return BigDecimal.ZERO;
        }
        BigDecimal count = new BigDecimal(questionCount);
        BigDecimal per = score.divide(count, 2, RoundingMode.HALF_UP);
        if(index != null && index == questionCount - 1){
            return score.subtract(per.multiply(new BigDecimal(questionCount - 1)));
        }
        return per;
    }

    /**
     * 考试提交试题解析成ExamPaperAnswer结构
     * @param examineeId
     * @param questionType
     * @param question
     * @param paperAnswers
     * @param createTime
     */
    private BigDecimal buildExamineeAnswers(Integer examineeId,String questionType,JSONObject question,List<ExamPaperAnswerBody> paperAnswers,Date createTime,HashMap questionMap,ComposeTypeEnum composeTypeEnum,BigDecimal defaultScore){
        BigDecimal totalScore =  BigDecimal.ZERO;
        question.put(ExamConstants.MARK,1);
        if(SingleChoice.getCode().equals(questionType)||MultipleChoice.getCode().equals(questionType)||IMAGE.getCode().equals(questionType)) {
            QuestionChoiceBody submitBody = JSONObject.parseObject(question.toJSONString(), QuestionChoiceBody.class);
            String submitAnswer = "";
            for(QuestionOption option:submitBody.getOptions()){
                if(option.getAnswerFlag()) {
                    if(StringUtils.isBlank(submitAnswer)){
                        submitAnswer = option.getSeqCode();
                    }else {
                        submitAnswer = submitAnswer + "," + option.getSeqCode();
                    }
                }
            }
            QuestionBase questionBase = questionBaseService.selectQuestionBody(submitBody.getId(),null, AnswerShowTypeEnum.True.getCode(),submitBody.getVersionId(),submitBody.getPaperQuestionId());
            QuestionChoiceBody body = JSONObject.parseObject(JSONObject.toJSONString(questionBase), QuestionChoiceBody.class);
            String answer = "";
            for(QuestionOption option:body.getOptions()){
                if(option.getAnswerFlag()) {
                    if(StringUtils.isBlank(answer)){
                        answer = option.getSeqCode();
                    }else {
                        answer = answer + "," + option.getSeqCode();
                    }
                }
            }
            Integer correct = 0;
            if(submitAnswer.equals(answer)){
                correct = 1;
            }
            ExamPaperAnswerBody examPaperAnswer = initExamPaperAnswer(examineeId,submitBody.getPaperQuestionId(),submitBody.getVersionId(),1,submitAnswer,createTime,correct,questionType);
            BigDecimal examineeScore = BigDecimal.ZERO;
            if(correct==1){
                if(ComposeTypeEnum.Dynamics.equals(composeTypeEnum)) {
                    examineeScore = defaultScore;
                }else {
                    ExamPaperQuestionBody questionBody = (ExamPaperQuestionBody)questionMap.get(submitBody.getPaperQuestionId());
                    if (questionBody != null) {
                        examineeScore = questionBody.getScore();
                    }
                }
            }
            examPaperAnswer.setScore(examineeScore);
            paperAnswers.add(examPaperAnswer);
            question.put(ExamConstants.EXAMINEESCORE,examineeScore);
            question.put(ExamConstants.CORRECT,correct);
            question.put(ExamConstants.ANSWER,answer);
            question.put(ExamConstants.EXPLAIN,body.getExplain());
            totalScore = examineeScore;
        }else if(GapFilling.getCode().equals(questionType)||Explain.getCode().equals(questionType)||ShortAnswer.getCode().equals(questionType)||Analysis.getCode().equals(questionType)||Discuss.getCode().equals(questionType)) {
            QuestionAnswerBody submitBody = JSONObject.parseObject(question.toJSONString(), QuestionAnswerBody.class);
            QuestionBase questionBase = questionBaseService.selectQuestionBody(submitBody.getId(),null, AnswerShowTypeEnum.True.getCode(),submitBody.getVersionId(),submitBody.getPaperQuestionId());
            QuestionAnswerBody body = JSONObject.parseObject(JSONObject.toJSONString(questionBase), QuestionAnswerBody.class);
            List<String> submitAnswers= submitBody.getAnswers().stream().map(QuestionAnswer::getExamineeAnswer).collect(Collectors.toList());
            List<String> answers = body.getAnswers().stream().map(QuestionAnswer::getAnswer).collect(Collectors.toList());

            ExamPaperQuestionBody questionBody = (ExamPaperQuestionBody)questionMap.get(submitBody.getPaperQuestionId());
            int correctCount = 0;
            if(submitAnswers.size()==answers.size()) {
                for(int i=0;i<submitAnswers.size();i++){
                    Integer correct = 0;
                    //考生未作答的空提交时可能为空值，统一空串处理；空串不与任何答案（含空答案）判为正确
                    String submitAnswer = StringUtils.isBlank(submitAnswers.get(i)) ? "" : submitAnswers.get(i).trim();
                    String rightAnswer = StringUtils.isBlank(answers.get(i)) ? "" : answers.get(i).trim();
                    if(!submitAnswer.isEmpty() && submitAnswer.equals(rightAnswer)){
                        correct = 1;
                        correctCount++;
                    }
                    ExamPaperAnswerBody examPaperAnswer = initExamPaperAnswer(examineeId, submitBody.getPaperQuestionId(), submitBody.getVersionId(), (i+1), submitAnswer, createTime, correct, questionType);
                    BigDecimal examineeScore = BigDecimal.ZERO;
                    BigDecimal subScore;
                    if(ComposeTypeEnum.Dynamics.equals(composeTypeEnum)) {
                        subScore = getSubQuestionScoreByDivide(defaultScore,answers.size(),i);
                    }else {
                        subScore = getSubQuestionScore(questionBody.getSubScores(),questionBody.getScore(),answers.size(),i);
                    }
                    if(correct == 1){
                        examineeScore = subScore;
                        totalScore = totalScore.add(examineeScore);
                    }

                    setObjectiveQuestionSubScores(question.getJSONArray(ExamConstants.QUESTION_ANSWERS).getJSONObject(i),subScore,examineeScore,rightAnswer);
                    examPaperAnswer.setScore(examineeScore);
                    paperAnswers.add(examPaperAnswer);
                }
                question.put(ExamConstants.CORRECT,correctCount==submitAnswers.size()?1:0);
                //主观题自动阅卷
                question.put(ExamConstants.MARK,1);
            }else {
                AtomicInteger index = new AtomicInteger();
                submitBody.getAnswers().stream().forEach(answer -> {
                    ExamPaperAnswerBody examPaperAnswer = initExamPaperAnswer(examineeId, submitBody.getPaperQuestionId(), submitBody.getVersionId(), Integer.parseInt(answer.getSeqCode()), answer.getAnswer(), createTime, null, questionType);
                    BigDecimal subScore = getSubQuestionScore(questionBody.getSubScores(),questionBody.getScore(),answers.size(),index.getAndIncrement());
                    setObjectiveQuestionSubScores(question.getJSONArray(ExamConstants.QUESTION_ANSWERS).getJSONObject(index.intValue()),subScore,BigDecimal.ZERO,"");
                    examPaperAnswer.setScore(BigDecimal.ZERO);
                    paperAnswers.add(examPaperAnswer);
                });
                question.put(ExamConstants.CORRECT,"");
                question.put(ExamConstants.MARK,0);
            }
            question.put(ExamConstants.EXAMINEESCORE,totalScore);
            question.put(ExamConstants.EXPLAIN,body.getExplain());
        }else if(B1.getCode().equals(questionType)){
            QuestionB1Body submitBody= JSONObject.parseObject(question.toJSONString(), QuestionB1Body.class);
            QuestionBase questionBase = questionBaseService.selectQuestionBody(submitBody.getId(),null, AnswerShowTypeEnum.True.getCode(),submitBody.getVersionId(),submitBody.getPaperQuestionId());
            QuestionB1Body body = JSONObject.parseObject(JSONObject.toJSONString(questionBase), QuestionB1Body.class);
            List<String> submitAnswers= submitBody.getChoices().stream().map(B1Choice::getExamineeAnswer).collect(Collectors.toList());
            List<String> answers= body.getChoices().stream().map(B1Choice::getAnswer).collect(Collectors.toList());
            int correctCount = 0;
            ExamPaperQuestionBody questionBody = (ExamPaperQuestionBody)questionMap.get(submitBody.getPaperQuestionId());
            if(submitAnswers.size()==answers.size()) {
                for(int i=0;i<submitAnswers.size();i++) {
                    Integer correct = 0;
                    //考生未作答的小题提交时为null，统一空串处理避免空指针；答案按去空格大写比对，兼容小写录入
                    String submitAnswer = StringUtils.isBlank(submitAnswers.get(i)) ? "" : submitAnswers.get(i).trim().toUpperCase();
                    String rightAnswer = StringUtils.isBlank(answers.get(i)) ? "" : answers.get(i).trim().toUpperCase();
                    if(!submitAnswer.isEmpty() && submitAnswer.equals(rightAnswer)){
                        correct = 1;
                    }
                    ExamPaperAnswerBody examPaperAnswer = initExamPaperAnswer(examineeId, submitBody.getPaperQuestionId(), submitBody.getVersionId(), (i+1), submitAnswer, createTime, correct, questionType);
                    BigDecimal subScore;
                    if(ComposeTypeEnum.Dynamics.equals(composeTypeEnum)) {
                        subScore = getSubQuestionScoreByDivide(defaultScore,answers.size(),i);
                    }else {
                        subScore = getSubQuestionScore(questionBody.getSubScores(),questionBody.getScore(),answers.size(),i);
                    }
                    BigDecimal examineeScore = BigDecimal.ZERO;
                    if(correct==1){
                        examineeScore = subScore;
                        examPaperAnswer.setScore(examineeScore);
                        totalScore = totalScore.add(examineeScore);
                        correctCount++;
                    }
                    setB1QuestionSubScores(question.getJSONArray(ExamConstants.QUESTION_CHOICES).getJSONObject(i),body.getChoices().get(i),subScore,examineeScore);
                    examPaperAnswer.setScore(examineeScore);
                    paperAnswers.add(examPaperAnswer);
                }
            }
            question.put(ExamConstants.EXAMINEESCORE,totalScore);
            question.put(ExamConstants.CORRECT,correctCount==submitAnswers.size()?1:0);
        }else if(A3A4Single.getCode().equals(questionType)||A3A4Multiple.getCode().equals(questionType)) {
            QuestionA3A4Body submitBody = JSONObject.parseObject(question.toJSONString(), QuestionA3A4Body.class);
            QuestionBase questionBase = questionBaseService.selectQuestionBody(submitBody.getId(),null, AnswerShowTypeEnum.True.getCode(),submitBody.getVersionId(),submitBody.getPaperQuestionId());
            QuestionA3A4Body body = JSONObject.parseObject(JSONObject.toJSONString(questionBase), QuestionA3A4Body.class);
            List<List<QuestionOption>> submitAnswers= submitBody.getQuestions().stream().map(QuestionChoice::getOptions).collect(Collectors.toList());
            List<List<QuestionOption>>  answers= body.getQuestions().stream().map(QuestionChoice::getOptions).collect(Collectors.toList());
            int correctCount = 0;
            if(submitAnswers.size()==answers.size()) {
                for(int i=0;i<submitAnswers.size();i++) {
                    // 按选项字母排序后拼接，保证多选答案与选项顺序无关；空安全避免 answerFlag 为 null 时拆箱 NPE
                    String submitAnswer = collectAnswerSeqCodes(submitAnswers.get(i));
                    String answer = collectAnswerSeqCodes(answers.get(i));

                    Integer correct = 0;
                    if(submitAnswer.equals(answer)){
                        correct = 1;
                    }

                    ExamPaperAnswerBody examPaperAnswer = initExamPaperAnswer(examineeId, submitBody.getPaperQuestionId(), submitBody.getVersionId(), (i+1), submitAnswer, createTime, correct, questionType);
                    ExamPaperQuestionBody questionBody = (ExamPaperQuestionBody)questionMap.get(submitBody.getPaperQuestionId());
                    BigDecimal subScore;
                    if(ComposeTypeEnum.Dynamics.equals(composeTypeEnum)) {
                        subScore = getSubQuestionScoreByDivide(defaultScore,answers.size(),i);
                    }else {
                        subScore = getSubQuestionScore(questionBody.getSubScores(),questionBody.getScore(),answers.size(),i);
                    }
                    BigDecimal examineeScore = BigDecimal.ZERO;
                    if(correct==1){
                        examineeScore = subScore;
                        examPaperAnswer.setScore(examineeScore);
                        totalScore = totalScore.add(examineeScore);
                        correctCount++;
                    }
                    setA3A4QuestionSubScores(question.getJSONArray(ExamConstants.A3A4_QUESTIONS).getJSONObject(i),body.getQuestions().get(i),subScore,examineeScore,answer);
                    examPaperAnswer.setScore(examineeScore);
                    paperAnswers.add(examPaperAnswer);
                }
            }
            question.put(ExamConstants.EXAMINEESCORE,totalScore);
            question.put(ExamConstants.CORRECT,correctCount==submitAnswers.size()?1:0);
        }else if(TrueFalse.getCode().equals(questionType)){
            QuestionTFBody submitBody= JSONObject.parseObject(question.toJSONString(), QuestionTFBody.class);
            QuestionBase questionBase = questionBaseService.selectQuestionBody(submitBody.getId(),null, AnswerShowTypeEnum.True.getCode(),submitBody.getVersionId(),submitBody.getPaperQuestionId());
            QuestionTFBody body = JSONObject.parseObject(JSONObject.toJSONString(questionBase), QuestionTFBody.class);
            Integer correct = 0;
            // 未作答时 answerFlag 可能为空，统一空串比较，避免空指针导致整卷交卷失败
            String submitFlag = StringUtils.isBlank(submitBody.getAnswerFlag()) ? "" : submitBody.getAnswerFlag().trim();
            String rightFlag = StringUtils.isBlank(body.getAnswerFlag()) ? "" : body.getAnswerFlag().trim();
            if(!submitFlag.isEmpty() && submitFlag.equals(rightFlag)){
                correct = 1;
            }
            ExamPaperAnswerBody examPaperAnswer = initExamPaperAnswer(examineeId, submitBody.getPaperQuestionId(), submitBody.getVersionId(), 1, submitFlag, createTime, correct, questionType);
            BigDecimal examineeScore = BigDecimal.ZERO;
            if(correct==1){
                if(ComposeTypeEnum.Dynamics.equals(composeTypeEnum)) {
                    examineeScore = defaultScore;
                }else {
                    ExamPaperQuestionBody questionBody = (ExamPaperQuestionBody)questionMap.get(submitBody.getPaperQuestionId());
                    if (questionBody != null) {
                        examineeScore = questionBody.getScore();
                    }
                }
            }
            examPaperAnswer.setScore(examineeScore);
            paperAnswers.add(examPaperAnswer);
            question.put(ExamConstants.EXAMINEESCORE,examineeScore);
            question.put(ExamConstants.CORRECT,correct);
            question.put(ExamConstants.ANSWER,"1".equals(body.getAnswerFlag())?"是":"否");
            question.put(ExamConstants.EXPLAIN,body.getExplain());
            totalScore = examineeScore;
        }
        return totalScore;
    }

    /**
     * 收集考生/正确答案中被选中的选项字母，按字母升序拼接成逗号分隔串（如 "A,C"）。
     * 用于 A3/A4 小题判分：排序后比较可保证多选答案与选项顺序无关，
     * 并用 Boolean.TRUE.equals 做判空，避免 answerFlag 为 null 时拆箱 NPE。
     */
    private String collectAnswerSeqCodes(List<QuestionOption> options) {
        if (options == null) {
            return "";
        }
        return options.stream()
                .filter(o -> o != null && Boolean.TRUE.equals(o.getAnswerFlag()))
                .map(QuestionOption::getSeqCode)
                .filter(StringUtils::isNotBlank)
                .sorted()
                .collect(Collectors.joining(","));
    }

    /**
     * 从数据库读取考生答题信息
     * @param questionType
     * @param question
     * @param currentExamineeAnswers
     * @return
     */
    private BigDecimal buildExamineeAnswersFromDB(String questionType,QuestionBase question, List<ExamineeAnswer> currentExamineeAnswers){
        BigDecimal totalScore =  BigDecimal.ZERO;
        if(SingleChoice.getCode().equals(questionType)||MultipleChoice.getCode().equals(questionType)||IMAGE.getCode().equals(questionType)) {
            QuestionChoiceBody body = (QuestionChoiceBody)question;
            ExamineeAnswer currentAnswer = currentExamineeAnswers.stream().filter(a->a.getVersionId().equals(body.getVersionId())).findFirst().orElse(null);
            String submitAnswer = "";
            String answer = "";
            BigDecimal examieeScore = BigDecimal.ZERO;
            if(currentAnswer!=null){
                submitAnswer = currentAnswer.getAnswer();
                examieeScore = currentAnswer.getScore();
                body.setCorrect(currentAnswer.getCorrect());
            }
            for(QuestionOption option:body.getOptions()){
                if(option.getAnswerFlag()) {
                    if(StringUtils.isBlank(answer)){
                        answer = option.getSeqCode();
                    }else {
                        answer = answer + "," + option.getSeqCode();
                    }
                    option.setAnswerFlag(false);
                }
                //重新设置选项为考生答题结果
                if(submitAnswer.contains(option.getSeqCode())){
                    option.setAnswerFlag(true);
                }
            }
            body.setExamineeScore(examieeScore);
            body.setAnswer(answer);
            body.setIsExaminee(true);
        }else if(GapFilling.getCode().equals(questionType)||Explain.getCode().equals(questionType)||ShortAnswer.getCode().equals(questionType)||Analysis.getCode().equals(questionType)||Discuss.getCode().equals(questionType)) {
            QuestionAnswerBody body = (QuestionAnswerBody)question;
            List<ExamineeAnswer> currentAnswers = currentExamineeAnswers.stream().filter(a->a.getVersionId().equals(body.getVersionId())).collect(Collectors.toList());
            Integer correct = 1;
            for(ExamineeAnswer answer:currentAnswers){
                for(QuestionAnswer questionAnswer:body.getAnswers()){
                    if(answer.getSeqNo().equals(questionAnswer.getSeqCode())){
                        questionAnswer.setExamineeAnswer(answer.getAnswer());
                        questionAnswer.setExamineeScore(answer.getScore());
                        totalScore = totalScore.add(answer.getScore());
                        questionAnswer.setCorrect(answer.getCorrect());
                        BigDecimal subScore = getSubQuestionScore(body.getSubScores(),body.getScore(),body.getAnswers().size(),Integer.parseInt(answer.getSeqNo())-1);
                        questionAnswer.setScore(subScore);
                        if(answer.getCorrect()==0){
                            correct = 0;
                        }
                    }
                }
            }
            body.setCorrect(correct);
            body.setIsExaminee(true);
            body.setExamineeScore(totalScore);
        }else if(B1.getCode().equals(questionType)){
            QuestionB1Body body = (QuestionB1Body)question;
            List<ExamineeAnswer> currentAnswers = currentExamineeAnswers.stream().filter(a->a.getVersionId().equals(body.getVersionId())).collect(Collectors.toList());
            Integer correct = 1;
            if(body.getChoices().size()==currentAnswers.size()) {
                for (int i = 0; i < currentAnswers.size(); i++) {
                    ExamineeAnswer answer = currentAnswers.get(i);
                    B1Choice b1Choice = body.getChoices().get(i);
                    b1Choice.setExamineeAnswer(answer.getAnswer());
                    b1Choice.setExamineeScore(answer.getScore());
                    totalScore = totalScore.add(answer.getScore());
                    b1Choice.setCorrect(answer.getCorrect());
                    BigDecimal subScore = getSubQuestionScore(body.getSubScores(),body.getScore(),currentAnswers.size(),i);
                    b1Choice.setScore(subScore);
                    if(answer.getCorrect()==0){
                        correct = 0;
                    }
                }
            }
            body.setCorrect(correct);
            body.setIsExaminee(true);
            body.setExamineeScore(totalScore);
        }else if(A3A4Single.getCode().equals(questionType)||A3A4Multiple.getCode().equals(questionType)) {
            QuestionA3A4Body body = (QuestionA3A4Body)question;
            List<ExamineeAnswer> currentAnswers = currentExamineeAnswers.stream().filter(a->a.getVersionId().equals(body.getVersionId())).collect(Collectors.toList());
            List<List<QuestionOption>>  answers= body.getQuestions().stream().map(QuestionChoice::getOptions).collect(Collectors.toList());
            Integer correct = 1;
            if(currentAnswers.size()==answers.size()) {
                for(int i=0;i<currentAnswers.size();i++) {
                    String submitAnswer = currentAnswers.get(i).getAnswer();
                    String answer = "";
                    for(QuestionOption option:answers.get(i)){
                        if(option.getAnswerFlag()) {
                            if(StringUtils.isBlank(answer)){
                                answer = option.getSeqCode();
                            }else {
                                answer = answer + "," + option.getSeqCode();
                            }
                            option.setAnswerFlag(false);
                        }
                        //重新设置选项为考生答题结果
                        if(submitAnswer.contains(option.getSeqCode())){
                            option.setAnswerFlag(true);
                        }
                    }
                    body.getQuestions().get(i).setAnswer(answer);
                    body.getQuestions().get(i).setExamineeScore(currentAnswers.get(i).getScore());
                    totalScore = totalScore.add(currentAnswers.get(i).getScore());
                    body.getQuestions().get(i).setCorrect(currentAnswers.get(i).getCorrect());
                    BigDecimal subScore = getSubQuestionScore(body.getSubScores(),body.getScore(),answers.size(),i);
                    body.getQuestions().get(i).setScore(subScore);
                    if(currentAnswers.get(i).getCorrect()==0){
                        correct = 0;
                    }
                }
            }
            body.setCorrect(correct);
            body.setIsExaminee(true);
            body.setExamineeScore(totalScore);
        }else if(TrueFalse.getCode().equals(questionType)){
            QuestionTFBody body = (QuestionTFBody) question;
            ExamineeAnswer currentAnswer = currentExamineeAnswers.stream().filter(a->a.getVersionId().equals(body.getVersionId())).findFirst().orElse(null);
            Integer correct = 0;
            body.setAnswerFlag("");
            if(currentAnswer!=null){
                correct = currentAnswer.getCorrect();
                body.setAnswerFlag(currentAnswer.getAnswer());
                body.setExamineeScore(currentAnswer.getScore());
                totalScore = currentAnswer.getScore();
            }
            body.setAnswer("1".equals(body.getAnswerFlag())?ExamConstants.QUESTION_TRUE:ExamConstants.QUESTION_FALSE);
            body.setCorrect(correct);
            body.setIsExaminee(true);
            body.setExamineeScore(totalScore);
        }
        return totalScore;
    }

    /**
     * 获取子题分值
     * @param subScores
     * @return
     */
    private String[] getScores(String subScores) {
        if(StringUtils.isBlank(subScores)){
            // 未配置子题分值时返回空数组，避免 split 后得到 [""] 导致总分换算抛 NumberFormatException
            return new String[0];
        }
        return subScores.replace("[", "").replace("]", "").split(",");
    }

    /**
     * 设置B1子题信息
     * @param jsonChoice
     * @param choice
     * @param subScore
     * @param examineeScore
     */
    private void setB1QuestionSubScores(JSONObject jsonChoice, B1Choice choice, BigDecimal subScore, BigDecimal examineeScore) {
        if(StringUtils.isNotNull(jsonChoice)){
            jsonChoice.put(ExamConstants.QUESTION_SCORE,subScore);
            jsonChoice.put(ExamConstants.EXAMINEESCORE,examineeScore);
            jsonChoice.put(ExamConstants.CORRECT,subScore.compareTo(examineeScore)==0?1:0);
            jsonChoice.put(ExamConstants.ANSWER,choice.getAnswer());
            jsonChoice.put(ExamConstants.EXPLAIN,choice.getExplain());
        }
    }

    /**
     * 设置A3A4子题信息
     * @param jsonQuestionChoice
     * @param questionChoice
     * @param subScore
     * @param examineeScore
     */
    private void setA3A4QuestionSubScores(JSONObject jsonQuestionChoice, QuestionChoice questionChoice, BigDecimal subScore, BigDecimal examineeScore,String correctAnswer) {
        if(StringUtils.isNotNull(jsonQuestionChoice)){
            jsonQuestionChoice.put(ExamConstants.QUESTION_SCORE,subScore);
            jsonQuestionChoice.put(ExamConstants.EXAMINEESCORE,examineeScore);
            jsonQuestionChoice.put(ExamConstants.CORRECT,subScore.compareTo(examineeScore)==0?1:0);
            jsonQuestionChoice.put(ExamConstants.ANSWER,correctAnswer);
            jsonQuestionChoice.put(ExamConstants.EXPLAIN,questionChoice.getExplain());
        }
    }

    /**
     * 设置客观题子题分值
     * @param answer
     * @param subScore
     * @param examineeScore
     */
    private void setObjectiveQuestionSubScores(JSONObject answer, BigDecimal subScore, BigDecimal examineeScore,String correctAnswer) {
        if(StringUtils.isNotNull(answer)){
            answer.put(ExamConstants.QUESTION_SCORE,subScore);
            answer.put(ExamConstants.EXAMINEESCORE,examineeScore);
            answer.put(ExamConstants.ANSWER,correctAnswer);
        }
    }

    private ExamPaperAnswerBody initExamPaperAnswer(Integer examineeId,Integer paperQuestionId,Integer versionId,Integer seqNo,String answer,Date createTime,Integer correct,String questionType){
        ExamPaperAnswerBody examPaperAnswer = new ExamPaperAnswerBody();
        examPaperAnswer.setExamineeId(examineeId);
        examPaperAnswer.setPaperQuestionId(paperQuestionId);
        examPaperAnswer.setVersionId(versionId);
        examPaperAnswer.setSeqNo(seqNo);
        examPaperAnswer.setAnswer(answer);
        examPaperAnswer.setCreateTime(createTime);
        examPaperAnswer.setCorrect(correct);
        examPaperAnswer.setQuestionType(questionType);
        examPaperAnswer.setMark(QuestionUtil.checkQuestionType(questionType)?1:0);
        return examPaperAnswer;
    }

    /**
     * 查询考试试卷列表
     * 
     * @param examPaper 考试试卷
     * @return 考试试卷
     */
    @Override
    public List<ExamPaper> selectExamPaperList(ExamPaper examPaper)
    {
        return examPaperMapper.selectExamPaperList(examPaper);
    }

    /**
     * 修改考试试卷
     * 
     * @param examPaper 考试试卷
     * @return 结果
     */
    @Override
    public int updateExamPaper(ExamPaper examPaper)
    {
        // 审核状态只能通过审核接口变更，屏蔽通用编辑接口对审核字段的写入
        examPaper.setAuditStatus(null);
        examPaper.setAuditBy(null);
        examPaper.setAuditTime(null);
        examPaper.setAuditRemark(null);
        // 发布前校验：只有审题审核通过的试卷才允许发布
        if ("1".equals(examPaper.getStatus())) {
            ExamPaper dbPaper = examPaperMapper.selectExamPaperById(examPaper.getId());
            if (dbPaper == null) {
                throw new ServiceException("试卷不存在");
            }
            if (!"1".equals(dbPaper.getAuditStatus())) {
                throw new ServiceException("试卷未通过审题审核，不能发布");
            }
        }
        examPaper.setUpdateTime(DateUtils.getNowDate());
        return examPaperMapper.updateExamPaper(examPaper);
    }

    /**
     * 试卷审题审核：1通过 2驳回
     */
    @Override
    public int auditPaper(Integer id, String auditStatus, String auditRemark) {
        if (!"1".equals(auditStatus) && !"2".equals(auditStatus)) {
            throw new ServiceException("审核结果不合法");
        }
        if ("2".equals(auditStatus) && StringUtils.isEmpty(auditRemark)) {
            throw new ServiceException("驳回时必须填写审核意见");
        }
        ExamPaper paper = examPaperMapper.selectExamPaperById(id);
        if (paper == null) {
            throw new ServiceException("试卷不存在");
        }
        if (!"0".equals(paper.getStatus())) {
            throw new ServiceException("只有未发布的试卷才能审核");
        }
        ExamPaper update = new ExamPaper();
        update.setId(id);
        update.setAuditStatus(auditStatus);
        update.setAuditBy(SecurityUtils.getUsername());
        update.setAuditTime(DateUtils.getNowDate());
        // 通过时清空历史驳回意见
        update.setAuditRemark("1".equals(auditStatus) ? "" : auditRemark);
        return examPaperMapper.updateExamPaper(update);
    }

    /**
     * 批量删除考试试卷
     * 
     * @param ids 需要删除的考试试卷主键
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteExamPaperByIds(Integer[] ids)
    {
        for (Integer id : ids) {
            ExamPaperExaminee query = new ExamPaperExaminee();
            query.setPaperId(id);
            if (!examPaperExamineeMapper.selectExamPaperExamineeList(query).isEmpty()) {
                throw new ServiceException("试卷已有考生作答记录，不允许删除，请改为取消发布");
            }
            // 无作答记录时级联清理配置/分组/题目/部门关联，避免留下悬空脏数据
            examPaperConfigMapper.deleteExamPaperConfigByPaperId(id);
            examPaperGroupMapper.deleteExamPaperGroupByPaperId(id);
            examPaperQuestionMapper.deleteExamPaperQuestionByPaperId(id);
            examPaperMapper.deleteExamPaperDepts(id);
        }
        return examPaperMapper.deleteExamPaperByIds(ids);
    }

    /**
     * 删除考试试卷信息
     * 
     * @param id 考试试卷主键
     * @return 结果
     */
    @Override
    public int deleteExamPaperById(Integer id)
    {
        return examPaperMapper.deleteExamPaperById(id);
    }

    /**
     * 创建考试试卷
     *
     * @param examPaperBody 考试试卷
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor =  Exception.class)
    public void createExamPaper(ExamPaperBody examPaperBody) {
        // 组卷配置中的题型必须为字典启用状态，防止界面残留配置或绕过前端提交已停用题型
        if(examPaperBody.getConfigs()!=null){
            for(ExamPaperConfig config : examPaperBody.getConfigs()){
                if(config.getQuestionType()==null){
                    continue;
                }
                QuestionTypeEnum typeEnum = QuestionTypeEnum.fromCode(config.getQuestionType());
                if(typeEnum==null || !typeEnum.isEnabled()){
                    String name = typeEnum!=null ? typeEnum.getName() : config.getQuestionType();
                    throw new ServiceException("题型「"+name+"」已停用，不能用于组卷");
                }
            }
        }
        examPaperBody.setCreateTime(DateUtils.getNowDate());
        // 新试卷一律为未发布且待审核，发布只能走发布/审核流程，防止新建即上线
        examPaperBody.setStatus("0");
        examPaperBody.setAuditStatus("0");
        // 落库前计算试卷总分，避免列表与考生端显示为 0
        Long createPaperScore = calculatePaperScore(examPaperBody);
        examPaperBody.setPaperScore(createPaperScore == null ? 0L : createPaperScore);
        examPaperMapper.insertExamPaper(examPaperBody);
        savePaperDepts(examPaperBody.getId(),examPaperBody.getDepts(),0);
        editPaper(examPaperBody);
    }

    /**
     * 保存试卷考试机构
     * @param paperId 试卷id
     * @param strDepts
     * @param type 0 新增 1 修改
     */
    private void savePaperDepts(Integer paperId, String strDepts, int type) {
        if(type==1){
            examPaperMapper.deleteExamPaperDepts(paperId);
        }
        if (StringUtils.isBlank(strDepts)) {
            return;
        }
        List<ExamPaperDept> depts = new ArrayList<>();
        Arrays.stream(strDepts.split(","))
                .map(String::trim)
                .filter(StringUtils::isNotBlank)
                .forEach(deptId->{
                    try {
                        ExamPaperDept det = new ExamPaperDept();
                        det.setPaperId(paperId);
                        det.setDeptId(Integer.parseInt(deptId));
                        depts.add(det);
                    } catch (NumberFormatException e) {
                        log.warn("忽略非法的部门id：{}", deptId);
                    }
                });
        if(depts.size()>0) {
            examPaperMapper.insertExamPaperDepts(depts);
        }
    }

    /**
     * 修改考试试卷
     *
     * @param examPaperBody 考试试卷
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updatePaper(ExamPaperBody examPaperBody) {
        // 屏蔽前端对审核字段的越权写入，审核状态只能由审核接口或内容变更规则驱动
        examPaperBody.setAuditStatus(null);
        examPaperBody.setAuditBy(null);
        examPaperBody.setAuditTime(null);
        examPaperBody.setAuditRemark(null);
        ExamPaper dbPaper = examPaperMapper.selectExamPaperById(examPaperBody.getId());
        boolean contentEdit = examPaperBody.getGroups() != null || examPaperBody.getConfigs() != null;
        if (contentEdit) {
            // 内容编辑不得同时改动发布状态，发布/取消发布由专门的开关操作完成
            examPaperBody.setStatus(null);
            if (dbPaper != null && ("1".equals(dbPaper.getStatus()) || "2".equals(dbPaper.getStatus()))) {
                throw new ServiceException("试卷已发布，请先取消发布后再修改内容");
            }
        }
        examPaperBody.setUpdateTime(DateUtils.getNowDate());
        // 仅在能根据题目或题型配置计算时更新总分，避免仅改基础信息时把分值清空
        Long updatePaperScore = calculatePaperScore(examPaperBody);
        if (updatePaperScore != null) {
            examPaperBody.setPaperScore(updatePaperScore);
        }
        examPaperMapper.updateExamPaper(examPaperBody);
        // 未发布试卷的题目内容变更后，原审核结论失效，需重新送审
        if (dbPaper != null && "0".equals(dbPaper.getStatus()) && !"0".equals(dbPaper.getAuditStatus())) {
            ExamPaper reaudit = new ExamPaper();
            reaudit.setId(examPaperBody.getId());
            reaudit.setAuditStatus("0");
            examPaperMapper.updateExamPaper(reaudit);
        }
        examPaperConfigMapper.deleteExamPaperConfigByPaperId(examPaperBody.getId());
        examPaperGroupMapper.deleteExamPaperGroupByPaperId(examPaperBody.getId());
        examPaperQuestionMapper.deleteExamPaperQuestionByPaperId(examPaperBody.getId());
        savePaperDepts(examPaperBody.getId(),examPaperBody.getDepts(),1);
        editPaper(examPaperBody);
    }

    /**
     * 编辑试卷配置、分组、题目信息
     *
     * @param examPaperBody
     */
    private void editPaper(ExamPaperBody examPaperBody){
        if(ComposeTypeEnum.Dynamics.getCode().equals(examPaperBody.getComposeType())){
            if(examPaperBody.getConfigs() == null){
                return;
            }
            for(ExamPaperConfig examPaperConfig:examPaperBody.getConfigs()) {
                examPaperConfig.setPaperId(examPaperBody.getId());
                if(StringUtils.isNotNull(examPaperConfig.getSectionList())) {
                    String sections = Arrays.toString(examPaperConfig.getSectionList());
                    sections = sections.length() > 0 ? sections.replace("[", "").replace("]", "") : "";
                    examPaperConfig.setSections(sections);
                }
                if(StringUtils.isNotNull(examPaperConfig.getLevelList())) {
                    String levels = Arrays.toString(examPaperConfig.getLevelList());
                    levels = levels.length() > 0 ? levels.replace("[", "").replace("]", "") : "";
                    examPaperConfig.setLevels(levels);
                }
                examPaperConfigMapper.insertExamPaperConfig(examPaperConfig);
                //校验是否可正常分配
                getQuestions(examPaperBody, AnswerShowTypeEnum.False.getCode());
            }
        }else {
            if(examPaperBody.getGroups() == null){
                return;
            }
            for(ExamPaperGroupBoby examPaperGroupBoby:examPaperBody.getGroups()) {
                examPaperGroupBoby.setPaperId(examPaperBody.getId());
                examPaperGroupMapper.insertExamPaperGroup(examPaperGroupBoby);
                if(examPaperGroupBoby.getQuestions() == null || examPaperGroupBoby.getQuestions().isEmpty()){
                    //空题目列表直接拼SQL会生成“insert ... values”非法语句，跳过该分组
                    continue;
                }
                examPaperGroupBoby.getQuestions().stream().forEach(q->{
                    q.setPaperId(examPaperBody.getId());
                    q.setGroupId(examPaperGroupBoby.getId());
                    if(q.getQuestionCount()==null||q.getQuestionCount()==0){
                        q.setQuestionCount(1);
                    }
                });
                examPaperQuestionMapper.insertExamPaperQuestions(examPaperGroupBoby.getQuestions());
            }
        }
    }

    /**
     * 计算试卷总分：优先按各题实际分值累加（题目无分值时回退分组默认分值）；
     * 无题目明细时按题型配置“题数 × 分值”汇总（动态组卷、或未生成题目的抽题组卷）。
     * 无法计算时返回 null，调用方不应覆盖原分值（如列表弹窗仅改名称的更新场景）。
     *
     * @param examPaperBody 考试试卷
     * @return 试卷总分，无法计算时返回 null
     */
    private Long calculatePaperScore(ExamPaperBody examPaperBody) {
        BigDecimal total = BigDecimal.ZERO;
        boolean computable = false;
        if (examPaperBody.getGroups() != null) {
            for (ExamPaperGroupBoby group : examPaperBody.getGroups()) {
                if (group.getQuestions() == null) {
                    continue;
                }
                for (ExamPaperQuestionBody question : group.getQuestions()) {
                    BigDecimal score = question.getScore() != null ? question.getScore() : group.getDefaultScore();
                    if (score != null) {
                        total = total.add(score);
                        computable = true;
                    }
                }
            }
        }
        if (!computable && examPaperBody.getConfigs() != null) {
            for (ExamPaperConfig config : examPaperBody.getConfigs()) {
                BigDecimal amount = config.getQuestionAmount() == null ? BigDecimal.ZERO : BigDecimal.valueOf(config.getQuestionAmount());
                BigDecimal defaultScore = config.getDefaultScore() == null ? BigDecimal.ZERO : config.getDefaultScore();
                if (amount.signum() > 0) {
                    total = total.add(amount.multiply(defaultScore));
                    computable = true;
                }
            }
        }
        return computable ? total.setScale(0, RoundingMode.HALF_UP).longValue() : null;
    }

    /**
     * 切屏上报：累加切屏次数，超限时标记强制收卷
     */
    @Override
    public Map<String, Object> reportSwitch(Integer paperId, Long userId, Integer duration) {
        Map<String, Object> data = new HashMap<>();
        ExamPaper paper = examPaperMapper.selectExamPaperById(paperId);
        int switchLimit = (paper != null && paper.getSwitchLimit() != null) ? paper.getSwitchLimit() : 0;
        // 单次切屏时长防御上限：避免页面长期挂起导致时长失真，封顶 30 分钟
        int safeDuration = duration == null ? 0 : Math.max(0, Math.min(duration, 1800));
        examPaperExamineeMapper.incrementSwitchCount(paperId, userId, safeDuration);
        ExamPaperExamineeResponse ex = examPaperExamineeMapper.selectExamPaperExamineeByPaperUser(paperId, userId);
        int switchCount = (ex != null && ex.getSwitchCount() != null) ? ex.getSwitchCount() : 0;
        int switchDuration = (ex != null && ex.getSwitchDuration() != null) ? ex.getSwitchDuration() : 0;
        boolean exceeded = switchLimit > 0 && switchCount >= switchLimit;
        if (exceeded) {
            // 超限即刻收卷：由服务端强制交卷，避免仅写标志被绕过（考生不调接口即不计次/不触发收卷）
            try {
                forceSubmitPaper(paperId, userId);
            } catch (Exception e) {
                log.error("切屏超限自动收卷失败 paperId={} userId={}", paperId, userId, e);
            }
            ExamPaperExamineeResponse after = examPaperExamineeMapper.selectExamPaperExamineeByPaperUser(paperId, userId);
            if (after != null && !"1".equals(after.getForceSubmit())) {
                ExamPaperExaminee upd = new ExamPaperExaminee();
                upd.setId(after.getId());
                upd.setForceSubmit("1");
                examPaperExamineeMapper.updateExamPaperExaminee(upd);
            }
        }
        data.put("switchCount", switchCount);
        data.put("switchDuration", switchDuration);
        data.put("thisDuration", safeDuration);
        data.put("switchLimit", switchLimit);
        data.put("exceeded", exceeded);
        return data;
    }

    /**
     * 强制收卷：替未交卷考生提交并触发异步阅卷
     */
    @Override
    public void forceSubmitPaper(Integer paperId, Long userId) {
        ExamPaperExamineeResponse ex = examPaperExamineeMapper.selectExamPaperExamineeByPaperUser(paperId, userId);
        if (ex == null) {
            return;
        }
        // 仅对“作答中”的答卷强制收卷；已交卷/已判分的答卷不得被覆盖，避免真实成绩被清零
        if (!"0".equals(ex.getStatus())) {
            return;
        }
        String tempKey = String.format("%s:%s:%s", ExamConstants.TEMP_EXAM, paperId, userId);
        JSONObject paper = redisCache.getCacheObject(tempKey);
        if (paper == null) {
            // 无暂存数据：以空答卷交卷，走统一交卷判分链路，客观题按空答判 0 分
            paper = new JSONObject();
            paper.put(ExamConstants.PAPER_GROUPS, new JSONArray());
        }
        doSubmitPaper(paperId, userId, paper);
        ExamPaperExamineeResponse after = examPaperExamineeMapper.selectExamPaperExamineeByPaperUser(paperId, userId);
        if (after != null) {
            ExamPaperExaminee upd = new ExamPaperExaminee();
            upd.setId(after.getId());
            upd.setForceSubmit("1");
            examPaperExamineeMapper.updateExamPaperExaminee(upd);
        }
    }

    /**
     * 退回重答：清空答卷与成绩，重置为未交卷
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void rollbackPaper(Integer paperId, Long userId) {
        ExamPaperExamineeResponse ex = examPaperExamineeMapper.selectExamPaperExamineeByPaperUser(paperId, userId);
        if (ex == null) {
            return;
        }
        // 仅已交卷(1)/已判分(2)的答卷可退回重答，作答题(0)无需退回
        if (!"1".equals(ex.getStatus()) && !"2".equals(ex.getStatus())) {
            throw new ServiceException("该考生尚未交卷，无需退回重答");
        }
        examPaperAnswerMapper.deleteExamPaperAnswerByExamineeId(ex.getId());
        // 进入时间用应用侧时钟写入，和"进入考试"创建记录时保持同一时钟来源，避免数据库时区差异导致计时错位
        examPaperExamineeMapper.rollbackExaminee(ex.getId(), DateUtils.getNowDate());
        // 清除Redis暂存
        redisCache.deleteObject(String.format("%s:%s:%s", ExamConstants.TEMP_EXAM, paperId, userId));
        redisCache.deleteObject(String.format("%s:%s:%s", ExamConstants.TEMP_MARK, paperId, userId));
    }

    /**
     * 任务试卷计时：结束时间 = 答卷进入时间 + 考试时长，并给出服务端计算的剩余秒数。
     * 前端按剩余秒数倒计时，不再用本机时钟与绝对时间比较，避免客户端时间偏差造成"一进入就提示考试已结束"。
     * 只要进入过考试页面（已生成答卷记录）即视为参加考试，超时后由定时任务强制收卷。
     *
     * @return 含 endTime/remainSeconds 的对象；试卷时长无效或无答卷记录时返回 null
     */
    @Override
    public JSONObject resolveTaskPaperTimer(Integer paperId, Long userId, Integer duration) {
        if (duration == null || duration <= 0) {
            return null;
        }
        ExamPaperExamineeResponse examinee = examPaperExamineeMapper.selectExamPaperExamineeByPaperUser(paperId, userId);
        if (examinee == null || examinee.getCreateTime() == null) {
            return null;
        }
        long endMs = examinee.getCreateTime().getTime() + duration * 60 * 1000L;
        JSONObject timer = new JSONObject();
        timer.put("endTime", DateUtils.parseDateToStr("yyyy-MM-dd HH:mm:ss", new Date(endMs)));
        timer.put("remainSeconds", Math.max(0L, (endMs - System.currentTimeMillis()) / 1000));
        return timer;
    }

    /**
     * 定时自动收卷：批量强制收卷已过结束时间但仍未交卷的答卷，每分钟执行一次
     */
    @Scheduled(cron = "0 * * * * ?")
    public void batchForceSubmitTimeout() {
        // 多实例部署时防止重复收卷：仅抢到锁的实例执行
        String lockKey = "lock:exam:autoSubmit";
        Boolean locked = redisCache.redisTemplate.opsForValue().setIfAbsent(lockKey, "1", 55, TimeUnit.SECONDS);
        if (locked == null || !locked) {
            return;
        }
        try {
            List<ExamPaperExamineeResponse> timeoutList = examPaperExamineeMapper.selectTimeoutExaminees(DateUtils.getNowDate());
            if (timeoutList == null || timeoutList.isEmpty()) {
                return;
            }
            log.info("[定时收卷] 扫描到 {} 条超时未交卷答卷，开始批量收卷", timeoutList.size());
            int success = 0;
            int fail = 0;
            for (ExamPaperExamineeResponse ex : timeoutList) {
                try {
                    forceSubmitPaper(ex.getPaperId(), ex.getUserId().longValue());
                    success++;
                    log.info("[定时收卷] paper={}({}) user={} 收卷成功", ex.getPaperId(), ex.getPaperName(), ex.getUserId());
                } catch (Exception e) {
                    fail++;
                    log.error("[定时收卷] paper={} user={} 收卷失败: {}", ex.getPaperId(), ex.getUserId(), e.getMessage(), e);
                }
            }
            log.info("[定时收卷] 本次收卷完成：成功 {} 条，失败 {} 条", success, fail);
        } finally {
            redisCache.deleteObject(lockKey);
        }
    }
}
