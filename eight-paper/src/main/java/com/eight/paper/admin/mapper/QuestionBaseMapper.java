package com.eight.paper.admin.mapper;

import com.eight.paper.admin.domain.QuestionBase;
import com.eight.paper.admin.domain.model.QuestionListBody;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 试题管理Mapper接口
 * 
 * @author 爱考线上考试系统
 * @date 2023-10-04
 */
public interface QuestionBaseMapper 
{
    /**
     * 查询试题
     * 
     * @param id 试题管理主键
     * @return 试题管理
     */
    public QuestionBase selectQuestionBaseById(Integer id);

    /**
     * 查询试题列表
     * 
     * @param questionBase 试题管理
     * @return 试题管理集合
     */
    public List<QuestionListBody> selectQuestionBaseList(QuestionListBody questionBase);

    /**
     * 根据试题ID查询试题列表
     *
     * @param ids 试题管理
     * @return 试题管理集合
     */
    public List<QuestionBase> selectQuestionBaseListByIds(@Param("ids") Integer[] ids);

    /**
     * 新增试题管理
     * 
     * @param questionBase 试题管理
     * @return 结果
     */
    public int insertQuestionBase(QuestionBase questionBase);

    /**
     * 修改试题管理
     * 
     * @param questionBase 试题管理
     * @return 结果
     */
    public int updateQuestionBase(QuestionBase questionBase);

    /**
     * 删除试题管理
     * 
     * @param id 试题管理主键
     * @return 结果
     */
    public int deleteQuestionBaseById(Integer id);

    /**
     * 批量删除试题管理
     * 
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteQuestionBaseByIds(Integer[] ids);

    /**
     * 随机获取固定数量的试题，用于抽题组卷、动态组卷
     * @param questionType
     * @param questionAmount
     * @param sectionList
     * @param levelList
     * @return
     */
    List<QuestionBase> selectQuestionBaseListRandom(@Param("questionType") String questionType, @Param("questionAmount") Integer questionAmount, @Param("sectionList") String[] sectionList, @Param("levelList") String[] levelList);
}
