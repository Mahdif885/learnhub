package com.learnhub.dto.qa;

import java.util.List;

/**
 * Questions of a lesson.
 *
 * @param canAsk      the current user may ask, answer and vote: enrolled with access, or a course editor
 * @param canModerate the current user may delete any question or answer: course trainer or administrator
 */
public record QuestionListDto(List<QuestionDto> items, boolean canAsk, boolean canModerate) {
}
