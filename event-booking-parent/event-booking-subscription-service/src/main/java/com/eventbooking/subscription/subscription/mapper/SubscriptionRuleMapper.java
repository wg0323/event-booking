package com.eventbooking.subscription.subscription.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.eventbooking.subscription.subscription.entity.SubscriptionRule;
import org.apache.ibatis.annotations.Mapper;

/**
 * 订阅提醒规则 Mapper。
 */
@Mapper
public interface SubscriptionRuleMapper extends BaseMapper<SubscriptionRule> {
}
