package com.eight.web.controller.system;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import com.eight.common.annotation.Log;
import com.eight.common.config.EightConfig;
import com.eight.common.core.controller.BaseController;
import com.eight.common.core.domain.AjaxResult;
import com.eight.common.core.domain.entity.SysDept;
import com.eight.common.core.domain.entity.SysUser;
import com.eight.common.core.domain.model.LoginUser;
import com.eight.common.enums.BusinessType;
import com.eight.common.utils.SecurityUtils;
import com.eight.common.utils.StringUtils;
import com.eight.common.utils.file.FileUploadUtils;
import com.eight.common.utils.file.MimeTypeUtils;
import com.eight.framework.web.service.TokenService;
import com.eight.system.mapper.SysDeptMapper;
import com.eight.system.service.ISysDeptService;
import com.eight.system.service.ISysUserService;

import java.util.List;

/**
 * 个人信息 业务处理
 * 
 * @author eight
 */
@RestController
@RequestMapping("/system/user/profile")
public class SysProfileController extends BaseController
{
    @Autowired
    private ISysUserService userService;

    @Autowired
    private ISysDeptService deptService;

    @Autowired
    private SysDeptMapper deptMapper;

    @Autowired
    private TokenService tokenService;

    /**
     * 个人信息
     */
    @GetMapping
    public AjaxResult profile()
    {
        LoginUser loginUser = getLoginUser();
        SysUser user = loginUser.getUser();
        AjaxResult ajax = AjaxResult.success(user);
        ajax.put("roleGroup", userService.selectUserRoleGroup(loginUser.getUsername()));
        ajax.put("postGroup", userService.selectUserPostGroup(loginUser.getUsername()));
        return ajax;
    }

    /**
     * 个人中心可选部门树：考生自助调整所属部门用。
     * 直接走 Mapper 避免数据权限切面影响普通考生；顶级机构(parent_id=0)不作为可选部门。
     */
    @GetMapping("/deptTree")
    public AjaxResult deptTree()
    {
        SysDept query = new SysDept();
        query.setStatus("0");
        List<SysDept> depts = deptMapper.selectDeptList(query);
        depts.removeIf(d -> d.getParentId() == null || d.getParentId() == 0L);
        return AjaxResult.success(deptService.buildDeptTreeSelect(depts));
    }

    /**
     * 修改用户
     */
    @Log(title = "个人信息", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult updateProfile(@RequestBody SysUser user)
    {
        LoginUser loginUser = getLoginUser();
        SysUser sysUser = loginUser.getUser();
        user.setUserName(sysUser.getUserName());
        // 必须在唯一性校验之前设置：checkPhoneUnique/checkEmailUnique 依赖 userId 排除本人，
        // 否则考生二次修改自己已保存的手机号/邮箱会被误判"已存在"
        user.setUserId(sysUser.getUserId());
        if (StringUtils.isNotEmpty(user.getPhonenumber()) && !userService.checkPhoneUnique(user))
        {
            return error("修改用户'" + user.getUserName() + "'失败，手机号码已存在");
        }
        if (StringUtils.isNotEmpty(user.getEmail()) && !userService.checkEmailUnique(user))
        {
            return error("修改用户'" + user.getUserName() + "'失败，邮箱账号已存在");
        }
        user.setPassword(null);
        user.setAvatar(null);
        // 部门自助变更：考生可在个人中心调整所属部门（考试大厅按部门展示分配的试卷）。
        // 校验口径与部门树一致：目标部门必须存在于「启用+未删除(selectDeptList 自带 del_flag='0')且非顶级机构」的部门集合中；
        // 注意不能用 selectDeptById 校验——其 SQL 不查询 del_flag，已删除部门会被误放行
        SysDept newDept = null;
        if (user.getDeptId() != null && !user.getDeptId().equals(sysUser.getDeptId()))
        {
            SysDept check = new SysDept();
            check.setStatus("0");
            List<SysDept> validDepts = deptMapper.selectDeptList(check);
            newDept = validDepts.stream()
                    .filter(d -> user.getDeptId().equals(d.getDeptId())
                            && d.getParentId() != null && d.getParentId() != 0L)
                    .findFirst().orElse(null);
            if (newDept == null)
            {
                return error("修改失败，所选部门无效");
            }
        }
        else
        {
            user.setDeptId(null);
        }
        if (userService.updateUserProfile(user) > 0)
        {
            // 更新缓存用户信息
            sysUser.setNickName(user.getNickName());
            sysUser.setPhonenumber(user.getPhonenumber());
            sysUser.setEmail(user.getEmail());
            sysUser.setSex(user.getSex());
            if (newDept != null)
            {
                sysUser.setDeptId(newDept.getDeptId());
                sysUser.setDept(newDept);
            }
            tokenService.setLoginUser(loginUser);
            return success();
        }
        return error("修改个人信息异常，请联系管理员");
    }

    /**
     * 重置密码
     */
    @Log(title = "个人信息", businessType = BusinessType.UPDATE)
    @PutMapping("/updatePwd")
    public AjaxResult updatePwd(String oldPassword, String newPassword)
    {
        LoginUser loginUser = getLoginUser();
        String userName = loginUser.getUsername();
        String password = loginUser.getPassword();
        if (!SecurityUtils.matchesPassword(oldPassword, password))
        {
            return error("修改密码失败，旧密码错误");
        }
        if (SecurityUtils.matchesPassword(newPassword, password))
        {
            return error("新密码不能与旧密码相同");
        }
        if (userService.resetUserPwd(userName, SecurityUtils.encryptPassword(newPassword)) > 0)
        {
            // 更新缓存用户密码
            loginUser.getUser().setPassword(SecurityUtils.encryptPassword(newPassword));
            tokenService.setLoginUser(loginUser);
            return success();
        }
        return error("修改密码异常，请联系管理员");
    }

    /**
     * 头像上传
     */
    @Log(title = "用户头像", businessType = BusinessType.UPDATE)
    @PostMapping("/avatar")
    public AjaxResult avatar(@RequestParam("avatarfile") MultipartFile file) throws Exception
    {
        if (!file.isEmpty())
        {
            LoginUser loginUser = getLoginUser();
            String avatar = FileUploadUtils.upload(EightConfig.getAvatarPath(), file, MimeTypeUtils.IMAGE_EXTENSION);
            if (userService.updateUserAvatar(loginUser.getUsername(), avatar))
            {
                AjaxResult ajax = AjaxResult.success();
                ajax.put("imgUrl", avatar);
                // 更新缓存用户头像
                loginUser.getUser().setAvatar(avatar);
                tokenService.setLoginUser(loginUser);
                return ajax;
            }
        }
        return error("上传图片异常，请联系管理员");
    }

    /**
     * 照片上传
     */
    @Log(title = "照片上传", businessType = BusinessType.UPDATE)
    @PostMapping("/photo")
    public AjaxResult photo(@RequestParam("photofile") MultipartFile file) throws Exception
    {
        if (!file.isEmpty())
        {
            LoginUser loginUser = getLoginUser();
            String photo = FileUploadUtils.upload(EightConfig.getPhotoPath(), file, MimeTypeUtils.IMAGE_EXTENSION);
            if (userService.updateUserPhoto(loginUser.getUsername(), photo))
            {
                AjaxResult ajax = AjaxResult.success();
                ajax.put("imgUrl", photo);
                // 更新缓存用户头像
                loginUser.getUser().setPhoto(photo);
                tokenService.setLoginUser(loginUser);
                return ajax;
            }
        }
        return error("上传图片异常，请联系管理员");
    }
}
