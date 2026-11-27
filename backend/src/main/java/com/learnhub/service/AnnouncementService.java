package com.learnhub.service;

import com.learnhub.config.AppProperties;
import com.learnhub.domain.Course;
import com.learnhub.domain.CourseAnnouncement;
import com.learnhub.domain.Enrollment;
import com.learnhub.domain.User;
import com.learnhub.dto.NotificationMessage;
import com.learnhub.dto.announcement.AnnouncementDto;
import com.learnhub.dto.announcement.AnnouncementListDto;
import com.learnhub.dto.announcement.AnnouncementRequest;
import com.learnhub.exception.ApiException;
import com.learnhub.mail.AccountEmails;
import com.learnhub.mail.MailService;
import com.learnhub.repository.CourseAnnouncementRepository;
import com.learnhub.repository.CourseRepository;
import com.learnhub.repository.EnrollmentRepository;
import com.learnhub.repository.UserRepository;
import com.learnhub.security.AppUserPrincipal;
import jakarta.ws.rs.core.Response;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Course announcements: the trainer writes to every enrolled learner. Each learner gets a notification (live, and
 * kept for later) and, when the trainer ticks the box, an e-mail. Learners read them on the course page.
 * Ten announcements per course and per day at most.
 */
@Service
@Transactional
public class AnnouncementService {

    static final int MAX_PER_DAY = 10;

    private final CourseAnnouncementRepository announcements;
    private final CourseRepository courses;
    private final EnrollmentRepository enrollments;
    private final UserRepository users;
    private final CourseAccess access;
    private final RealtimeNotifier notifier;
    private final MailService mail;
    private final String publicUrl;

    public AnnouncementService(CourseAnnouncementRepository announcements, CourseRepository courses,
                               EnrollmentRepository enrollments, UserRepository users, CourseAccess access,
                               RealtimeNotifier notifier, MailService mail, AppProperties properties) {
        this.announcements = announcements;
        this.courses = courses;
        this.enrollments = enrollments;
        this.users = users;
        this.access = access;
        this.notifier = notifier;
        this.mail = mail;
        this.publicUrl = properties.mail().publicUrl();
    }

    @Transactional(readOnly = true)
    public AnnouncementListDto list(Long courseId, AppUserPrincipal user) {
        Course course = course(courseId, user);
        boolean editor = access.canEdit(course, user);
        if (!editor && !access.isEnrolled(course, user)) {
            throw ApiException.forbidden("Les annonces sont réservées aux inscrits");
        }
        return new AnnouncementListDto(announcements.forCourse(courseId).stream().map(a -> AnnouncementDto.from(a, editor)).toList(), editor);
    }

    public AnnouncementDto post(Long courseId, AnnouncementRequest request, AppUserPrincipal user) {
        Course course = course(courseId, user);
        access.requireEdit(course, user);
        if (announcements.countByCourseIdAndCreatedAtAfter(courseId, Instant.now().minus(Duration.ofDays(1))) >= MAX_PER_DAY) {
            throw new ApiException(Response.Status.TOO_MANY_REQUESTS, "Limite de " + MAX_PER_DAY + " annonces par jour atteinte pour ce cours");
        }
        List<User> learners = enrollments.findByCourseId(courseId).stream().map(Enrollment::getUser).toList();
        CourseAnnouncement announcement = new CourseAnnouncement();
        announcement.setCourse(course);
        announcement.setAuthor(users.getReferenceById(user.id()));
        announcement.setTitle(request.title().strip());
        announcement.setBody(request.body().strip());
        announcement.setRecipients(learners.size());
        announcement.setEmailed(request.email());
        announcements.save(announcement);

        var message = NotificationMessage.of("COURSE_ANNOUNCEMENT", course.getTitle() + " : " + announcement.getTitle(),
                excerpt(announcement.getBody()),
                Map.of("courseId", course.getId(), "courseSlug", course.getSlug(), "announcementId", announcement.getId()));
        String link = publicUrl + "/catalog/" + course.getSlug() + "?tab=announcements";
        List<String[]> recipients = learners.stream().map(u -> new String[]{u.getEmail(), u.getFirstName()}).toList();
        String courseTitle = course.getTitle();
        String title = announcement.getTitle();
        String body = announcement.getBody();
        boolean email = request.email();
        // Fan out after the commit, off the request thread: a course can have many learners
        AfterCommit.run(() -> Thread.ofVirtual().name("announcement").start(() -> {
            for (String[] r : recipients) {
                notifier.notifyUser(r[0], message);
                if (email) {
                    mail.send(AccountEmails.announcement(r[0], r[1], courseTitle, title, body, link));
                }
            }
        }));
        return AnnouncementDto.from(announcement, true);
    }

    public void delete(Long courseId, Long announcementId, AppUserPrincipal user) {
        Course course = course(courseId, user);
        access.requireEdit(course, user);
        CourseAnnouncement announcement = announcements.findById(announcementId)
                .filter(a -> a.getCourse().getId().equals(courseId))
                .orElseThrow(() -> ApiException.notFound("Annonce introuvable"));
        announcements.delete(announcement);
    }

    private Course course(Long courseId, AppUserPrincipal user) {
        return courses.findById(courseId).filter(c -> access.canView(c, user))
                .orElseThrow(() -> ApiException.notFound("Cours introuvable"));
    }

    private static String excerpt(String body) {
        String flat = body.replaceAll("\\s+", " ").strip();
        return flat.length() <= 180 ? flat : flat.substring(0, 179) + "…";
    }
}
