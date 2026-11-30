package com.learnhub.service;

import com.learnhub.config.AppProperties;
import com.learnhub.domain.Course;
import com.learnhub.domain.LiveClass;
import com.learnhub.domain.Role;
import com.learnhub.dto.NotificationMessage;
import com.learnhub.dto.liveclass.LiveClassDto;
import com.learnhub.dto.liveclass.LiveClassListDto;
import com.learnhub.dto.liveclass.LiveClassRequest;
import com.learnhub.exception.ApiException;
import com.learnhub.repository.CourseRepository;
import com.learnhub.repository.EnrollmentRepository;
import com.learnhub.repository.LiveClassRepository;
import com.learnhub.repository.UserRepository;
import com.learnhub.security.AppUserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Virtual classes: the trainer schedules a video meeting for a course, every enrolled learner is notified and
 * finds it on their home page. The meeting runs in a Jitsi Meet room whose name is random.
 *
 * <ul>
 *   <li>Only the course's trainer (or an admin) schedules and cancels.</li>
 *   <li>Learners who can follow the course see the classes; the room address is only given to them from
 *       15 minutes before the start until the planned end. The trainer always has it, to open the room.</li>
 *   <li>20 classes to come per course at most.</li>
 * </ul>
 */
@Service
@Transactional
public class LiveClassService {

    static final Duration OPENS_BEFORE = Duration.ofMinutes(15);
    static final int MAX_UPCOMING = 20;
    static final int MAX_PAST = 20;
    /** Longest class (see LiveClassRequest): a class that started less than this ago may still be running. */
    private static final Duration LONGEST = Duration.ofHours(4);
    private static final String ROOM_ALPHABET = "abcdefghijkmnpqrstuvwxyz23456789";

    private final LiveClassRepository liveClasses;
    private final CourseRepository courses;
    private final EnrollmentRepository enrollments;
    private final UserRepository users;
    private final CourseAccess access;
    private final RealtimeNotifier notifier;
    private final String baseUrl;
    private final SecureRandom random = new SecureRandom();

    public LiveClassService(LiveClassRepository liveClasses, CourseRepository courses, EnrollmentRepository enrollments,
                            UserRepository users, CourseAccess access, RealtimeNotifier notifier, AppProperties properties) {
        this.liveClasses = liveClasses;
        this.courses = courses;
        this.enrollments = enrollments;
        this.users = users;
        this.access = access;
        this.notifier = notifier;
        this.baseUrl = properties.liveClasses().baseUrl();
    }

    @Transactional(readOnly = true)
    public LiveClassListDto list(Long courseId, AppUserPrincipal user) {
        Course course = course(courseId, user);
        boolean editor = access.canEdit(course, user);
        if (!editor && !access.canLearn(course, user)) {
            throw ApiException.forbidden("Les classes virtuelles sont réservées aux inscrits");
        }
        Instant now = Instant.now();
        List<LiveClassDto> upcoming = new ArrayList<>();
        List<LiveClassDto> past = new ArrayList<>();
        for (LiveClass c : liveClasses.forCourse(courseId)) {
            LiveClassDto dto = view(c, editor, now);
            (dto.ended() ? past : upcoming).add(dto);
        }
        past.sort(Comparator.comparing(LiveClassDto::startsAt).reversed());
        return new LiveClassListDto(upcoming, past.stream().limit(MAX_PAST).toList(), editor);
    }

    /** Classes to come (or running) in the courses the user follows, soonest first: the learner home page. */
    @Transactional(readOnly = true)
    public List<LiveClassDto> mine(AppUserPrincipal user) {
        Instant now = Instant.now();
        return liveClasses.forLearner(user.id(), now.minus(LONGEST)).stream()
                .filter(c -> c.endsAt().isAfter(now))
                .filter(c -> access.canLearn(c.getCourse(), user))
                .map(c -> view(c, false, now))
                .limit(10)
                .toList();
    }

    /** Classes to come (or running) in the trainer's own courses (every course for an admin): the trainer home page. */
    @Transactional(readOnly = true)
    public List<LiveClassDto> hosted(AppUserPrincipal user) {
        List<Long> courseIds = (user.role() == Role.ADMIN
                ? courses.findAllByOrderByUpdatedAtDesc()
                : courses.findByTrainerIdOrderByUpdatedAtDesc(user.id())).stream().map(Course::getId).toList();
        if (courseIds.isEmpty()) {
            return List.of();
        }
        Instant now = Instant.now();
        return liveClasses.forCourses(courseIds, now.minus(LONGEST)).stream()
                .filter(c -> c.endsAt().isAfter(now))
                .map(c -> view(c, true, now))
                .limit(10)
                .toList();
    }

    public LiveClassDto schedule(Long courseId, LiveClassRequest request, AppUserPrincipal user) {
        Course course = course(courseId, user);
        access.requireEdit(course, user);
        Instant now = Instant.now();
        if (request.startsAt().isBefore(now.minus(Duration.ofMinutes(5)))) {
            throw ApiException.badRequest("Choisissez une date à venir");
        }
        if (request.startsAt().isAfter(now.plus(Duration.ofDays(365)))) {
            throw ApiException.badRequest("Choisissez une date dans les 12 prochains mois");
        }
        if (liveClasses.countByCourseIdAndStartsAtAfter(courseId, now) >= MAX_UPCOMING) {
            throw ApiException.conflict("Ce cours a déjà " + MAX_UPCOMING + " classes virtuelles à venir");
        }
        LiveClass liveClass = new LiveClass();
        liveClass.setCourse(course);
        liveClass.setHost(users.getReferenceById(user.id()));
        liveClass.setTitle(request.title().strip());
        liveClass.setDescription(request.description() == null || request.description().isBlank() ? null : request.description().strip());
        liveClass.setStartsAt(request.startsAt());
        liveClass.setDurationMinutes(request.durationMinutes());
        liveClass.setRoomName(newRoomName());
        liveClasses.save(liveClass);

        var message = NotificationMessage.of("LIVE_CLASS_SCHEDULED", "Classe virtuelle : " + liveClass.getTitle(),
                "Une classe virtuelle est prévue dans le cours « " + course.getTitle() + " ». La date et le bouton pour la "
                        + "rejoindre sont sur votre tableau de bord.",
                Map.of("courseId", course.getId(), "courseSlug", course.getSlug(), "liveClassId", liveClass.getId(),
                        "startsAt", liveClass.getStartsAt().toString()));
        List<String> recipients = enrollments.findByCourseId(courseId).stream().map(e -> e.getUser().getEmail()).toList();
        // Fan out after the commit, off the request thread: a course can have many learners
        AfterCommit.run(() -> Thread.ofVirtual().name("live-class").start(() -> recipients.forEach(email -> notifier.notifyUser(email, message))));
        return LiveClassDto.from(liveClass, liveClass.getStartsAt().minus(OPENS_BEFORE), joinUrl(liveClass), false);
    }

    public void cancel(Long courseId, Long liveClassId, AppUserPrincipal user) {
        Course course = course(courseId, user);
        access.requireEdit(course, user);
        LiveClass liveClass = liveClasses.findById(liveClassId)
                .filter(c -> c.getCourse().getId().equals(courseId))
                .orElseThrow(() -> ApiException.notFound("Classe virtuelle introuvable"));
        liveClasses.delete(liveClass);
    }

    private LiveClassDto view(LiveClass c, boolean editor, Instant now) {
        Instant joinableAt = c.getStartsAt().minus(OPENS_BEFORE);
        boolean ended = !c.endsAt().isAfter(now);
        boolean open = editor || (!ended && !now.isBefore(joinableAt));
        return LiveClassDto.from(c, joinableAt, open ? joinUrl(c) : null, ended);
    }

    private String joinUrl(LiveClass c) {
        return baseUrl + "/" + c.getRoomName();
    }

    /** "LearnHub-" and 16 random characters: impossible to guess from the course or its title. */
    private String newRoomName() {
        StringBuilder name = new StringBuilder("LearnHub-");
        for (int i = 0; i < 16; i++) {
            name.append(ROOM_ALPHABET.charAt(random.nextInt(ROOM_ALPHABET.length())));
        }
        return name.toString();
    }

    private Course course(Long courseId, AppUserPrincipal user) {
        return courses.findById(courseId).filter(c -> access.canView(c, user))
                .orElseThrow(() -> ApiException.notFound("Cours introuvable"));
    }
}
