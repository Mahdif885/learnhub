package com.learnhub.dto.course;

import java.util.List;

public record ModuleDto(Long id, String title, String description, int position,
                        List<LessonSummaryDto> lessons, List<QuizSummaryDto> quizzes) {}
