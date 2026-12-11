package com.eight.paper.admin.controller;

import com.eight.common.core.controller.BaseController;
import com.eight.common.core.domain.AjaxResult;
import com.eight.paper.admin.mapper.ExamNoticeMapper;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.List;

/**
 * 考生端公告：所有登录用户可读生效中的公告
 * scene=login 登录后弹窗（通知/公告）；scene=exam 进入正式考试前强制阅读（考场纪律）
 *
 * @author eight
 */
@Api(value = "考生公告", tags = "考生公告")
@RestController
@RequestMapping("/paper/notice")
public class ExamNoticeController extends BaseController
{
    @Autowired
    private ExamNoticeMapper examNoticeMapper;

    @ApiOperation(value = "查询生效公告（scene=login 登录弹窗；scene=exam 考前必读）")
    @GetMapping("/active")
    public AjaxResult active(@RequestParam("scene") String scene)
    {
        List<String> types = "exam".equals(scene) ? Arrays.asList("3") : Arrays.asList("1", "2");
        return AjaxResult.success(examNoticeMapper.selectActiveNotices(types));
    }
}
