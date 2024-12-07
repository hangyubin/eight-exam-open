package com.eight.paper.admin.mapper;

import com.eight.paper.admin.domain.ExamPaperExaminee;
import com.eight.paper.admin.domain.model.ExamPaperExamineeResponse;
import com.eight.paper.admin.domain.model.ExamineeMarkQueue;
import org.apache.ibatis.annotations.Param;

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
     * 获取试卷的题型
     * @param id
     * @return
     */
    List<Integer> selectExamineeQuestionTypes(Integer id);

    /**
     * 获取已答卷考生列表
     * @param paperId
     * @return
     */
    List<ExamineeMarkQueue> selectExamPaperExamineeMarkQueue(Integer paperId);
}
