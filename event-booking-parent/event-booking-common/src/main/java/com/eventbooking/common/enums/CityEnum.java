package com.eventbooking.common.enums;

import lombok.Getter;

/**
 * 阶段 1 种子城市（15 个国内主要城市）。
 */
@Getter
public enum CityEnum {

    SHANGHAI("310000", "上海", "shanghai"),
    BEIJING("110000", "北京", "beijing"),
    SHENZHEN("440300", "深圳", "shenzhen"),
    GUANGZHOU("440100", "广州", "guangzhou"),
    HANGZHOU("330100", "杭州", "hangzhou"),
    CHENGDU("510100", "成都", "chengdu"),
    WUHAN("420100", "武汉", "wuhan"),
    NANJING("320100", "南京", "nanjing"),
    XIAN("610100", "西安", "xian"),
    CHONGQING("500000", "重庆", "chongqing"),
    SUZHOU("320500", "苏州", "suzhou"),
    CHANGSHA("430100", "长沙", "changsha"),
    XIAMEN("350200", "厦门", "xiamen"),
    TIANJIN("120000", "天津", "tianjin"),
    QINGDAO("370200", "青岛", "qingdao");

    private final String code;
    private final String cityName;
    private final String pinyin;

    CityEnum(String code, String cityName, String pinyin) {
        this.code = code;
        this.cityName = cityName;
        this.pinyin = pinyin;
    }

    public static CityEnum fromCode(String code) {
        if (code == null) {
            return null;
        }
        for (CityEnum value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        return null;
    }

    public static String nameOf(String code) {
        CityEnum city = fromCode(code);
        return city == null ? null : city.cityName;
    }
}
