package com.eventbooking.common.enums;

import lombok.Getter;

/**
 * 活动兴趣分类（6 类）。
 */
@Getter
public enum CategoryEnum {

    MUSIC("MUSIC", "音乐"),
    ART("ART", "艺术"),
    TECH("TECH", "科技"),
    SPORTS("SPORTS", "体育"),
    FOOD("FOOD", "美食"),
    DESIGN("DESIGN", "设计");

    private final String code;
    private final String label;

    CategoryEnum(String code, String label) {
        this.code = code;
        this.label = label;
    }

    public static CategoryEnum fromCode(String code) {
        if (code == null) {
            return null;
        }
        for (CategoryEnum value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        return null;
    }
}
