package com.eight.paper.admin.domain.model.enums;

import java.util.HashMap;
import java.util.Map;


public enum QuestionTypeEnum {

    SingleChoice("0", "单选题"),
    MultipleChoice("1", "多选题"),
    GapFilling("2", "填空题"),
    Explain("3", "名词解释"),
    ShortAnswer("4", "简答题"),
    Analysis("5", "病例分析题"),
    Discuss("6", "论述题"),
    B1("7", "B1配伍题"),
    A3A4Single("8", "A3/A4单选题"),
    A3A4Multiple("9", "A3/A4多选题"),
    TrueFalse("10", "判断题"),
    IMAGE("11", "影像题");

    String code;
    String name;

    QuestionTypeEnum(String code, String name) {
        this.code = code;
        this.name = name;
    }


    private static final Map<String, QuestionTypeEnum> keyMap = new HashMap<>();

    static {
        for (QuestionTypeEnum item : QuestionTypeEnum.values()) {
            keyMap.put(item.getCode(), item);
        }
    }

    public static QuestionTypeEnum fromCode(String code) {
        return keyMap.get(code);
    }

    public static QuestionTypeEnum fromName(String name) {
        if (name == null) {
            return null;
        }
        for (QuestionTypeEnum item : QuestionTypeEnum.values()) {
            if(item.getName().equals(name)){
                return item;
            }
        }
        // 常见简写/别名兼容（导入模板外写法；历史标签也走这里保持导入兼容）
        switch (name) {
            case "配伍题":
            case "B1":
            case "B1题":
                return B1;
            case "分析题":
            case "病例分析":
                return Analysis;
            case "A3A4单选题":
            case "A3A4单选":
            case "A3/A4题型":
            case "A3A4题型":
                // 未指明单/多选时默认单选（A3A4 多为最佳单选）
                return A3A4Single;
            case "A3A4多选题":
            case "A3A4多选":
                return A3A4Multiple;
            default:
                return null;
        }
    }


    public String getCode() {
        return code;
    }

    /**
     * 题型是否启用：以「考试题型」字典为准（字典项被停用 status='1' 后，
     * 该题型不再出现在界面下拉中，导入与组卷也会被后端拦截）。
     * 字典缓存缺失时按启用处理，避免缓存异常阻断正常考试业务。
     */
    public boolean isEnabled() {
        java.util.List<com.eight.common.core.domain.entity.SysDictData> dictList =
                com.eight.common.utils.DictUtils.getDictCache(com.eight.common.constant.ExamConstants.QUESTION_TYPE_DICT);
        if (dictList == null || dictList.isEmpty()) {
            return true;
        }
        return dictList.stream().anyMatch(d -> code.equals(d.getDictValue()));
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}
