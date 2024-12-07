package com.eight.paper.admin.domain.model.enums;

import java.util.HashMap;
import java.util.Map;


public enum ImportQuestionTypeEnum {

    试题("1", "试题"),
    试卷("2", "试卷");

    String code;
    String name;

    ImportQuestionTypeEnum(String code, String name) {
        this.code = code;
        this.name = name;
    }


    private static final Map<String, ImportQuestionTypeEnum> keyMap = new HashMap<>();

    static {
        for (ImportQuestionTypeEnum item : ImportQuestionTypeEnum.values()) {
            keyMap.put(item.getCode(), item);
        }
    }

    public static ImportQuestionTypeEnum fromCode(String code) {
        return keyMap.get(code);
    }

    public static ImportQuestionTypeEnum fromName(String name) {
        for (ImportQuestionTypeEnum item : ImportQuestionTypeEnum.values()) {
            if(item.getName().equals(name)){
                return item;
            }
        }
        return null;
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
