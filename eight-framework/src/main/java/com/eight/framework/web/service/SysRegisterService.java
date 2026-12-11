package com.eight.framework.web.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import com.eight.common.constant.CacheConstants;
import com.eight.common.constant.Constants;
import com.eight.common.constant.UserConstants;
import com.eight.common.core.domain.entity.SysDept;
import com.eight.common.core.domain.entity.SysRole;
import com.eight.common.core.domain.entity.SysUser;
import com.eight.common.core.domain.model.RegisterBody;
import com.eight.common.core.redis.RedisCache;
import com.eight.common.exception.user.CaptchaException;
import com.eight.common.exception.user.CaptchaExpireException;
import com.eight.common.utils.MessageUtils;
import com.eight.common.utils.SecurityUtils;
import com.eight.common.utils.StringUtils;
import com.eight.framework.manager.AsyncManager;
import com.eight.framework.manager.factory.AsyncFactory;
import com.eight.system.mapper.SysDeptMapper;
import com.eight.system.mapper.SysRoleMapper;
import com.eight.system.service.ISysConfigService;
import com.eight.system.service.ISysUserService;

import java.util.List;

/**
 * 注册校验方法
 * 
 * @author eight
 */
@Component
public class SysRegisterService
{
    @Autowired
    private ISysUserService userService;

    @Autowired
    private SysRoleMapper roleMapper;

    @Autowired
    private SysDeptMapper deptMapper;

    @Autowired
    private ISysConfigService configService;

    @Autowired
    private RedisCache redisCache;

    /**
     * 注册
     */
    public String register(RegisterBody registerBody)
    {
        String msg = "", username = registerBody.getUsername(), password = registerBody.getPassword();
        SysUser sysUser = new SysUser();
        sysUser.setUserName(username);

        // 所属部门：注册时必选（数据来自部门管理，顶级机构不可选）
        SysDept dept = selectValidDept(registerBody.getDeptId());
        if (dept == null)
        {
            msg = "请选择正确的所属医院/科室";
        }

        // 验证码开关
        boolean captchaEnabled = configService.selectCaptchaEnabled();
        if (captchaEnabled)
        {
            validateCaptcha(username, registerBody.getCode(), registerBody.getUuid());
        }

        if (StringUtils.isEmpty(username))
        {
            msg = "用户名不能为空";
        }
        else if (StringUtils.isEmpty(password))
        {
            msg = "用户密码不能为空";
        }
        else if (username.length() < UserConstants.USERNAME_MIN_LENGTH
                || username.length() > UserConstants.USERNAME_MAX_LENGTH)
        {
            msg = "账户长度必须在2到20个字符之间";
        }
        else if (password.length() < UserConstants.PASSWORD_MIN_LENGTH
                || password.length() > UserConstants.PASSWORD_MAX_LENGTH)
        {
            msg = "密码长度必须在5到20个字符之间";
        }
        else if (StringUtils.isEmpty(registerBody.getNickName()))
        {
            msg = "请输入姓名";
        }
        else if (registerBody.getNickName().length() < 2 || registerBody.getNickName().length() > 30)
        {
            msg = "姓名长度必须介于2到30个字符之间";
        }
        else if (!userService.checkUserNameUnique(sysUser))
        {
            msg = "保存用户'" + username + "'失败，注册账号已存在";
        }
        else if (dept != null)
        {
            sysUser.setNickName(registerBody.getNickName());
            sysUser.setPassword(SecurityUtils.encryptPassword(password));
            sysUser.setDeptId(dept.getDeptId());
            boolean regFlag = userService.registerUser(sysUser);
            if (!regFlag)
            {
                msg = "注册失败,请联系系统管理人员";
            }
            else
            {
                // 分配考生角色：注册后即可登录考试大厅参加考试
                Long examineeRoleId = getExamineeRoleId();
                if (examineeRoleId != null)
                {
                    userService.insertUserAuth(sysUser.getUserId(), new Long[] { examineeRoleId });
                }
                AsyncManager.me().execute(AsyncFactory.recordLogininfor(username, Constants.REGISTER, MessageUtils.message("user.register.success")));
            }
        }
        return msg;
    }

    /**
     * 校验注册所选部门：必须存在于「启用 + 未删除(selectDeptList 自带 del_flag='0') + 非顶级机构」的部门集合中。
     * 校验口径与个人中心 deptTree/部门树接口一致，避免出现考生挂在已删除部门的情况
     *
     * @param deptId 注册提交的部门ID
     * @return 有效的部门对象，无效返回 null
     */
    public SysDept selectValidDept(Long deptId)
    {
        if (deptId == null)
        {
            return null;
        }
        SysDept query = new SysDept();
        query.setStatus("0");
        return deptMapper.selectDeptList(query).stream()
                .filter(d -> deptId.equals(d.getDeptId())
                        && d.getParentId() != null && d.getParentId() != 0L)
                .findFirst().orElse(null);
    }

    /**
     * 考生角色ID：按 role_key=examinee 查询，不依赖数字主键。
     * 注意：直接走 Mapper 而非 ISysRoleService——selectRoleList 服务方法带 @DataScope 数据权限切面，
     * 匿名的注册请求没有登录用户会抛"获取用户信息异常"，导致角色分配失败
     */
    private Long getExamineeRoleId()
    {
        SysRole query = new SysRole();
        query.setRoleKey("examinee");
        query.setStatus("0");
        List<SysRole> roles = roleMapper.selectRoleList(query);
        return roles.isEmpty() ? null : roles.get(0).getRoleId();
    }

    /**
     * 校验验证码
     * 
     * @param username 用户名
     * @param code 验证码
     * @param uuid 唯一标识
     * @return 结果
     */
    public void validateCaptcha(String username, String code, String uuid)
    {
        String verifyKey = CacheConstants.CAPTCHA_CODE_KEY + StringUtils.nvl(uuid, "");
        String captcha = redisCache.getCacheObject(verifyKey);
        redisCache.deleteObject(verifyKey);
        if (captcha == null)
        {
            throw new CaptchaExpireException();
        }
        if (!code.equalsIgnoreCase(captcha))
        {
            throw new CaptchaException();
        }
    }
}
