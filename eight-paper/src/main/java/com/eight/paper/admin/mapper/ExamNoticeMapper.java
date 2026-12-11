package com.eight.paper.admin.mapper;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 考生端公告Mapper（只读 sys_notice，无独立业务表）
 *
 * @author eight
 */
public interface ExamNoticeMapper
{
    /**
     * 查询生效中的公告（按类型过滤，最新在前，最多5条）
     *
     * @param types 公告类型（1通知 2公告 3考场纪律）
     * @return 公告列表
     */
    @Select({"<script>",
            "select notice_id as noticeId, notice_title as noticeTitle, notice_type as noticeType,",
            "notice_content as noticeContent, create_time as createTime",
            "from sys_notice where status = '0' and notice_type in",
            "<foreach collection='types' item='t' open='(' separator=',' close=')'>#{t}</foreach>",
            "order by notice_id desc limit 5",
            "</script>"})
    List<Map<String, Object>> selectActiveNotices(@Param("types") List<String> types);
}
