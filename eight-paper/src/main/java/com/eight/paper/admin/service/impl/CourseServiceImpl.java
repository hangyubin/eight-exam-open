package com.eight.paper.admin.service.impl;

import java.util.List;
import com.eight.common.utils.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.eight.paper.admin.mapper.CourseMapper;
import com.eight.paper.admin.domain.Course;
import com.eight.paper.admin.service.ICourseService;

/**
 * 在线学习课程Service业务层处理
 *
 * @author 爱考线上考试系统
 */
@Service
public class CourseServiceImpl implements ICourseService
{
    @Autowired
    private CourseMapper courseMapper;

    @Override
    public Course selectCourseById(Long courseId)
    {
        return courseMapper.selectCourseById(courseId);
    }

    @Override
    public List<Course> selectCourseList(Course course)
    {
        return courseMapper.selectCourseList(course);
    }

    @Override
    public int insertCourse(Course course)
    {
        course.setCreateTime(DateUtils.getNowDate());
        return courseMapper.insertCourse(course);
    }

    @Override
    public int updateCourse(Course course)
    {
        course.setUpdateTime(DateUtils.getNowDate());
        return courseMapper.updateCourse(course);
    }

    @Override
    public int deleteCourseByIds(String[] courseIds)
    {
        return courseMapper.deleteCourseByIds(courseIds);
    }

    @Override
    public int deleteCourseById(Long courseId)
    {
        return courseMapper.deleteCourseById(courseId);
    }
}
