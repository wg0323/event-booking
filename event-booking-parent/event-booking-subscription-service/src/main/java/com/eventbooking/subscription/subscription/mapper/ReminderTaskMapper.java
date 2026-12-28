package com.eventbooking.subscription.subscription.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.eventbooking.subscription.subscription.entity.ReminderTask;
import org.apache.ibatis.annotations.Mapper;

/**
 * 订阅提醒任务 Mapper。
 */
@Mapper
public interface ReminderTaskMapper extends BaseMapper<ReminderTask> {
}
