package com.eventbooking.common.enums;

import lombok.Getter;

/**
 * 常用国家/地区列表（阶段 1）。
 */
@Getter
public enum CountryEnum {

    CN("CN", "中国"),
    HK("HK", "中国香港"),
    MO("MO", "中国澳门"),
    TW("TW", "中国台湾"),
    SG("SG", "新加坡"),
    MY("MY", "马来西亚"),
    JP("JP", "日本"),
    KR("KR", "韩国"),
    US("US", "美国"),
    GB("GB", "英国"),
    AU("AU", "澳大利亚"),
    CA("CA", "加拿大");

    private final String code;
    private final String label;

    CountryEnum(String code, String label) {
        this.code = code;
        this.label = label;
    }

    public static CountryEnum fromCode(String code) {
        if (code == null) {
            return null;
        }
        for (CountryEnum value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        return null;
    }
}
