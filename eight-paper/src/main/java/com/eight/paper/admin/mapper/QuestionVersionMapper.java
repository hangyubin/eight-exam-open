package com.eight.paper.admin.mapper;

import com.eight.paper.admin.domain.QuestionBase;
import com.eight.paper.admin.domain.QuestionVersion;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 试题版本信息Mapper接口
 * 
 * @author 爱考线上考试系统
 * @date 2023-10-07
 */
public interface QuestionVersionMapper 
{
    /**
     * 查询试题版本信息
     * 
     * @param id 试题版本信息主键
     * @return 试题版本信息
     */
    public QuestionVersion selectQuestionVersionById(Integer id);

    /**
     * 查询试题版本信息列表
     * 
     * @param questionVersion 试题版本信息
     * @return 试题版本信息集合
     */
    public List<QuestionVersion> selectQuestionVersionList(QuestionVersion questionVersion);

    /**
     * 查询试题版本信息列表
     *
     * @param ids
     * @return 试题版本信息集合
     */
    public List<QuestionVersion> selectQuestionVersionListByIds(@Param("ids") Integer[] ids);

    /**
     * 新增试题版本信息
     * 
     * @param questionVersion 试题版本信息
     * @return 结果
     */
    public int insertQuestionVersion(QuestionVersion questionVersion);


}
