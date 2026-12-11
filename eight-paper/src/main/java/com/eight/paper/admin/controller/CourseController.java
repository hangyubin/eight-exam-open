package com.eight.paper.admin.controller;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.eight.common.annotation.Log;
import com.eight.common.core.controller.BaseController;
import com.eight.common.core.domain.AjaxResult;
import com.eight.common.core.page.TableDataInfo;
import com.eight.common.enums.BusinessType;
import com.eight.common.utils.SecurityUtils;
import com.eight.paper.admin.domain.Course;
import com.eight.paper.admin.service.ICourseService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;

/**
 * 在线学习课程Controller
 *
 * @author 爱考线上考试系统
 */
@Api(value = "在线学习课程", tags = "在线学习课程")
@RestController
@RequestMapping("/learn/course")
public class CourseController extends BaseController
{
    @Autowired
    private ICourseService courseService;

    // ==================== 管理端接口（带权限） ====================

    /**
     * 查询课程列表（管理端）
     */
    @ApiOperation(value = "查询课程列表")
    @PreAuthorize("@ss.hasPermi('learn:course:list')")
    @GetMapping("/list")
    public TableDataInfo list(Course course)
    {
        startPage();
        List<Course> list = courseService.selectCourseList(course);
        return getDataTable(list);
    }

    /**
     * 获取课程详细信息（管理端）
     */
    @ApiOperation(value = "获取课程详细信息")
    @PreAuthorize("@ss.hasPermi('learn:course:query')")
    @GetMapping(value = "/{courseId}")
    public AjaxResult getInfo(@PathVariable("courseId") Long courseId)
    {
        return success(courseService.selectCourseById(courseId));
    }

    /**
     * 新增课程
     */
    @ApiOperation(value = "新增课程")
    @PreAuthorize("@ss.hasPermi('learn:course:add')")
    @Log(title = "在线学习课程", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody Course course)
    {
        course.setCreateBy(SecurityUtils.getUsername());
        return toAjax(courseService.insertCourse(course));
    }

    /**
     * 修改课程
     */
    @ApiOperation(value = "修改课程")
    @PreAuthorize("@ss.hasPermi('learn:course:edit')")
    @Log(title = "在线学习课程", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody Course course)
    {
        course.setUpdateBy(SecurityUtils.getUsername());
        return toAjax(courseService.updateCourse(course));
    }

    /**
     * 删除课程
     */
    @ApiOperation(value = "删除课程")
    @PreAuthorize("@ss.hasPermi('learn:course:remove')")
    @Log(title = "在线学习课程", businessType = BusinessType.DELETE)
    @DeleteMapping("/{courseIds}")
    public AjaxResult remove(@PathVariable String[] courseIds)
    {
        return toAjax(courseService.deleteCourseByIds(courseIds));
    }

    // ==================== 考生端接口（免鉴权，登录即可用） ====================

    /**
     * 查询已发布课程列表（考生端）
     */
    @ApiOperation(value = "查询已发布课程列表")
    @GetMapping("/publicList")
    public AjaxResult publicList(Course course)
    {
        course.setStatus("0");
        List<Course> list = courseService.selectCourseList(course);
        return success(list);
    }

    /**
     * 获取课程详情（考生端，仅允许查看已发布课程）
     */
    @ApiOperation(value = "获取课程详情")
    @GetMapping("/public/{courseId}")
    public AjaxResult publicInfo(@PathVariable("courseId") Long courseId)
    {
        Course course = courseService.selectCourseById(courseId);
        if (course == null || !"0".equals(course.getStatus()))
        {
            return error("课程不存在或已下架");
        }
        return success(course);
    }
}
