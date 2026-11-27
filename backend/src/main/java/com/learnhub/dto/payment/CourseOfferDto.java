package com.learnhub.dto.payment;

/**
 * What the viewer of a course page can do about its price.
 *
 * @param paid      the course has a price
 * @param purchased the viewer bought it
 * @param premium   the viewer has Premium right now (paid courses included)
 * @param canLearn  the viewer may open its lessons now
 */
public record CourseOfferDto(boolean paid, Integer priceCents, boolean purchased, boolean premium, boolean canLearn) {}
