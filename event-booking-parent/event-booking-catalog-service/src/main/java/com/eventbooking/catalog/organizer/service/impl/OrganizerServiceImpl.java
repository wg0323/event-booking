package com.eventbooking.catalog.organizer.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.eventbooking.api.catalog.OrganizerBriefDTO;
import com.eventbooking.catalog.event.entity.EventInfo;
import com.eventbooking.catalog.event.mapper.EventInfoMapper;
import com.eventbooking.catalog.organizer.entity.OrganizerProfile;
import com.eventbooking.catalog.organizer.mapper.OrganizerProfileMapper;
import com.eventbooking.catalog.organizer.service.OrganizerService;
import com.eventbooking.catalog.organizer.vo.OrganizerVO;
import com.eventbooking.common.exception.BizException;
import com.eventbooking.common.exception.ErrorCode;
import com.eventbooking.common.util.TimeUtils;
import com.eventbooking.framework.storage.service.StorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 主办方查询服务实现。
 */
@Service
@RequiredArgsConstructor
public class OrganizerServiceImpl extends ServiceImpl<OrganizerProfileMapper, OrganizerProfile>
        implements OrganizerService {

    private final EventInfoMapper eventInfoMapper;
    private final StorageService storageService;

    @Override
    public OrganizerVO getOrganizer(Long organizerId) {
        OrganizerProfile profile = requireProfile(organizerId);
        OrganizerVO vo = new OrganizerVO();
        vo.setId(profile.getId());
        vo.setName(profile.getName());
        vo.setBio(profile.getBio());
        vo.setAvatarUrl(storageService.presignedGetUrl(profile.getAvatarObjectKey()));
        vo.setOrganizerStatus(profile.getOrganizerStatus());
        Long count = eventInfoMapper.selectCount(new LambdaQueryWrapper<EventInfo>()
                .eq(EventInfo::getOrganizerId, organizerId)
                .eq(EventInfo::getEventStatus, "PUBLISHED")
                .gt(EventInfo::getEndTime, TimeUtils.nowUtc()));
        vo.setEventCount(count == null ? 0 : count.intValue());
        return vo;
    }

    @Override
    public OrganizerProfile requireProfile(Long organizerId) {
        OrganizerProfile profile = getById(organizerId);
        if (profile == null) {
            throw new BizException(ErrorCode.CATALOG_ORGANIZER_NOT_FOUND);
        }
        return profile;
    }

    @Override
    public OrganizerBriefDTO getBrief(Long organizerId) {
        return toBrief(requireProfile(organizerId));
    }

    @Override
    public List<OrganizerBriefDTO> batchGetBriefs(List<Long> organizerIds) {
        List<OrganizerBriefDTO> result = new ArrayList<>();
        if (organizerIds == null || organizerIds.isEmpty()) {
            return result;
        }
        List<OrganizerProfile> profiles = listByIds(organizerIds);
        for (OrganizerProfile profile : profiles) {
            result.add(toBrief(profile));
        }
        return result;
    }

    private OrganizerBriefDTO toBrief(OrganizerProfile profile) {
        OrganizerBriefDTO dto = new OrganizerBriefDTO();
        dto.setId(profile.getId());
        dto.setName(profile.getName());
        dto.setBio(profile.getBio());
        dto.setAvatarObjectKey(profile.getAvatarObjectKey());
        dto.setAvatarUrl(storageService.presignedGetUrl(profile.getAvatarObjectKey()));
        dto.setOrganizerStatus(profile.getOrganizerStatus());
        return dto;
    }
}
