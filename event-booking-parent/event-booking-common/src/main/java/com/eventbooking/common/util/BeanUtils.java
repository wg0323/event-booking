package com.eventbooking.common.util;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.bean.copier.CopyOptions;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * 对象转换工具（底层 Hutool，禁止业务代码直接使用 Spring BeanUtils）。
 */
public final class BeanUtils {

    private BeanUtils() {
    }

    public static <T> T toBean(Object source, Class<T> targetClass) {
        return BeanUtil.toBean(source, targetClass);
    }

    /**
     * 拷贝后补字段，省掉中间变量。
     */
    public static <T> T toBean(Object source, Class<T> targetClass, Consumer<T> peek) {
        T target = BeanUtil.toBean(source, targetClass);
        if (target != null && peek != null) {
            peek.accept(target);
        }
        return target;
    }

    public static <T> List<T> toBean(List<?> source, Class<T> targetType) {
        return toBean(source, targetType, null);
    }

    public static <T> List<T> toBean(List<?> source, Class<T> targetType, Consumer<T> peek) {
        if (source == null || source.isEmpty()) {
            return new ArrayList<>();
        }
        List<T> list = new ArrayList<>(source.size());
        for (Object item : source) {
            T target = toBean(item, targetType, peek);
            if (target != null) {
                list.add(target);
            }
        }
        return list;
    }

    /**
     * 显式声明 null 也覆盖目标。
     */
    public static void copyProperties(Object source, Object target) {
        if (source == null || target == null) {
            return;
        }
        BeanUtil.copyProperties(source, target, CopyOptions.create().setIgnoreNullValue(false));
    }
}
