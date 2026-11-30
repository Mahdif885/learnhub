package com.learnhub.dto.liveclass;

import java.util.List;

/**
 * @param upcoming    classes not finished yet, soonest first
 * @param past        finished classes, most recent first (20 at most)
 * @param canSchedule the viewer is the course trainer or an admin
 */
public record LiveClassListDto(List<LiveClassDto> upcoming, List<LiveClassDto> past, boolean canSchedule) {
}
