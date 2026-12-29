package com.evenro.eventbooking.core.network.dto

import com.evenro.eventbooking.core.model.AppNotification
import com.evenro.eventbooking.core.model.Order
import com.evenro.eventbooking.core.model.OrderItem
import com.evenro.eventbooking.core.model.OrderPage
import com.evenro.eventbooking.core.model.PayInfo
import com.evenro.eventbooking.core.model.Ticket
import com.evenro.eventbooking.core.model.VoucherCheck

import com.evenro.eventbooking.core.model.AuthSession
import com.evenro.eventbooking.core.model.EventDetail
import com.evenro.eventbooking.core.model.EventPage
import com.evenro.eventbooking.core.model.EventSummary
import com.evenro.eventbooking.core.model.NotificationPage
import com.evenro.eventbooking.core.model.Organizer
import com.evenro.eventbooking.core.model.OrganizerBrief
import com.evenro.eventbooking.core.model.ReminderRule
import com.evenro.eventbooking.core.model.SubscriberCount
import com.evenro.eventbooking.core.model.Subscription
import com.evenro.eventbooking.core.model.SubscriptionStatus
import com.evenro.eventbooking.core.model.TargetSnapshot
import com.evenro.eventbooking.core.model.TicketType
import com.evenro.eventbooking.core.model.UserProfile

/** DTO → 领域模型转换。 */

fun UserProfileDto.toDomain(): UserProfile = UserProfile(
    id = id,
    email = email,
    displayName = displayName,
    avatarUrl = avatarUrl,
    birthDate = birthDate,
    cityCode = cityCode,
    cityName = cityName,
    countryCode = countryCode,
    bio = bio,
    interests = interests,
    onboardingCompleted = onboardingCompleted,
    emailVerified = emailVerified,
)

fun UserProfile.toDto(): UserProfileDto = UserProfileDto(
    id = id,
    email = email,
    displayName = displayName,
    avatarUrl = avatarUrl,
    birthDate = birthDate,
    cityCode = cityCode,
    cityName = cityName,
    countryCode = countryCode,
    bio = bio,
    interests = interests,
    onboardingCompleted = onboardingCompleted,
    emailVerified = emailVerified,
)

fun TokenDto.toDomain(): AuthSession = AuthSession(
    accessToken = accessToken,
    refreshToken = refreshToken,
    expiresInSeconds = expiresInSeconds,
    user = user.toDomain(),
)

fun EventSummaryDto.toDomain(): EventSummary = EventSummary(
    id = id,
    title = title,
    categoryCode = categoryCode,
    coverUrl = coverUrl,
    startTime = startTime,
    endTime = endTime,
    saleStartTime = saleStartTime,
    saleEndTime = saleEndTime,
    venueName = venueName,
    address = address,
    cityCode = cityCode,
    organizerId = organizerId,
    organizerName = organizerName,
    priceMin = priceMin,
    priceMax = priceMax,
    currency = currency,
    priceAvailable = priceAvailable,
    eventStatus = eventStatus,
    eventVersion = eventVersion,
)

fun EventPageDto.toDomain(): EventPage = EventPage(
    items = items.map { it.toDomain() },
    total = total,
    nextCursor = nextCursor,
    hasMore = hasMore,
)

fun OrganizerBriefDto.toDomain(): OrganizerBrief = OrganizerBrief(
    id = id,
    name = name,
    avatarUrl = avatarUrl,
    bio = bio,
)

fun TicketTypeDto.toDomain(): TicketType = TicketType(
    id = id,
    eventId = eventId,
    name = name,
    description = description,
    priceAmount = priceAmount,
    currency = currency,
    saleStartTime = saleStartTime,
    saleEndTime = saleEndTime,
    minPerOrder = minPerOrder,
    maxPerOrder = maxPerOrder,
    saleStatus = saleStatus,
    remainingStock = remainingStock,
    active = active,
)

fun EventDetailDto.toDomain(): EventDetail = EventDetail(
    summary = EventSummary(
        id = id,
        title = title,
        categoryCode = categoryCode,
        coverUrl = coverUrl,
        startTime = startTime,
        endTime = endTime,
        saleStartTime = saleStartTime,
        saleEndTime = saleEndTime,
        venueName = venueName,
        address = address,
        cityCode = cityCode,
        organizerId = organizerId,
        organizerName = organizerName,
        priceMin = priceMin,
        priceMax = priceMax,
        currency = currency,
        priceAvailable = priceAvailable,
        eventStatus = eventStatus,
        eventVersion = eventVersion,
    ),
    description = description,
    cancelReason = cancelReason,
    organizer = organizer.toDomain(),
    galleryUrls = galleryUrls,
    ticketTypes = ticketTypes.map { it.toDomain() },
)

fun OrganizerDto.toDomain(): Organizer = Organizer(
    id = id,
    name = name,
    bio = bio,
    avatarUrl = avatarUrl,
    organizerStatus = organizerStatus,
    eventCount = eventCount,
)

fun RuleDto.toDomain(): ReminderRule = ReminderRule(
    id = id,
    ruleCode = ruleCode,
    offsetMinutes = offsetMinutes,
    enabled = enabled,
    mandatory = mandatory,
)

fun TargetSnapshotDto.toDomain(): TargetSnapshot = TargetSnapshot(
    id = id,
    targetType = targetType,
    title = title,
    coverUrl = coverUrl,
    subtitle = subtitle,
    startTime = startTime,
    endTime = endTime,
    saleStartTime = saleStartTime,
    saleEndTime = saleEndTime,
    cityCode = cityCode,
    venueName = venueName,
    eventVersion = eventVersion,
    eventStatus = eventStatus,
    organizerName = organizerName,
    organizerAvatarUrl = organizerAvatarUrl,
    organizerBio = organizerBio,
)

fun SubscriptionDto.toDomain(): Subscription = Subscription(
    id = id,
    targetType = targetType,
    targetId = targetId,
    subscriptionStatus = subscriptionStatus,
    createTime = createTime,
    target = target?.toDomain(),
    rules = rules.map { it.toDomain() },
)

fun SubscriptionStatusDto.toDomain(): SubscriptionStatus = SubscriptionStatus(
    subscribed = subscribed,
    subscriptionId = subscriptionId,
    rules = rules.map { it.toDomain() },
)

fun SubscriberCountDto.toDomain(): SubscriberCount = SubscriberCount(
    organizerId = organizerId,
    count = count,
)

fun NotificationDto.toDomain(): AppNotification = AppNotification(
    id = id,
    notificationType = notificationType,
    templateCode = templateCode,
    title = title,
    content = content,
    targetType = targetType,
    targetId = targetId,
    routePath = routePath,
    read = read,
    createTime = createTime,
    readTime = readTime,
)

fun NotificationPageDto.toDomain(): NotificationPage = NotificationPage(
    items = items.map { it.toDomain() },
    nextCursor = nextCursor,
    hasMore = hasMore,
    unreadCount = unreadCount,
)

fun OrderItemDto.toDomain(): OrderItem = OrderItem(
    ticketTypeId = ticketTypeId,
    ticketTypeName = ticketTypeName,
    quantity = quantity,
    unitAmount = unitAmount,
    subtotalAmount = subtotalAmount,
)

fun OrderDto.toDomain(): Order = Order(
    id = id,
    orderNo = orderNo,
    orderStatus = orderStatus,
    canPay = canPay,
    closeReason = closeReason,
    eventId = eventId,
    eventTitle = eventTitle,
    coverUrl = coverUrl,
    venueName = venueName,
    startTime = startTime,
    endTime = endTime,
    items = items.map { it.toDomain() },
    itemCount = itemCount,
    totalAmount = totalAmount,
    discountAmount = discountAmount,
    payableAmount = payableAmount,
    paidAmount = paidAmount,
    currency = currency,
    voucherCode = voucherCode,
    expireTime = expireTime,
    paidTime = paidTime,
    closedTime = closedTime,
    createTime = createTime,
)

fun OrderPageDto.toDomain(): OrderPage = OrderPage(
    items = items.map { it.toDomain() },
    nextCursor = nextCursor,
    hasMore = hasMore,
)

fun PayDto.toDomain(): PayInfo = PayInfo(
    orderId = orderId,
    orderNo = orderNo,
    paymentNo = paymentNo,
    channel = channel,
    paymentStatus = paymentStatus,
    amount = amount,
    mock = mock,
    payParams = payParams ?: emptyMap(),
)

fun VoucherValidateDto.toDomain(): VoucherCheck = VoucherCheck(
    valid = valid,
    code = code,
    name = name,
    discountAmount = discountAmount,
    message = message,
)

fun TicketDto.toDomain(): Ticket = Ticket(
    id = id,
    ticketNo = ticketNo,
    ticketCode = ticketCode,
    orderId = orderId,
    orderNo = orderNo,
    eventId = eventId,
    ticketTypeId = ticketTypeId,
    ticketTypeName = ticketTypeName,
    ticketStatus = ticketStatus,
    eventTitle = eventTitle,
    venueName = venueName,
    startTime = startTime,
    endTime = endTime,
    coverUrl = coverUrl,
    issuedTime = issuedTime,
    usedTime = usedTime,
)
