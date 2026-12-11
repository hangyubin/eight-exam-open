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
     * 一键清除指定题库章节（含子章节）下的全部试题（逻辑删除）
     *
     * @param sectionId 题库章节节点id
     * @return 清除条数
     */
    public int clearQuestionsBySectionId(Integer sectionId);

    /**
     * 一键清空整个题库（所有章节的试题，逻辑删除）
     *
     * @return 清除条数
     */
    public int clearAllQuestions();

    /**
     * 统计指定题库章节（含子章节）下未删除的试题数量
     *
     * @param sectionId 题库章节节点id
     * @return 试题数量
     */
    public int countQuestionsBySectionId(Integer sectionId);

    /**
     * 统计整个题库未删除的试题数量
     *
     * @return 试题数量
     */
    public int countAllQuestions();

    /**
     * 随机获取固定数量的试题，用于抽题组卷、动态组卷
     * @param questionType
     * @param questionAmount
     * @param sectionList
     * @param levelList
     * @return
     */
    List<QuestionBase> selectQuestionBaseListRandom(@Param("questionType") String questionType, @Param("questionAmount") Integer questionAmount, @Param("sectionList") String[] sectionList, @Param("levelList") String[] levelList);

    /**
     * 统计指定条件下可用试题数量（与 selectQuestionBaseListRandom 同条件，不分页不随机）
     * @param questionType
     * @param sectionList
     * @param levelList
     * @return
     */
    int countQuestionBaseListRandom(@Param("questionType") String questionType, @Param("sectionList") String[] sectionList, @Param("levelList") String[] levelList);
}
