package com.eight.paper.admin.mapper;

import com.eight.paper.admin.domain.ExamPaperConfig;

import java.util.List;

/**
 * 考试组卷配置Mapper接口
 * 
 * @author eight
 * @date 2023-10-31
 */
public interface ExamPaperConfigMapper 
{
    /**
     * 查询考试组卷配置列表
     * 
     * @param examPaperConfig 考试组卷配置
     * @return 考试组卷配置集合
     */
    public List<ExamPaperConfig> selectExamPaperConfigList(ExamPaperConfig examPaperConfig);

    /**
     * 新增考试组卷配置
     * 
     * @param examPaperConfig 考试组卷配置
     * @return 结果
     */
    public int insertExamPaperConfig(ExamPaperConfig examPaperConfig);

    /**
     * 删除试卷配置信息
     * @param id
     */
    void deleteExamPaperConfigByPaperId(Integer id);

}
