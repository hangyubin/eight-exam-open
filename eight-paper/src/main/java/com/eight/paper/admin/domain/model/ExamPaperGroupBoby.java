package com.eight.paper.admin.domain.model;

import com.eight.paper.admin.domain.ExamPaperGroup;
import lombok.Data;

import java.util.List;

/**
 * 考试试题分组对象 exam_paper_group
 * 
 * @author eight
 * @date 2023-10-31
 */
@Data
public class ExamPaperGroupBoby extends ExamPaperGroup
{
    List<ExamPaperQuestionBody> questions;
}
