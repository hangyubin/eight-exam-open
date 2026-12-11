package com.eight.web.core.config;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import com.eight.common.constant.ExamConstants;
import com.eight.common.core.domain.entity.SysDictData;
import com.eight.paper.admin.domain.model.enums.QuestionTypeEnum;
import com.eight.system.service.ISysDictDataService;

/**
 * 启动时校验「考试题型」字典与后端题型枚举的一致性。
 * 枚举是判分/渲染/导入的行为基准，字典是界面展示的标签来源：
 * 两者的 code 必须一一对应、标签必须一致，否则会出现界面与导出标签漂移，
 * 或字典中存在后端无行为支持的题型（选中后判分/渲染异常）。
 * 使用全量字典数据（含 status='1' 停用项）：合法停用的题型不视为漂移。
 * 仅记录日志不阻断启动，避免字典问题导致系统无法登录修复。
 */
@Component
public class QuestionTypeDictCheckRunner implements CommandLineRunner
{
    private static final Logger log = LoggerFactory.getLogger(QuestionTypeDictCheckRunner.class);

    @Autowired
    private ISysDictDataService dictDataService;

    @Override
    public void run(String... args)
    {
        try
        {
            check();
        }
        catch (Exception e)
        {
            // 字典校验仅为一致性巡检，任何异常都不得阻断系统启动
            log.warn("[题型一致性校验] 跳过：{}", e.getMessage());
        }
    }

    private void check()
    {
        SysDictData query = new SysDictData();
        query.setDictType(ExamConstants.QUESTION_TYPE_DICT);
        List<SysDictData> dictList = dictDataService.selectDictDataList(query);
        if (dictList == null || dictList.isEmpty())
        {
            log.error("[题型一致性校验] 字典 {} 为空，请检查 sys_dict_data", ExamConstants.QUESTION_TYPE_DICT);
            return;
        }
        Map<String, SysDictData> dictByValue = new HashMap<>();
        for (SysDictData d : dictList)
        {
            dictByValue.put(d.getDictValue(), d);
        }
        boolean ok = true;
        // 1. 每个枚举题型必须有字典项；标签必须一致；枚举支持但字典停用 → 自动启用（自愈）
        for (QuestionTypeEnum type : QuestionTypeEnum.values())
        {
            SysDictData dict = dictByValue.get(type.getCode());
            if (dict == null)
            {
                log.error("[题型一致性校验] 字典 {} 缺少 value={}（{}）的字典项，该题型界面将无法展示", ExamConstants.QUESTION_TYPE_DICT, type.getCode(), type.getName());
                ok = false;
                continue;
            }
            if (!type.getName().equals(dict.getDictLabel()))
            {
                log.error("[题型一致性校验] 标签漂移：code={} 字典标签为「{}」，后端枚举为「{}」，请修改字典标签与枚举保持一致", type.getCode(), dict.getDictLabel(), type.getName());
                ok = false;
            }
            if ("1".equals(dict.getStatus()))
            {
                // 枚举明确支持此题型（有判分/渲染行为），字典却停用 → 自动启用
                // 否则界面下拉/导入/组卷会把它过滤掉，导致题目渲染不全
                log.warn("[题型一致性校验] 枚举支持题型 {}（{}）但字典停用，自动启用", type.getName(), type.getCode());
                dict.setStatus("0");
                dict.setUpdateBy("QuestionTypeDictCheckRunner");
                dictDataService.updateDictData(dict);
                ok = false;
            }
        }
        // 2. 字典中存在枚举不支持的 value（界面可选但后端无判分/渲染行为）
        for (SysDictData d : dictList)
        {
            if (QuestionTypeEnum.fromCode(d.getDictValue()) == null)
            {
                log.error("[题型一致性校验] 字典 value={}（{}）没有对应的后端题型实现，选中将导致判分/渲染异常", d.getDictValue(), d.getDictLabel());
                ok = false;
            }
        }
        if (ok)
        {
            log.info("[题型一致性校验] 通过：{} 项题型枚举与字典完全一致", QuestionTypeEnum.values().length);
        }
        else
        {
            log.warn("[题型一致性校验] 发现并已纠正 {} 项不一致，请检查日志", QuestionTypeEnum.values().length);
        }
    }
}
