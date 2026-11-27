package com.learnhub.dto.announcement;

import java.util.List;

/** @param canPost the viewer is the course trainer or an admin */
public record AnnouncementListDto(List<AnnouncementDto> items, boolean canPost) {
}
