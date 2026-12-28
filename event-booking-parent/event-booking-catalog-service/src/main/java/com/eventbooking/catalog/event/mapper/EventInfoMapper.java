package com.eventbooking.catalog.event.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.eventbooking.catalog.event.entity.EventInfo;
import org.apache.ibatis.annotations.Mapper;

/**
 * 活动信息 Mapper。
 */
@Mapper
public interface EventInfoMapper extends BaseMapper<EventInfo> {
}
