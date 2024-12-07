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
}
