package com.eventbooking.auth.account.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.eventbooking.auth.account.entity.UserInterest;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户兴趣分类 Mapper。
 */
@Mapper
public interface UserInterestMapper extends BaseMapper<UserInterest> {
}
