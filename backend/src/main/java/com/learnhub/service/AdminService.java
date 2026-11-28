package com.learnhub.service;

import com.learnhub.domain.Category;
import com.learnhub.domain.CourseStatus;
import com.learnhub.domain.Enrollment;
import com.learnhub.domain.EnrollmentStatus;
import com.learnhub.domain.Role;
import com.learnhub.domain.User;
import com.learnhub.dto.PageDto;
import com.learnhub.dto.course.CategoryDto;
import com.learnhub.dto.dashboard.AdminStatsDto;
import com.learnhub.dto.dashboard.AdminUserDto;
import com.learnhub.dto.dashboard.AdminUserUpdate;
import com.learnhub.exception.ApiException;
import com.learnhub.repository.CategoryRepository;
import com.learnhub.repository.CertificateRepository;
import com.learnhub.repository.CourseRepository;
import com.learnhub.repository.EnrollmentRepository;
import com.learnhub.repository.PremiumSubscriptionRepository;
import com.learnhub.repository.PurchaseRepository;
import com.learnhub.repository.QuizAttemptRepository;
import com.learnhub.repository.UserRepository;
import com.learnhub.security.AppUserPrincipal;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.Locale;

/** Platform administration: statistics, accounts, categories. */
@Service
@Transactional
public class AdminService {

    private final UserRepository users;
    private final CourseRepository courses;
    private final EnrollmentRepository enrollments;
    private final CertificateRepository certificates;
    private final QuizAttemptRepository quizAttempts;
    private final CategoryRepository categories;
    private final PurchaseRepository purchases;
    private final PremiumSubscriptionRepository subscriptions;

    public AdminService(UserRepository users, CourseRepository courses, EnrollmentRepository enrollments,
                        CertificateRepository certificates, QuizAttemptRepository quizAttempts, CategoryRepository categories,
                        PurchaseRepository purchases, PremiumSubscriptionRepository subscriptions) {
        this.users = users;
        this.courses = courses;
        this.enrollments = enrollments;
        this.certificates = certificates;
        this.quizAttempts = quizAttempts;
        this.categories = categories;
        this.purchases = purchases;
        this.subscriptions = subscriptions;
    }

    @Transactional(readOnly = true)
    public AdminStatsDto stats() {
        Instant since = Instant.now().minus(Duration.ofDays(7L * DashboardService.WEEKS + 7));
        return new AdminStatsDto(
                users.countByRole(Role.APPRENANT),
                users.countByRole(Role.FORMATEUR),
                users.countByRole(Role.ADMIN),
                users.countByEnabledFalse(),
                courses.countByStatus(CourseStatus.PUBLISHED),
                courses.countByStatus(CourseStatus.DRAFT),
                enrollments.count(),
                enrollments.countByStatus(EnrollmentStatus.COMPLETED),
                certificates.count(),
                quizAttempts.count(),
                DashboardService.perWeek(users.findByCreatedAtAfter(since).stream().map(User::getCreatedAt), DashboardService.WEEKS),
                DashboardService.perWeek(enrollments.findByCreatedAtAfter(since).stream().map(Enrollment::getCreatedAt), DashboardService.WEEKS),
                purchases.totalRevenue(),
                subscriptions.countActive(java.time.Instant.now()));
    }

    /** Accounts, newest first, filtered by name or email and by role. */
    @Transactional(readOnly = true)
    public PageDto<AdminUserDto> users(String query, String role, int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw ApiException.badRequest("page doit être >= 0 et size entre 1 et 100");
        }
        Specification<User> spec = (root, q, cb) -> cb.conjunction();
        if (query != null && !query.isBlank()) {
            String like = "%" + query.trim().toLowerCase(Locale.ROOT).replace("%", "") + "%";
            spec = spec.and((root, q, cb) -> cb.or(
                    cb.like(cb.lower(root.get("email")), like),
                    cb.like(cb.lower(root.get("firstName")), like),
                    cb.like(cb.lower(root.get("lastName")), like)));
        }
        if (role != null && !role.isBlank()) {
            Role parsed = parseRole(role);
            spec = spec.and((root, q, cb) -> cb.equal(root.get("role"), parsed));
        }
        var result = users.findAll(spec, PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by("id"))));
        return PageDto.of(result, AdminUserDto::from);
    }

    /**
     * Changes a role or enables/disables an account. An administrator cannot change their own account,
     * and the platform always keeps at least one enabled administrator.
     */
    public AdminUserDto updateUser(Long id, AdminUserUpdate update, AppUserPrincipal admin) {
        User user = users.findById(id).orElseThrow(() -> ApiException.notFound("Utilisateur introuvable"));
        if (user.getId().equals(admin.id())) {
            throw ApiException.badRequest("Vous ne pouvez pas modifier votre propre compte depuis l'administration");
        }
        boolean losesAdmin = user.getRole() == Role.ADMIN && user.isEnabled()
                && ((update.role() != null && update.role() != Role.ADMIN) || Boolean.FALSE.equals(update.enabled()));
        if (losesAdmin && users.countByRoleAndEnabledTrue(Role.ADMIN) <= 1) {
            throw ApiException.conflict("La plateforme doit garder au moins un administrateur actif");
        }
        if (update.role() != null) {
            user.setRole(update.role());
        }
        if (update.enabled() != null) {
            user.setEnabled(update.enabled());
        }
        return AdminUserDto.from(user);
    }

    public CategoryDto createCategory(String name) {
        String trimmed = name.trim();
        if (categories.existsByNameIgnoreCase(trimmed)) {
            throw ApiException.conflict("Une catégorie porte déjà ce nom");
        }
        Category category = new Category(trimmed, Slugs.unique(trimmed, slug -> categories.findBySlug(slug).isPresent()));
        return CategoryDto.from(categories.save(category));
    }

    public CategoryDto renameCategory(Long id, String name) {
        Category category = categories.findById(id).orElseThrow(() -> ApiException.notFound("Catégorie introuvable"));
        String trimmed = name.trim();
        if (!category.getName().equalsIgnoreCase(trimmed) && categories.existsByNameIgnoreCase(trimmed)) {
            throw ApiException.conflict("Une catégorie porte déjà ce nom");
        }
        category.setName(trimmed);
        return CategoryDto.from(category);
    }

    public void deleteCategory(Long id) {
        Category category = categories.findById(id).orElseThrow(() -> ApiException.notFound("Catégorie introuvable"));
        if (courses.existsByCategoryId(id)) {
            throw ApiException.conflict("Des cours utilisent cette catégorie : changez-leur de catégorie avant de la supprimer");
        }
        categories.delete(category);
    }

    private static Role parseRole(String role) {
        try {
            return Role.valueOf(role.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest("Rôle inconnu : " + role);
        }
    }
}
