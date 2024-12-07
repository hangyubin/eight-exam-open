package com.eight.paper.admin.domain.model.enums;

import java.util.HashMap;
import java.util.Map;


public enum AnswerShowTypeEnum {

    True("1", "显示答案"),
    False("0", "隐藏答案");

    String code;
    String name;

    AnswerShowTypeEnum(String code, String name) {
        this.code = code;
        this.name = name;
    }


    private static final Map<String, AnswerShowTypeEnum> keyMap = new HashMap<>();

    static {
        for (AnswerShowTypeEnum item : AnswerShowTypeEnum.values()) {
            keyMap.put(item.getCode(), item);
        }
    }

    public static AnswerShowTypeEnum fromCode(String code) {
        return keyMap.get(code);
    }


    public String getCode() {
        return code;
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
