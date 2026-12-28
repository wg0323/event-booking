package com.eventbooking.common.util;

import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.ReflectUtil;

import java.lang.reflect.Field;
import java.util.function.Consumer;

/**
 * 对象工具。
 */
public final class ObjectUtils {

    private ObjectUtils() {
    }

    /**
     * 克隆并清空主键 id，用于按模板/存量记录生成新记录（要求实体实现 Serializable）。
     */
    public static <T> T cloneIgnoreId(T object, Consumer<T> peek) {
        if (object == null) {
            return null;
        }
        T result = ObjectUtil.clone(object);
        Field field = ReflectUtil.getField(object.getClass(), "id");
        if (field != null) {
            ReflectUtil.setFieldValue(result, field, null);
        }
        if (peek != null) {
            peek.accept(result);
        }
        return result;
    }
}
