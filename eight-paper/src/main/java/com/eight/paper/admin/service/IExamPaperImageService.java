package com.eight.paper.admin.service;

import java.util.List;
import com.eight.paper.admin.domain.ExamPaperImage;

/**
 * 考生镜像采集明细Service接口
 * 
 * @author eight
 * @date 2024-05-04
 */
public interface IExamPaperImageService 
{
    /**
     * 查询考生镜像采集明细
     * 
     * @param id 考生镜像采集明细主键
     * @return 考生镜像采集明细
     */
    public ExamPaperImage selectExamPaperImageById(Integer id);

    /**
     * 查询考生镜像采集明细列表
     * 
     * @param examPaperImage 考生镜像采集明细
     * @return 考生镜像采集明细集合
     */
    public List<ExamPaperImage> selectExamPaperImageList(ExamPaperImage examPaperImage);

    /**
     * 新增考生镜像采集明细
     * 
     * @param examPaperImage 考生镜像采集明细
     * @return 结果
     */
    public int insertExamPaperImage(ExamPaperImage examPaperImage);

    /**
     * 修改考生镜像采集明细
     * 
     * @param examPaperImage 考生镜像采集明细
     * @return 结果
     */
    public int updateExamPaperImage(ExamPaperImage examPaperImage);

    /**
     * 批量删除考生镜像采集明细
     * 
     * @param ids 需要删除的考生镜像采集明细主键集合
     * @return 结果
     */
    public int deleteExamPaperImageByIds(Integer[] ids);

    /**
     * 删除考生镜像采集明细信息
     * 
     * @param id 考生镜像采集明细主键
     * @return 结果
     */
    public int deleteExamPaperImageById(Integer id);
}
