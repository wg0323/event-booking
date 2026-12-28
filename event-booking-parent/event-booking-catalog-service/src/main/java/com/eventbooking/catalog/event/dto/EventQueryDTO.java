package com.eventbooking.catalog.event.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * 活动列表/搜索/筛选查询条件。
 */
@Data
@Schema(description = "活动列表查询条件")
public class EventQueryDTO {

    @Schema(description = "关键词；为空时走推荐/分页列表，非空时全文检索活动名/简介/场馆/主办方名", example = "音乐")
    private String q;

    @Schema(description = "分类编码多选（可重复或逗号分隔）：MUSIC/ART/TECH/SPORTS/FOOD/DESIGN")
    private List<String> category;

    @Schema(description = "活动时间范围起点（ISO-8601 带时区，如 2026-12-28T00:00:00Z）")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private OffsetDateTime dateFrom;

    @Schema(description = "活动时间范围终点（ISO-8601 带时区）")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private OffsetDateTime dateTo;

    @Schema(description = "城市编码（15 个种子城市之一）", example = "310000")
    private String city;

    @Schema(description = "纬度（附近筛选，与 lng 同时提供）", example = "31.230400")
    private BigDecimal lat;

    @Schema(description = "经度（附近筛选，与 lat 同时提供）", example = "121.473700")
    private BigDecimal lng;

    @Schema(description = "附近筛选半径（公里），提供 lat/lng 时默认 10", example = "10")
    private BigDecimal radiusKm;

    @Schema(description = "最低票价（按活动起价筛选，字符串金额）", example = "50.00")
    private BigDecimal minPrice;

    @Schema(description = "最高票价（按活动起价筛选，字符串金额）", example = "300.00")
    private BigDecimal maxPrice;

    @Schema(description = "列表范围：upcoming-即将开始（默认），past-往期活动", example = "upcoming")
    private String scope;

    @Schema(description = "分页游标，首次不传；取上一页 nextCursor")
    private String cursor;

    @Schema(description = "每页条数，默认 10，最大 50", example = "10")
    private Integer limit;
}
