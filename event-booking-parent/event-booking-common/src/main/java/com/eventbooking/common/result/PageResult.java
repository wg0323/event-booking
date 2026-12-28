package com.eventbooking.common.result;

import lombok.Data;

import java.util.List;

/**
 * 游标分页响应。
 *
 * @param <T> 列表项类型
 */
@Data
public class PageResult<T> {

    /** 列表项 */
    private List<T> items;

    /** 满足条件的总数量 */
    private int total;

    /** 下一页游标，没有下一页时为 null */
    private String nextCursor;

    /** 是否还有下一页 */
    private boolean hasMore;
}
