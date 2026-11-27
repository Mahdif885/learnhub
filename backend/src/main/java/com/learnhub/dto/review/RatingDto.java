package com.learnhub.dto.review;

/** Average rating and number of reviews, shown on course cards. Average is null without review. */
public record RatingDto(Double average, long count) {

    public static final RatingDto NONE = new RatingDto(null, 0);

    /** From the {@code [average, count]} row of {@code CourseReviewRepository.stats}; average rounded to 0.1. */
    public static RatingDto fromStats(java.util.List<Object[]> rows) {
        if (rows.isEmpty() || rows.getFirst()[0] == null) {
            return NONE;
        }
        Object[] row = rows.getFirst();
        return new RatingDto(Math.round(((Number) row[0]).doubleValue() * 10) / 10.0, ((Number) row[1]).longValue());
    }
}
