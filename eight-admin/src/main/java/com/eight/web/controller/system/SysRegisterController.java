package com.eight.web.controller.system;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import com.eight.common.core.controller.BaseController;
import com.eight.common.core.domain.AjaxResult;
import com.eight.common.core.domain.entity.SysDept;
import com.eight.common.core.domain.model.RegisterBody;
import com.eight.common.utils.StringUtils;
import com.eight.framework.web.service.SysRegisterService;
import com.eight.system.mapper.SysDeptMapper;
import com.eight.system.service.ISysConfigService;
import com.eight.system.service.ISysDeptService;

/**
 * 注册验证
 *
 * @author eight
 */
@RestController
public class SysRegisterController extends BaseController
{
    @Autowired
    private SysRegisterService registerService;

    @Autowired
    private ISysConfigService configService;

    @Autowired
    private SysDeptMapper deptMapper;

    @Autowired
    private ISysDeptService deptService;

    @PostMapping("/register")
    public AjaxResult register(@RequestBody RegisterBody user)
    {
        if (!("true".equals(configService.selectConfigByKey("sys.account.registerUser"))))
        {
            return error("当前系统没有开启注册功能！");
        }
        String msg = registerService.register(user);
        return StringUtils.isEmpty(msg) ? success() : error(msg);
    }

    /**
     * 注册页可选部门树（匿名访问，SecurityConfig 放行 /register/**）。
     * 数据来自部门管理：仅启用且未删除的部门，顶级机构(parent_id=0)不作为可选对象
     */
    @GetMapping("/register/depts")
    public AjaxResult depts()
    {
        SysDept query = new SysDept();
        query.setStatus("0");
        List<SysDept> depts = deptMapper.selectDeptList(query);
        depts.removeIf(d -> d.getParentId() == null || d.getParentId() == 0L);
        return AjaxResult.success(deptService.buildDeptTreeSelect(depts));
    }
}
