package com.eight.common.utils;

/**
 * 处理并记录日志文件
 * 
 * @author eight
 */
public class LogUtils
{
    public static String getBlock(Object msg)
    {
        if (msg == null)
        {
            msg = "";
        }
        return "[" + msg.toString() + "]";
    }
}
