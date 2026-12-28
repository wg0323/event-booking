package com.eventbooking.catalog.organizer.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.eventbooking.api.catalog.OrganizerBriefDTO;
import com.eventbooking.catalog.organizer.entity.OrganizerProfile;
import com.eventbooking.catalog.organizer.vo.OrganizerVO;

import java.util.List;

/**
 * 主办方公开查询与内部简要信息服务。
 */
public interface OrganizerService extends IService<OrganizerProfile> {

    OrganizerVO getOrganizer(Long organizerId);

    OrganizerProfile requireProfile(Long organizerId);

    OrganizerBriefDTO getBrief(Long organizerId);

    List<OrganizerBriefDTO> batchGetBriefs(List<Long> organizerIds);
}
