package com.eventbooking.subscription.subscription.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.eventbooking.subscription.subscription.entity.Subscription;
import org.apache.ibatis.annotations.Mapper;

/**
 * 订阅关系 Mapper。
 */
@Mapper
public interface SubscriptionMapper extends BaseMapper<Subscription> {
}
