package com.learnhub.service;

import com.learnhub.domain.Course;
import com.learnhub.domain.CourseLevel;
import com.learnhub.domain.CourseStatus;
import com.learnhub.dto.PageDto;
import com.learnhub.dto.course.CategoryDto;
import com.learnhub.dto.course.CourseDetailDto;
import com.learnhub.dto.payment.CourseOfferDto;
import com.learnhub.dto.course.CourseSummaryDto;
import com.learnhub.exception.ApiException;
import com.learnhub.repository.CategoryRepository;
import com.learnhub.repository.CourseRepository;
import com.learnhub.repository.EnrollmentRepository;
import com.learnhub.security.AppUserPrincipal;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

/** Public side of courses: categories, catalog search and course pages. */
@Service
@Transactional(readOnly = true)
public class CatalogService {

    public static final int MAX_PAGE_SIZE = 50;

    private final CourseRepository courses;
    private final CategoryRepository categories;
    private final CourseMapper mapper;
    private final CourseAccess access;
    private final EnrollmentRepository enrollments;
    private final ProgressService progress;

    public CatalogService(CourseRepository courses, CategoryRepository categories, CourseMapper mapper, CourseAccess access,
                          EnrollmentRepository enrollments, ProgressService progress) {
        this.courses = courses;
        this.categories = categories;
        this.mapper = mapper;
        this.access = access;
        this.enrollments = enrollments;
        this.progress = progress;
    }

    public List<CategoryDto> categories() {
        return categories.findAll(Sort.by("name")).stream().map(CategoryDto::from).toList();
    }

    /**
     * Published courses, newest first.
     *
     * @param query     words searched in title, short description and skills (optional)
     * @param category  category slug (optional)
     * @param level     BEGINNER, INTERMEDIATE or ADVANCED (optional)
     */
    public PageDto<CourseSummaryDto> search(String query, String category, String level, int page, int size) {
        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
            throw ApiException.badRequest("page doit être >= 0 et size entre 1 et " + MAX_PAGE_SIZE);
        }
        Specification<Course> spec = (root, q, cb) -> cb.equal(root.get("status"), CourseStatus.PUBLISHED);

        if (query != null && !query.isBlank()) {
            String like = "%" + escapeLike(query.trim().toLowerCase(Locale.ROOT)) + "%";
            spec = spec.and((root, q, cb) -> cb.or(
                    cb.like(cb.lower(root.get("title")), like, '\\'),
                    cb.like(cb.lower(root.get("shortDescription")), like, '\\'),
                    cb.like(cb.lower(root.get("skills")), like, '\\')));
        }
        if (category != null && !category.isBlank()) {
            spec = spec.and((root, q, cb) -> cb.equal(root.get("category").get("slug"), category));
        }
        if (level != null && !level.isBlank()) {
            CourseLevel parsed = parseLevel(level);
            spec = spec.and((root, q, cb) -> cb.equal(root.get("level"), parsed));
        }

        var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "publishedAt").and(Sort.by("id")));
        return PageDto.of(courses.findAll(spec, pageable), mapper::summary);
    }

    /** Course page. Drafts are only visible to their trainer and admins (404 for everyone else). */
    public CourseDetailDto bySlug(String slug, AppUserPrincipal viewer) {
        Course course = courses.findBySlug(slug)
                .filter(c -> access.canView(c, viewer))
                .orElseThrow(() -> ApiException.notFound("Cours introuvable"));
        var enrollment = viewer == null ? null : enrollments.findByUserIdAndCourseId(viewer.id(), course.getId()).orElse(null);
        var offer = new CourseOfferDto(course.isPaid(), course.isPaid() ? course.getPriceCents() : null,
                access.purchased(course, viewer), access.premium(viewer), access.canLearn(course, viewer));
        return mapper.detail(course, enrollment != null, access.canEdit(course, viewer),
                enrollment == null ? null : progress.courseProgress(enrollment), offer);
    }

    private static CourseLevel parseLevel(String level) {
        try {
            return CourseLevel.valueOf(level.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest("Niveau inconnu : " + level);
        }
    }

    /** Searching for "100%" must look for a literal percent sign. */
    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
