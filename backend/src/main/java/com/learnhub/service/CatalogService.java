package com.learnhub.service;

import com.learnhub.domain.CourseReview;
import com.learnhub.domain.Enrollment;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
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

    /** Catalog order. */
    public enum CatalogSort { NEWEST, POPULAR, RATING, PRICE }

    /**
     * Published courses.
     *
     * @param query     words searched in title, short description and skills (optional)
     * @param category  category slug (optional)
     * @param level     BEGINNER, INTERMEDIATE or ADVANCED (optional)
     * @param price     {@code free} or {@code paid} (optional)
     * @param sort      newest (default), popular (most learners), rating (best rated), price (cheapest first)
     */
    public PageDto<CourseSummaryDto> search(String query, String category, String level, String price, String sort,
                                            int page, int size) {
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

        if (price != null && !price.isBlank()) {
            boolean free = switch (price.trim().toLowerCase(Locale.ROOT)) {
                case "free" -> true;
                case "paid" -> false;
                default -> throw ApiException.badRequest("Prix inconnu : " + price + " (free ou paid)");
            };
            spec = spec.and((root, q, cb) -> free
                    ? cb.or(cb.isNull(root.get("priceCents")), cb.le(root.get("priceCents"), 0))
                    : cb.gt(root.get("priceCents"), 0));
        }
        CatalogSort order = parseSort(sort);
        if (order != CatalogSort.NEWEST) {
            spec = spec.and(orderBy(order));
        }
        // Newest first by default; for the other orders the specification sets the ORDER BY itself
        var pageable = order == CatalogSort.NEWEST
                ? PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "publishedAt").and(Sort.by("id")))
                : PageRequest.of(page, size);
        return PageDto.of(courses.findAll(spec, pageable), mapper::summary);
    }

    /**
     * Orders by a computed value (learners, average rating, price), which a {@link Sort} cannot express. Adds no
     * condition; skipped for the count query, which Spring Data runs with the same specification.
     */
    private static Specification<Course> orderBy(CatalogSort order) {
        return (root, q, cb) -> {
            if (Long.class.equals(q.getResultType()) || long.class.equals(q.getResultType())) {
                return null;
            }
            List<jakarta.persistence.criteria.Order> orders = new java.util.ArrayList<>();
            switch (order) {
                case POPULAR -> {
                    Subquery<Long> learners = q.subquery(Long.class);
                    Root<Enrollment> e = learners.from(Enrollment.class);
                    learners.select(cb.count(e)).where(cb.equal(e.get("course"), root));
                    orders.add(cb.desc(learners));
                }
                case RATING -> {
                    Subquery<Double> average = q.subquery(Double.class);
                    Root<CourseReview> r = average.from(CourseReview.class);
                    average.select(cb.avg(r.get("rating"))).where(cb.equal(r.get("course"), root));
                    Subquery<Long> reviews = q.subquery(Long.class);
                    Root<CourseReview> r2 = reviews.from(CourseReview.class);
                    reviews.select(cb.count(r2)).where(cb.equal(r2.get("course"), root));
                    // Unrated courses last, then the most reviewed first among equal averages
                    orders.add(cb.desc(cb.coalesce(average, 0.0)));
                    orders.add(cb.desc(reviews));
                }
                case PRICE -> orders.add(cb.asc(cb.coalesce(root.<Integer>get("priceCents"), 0)));
                case NEWEST -> { }
            }
            orders.add(cb.desc(root.get("publishedAt")));
            orders.add(cb.asc(root.get("id")));
            q.orderBy(orders);
            return null;
        };
    }

    private static CatalogSort parseSort(String sort) {
        if (sort == null || sort.isBlank()) {
            return CatalogSort.NEWEST;
        }
        try {
            return CatalogSort.valueOf(sort.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest("Tri inconnu : " + sort + " (newest, popular, rating ou price)");
        }
    }

    /**
     * Courses like this one, for the bottom of its page: shared skills count double, the same category once, then
     * the most followed. Published courses only, never the course itself.
     */
    public List<CourseSummaryDto> related(String slug, int limit) {
        Course course = courses.findBySlug(slug).orElseThrow(() -> ApiException.notFound("Cours introuvable"));
        java.util.Set<String> skills = CourseTexts.skills(course.getSkills()).stream()
                .map(s -> s.toLowerCase(Locale.ROOT)).collect(java.util.stream.Collectors.toSet());
        Long categoryId = course.getCategory() == null ? null : course.getCategory().getId();
        record Scored(Course course, int score, long learners) {}
        return courses.findByStatus(CourseStatus.PUBLISHED, org.springframework.data.domain.Pageable.unpaged()).stream()
                .filter(c -> !c.getId().equals(course.getId()))
                .map(c -> {
                    int shared = (int) CourseTexts.skills(c.getSkills()).stream()
                            .filter(s -> skills.contains(s.toLowerCase(Locale.ROOT))).count();
                    boolean sameCategory = categoryId != null && c.getCategory() != null && categoryId.equals(c.getCategory().getId());
                    return new Scored(c, shared * 2 + (sameCategory ? 1 : 0), enrollments.countByCourseId(c.getId()));
                })
                .filter(s -> s.score() > 0)
                .sorted(java.util.Comparator.comparingInt(Scored::score).reversed().thenComparing(Scored::learners, java.util.Comparator.reverseOrder()))
                .limit(limit)
                .map(s -> mapper.summary(s.course()))
                .toList();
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
