package com.learnhub.dto;

import java.util.List;

public record NotificationListDto(List<NotificationMessage> items, long unreadCount) {}
