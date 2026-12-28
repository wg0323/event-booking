package com.eventbooking.framework.outbox.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.eventbooking.framework.outbox.entity.OutboxMessage;
import org.apache.ibatis.annotations.Mapper;

/**
 * 本地消息表 Mapper。
 */
@Mapper
public interface OutboxMessageMapper extends BaseMapper<OutboxMessage> {
}
