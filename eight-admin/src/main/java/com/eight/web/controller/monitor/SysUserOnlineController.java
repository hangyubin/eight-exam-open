package com.eight.web.controller.monitor;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.eight.common.annotation.Log;
import com.eight.common.constant.CacheConstants;
import com.eight.common.core.controller.BaseController;
import com.eight.common.core.domain.AjaxResult;
import com.eight.common.core.domain.model.LoginUser;
import com.eight.common.core.page.TableDataInfo;
import com.eight.common.core.redis.RedisCache;
import com.eight.common.enums.BusinessType;
import com.eight.common.utils.StringUtils;
import com.eight.system.domain.SysUserOnline;
import com.eight.system.service.ISysUserOnlineService;

/**
 * 在线用户监控
 *
 * 实时在线判断逻辑：
 *   Redis 中 login_tokens:* 全部用户 ∩ lastActiveTime > 3 分钟内 = 真在线
 *   用户关浏览器/断网 → 不再发请求 → lastActiveTime 停住
 *   超过 3 分钟 → 在线列表自动消失（Redis key 可能还在，但不计入在线）
 *   显式调 /logout → Redis key 立即删除（最快下线）
 *   Redis TTL（默认 120 分钟）兜底清理残留 key
 *
 * @author eight
 */
@RestController
@RequestMapping("/monitor/online")
public class SysUserOnlineController extends BaseController
{
    @Autowired
    private ISysUserOnlineService userOnlineService;

    @Autowired
    private RedisCache redisCache;

    /** 在线活跃窗口：最后活跃时间在此阈值内才算在线 */
    private static final long ONLINE_WINDOW_MILLIS = 60 * 1000L; // 1 分钟

    @PreAuthorize("@ss.hasPermi('monitor:online:list')")
    @GetMapping("/list")
    public TableDataInfo list(String ipaddr, String userName)
    {
        Collection<String> keys = redisCache.keys(CacheConstants.LOGIN_TOKEN_KEY + "*");
        long now = System.currentTimeMillis();

        List<SysUserOnline> userOnlineList = new ArrayList<SysUserOnline>();
        for (String key : keys)
        {
            LoginUser user = redisCache.getCacheObject(key);
            if (user == null || user.getUser() == null)
            {
                continue;
            }

            // 活跃时间过滤：超过 3 分钟没请求 → 视为已离开，不列入在线
            Long lastActive = user.getLastActiveTime();
            if (lastActive != null && (now - lastActive) > ONLINE_WINDOW_MILLIS)
            {
                continue;
            }

            SysUserOnline online;
            if (StringUtils.isNotEmpty(ipaddr) && StringUtils.isNotEmpty(userName))
            {
                online = userOnlineService.selectOnlineByInfo(ipaddr, userName, user);
            }
            else if (StringUtils.isNotEmpty(ipaddr))
            {
                online = userOnlineService.selectOnlineByIpaddr(ipaddr, user);
            }
            else if (StringUtils.isNotEmpty(userName))
            {
                online = userOnlineService.selectOnlineByUserName(userName, user);
            }
            else
            {
                online = userOnlineService.loginUserToUserOnline(user);
            }

            if (online != null)
            {
                userOnlineList.add(online);
            }
        }
        Collections.reverse(userOnlineList);
        return getDataTable(userOnlineList);
    }

    /**
     * 强退用户
     */
    @PreAuthorize("@ss.hasPermi('monitor:online:forceLogout')")
    @Log(title = "在线用户", businessType = BusinessType.FORCE)
    @DeleteMapping("/{tokenId}")
    public AjaxResult forceLogout(@PathVariable String tokenId)
    {
        redisCache.deleteObject(CacheConstants.LOGIN_TOKEN_KEY + tokenId);
        return success();
    }
}
