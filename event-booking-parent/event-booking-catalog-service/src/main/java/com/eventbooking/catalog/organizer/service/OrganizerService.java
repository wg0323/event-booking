package com.eventbooking.catalog.organizer.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.eventbooking.api.catalog.OrganizerBriefDTO;
import com.eventbooking.catalog.organizer.dto.OrganizerApplyDTO;
import com.eventbooking.catalog.organizer.dto.OrganizerUpdateDTO;
import com.eventbooking.catalog.organizer.dto.PayoutOnboardingDTO;
import com.eventbooking.catalog.organizer.entity.OrganizerPayoutAccount;
import com.eventbooking.catalog.organizer.entity.OrganizerProfile;
import com.eventbooking.catalog.organizer.vo.OrganizerAccountVO;
import com.eventbooking.catalog.organizer.vo.OrganizerVO;

import java.util.List;

/**
 * 主办方公开查询、账号管理与内部简要信息服务。
 */
public interface OrganizerService extends IService<OrganizerProfile> {

    OrganizerVO getOrganizer(Long organizerId);

    OrganizerProfile requireProfile(Long organizerId);

    OrganizerBriefDTO getBrief(Long organizerId);

    List<OrganizerBriefDTO> batchGetBriefs(List<Long> organizerIds);

    OrganizerProfile requireByUserId(Long userId);

    OrganizerAccountVO applyOrganizer(Long userId, OrganizerApplyDTO dto);

    OrganizerAccountVO getMyOrganizer(Long userId);

    OrganizerAccountVO updateMyOrganizer(Long userId, OrganizerUpdateDTO dto);

    OrganizerAccountVO onboardPayoutAccount(Long userId, PayoutOnboardingDTO dto);

    OrganizerAccountVO activateOrganizerForDev(Long organizerId);

    OrganizerPayoutAccount findActivePayoutAccount(Long organizerId, boolean requireActive, boolean requirePayoutsEnabled);
}
