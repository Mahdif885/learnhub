package com.learnhub.service;

import com.learnhub.domain.Course;
import com.learnhub.domain.CourseStatus;
import com.learnhub.domain.Role;
import com.learnhub.domain.User;
import com.learnhub.dto.review.ReviewDto;
import com.learnhub.dto.trainer.TrainerProfileDto;
import com.learnhub.exception.ApiException;
import com.learnhub.repository.CourseRepository;
import com.learnhub.repository.CourseReviewRepository;
import com.learnhub.repository.EnrollmentRepository;
import com.learnhub.repository.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Public trainer pages: who they are, their published courses, what learners say. Only accounts that teach
 * (trainers, or admins with published courses) have one; disabled accounts do not.
 */
@Service
@Transactional(readOnly = true)
public class TrainerProfileService {

    private final UserRepository users;
    private final CourseRepository courses;
    private final EnrollmentRepository enrollments;
    private final CourseReviewRepository reviews;
    private final CourseMapper mapper;

    public TrainerProfileService(UserRepository users, CourseRepository courses, EnrollmentRepository enrollments,
                                 CourseReviewRepository reviews, CourseMapper mapper) {
        this.users = users;
        this.courses = courses;
        this.enrollments = enrollments;
        this.reviews = reviews;
        this.mapper = mapper;
    }

    public TrainerProfileDto profile(Long trainerId) {
        User trainer = users.findById(trainerId).filter(User::isEnabled)
                .orElseThrow(() -> ApiException.notFound("Formateur introuvable"));
        List<Course> published = courses.findByTrainerIdAndStatusOrderByPublishedAtDesc(trainerId, CourseStatus.PUBLISHED);
        if (trainer.getRole() == Role.APPRENANT || (trainer.getRole() == Role.ADMIN && published.isEmpty())) {
            throw ApiException.notFound("Formateur introuvable");
        }
        Object[] stats = reviews.trainerStats(trainerId).stream().findFirst().orElse(new Object[]{null, 0L});
        Double average = stats[0] == null ? null : Math.round(((Number) stats[0]).doubleValue() * 10) / 10.0;
        long count = stats[1] == null ? 0 : ((Number) stats[1]).longValue();

        // Skills taught, most frequent first
        Map<String, Integer> skills = new LinkedHashMap<>();
        for (Course course : published) {
            for (String skill : CourseTexts.skills(course.getSkills())) {
                skills.merge(skill, 1, Integer::sum);
            }
        }
        List<String> topSkills = skills.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(12).map(Map.Entry::getKey).toList();

        var latest = reviews.latestForTrainer(trainerId, PageRequest.of(0, 6)).stream()
                .map(r -> new TrainerProfileDto.TrainerReviewDto(ReviewDto.from(r, null), r.getCourse().getTitle(), r.getCourse().getSlug()))
                .toList();
        return new TrainerProfileDto(trainer.getId(), trainer.getFirstName(), trainer.getLastName(), trainer.getBio(),
                trainer.getCreatedAt(), published.size(), enrollments.countLearnersOfTrainer(trainerId), average, count,
                topSkills, published.stream().map(mapper::summary).toList(), latest);
    }
}
