package com.eight.common.core.domain.model;

/**
 * 用户注册对象
 *
 * @author eight
 */
public class RegisterBody extends LoginBody
{
    /** 姓名（注册时必填，存入用户昵称） */
    private String nickName;

    /** 所属部门（注册时必选，从部门管理获取） */
    private Long deptId;

    public String getNickName()
    {
        return nickName;
    }

    public void setNickName(String nickName)
    {
        this.nickName = nickName;
    }

    public Long getDeptId()
    {
        return deptId;
    }

    public void setDeptId(Long deptId)
    {
        this.deptId = deptId;
    }
}
