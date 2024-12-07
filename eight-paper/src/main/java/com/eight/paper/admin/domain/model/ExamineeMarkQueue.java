package com.eight.paper.admin.domain.model;

import lombok.Data;

/**
 * 考生队列
 */
@Data
public class ExamineeMarkQueue {
    /** 主键 */
    private Integer id;

    /** 考生id，sys_user.id */
    private Integer userId;
}
