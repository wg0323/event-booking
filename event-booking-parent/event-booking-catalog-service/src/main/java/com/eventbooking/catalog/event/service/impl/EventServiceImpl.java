package com.eventbooking.catalog.event.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.eventbooking.api.catalog.CatalogEventDTO;
import com.eventbooking.api.catalog.EventSnapshotDTO;
import com.eventbooking.api.catalog.OrganizerBriefDTO;
import com.eventbooking.api.ticketing.EventTicketTypeSummaryDTO;
import com.eventbooking.api.ticketing.TicketTypeBriefDTO;
import com.eventbooking.api.ticketing.SaleControlClient;
import com.eventbooking.api.ticketing.StopSaleRequestDTO;
import com.eventbooking.api.ticketing.TicketTypeClient;
import com.eventbooking.api.ticketing.TicketTypeSummaryQueryDTO;
import com.eventbooking.catalog.event.dto.DevSimulateDTO;
import com.eventbooking.catalog.event.dto.EventQueryDTO;
import com.eventbooking.catalog.event.dto.OrganizerEventCancelDTO;
import com.eventbooking.catalog.event.dto.OrganizerEventCreateDTO;
import com.eventbooking.catalog.event.dto.OrganizerEventUpdateDTO;
import com.eventbooking.catalog.event.entity.EventInfo;
import com.eventbooking.catalog.event.entity.EventMedia;
import com.eventbooking.catalog.event.mapper.EventInfoMapper;
import com.eventbooking.catalog.event.mapper.EventMediaMapper;
import com.eventbooking.catalog.event.service.EventService;
import com.eventbooking.catalog.event.vo.EventDetailVO;
import com.eventbooking.catalog.event.vo.EventPageVO;
import com.eventbooking.catalog.event.vo.EventSummaryVO;
import com.eventbooking.catalog.event.vo.OrganizerBriefVO;
import com.eventbooking.catalog.organizer.entity.OrganizerProfile;
import com.eventbooking.catalog.organizer.service.OrganizerService;
import com.eventbooking.common.constant.EventMessageConstant;
import com.eventbooking.common.enums.CategoryEnum;
import com.eventbooking.common.enums.CityEnum;
import com.eventbooking.common.exception.BizException;
import com.eventbooking.common.exception.ErrorCode;
import com.eventbooking.common.result.Result;
import com.eventbooking.common.util.ResultUtils;
import com.eventbooking.common.util.TimeUtils;
import com.eventbooking.framework.outbox.service.OutboxService;
import com.eventbooking.framework.storage.service.StorageService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.seata.core.context.RootContext;
import org.apache.seata.spring.annotation.GlobalTransactional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Pattern;

/**
 * 活动目录查询与事件发布服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EventServiceImpl extends ServiceImpl<EventInfoMapper, EventInfo> implements EventService {

    private static final String CACHE_PREFIX = "catalog:event:";
    private static final String CACHE_VERSION_KEY = "catalog:event:version";
    private static final int DEFAULT_LIMIT = 10;
    private static final int MAX_LIMIT = 50;
    private static final int CANDIDATE_LIMIT = 500;
    private static final double EARTH_RADIUS_KM = 6371.0088;
    private static final Pattern BOOLEAN_MODE_SPECIAL = Pattern.compile("[+\\-<>()~*\"@]");

    private final EventMediaMapper eventMediaMapper;
    private final OrganizerService organizerService;
    private final TicketTypeClient ticketTypeClient;
    private final StorageService storageService;
    private final OutboxService outboxService;
    private final TransactionTemplate transactionTemplate;
    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;
    private final SaleControlClient saleControlClient;

    @Value("${event-booking.dev-actions.enabled:false}")
    private boolean devActionsEnabled;

    @Override
    public EventPageVO listEvents(EventQueryDTO query) {
        EventQueryDTO effective = query == null ? new EventQueryDTO() : query;
        if (isCacheable(effective)) {
            EventPageVO cached = readCache(homeCacheKey(effective));
            if (cached != null) {
                return cached;
            }
            EventPageVO page = queryEvents(effective, null);
            if (Boolean.TRUE.equals(page.getItems() == null || page.getItems().stream()
                    .allMatch(item -> Boolean.TRUE.equals(item.getPriceAvailable())))) {
                writeCache(homeCacheKey(effective), page);
            }
            return page;
        }
        return queryEvents(effective, null);
    }

    @Override
    public EventPageVO listOrganizerEvents(Long organizerId, String scope, String cursor, Integer limit) {
        organizerService.requireProfile(organizerId);
        EventQueryDTO query = new EventQueryDTO();
        query.setScope(scope);
        query.setCursor(cursor);
        query.setLimit(limit);
        return queryEvents(query, organizerId);
    }

    @Override
    public EventDetailVO getDetail(Long eventId) {
        String cacheKey = detailCacheKey(eventId);
        EventDetailVO cached = readCache(cacheKey);
        if (cached != null) {
            return cached;
        }
        EventInfo event = getById(eventId);
        if (event == null || "DRAFT".equals(event.getEventStatus())) {
            throw new BizException(ErrorCode.CATALOG_EVENT_NOT_FOUND);
        }
        OrganizerProfile organizer = organizerService.requireProfile(event.getOrganizerId());
        List<EventMedia> galleryMedias = eventMediaMapper.selectList(new LambdaQueryWrapper<EventMedia>()
                .eq(EventMedia::getEventId, eventId)
                .eq(EventMedia::getMediaType, "GALLERY")
                .orderByAsc(EventMedia::getSortNo)
                .orderByAsc(EventMedia::getId));
        List<String> galleryUrls = new ArrayList<>();
        for (EventMedia media : galleryMedias) {
            String url = storageService.presignedGetUrl(media.getObjectKey());
            if (url != null) {
                galleryUrls.add(url);
            }
        }
        boolean priceAvailable = true;
        List<TicketTypeBriefDTO> ticketTypes = new ArrayList<>();
        BigDecimal priceMin = null;
        BigDecimal priceMax = null;
        String currency = event.getCurrency();
        Result<List<EventTicketTypeSummaryDTO>> summaryResult = queryTicketSummaries(Collections.singletonList(eventId));
        if (summaryResult == null || !"OK".equals(summaryResult.getCode())) {
            priceAvailable = false;
        } else if (summaryResult.getData() != null) {
            for (EventTicketTypeSummaryDTO summary : summaryResult.getData()) {
                if (eventId.equals(summary.getEventId())) {
                    priceMin = summary.getMinPrice();
                    priceMax = summary.getMaxPrice();
                    currency = summary.getCurrency() == null ? currency : summary.getCurrency();
                    ticketTypes = summary.getTicketTypes() == null ? new ArrayList<>() : summary.getTicketTypes();
                    break;
                }
            }
        }
        EventDetailVO vo = new EventDetailVO();
        vo.setId(event.getId());
        vo.setTitle(event.getTitle());
        vo.setDescription(event.getDescription());
        vo.setCategoryCode(event.getCategoryCode());
        vo.setCoverUrl(storageService.presignedGetUrl(event.getCoverObjectKey()));
        vo.setStartTime(event.getStartTime());
        vo.setEndTime(event.getEndTime());
        vo.setSaleStartTime(event.getSaleStartTime());
        vo.setSaleEndTime(event.getSaleEndTime());
        vo.setVenueName(event.getVenueName());
        vo.setAddress(event.getAddress());
        vo.setCityCode(event.getCityCode());
        vo.setOrganizerId(event.getOrganizerId());
        vo.setOrganizerName(organizer.getName());
        vo.setPriceMin(priceMin);
        vo.setPriceMax(priceMax);
        vo.setCurrency(currency);
        vo.setPriceAvailable(priceAvailable);
        vo.setEventStatus(event.getEventStatus());
        vo.setEventVersion(event.getEventVersion());
        vo.setCancelReason(event.getCancelReason());
        vo.setGalleryUrls(galleryUrls);
        vo.setTicketTypes(ticketTypes);
        OrganizerBriefVO brief = new OrganizerBriefVO();
        brief.setId(organizer.getId());
        brief.setName(organizer.getName());
        brief.setAvatarUrl(storageService.presignedGetUrl(organizer.getAvatarObjectKey()));
        brief.setBio(organizer.getBio());
        vo.setOrganizer(brief);
        if (priceAvailable) {
            writeCache(cacheKey, vo);
        }
        return vo;
    }

    @Override
    public EventSnapshotDTO getSnapshot(Long eventId) {
        EventInfo event = getById(eventId);
        if (event == null) {
            throw new BizException(ErrorCode.CATALOG_EVENT_NOT_FOUND);
        }
        OrganizerProfile organizer = organizerService.getById(event.getOrganizerId());
        return toSnapshot(event, organizer);
    }

    @Override
    public List<EventSnapshotDTO> batchSnapshots(List<Long> eventIds) {
        List<EventSnapshotDTO> result = new ArrayList<>();
        if (eventIds == null || eventIds.isEmpty()) {
            return result;
        }
        List<EventInfo> events = listByIds(eventIds);
        Set<Long> organizerIds = new LinkedHashSet<>();
        for (EventInfo event : events) {
            organizerIds.add(event.getOrganizerId());
        }
        Map<Long, OrganizerProfile> organizers = new HashMap<>();
        if (!organizerIds.isEmpty()) {
            for (OrganizerProfile profile : organizerService.listByIds(organizerIds)) {
                organizers.put(profile.getId(), profile);
            }
        }
        Map<Long, EventSnapshotDTO> byId = new LinkedHashMap<>();
        for (EventInfo event : events) {
            byId.put(event.getId(), toSnapshot(event, organizers.get(event.getOrganizerId())));
        }
        for (Long id : eventIds) {
            EventSnapshotDTO snapshot = byId.get(id);
            if (snapshot != null) {
                result.add(snapshot);
            }
        }
        return result;
    }

    @Override
    public void simulate(Long eventId, DevSimulateDTO dto) {
        EventInfo event = getById(eventId);
        if (event == null) {
            throw new BizException(ErrorCode.CATALOG_EVENT_NOT_FOUND);
        }
        OrganizerProfile organizer = organizerService.requireProfile(event.getOrganizerId());
        String action = dto.getAction() == null ? "" : dto.getAction().trim().toUpperCase();
        if (!"CHANGE".equals(action) && !"CANCEL".equals(action) && !"PUBLISH".equals(action)) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, "action 仅支持 CHANGE、CANCEL 或 PUBLISH");
        }
        transactionTemplate.executeWithoutResult(status -> {
            LocalDateTime now = TimeUtils.nowUtc();
            if ("CHANGE".equals(action)) {
                LocalDateTime oldStart = event.getStartTime();
                LocalDateTime oldEnd = event.getEndTime();
                LocalDateTime newStart = dto.getStartTime() != null ? dto.getStartTime() : oldStart.plusDays(1);
                LocalDateTime newEnd;
                if (dto.getEndTime() != null) {
                    newEnd = dto.getEndTime();
                } else if (dto.getStartTime() != null) {
                    newEnd = newStart.plus(Duration.between(oldStart, oldEnd));
                } else {
                    newEnd = oldEnd.plusDays(1);
                }
                if (!newEnd.isAfter(newStart)) {
                    throw new BizException(ErrorCode.VALIDATION_ERROR, "结束时间必须晚于开始时间");
                }
                event.setStartTime(newStart);
                event.setEndTime(newEnd);
                if (dto.getSaleStartTime() != null) {
                    event.setSaleStartTime(dto.getSaleStartTime());
                }
                if (dto.getSaleEndTime() != null) {
                    event.setSaleEndTime(dto.getSaleEndTime());
                }
                if (event.getSaleStartTime() != null && event.getSaleEndTime() != null
                        && !event.getSaleEndTime().isAfter(event.getSaleStartTime())) {
                    throw new BizException(ErrorCode.VALIDATION_ERROR, "停售时间必须晚于开售时间");
                }
                if (StringUtils.hasText(dto.getTitle())) {
                    event.setTitle(dto.getTitle().trim());
                }
                event.setEventVersion(nextVersion(event));
                event.setUpdateTime(now);
                updateById(event);
                publishEvent(event, organizer.getName(), EventMessageConstant.EVENT_CATALOG_CHANGED, now);
            } else if ("CANCEL".equals(action)) {
                if (!"CANCELLED".equals(event.getEventStatus())) {
                    event.setEventStatus("CANCELLED");
                    event.setCancelReason(StringUtils.hasText(dto.getCancelReason())
                            ? dto.getCancelReason().trim() : "主办方取消活动");
                    event.setEventVersion(nextVersion(event));
                    event.setUpdateTime(now);
                    updateById(event);
                    publishEvent(event, organizer.getName(), EventMessageConstant.EVENT_CATALOG_CANCELLED, now);
                }
            } else {
                event.setEventStatus("PUBLISHED");
                event.setCancelReason(null);
                event.setEventVersion(nextVersion(event));
                event.setUpdateTime(now);
                updateById(event);
                publishEvent(event, organizer.getName(), EventMessageConstant.EVENT_CATALOG_PUBLISHED, now);
            }
        });
        invalidateCacheVersion();
    }

    @Override
    public EventDetailVO getOrganizerEvent(Long userId, Long eventId) {
        OrganizerProfile organizer = organizerService.requireByUserId(userId);
        EventInfo event = requireOwnedEvent(organizer, eventId);
        return buildOrganizerDetailVO(event, organizer);
    }

    @Override
    public EventDetailVO createOrganizerEvent(Long userId, OrganizerEventCreateDTO dto) {
        OrganizerProfile organizer = requireActiveOrganizer(userId);
        if (dto == null) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, "请求体不能为空");
        }
        validateOrganizerEventFields(dto.getTitle(), dto.getCategoryCode(), dto.getCityCode(),
                dto.getStartTime(), dto.getEndTime(), dto.getSaleStartTime(), dto.getSaleEndTime(),
                dto.getVenueName(), dto.getAddress());
        LocalDateTime now = TimeUtils.nowUtc();
        EventInfo event = new EventInfo();
        event.setOrganizerId(organizer.getId());
        event.setTitle(dto.getTitle().trim());
        event.setDescription(dto.getDescription());
        event.setCategoryCode(dto.getCategoryCode().trim().toUpperCase());
        event.setCoverObjectKey(dto.getCoverObjectKey());
        event.setStartTime(dto.getStartTime());
        event.setEndTime(dto.getEndTime());
        event.setTimezone(StringUtils.hasText(dto.getTimezone()) ? dto.getTimezone().trim() : "Asia/Shanghai");
        event.setVenueName(dto.getVenueName().trim());
        event.setAddress(dto.getAddress().trim());
        event.setCityCode(dto.getCityCode().trim());
        event.setLatitude(dto.getLatitude());
        event.setLongitude(dto.getLongitude());
        event.setSaleStartTime(dto.getSaleStartTime());
        event.setSaleEndTime(dto.getSaleEndTime());
        event.setCurrency(StringUtils.hasText(dto.getCurrency()) ? dto.getCurrency().trim().toUpperCase() : "CNY");
        event.setEventStatus("DRAFT");
        event.setSaleMode("NORMAL");
        event.setEventVersion(1);
        event.setRecommendWeight(0);
        event.setCreateTime(now);
        event.setUpdateTime(now);
        save(event);
        return buildOrganizerDetailVO(event, organizer);
    }

    @Override
    public EventDetailVO updateOrganizerEvent(Long userId, Long eventId, OrganizerEventUpdateDTO dto) {
        OrganizerProfile organizer = requireActiveOrganizer(userId);
        EventInfo event = requireOwnedEvent(organizer, eventId);
        if (dto == null) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, "请求体不能为空");
        }
        LocalDateTime now = TimeUtils.nowUtc();
        if ("CANCELLED".equals(event.getEventStatus()) || "ENDED".equals(event.getEventStatus())) {
            throw new BizException(ErrorCode.CATALOG_EVENT_NOT_EDITABLE, "活动已结束或已取消，不可编辑");
        }
        if ("PUBLISHED".equals(event.getEventStatus()) && event.getStartTime() != null
                && !now.isBefore(event.getStartTime())) {
            throw new BizException(ErrorCode.CATALOG_EVENT_NOT_EDITABLE, "活动已开始，不可编辑核心信息");
        }
        boolean changed = false;
        if (StringUtils.hasText(dto.getTitle()) && !dto.getTitle().trim().equals(event.getTitle())) {
            event.setTitle(dto.getTitle().trim());
            changed = true;
        }
        if (dto.getDescription() != null && !Objects.equals(dto.getDescription(), event.getDescription())) {
            event.setDescription(dto.getDescription());
            changed = true;
        }
        if (StringUtils.hasText(dto.getCategoryCode())) {
            String category = dto.getCategoryCode().trim().toUpperCase();
            if (CategoryEnum.fromCode(category) == null) {
                throw new BizException(ErrorCode.VALIDATION_ERROR, "分类编码不合法");
            }
            if (!category.equals(event.getCategoryCode())) {
                event.setCategoryCode(category);
                changed = true;
            }
        }
        if (dto.getCoverObjectKey() != null && !Objects.equals(dto.getCoverObjectKey(), event.getCoverObjectKey())) {
            event.setCoverObjectKey(dto.getCoverObjectKey());
            changed = true;
        }
        if (dto.getStartTime() != null && !dto.getStartTime().equals(event.getStartTime())) {
            event.setStartTime(dto.getStartTime());
            changed = true;
        }
        if (dto.getEndTime() != null && !dto.getEndTime().equals(event.getEndTime())) {
            event.setEndTime(dto.getEndTime());
            changed = true;
        }
        if (StringUtils.hasText(dto.getTimezone()) && !dto.getTimezone().trim().equals(event.getTimezone())) {
            event.setTimezone(dto.getTimezone().trim());
            changed = true;
        }
        if (StringUtils.hasText(dto.getVenueName()) && !dto.getVenueName().trim().equals(event.getVenueName())) {
            event.setVenueName(dto.getVenueName().trim());
            changed = true;
        }
        if (StringUtils.hasText(dto.getAddress()) && !dto.getAddress().trim().equals(event.getAddress())) {
            event.setAddress(dto.getAddress().trim());
            changed = true;
        }
        if (StringUtils.hasText(dto.getCityCode())) {
            String city = dto.getCityCode().trim();
            if (CityEnum.fromCode(city) == null) {
                throw new BizException(ErrorCode.VALIDATION_ERROR, "城市编码不合法");
            }
            if (!city.equals(event.getCityCode())) {
                event.setCityCode(city);
                changed = true;
            }
        }
        if (dto.getLatitude() != null && !dto.getLatitude().equals(event.getLatitude())) {
            event.setLatitude(dto.getLatitude());
            changed = true;
        }
        if (dto.getLongitude() != null && !dto.getLongitude().equals(event.getLongitude())) {
            event.setLongitude(dto.getLongitude());
            changed = true;
        }
        if (dto.getSaleStartTime() != null && !dto.getSaleStartTime().equals(event.getSaleStartTime())) {
            event.setSaleStartTime(dto.getSaleStartTime());
            changed = true;
        }
        if (dto.getSaleEndTime() != null && !dto.getSaleEndTime().equals(event.getSaleEndTime())) {
            event.setSaleEndTime(dto.getSaleEndTime());
            changed = true;
        }
        if (!StringUtils.hasText(event.getTitle()) || !StringUtils.hasText(event.getVenueName())
                || !StringUtils.hasText(event.getAddress())) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, "标题、场馆名称与地址不能为空");
        }
        if (event.getStartTime() == null || event.getEndTime() == null
                || !event.getEndTime().isAfter(event.getStartTime())) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, "结束时间必须晚于开始时间");
        }
        if (event.getSaleStartTime() == null || event.getSaleEndTime() == null
                || !event.getSaleEndTime().isAfter(event.getSaleStartTime())) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, "停售时间必须晚于开售时间");
        }
        if (!changed) {
            return buildOrganizerDetailVO(event, organizer);
        }
        boolean published = "PUBLISHED".equals(event.getEventStatus());
        if (published) {
            event.setEventVersion(nextVersion(event));
        }
        event.setUpdateTime(now);
        transactionTemplate.executeWithoutResult(status -> {
            updateById(event);
            if (published) {
                publishEvent(event, organizer.getName(), EventMessageConstant.EVENT_CATALOG_CHANGED, now);
            }
        });
        if (published) {
            invalidateCacheVersion();
        }
        return buildOrganizerDetailVO(event, organizer);
    }

    @Override
    public EventDetailVO publishOrganizerEvent(Long userId, Long eventId) {
        OrganizerProfile organizer = requireActiveOrganizer(userId);
        EventInfo event = requireOwnedEvent(organizer, eventId);
        if (!"DRAFT".equals(event.getEventStatus())) {
            throw new BizException(ErrorCode.CATALOG_EVENT_NOT_PUBLISHABLE, "仅草稿活动可发布");
        }
        LocalDateTime now = TimeUtils.nowUtc();
        if (event.getStartTime() == null || !event.getStartTime().isAfter(now)) {
            throw new BizException(ErrorCode.CATALOG_EVENT_NOT_PUBLISHABLE, "活动开始时间必须晚于当前时间");
        }
        if (event.getSaleStartTime() == null || event.getSaleEndTime() == null
                || !event.getSaleEndTime().isAfter(event.getSaleStartTime())) {
            throw new BizException(ErrorCode.CATALOG_EVENT_NOT_PUBLISHABLE, "售卖时间设置不合法");
        }
        TicketTypeSummaryQueryDTO query = new TicketTypeSummaryQueryDTO();
        query.setEventIds(Collections.singletonList(eventId));
        List<EventTicketTypeSummaryDTO> summaries = ResultUtils.requireOk(ticketTypeClient.listSummaries(query));
        List<TicketTypeBriefDTO> ticketTypes = new ArrayList<>();
        if (summaries != null) {
            for (EventTicketTypeSummaryDTO summary : summaries) {
                if (eventId.equals(summary.getEventId()) && summary.getTicketTypes() != null) {
                    ticketTypes.addAll(summary.getTicketTypes());
                    break;
                }
            }
        }
        if (ticketTypes.isEmpty()) {
            throw new BizException(ErrorCode.CATALOG_TICKET_TYPE_REQUIRED);
        }
        boolean hasPaidTicket = ticketTypes.stream()
                .anyMatch(item -> item.getPriceAmount() != null
                        && item.getPriceAmount().compareTo(BigDecimal.ZERO) > 0);
        if (hasPaidTicket && organizerService.findActivePayoutAccount(organizer.getId(), true, true) == null) {
            throw new BizException(ErrorCode.CATALOG_PAYOUT_ACCOUNT_REQUIRED);
        }
        transactionTemplate.executeWithoutResult(status -> {
            EventInfo latest = getById(eventId);
            if (latest == null || !"DRAFT".equals(latest.getEventStatus())) {
                throw new BizException(ErrorCode.CATALOG_EVENT_NOT_PUBLISHABLE, "活动状态已变化，无法发布");
            }
            latest.setEventStatus("PUBLISHED");
            latest.setCancelReason(null);
            latest.setEventVersion(1);
            latest.setUpdateTime(now);
            updateById(latest);
            publishEvent(latest, organizer.getName(), EventMessageConstant.EVENT_CATALOG_PUBLISHED, now);
            event.setEventStatus(latest.getEventStatus());
            event.setEventVersion(latest.getEventVersion());
            event.setCancelReason(null);
            event.setUpdateTime(now);
        });
        invalidateCacheVersion();
        return buildOrganizerDetailVO(event, organizer);
    }

    @Override
    @GlobalTransactional(name = "catalog-event-cancel", timeoutMills = 60000, rollbackFor = Exception.class)
    public EventDetailVO cancelOrganizerEvent(Long userId, Long eventId, OrganizerEventCancelDTO dto) {
        OrganizerProfile organizer = requireActiveOrganizer(userId);
        EventInfo event = requireOwnedEvent(organizer, eventId);
        if ("CANCELLED".equals(event.getEventStatus())) {
            return buildOrganizerDetailVO(event, organizer);
        }
        if ("ENDED".equals(event.getEventStatus())) {
            throw new BizException(ErrorCode.CATALOG_EVENT_NOT_EDITABLE, "活动已结束，不可取消");
        }
        LocalDateTime now = TimeUtils.nowUtc();
        String reason = dto != null && StringUtils.hasText(dto.getReason())
                ? dto.getReason().trim() : "主办方取消活动";
        int[] newVersion = new int[1];
        transactionTemplate.executeWithoutResult(status -> {
            EventInfo latest = getById(eventId);
            if (latest == null) {
                throw new BizException(ErrorCode.CATALOG_EVENT_NOT_FOUND);
            }
            if ("CANCELLED".equals(latest.getEventStatus())) {
                newVersion[0] = latest.getEventVersion() == null ? 1 : latest.getEventVersion();
                return;
            }
            int version = nextVersion(latest);
            latest.setEventStatus("CANCELLED");
            latest.setCancelReason(reason);
            latest.setEventVersion(version);
            latest.setUpdateTime(now);
            updateById(latest);
            publishEvent(latest, organizer.getName(), EventMessageConstant.EVENT_CATALOG_CANCELLED, now);
            newVersion[0] = version;
            event.setEventStatus("CANCELLED");
            event.setCancelReason(reason);
            event.setEventVersion(version);
            event.setUpdateTime(now);
        });
        StopSaleRequestDTO stopSaleRequest = new StopSaleRequestDTO();
        stopSaleRequest.setEventId(eventId);
        stopSaleRequest.setEventVersion(newVersion[0]);
        ResultUtils.requireOk(saleControlClient.stopSale(stopSaleRequest));
        invalidateCacheVersion();
        return buildOrganizerDetailVO(event, organizer);
    }

    private OrganizerProfile requireActiveOrganizer(Long userId) {
        OrganizerProfile organizer = organizerService.requireByUserId(userId);
        if (!"ACTIVE".equals(organizer.getOrganizerStatus())) {
            throw new BizException(ErrorCode.CATALOG_ORGANIZER_NOT_ACTIVE);
        }
        return organizer;
    }

    private EventInfo requireOwnedEvent(OrganizerProfile organizer, Long eventId) {
        EventInfo event = getById(eventId);
        if (event == null) {
            throw new BizException(ErrorCode.CATALOG_EVENT_NOT_FOUND);
        }
        if (!organizer.getId().equals(event.getOrganizerId())) {
            throw new BizException(ErrorCode.FORBIDDEN, "无权管理该活动");
        }
        return event;
    }

    private void validateOrganizerEventFields(String title, String categoryCode, String cityCode,
                                              LocalDateTime startTime, LocalDateTime endTime,
                                              LocalDateTime saleStartTime, LocalDateTime saleEndTime,
                                              String venueName, String address) {
        if (!StringUtils.hasText(title) || !StringUtils.hasText(venueName) || !StringUtils.hasText(address)) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, "标题、场馆名称与地址不能为空");
        }
        if (CategoryEnum.fromCode(categoryCode == null ? null : categoryCode.trim().toUpperCase()) == null) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, "分类编码不合法");
        }
        if (CityEnum.fromCode(cityCode == null ? null : cityCode.trim()) == null) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, "城市编码不合法");
        }
        if (startTime == null || endTime == null || !endTime.isAfter(startTime)) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, "结束时间必须晚于开始时间");
        }
        if (saleStartTime == null || saleEndTime == null || !saleEndTime.isAfter(saleStartTime)) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, "停售时间必须晚于开售时间");
        }
    }

    private EventDetailVO buildOrganizerDetailVO(EventInfo event, OrganizerProfile organizer) {
        List<String> galleryUrls = new ArrayList<>();
        List<EventMedia> galleryMedias = eventMediaMapper.selectList(new LambdaQueryWrapper<EventMedia>()
                .eq(EventMedia::getEventId, event.getId())
                .eq(EventMedia::getMediaType, "GALLERY")
                .orderByAsc(EventMedia::getSortNo)
                .orderByAsc(EventMedia::getId));
        for (EventMedia media : galleryMedias) {
            String url = storageService.presignedGetUrl(media.getObjectKey());
            if (url != null) {
                galleryUrls.add(url);
            }
        }
        boolean priceAvailable = true;
        List<TicketTypeBriefDTO> ticketTypes = new ArrayList<>();
        BigDecimal priceMin = null;
        BigDecimal priceMax = null;
        String currency = event.getCurrency();
        Result<List<EventTicketTypeSummaryDTO>> summaryResult = queryTicketSummaries(Collections.singletonList(event.getId()));
        if (summaryResult == null || !"OK".equals(summaryResult.getCode())) {
            priceAvailable = false;
        } else if (summaryResult.getData() != null) {
            for (EventTicketTypeSummaryDTO summary : summaryResult.getData()) {
                if (event.getId().equals(summary.getEventId())) {
                    priceMin = summary.getMinPrice();
                    priceMax = summary.getMaxPrice();
                    currency = summary.getCurrency() == null ? currency : summary.getCurrency();
                    ticketTypes = summary.getTicketTypes() == null ? new ArrayList<>() : summary.getTicketTypes();
                    break;
                }
            }
        }
        EventDetailVO vo = new EventDetailVO();
        vo.setId(event.getId());
        vo.setTitle(event.getTitle());
        vo.setDescription(event.getDescription());
        vo.setCategoryCode(event.getCategoryCode());
        vo.setCoverUrl(storageService.presignedGetUrl(event.getCoverObjectKey()));
        vo.setStartTime(event.getStartTime());
        vo.setEndTime(event.getEndTime());
        vo.setSaleStartTime(event.getSaleStartTime());
        vo.setSaleEndTime(event.getSaleEndTime());
        vo.setVenueName(event.getVenueName());
        vo.setAddress(event.getAddress());
        vo.setCityCode(event.getCityCode());
        vo.setOrganizerId(event.getOrganizerId());
        vo.setOrganizerName(organizer.getName());
        vo.setPriceMin(priceMin);
        vo.setPriceMax(priceMax);
        vo.setCurrency(currency);
        vo.setPriceAvailable(priceAvailable);
        vo.setEventStatus(event.getEventStatus());
        vo.setEventVersion(event.getEventVersion());
        vo.setCancelReason(event.getCancelReason());
        vo.setGalleryUrls(galleryUrls);
        vo.setTicketTypes(ticketTypes);
        OrganizerBriefVO brief = new OrganizerBriefVO();
        brief.setId(organizer.getId());
        brief.setName(organizer.getName());
        brief.setAvatarUrl(storageService.presignedGetUrl(organizer.getAvatarObjectKey()));
        brief.setBio(organizer.getBio());
        vo.setOrganizer(brief);
        return vo;
    }

    private EventPageVO queryEvents(EventQueryDTO query, Long organizerId) {
        int limit = normalizeLimit(query.getLimit());
        String scope = StringUtils.hasText(query.getScope()) ? query.getScope().trim().toLowerCase() : "upcoming";
        if (!"upcoming".equals(scope) && !"past".equals(scope)) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, "scope 仅支持 upcoming 或 past");
        }
        String keyword = StringUtils.hasText(query.getQ()) ? query.getQ().trim() : null;
        if (keyword != null && keyword.length() > 100) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, "搜索关键词过长");
        }
        List<String> categories = normalizeCategories(query.getCategory());
        LocalDateTime now = TimeUtils.nowUtc();
        LambdaQueryWrapper<EventInfo> wrapper = new LambdaQueryWrapper<>();
        if ("upcoming".equals(scope)) {
            wrapper.eq(EventInfo::getEventStatus, "PUBLISHED").gt(EventInfo::getEndTime, now);
        } else {
            wrapper.and(w -> w.eq(EventInfo::getEventStatus, "ENDED")
                    .or(x -> x.eq(EventInfo::getEventStatus, "PUBLISHED").lt(EventInfo::getEndTime, now)));
        }
        if (organizerId != null) {
            wrapper.eq(EventInfo::getOrganizerId, organizerId);
        }
        if (!categories.isEmpty()) {
            wrapper.in(EventInfo::getCategoryCode, categories);
        }
        if (query.getDateFrom() != null) {
            LocalDateTime from = query.getDateFrom().withOffsetSameInstant(ZoneOffset.UTC).toLocalDateTime();
            wrapper.gt(EventInfo::getEndTime, from);
        }
        if (query.getDateTo() != null) {
            LocalDateTime to = query.getDateTo().withOffsetSameInstant(ZoneOffset.UTC).toLocalDateTime();
            wrapper.lt(EventInfo::getStartTime, to);
        }
        if (StringUtils.hasText(query.getCity())) {
            wrapper.eq(EventInfo::getCityCode, query.getCity().trim());
        }
        BigDecimal latitude = query.getLat();
        BigDecimal longitude = query.getLng();
        BigDecimal radiusKm = query.getRadiusKm();
        boolean nearby = latitude != null && longitude != null;
        if (nearby) {
            if (radiusKm == null) {
                radiusKm = BigDecimal.valueOf(10);
            }
            if (radiusKm.compareTo(BigDecimal.ZERO) <= 0) {
                throw new BizException(ErrorCode.VALIDATION_ERROR, "radiusKm 必须大于 0");
            }
            double latDelta = radiusKm.doubleValue() / 111.32;
            double lngDelta = radiusKm.doubleValue()
                    / (111.32 * Math.max(0.1, Math.cos(Math.toRadians(latitude.doubleValue()))));
            wrapper.between(EventInfo::getLatitude, latitude.doubleValue() - latDelta,
                            latitude.doubleValue() + latDelta)
                    .between(EventInfo::getLongitude, longitude.doubleValue() - lngDelta,
                            longitude.doubleValue() + lngDelta);
        }
        if (keyword != null) {
            List<Long> organizerIds = matchingOrganizerIds(keyword);
            String searchTerm = BOOLEAN_MODE_SPECIAL.matcher(keyword).replaceAll(" ").trim();
            boolean fullText = keyword.length() >= 2 && !searchTerm.isEmpty();
            String effectiveSearch = fullText ? searchTerm : keyword;
            wrapper.and(w -> {
                if (fullText) {
                    w.apply("MATCH(title, description, venue_name) AGAINST ({0} IN BOOLEAN MODE)", effectiveSearch);
                } else {
                    w.likeRight(EventInfo::getTitle, effectiveSearch)
                            .or().likeRight(EventInfo::getVenueName, effectiveSearch);
                }
                if (!organizerIds.isEmpty()) {
                    w.or().in(EventInfo::getOrganizerId, organizerIds);
                }
            });
        }
        List<EventInfo> candidates = baseMapper.selectList(wrapper.last("LIMIT " + CANDIDATE_LIMIT));
        String city = StringUtils.hasText(query.getCity()) ? query.getCity().trim() : null;
        candidates.sort(recommendComparator(city));
        if (nearby) {
            List<EventInfo> filtered = new ArrayList<>();
            for (EventInfo event : candidates) {
                if (event.getLatitude() == null || event.getLongitude() == null) {
                    continue;
                }
                double distance = haversineKm(latitude.doubleValue(), longitude.doubleValue(),
                        event.getLatitude().doubleValue(), event.getLongitude().doubleValue());
                if (distance <= radiusKm.doubleValue()) {
                    filtered.add(event);
                }
            }
            candidates = filtered;
        }
        List<Long> eventIds = new ArrayList<>(candidates.size());
        for (EventInfo event : candidates) {
            eventIds.add(event.getId());
        }
        Map<Long, String> organizerNames = new HashMap<>();
        Set<Long> orgIds = new LinkedHashSet<>();
        for (EventInfo event : candidates) {
            orgIds.add(event.getOrganizerId());
        }
        if (!orgIds.isEmpty()) {
            for (OrganizerProfile profile : organizerService.listByIds(orgIds)) {
                organizerNames.put(profile.getId(), profile.getName());
            }
        }
        boolean priceAvailable = true;
        Map<Long, EventTicketTypeSummaryDTO> summaries = new HashMap<>();
        if (!eventIds.isEmpty()) {
            Result<List<EventTicketTypeSummaryDTO>> summaryResult = queryTicketSummaries(eventIds);
            if (summaryResult == null || !"OK".equals(summaryResult.getCode())) {
                priceAvailable = false;
            } else if (summaryResult.getData() != null) {
                for (EventTicketTypeSummaryDTO summary : summaryResult.getData()) {
                    summaries.put(summary.getEventId(), summary);
                }
            }
        }
        List<EventSummaryVO> allItems = new ArrayList<>(candidates.size());
        for (EventInfo event : candidates) {
            EventTicketTypeSummaryDTO summary = summaries.get(event.getId());
            EventSummaryVO vo = toSummary(event, organizerNames.get(event.getOrganizerId()),
                    summary, priceAvailable);
            allItems.add(vo);
        }
        if (priceAvailable && (query.getMinPrice() != null || query.getMaxPrice() != null)) {
            List<EventSummaryVO> priceFiltered = new ArrayList<>();
            for (EventSummaryVO vo : allItems) {
                if (vo.getPriceMin() == null) {
                    continue;
                }
                if (query.getMinPrice() != null && vo.getPriceMin().compareTo(query.getMinPrice()) < 0) {
                    continue;
                }
                if (query.getMaxPrice() != null && vo.getPriceMin().compareTo(query.getMaxPrice()) > 0) {
                    continue;
                }
                priceFiltered.add(vo);
            }
            allItems = priceFiltered;
        }
        int total = allItems.size();
        int startIndex = 0;
        if (StringUtils.hasText(query.getCursor())) {
            Long cursorId = decodeCursor(query.getCursor());
            startIndex = 0;
            for (int i = 0; i < allItems.size(); i++) {
                if (Objects.equals(allItems.get(i).getId(), cursorId)) {
                    startIndex = i + 1;
                    break;
                }
            }
        }
        int endIndex = Math.min(startIndex + limit, total);
        List<EventSummaryVO> pageItems = startIndex >= total
                ? new ArrayList<>() : new ArrayList<>(allItems.subList(startIndex, endIndex));
        boolean hasMore = endIndex < total;
        EventPageVO page = new EventPageVO();
        page.setItems(pageItems);
        page.setTotal(total);
        page.setHasMore(hasMore);
        page.setNextCursor(hasMore && !pageItems.isEmpty()
                ? encodeCursor(pageItems.get(pageItems.size() - 1).getId()) : null);
        return page;
    }

    private EventSummaryVO toSummary(EventInfo event, String organizerName,
                                     EventTicketTypeSummaryDTO summary, boolean priceAvailable) {
        EventSummaryVO vo = new EventSummaryVO();
        vo.setId(event.getId());
        vo.setTitle(event.getTitle());
        vo.setCategoryCode(event.getCategoryCode());
        vo.setCoverUrl(storageService.presignedGetUrl(event.getCoverObjectKey()));
        vo.setStartTime(event.getStartTime());
        vo.setEndTime(event.getEndTime());
        vo.setSaleStartTime(event.getSaleStartTime());
        vo.setSaleEndTime(event.getSaleEndTime());
        vo.setVenueName(event.getVenueName());
        vo.setAddress(event.getAddress());
        vo.setCityCode(event.getCityCode());
        vo.setOrganizerId(event.getOrganizerId());
        vo.setOrganizerName(organizerName);
        if (priceAvailable && summary != null) {
            vo.setPriceMin(summary.getMinPrice());
            vo.setPriceMax(summary.getMaxPrice());
            vo.setCurrency(summary.getCurrency() == null ? event.getCurrency() : summary.getCurrency());
        } else {
            vo.setCurrency(event.getCurrency());
        }
        vo.setPriceAvailable(priceAvailable);
        vo.setEventStatus(event.getEventStatus());
        vo.setEventVersion(event.getEventVersion());
        return vo;
    }

    private EventSnapshotDTO toSnapshot(EventInfo event, OrganizerProfile organizer) {
        EventSnapshotDTO dto = new EventSnapshotDTO();
        dto.setId(event.getId());
        dto.setTitle(event.getTitle());
        dto.setDescription(event.getDescription());
        dto.setCategoryCode(event.getCategoryCode());
        dto.setCoverObjectKey(event.getCoverObjectKey());
        dto.setCoverUrl(storageService.presignedGetUrl(event.getCoverObjectKey()));
        dto.setOrganizerId(event.getOrganizerId());
        dto.setOrganizerUserId(organizer == null ? null : organizer.getUserId());
        dto.setOrganizerName(organizer == null ? null : organizer.getName());
        dto.setStartTime(event.getStartTime());
        dto.setEndTime(event.getEndTime());
        dto.setSaleStartTime(event.getSaleStartTime());
        dto.setSaleEndTime(event.getSaleEndTime());
        dto.setVenueName(event.getVenueName());
        dto.setAddress(event.getAddress());
        dto.setCityCode(event.getCityCode());
        dto.setEventStatus(event.getEventStatus());
        dto.setEventVersion(event.getEventVersion());
        dto.setCancelReason(event.getCancelReason());
        return dto;
    }

    private void publishEvent(EventInfo event, String organizerName, String eventType, LocalDateTime occurredTime) {
        CatalogEventDTO dto = new CatalogEventDTO();
        dto.setEventId(event.getId());
        dto.setEventVersion(event.getEventVersion());
        dto.setOrganizerId(event.getOrganizerId());
        dto.setOrganizerName(organizerName);
        dto.setTitle(event.getTitle());
        dto.setCategoryCode(event.getCategoryCode());
        dto.setCoverObjectKey(event.getCoverObjectKey());
        dto.setStartTime(event.getStartTime());
        dto.setEndTime(event.getEndTime());
        dto.setSaleStartTime(event.getSaleStartTime());
        dto.setSaleEndTime(event.getSaleEndTime());
        dto.setVenueName(event.getVenueName());
        dto.setAddress(event.getAddress());
        dto.setCityCode(event.getCityCode());
        dto.setEventStatus(event.getEventStatus());
        dto.setSaleMode(event.getSaleMode());
        dto.setCancelReason(event.getCancelReason());
        dto.setOccurredTime(occurredTime);
        outboxService.append("EVENT", String.valueOf(event.getId()), eventType, dto);
    }

    private List<Long> matchingOrganizerIds(String keyword) {
        List<Long> ids = new ArrayList<>();
        if (keyword == null || keyword.isEmpty()) {
            return ids;
        }
        LambdaQueryWrapper<OrganizerProfile> wrapper = new LambdaQueryWrapper<>();
        String searchTerm = BOOLEAN_MODE_SPECIAL.matcher(keyword).replaceAll(" ").trim();
        if (keyword.length() >= 2 && !searchTerm.isEmpty()) {
            wrapper.apply("MATCH(name) AGAINST ({0} IN BOOLEAN MODE)", searchTerm);
        } else {
            wrapper.likeRight(OrganizerProfile::getName, keyword);
        }
        List<OrganizerProfile> profiles = organizerService.list(wrapper.last("LIMIT 100"));
        for (OrganizerProfile profile : profiles) {
            ids.add(profile.getId());
        }
        return ids;
    }

    private Result<List<EventTicketTypeSummaryDTO>> queryTicketSummaries(List<Long> eventIds) {
        TicketTypeSummaryQueryDTO query = new TicketTypeSummaryQueryDTO();
        query.setEventIds(eventIds);
        try {
            return ticketTypeClient.listSummaries(query);
        } catch (Exception e) {
            log.warn("调用票务服务查询票档摘要失败 eventIds={}", eventIds, e);
            return null;
        }
    }

    private List<String> normalizeCategories(List<String> raw) {
        List<String> categories = new ArrayList<>();
        if (raw == null || raw.isEmpty()) {
            return categories;
        }
        Set<String> distinct = new LinkedHashSet<>();
        for (String value : raw) {
            if (!StringUtils.hasText(value)) {
                continue;
            }
            for (String part : value.split(",")) {
                String code = part.trim();
                if (code.isEmpty()) {
                    continue;
                }
                if (CategoryEnum.fromCode(code) == null) {
                    throw new BizException(ErrorCode.VALIDATION_ERROR, "分类编码不合法: " + code);
                }
                distinct.add(code);
            }
        }
        categories.addAll(distinct);
        return categories;
    }

    private int normalizeLimit(Integer limit) {
        if (limit == null) {
            return DEFAULT_LIMIT;
        }
        if (limit < 1 || limit > MAX_LIMIT) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, "limit 需在 1~" + MAX_LIMIT + " 之间");
        }
        return limit;
    }

    private Comparator<EventInfo> recommendComparator(String city) {
        return (left, right) -> {
            int leftBucket = city != null && city.equals(left.getCityCode()) ? 0 : 1;
            int rightBucket = city != null && city.equals(right.getCityCode()) ? 0 : 1;
            if (city != null && leftBucket != rightBucket) {
                return Integer.compare(leftBucket, rightBucket);
            }
            int weightLeft = left.getRecommendWeight() == null ? 0 : left.getRecommendWeight();
            int weightRight = right.getRecommendWeight() == null ? 0 : right.getRecommendWeight();
            if (weightLeft != weightRight) {
                return Integer.compare(weightRight, weightLeft);
            }
            int startCompare = left.getStartTime().compareTo(right.getStartTime());
            if (startCompare != 0) {
                return startCompare;
            }
            return Long.compare(right.getId(), left.getId());
        };
    }

    private double haversineKm(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return 2 * EARTH_RADIUS_KM * Math.asin(Math.min(1, Math.sqrt(a)));
    }

    private int nextVersion(EventInfo event) {
        return (event.getEventVersion() == null ? 0 : event.getEventVersion()) + 1;
    }

    private String encodeCursor(Long id) {
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(String.valueOf(id).getBytes(StandardCharsets.UTF_8));
    }

    private Long decodeCursor(String cursor) {
        try {
            byte[] decoded = Base64.getUrlDecoder().decode(cursor.trim());
            return Long.valueOf(new String(decoded, StandardCharsets.UTF_8));
        } catch (IllegalArgumentException e) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, "cursor 不合法");
        }
    }

    private boolean isCacheable(EventQueryDTO query) {
        return !StringUtils.hasText(query.getQ())
                && !StringUtils.hasText(query.getCursor())
                && (query.getCategory() == null || query.getCategory().isEmpty())
                && query.getDateFrom() == null
                && query.getDateTo() == null
                && query.getLat() == null
                && query.getLng() == null
                && query.getMinPrice() == null
                && query.getMaxPrice() == null
                && (!StringUtils.hasText(query.getScope()) || "upcoming".equalsIgnoreCase(query.getScope().trim()));
    }

    private String homeCacheKey(EventQueryDTO query) {
        String version = cacheVersion();
        if (version == null) {
            return null;
        }
        String city = StringUtils.hasText(query.getCity()) ? query.getCity().trim() : "all";
        int limit = query.getLimit() == null ? DEFAULT_LIMIT : query.getLimit();
        return CACHE_PREFIX + "v" + version + ":home:" + city + ":" + limit;
    }

    private String detailCacheKey(Long eventId) {
        String version = cacheVersion();
        return version == null ? null : CACHE_PREFIX + "v" + version + ":detail:" + eventId;
    }

    private String cacheVersion() {
        try {
            String version = stringRedisTemplate.opsForValue().get(CACHE_VERSION_KEY);
            return version == null ? "0" : version;
        } catch (Exception e) {
            log.debug("Redis 不可用，跳过活动缓存 versionKey", e);
            return null;
        }
    }

    private void invalidateCacheVersion() {
        try {
            stringRedisTemplate.opsForValue().increment(CACHE_VERSION_KEY);
        } catch (Exception e) {
            log.warn("活动缓存版本更新失败，等待旧缓存 TTL 自然过期", e);
        }
    }

    private <T> T readCache(String key) {
        if (key == null) {
            return null;
        }
        try {
            String json = stringRedisTemplate.opsForValue().get(key);
            if (!StringUtils.hasText(json)) {
                return null;
            }
            @SuppressWarnings("unchecked")
            Class<T> type = key.contains(":detail:") ? (Class<T>) EventDetailVO.class : (Class<T>) EventPageVO.class;
            return objectMapper.readValue(json, type);
        } catch (Exception e) {
            log.debug("读取活动缓存失败 key={}", key, e);
            return null;
        }
    }

    private void writeCache(String key, Object value) {
        if (key == null) {
            return;
        }
        try {
            long ttlSeconds = 60 + ThreadLocalRandom.current().nextInt(31);
            stringRedisTemplate.opsForValue().set(key, objectMapper.writeValueAsString(value),
                    Duration.ofSeconds(ttlSeconds));
        } catch (Exception e) {
            log.debug("写入活动缓存失败 key={}", key, e);
        }
    }
}
