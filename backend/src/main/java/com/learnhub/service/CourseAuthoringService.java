package com.learnhub.service;

import com.learnhub.domain.Course;
import com.learnhub.domain.CourseModule;
import com.learnhub.domain.CourseStatus;
import com.learnhub.domain.Lesson;
import com.learnhub.domain.LessonType;
import com.learnhub.domain.MediaFile;
import com.learnhub.domain.Role;
import com.learnhub.dto.course.CourseDetailDto;
import com.learnhub.dto.course.CourseOutlineDto;
import com.learnhub.dto.course.CourseReadinessDto;
import com.learnhub.dto.course.CourseRequest;
import com.learnhub.dto.course.CourseSummaryDto;
import com.learnhub.dto.course.LessonDto;
import com.learnhub.dto.course.LessonRequest;
import com.learnhub.dto.course.ModuleDto;
import com.learnhub.dto.course.ModuleRequest;
import com.learnhub.exception.ApiException;
import com.learnhub.repository.CategoryRepository;
import com.learnhub.repository.CourseModuleRepository;
import com.learnhub.repository.CourseRepository;
import com.learnhub.repository.EnrollmentRepository;
import com.learnhub.repository.LessonProgressRepository;
import com.learnhub.repository.LessonRepository;
import com.learnhub.repository.MediaFileRepository;
import com.learnhub.repository.QuizAttemptRepository;
import com.learnhub.repository.TutorMessageRepository;
import com.learnhub.repository.UserRepository;
import com.learnhub.security.AppUserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.ObjIntConsumer;
import java.util.stream.Collectors;

/**
 * Everything a trainer does to build a course: general information, modules, lessons,
 * ordering and publication. Ownership is checked on every call through {@link CourseAccess}.
 */
@Service
@Transactional
public class CourseAuthoringService {

    private final CourseRepository courses;
    private final CourseModuleRepository modules;
    private final LessonRepository lessons;
    private final CategoryRepository categories;
    private final MediaFileRepository mediaFiles;
    private final UserRepository users;
    private final EnrollmentRepository enrollments;
    private final LessonProgressRepository lessonProgress;
    private final QuizAttemptRepository quizAttempts;
    private final TutorMessageRepository tutorMessages;
    private final CourseAccess access;
    private final CourseMapper mapper;

    public CourseAuthoringService(CourseRepository courses, CourseModuleRepository modules, LessonRepository lessons,
                                  CategoryRepository categories, MediaFileRepository mediaFiles, UserRepository users,
                                  EnrollmentRepository enrollments, LessonProgressRepository lessonProgress,
                                  QuizAttemptRepository quizAttempts, TutorMessageRepository tutorMessages,
                                  CourseAccess access, CourseMapper mapper) {
        this.courses = courses;
        this.modules = modules;
        this.lessons = lessons;
        this.categories = categories;
        this.mediaFiles = mediaFiles;
        this.users = users;
        this.enrollments = enrollments;
        this.lessonProgress = lessonProgress;
        this.quizAttempts = quizAttempts;
        this.tutorMessages = tutorMessages;
        this.access = access;
        this.mapper = mapper;
    }

    // ---------------------------------------------------------------- courses

    /** Courses of the current trainer; administrators see every course. */
    @Transactional(readOnly = true)
    public List<CourseSummaryDto> myCourses(AppUserPrincipal user) {
        List<Course> list = user.role() == Role.ADMIN
                ? courses.findAllByOrderByUpdatedAtDesc()
                : courses.findByTrainerIdOrderByUpdatedAtDesc(user.id());
        return list.stream().map(mapper::summary).toList();
    }

    @Transactional(readOnly = true)
    public CourseDetailDto forEditor(Long courseId, AppUserPrincipal user) {
        Course course = editableCourse(courseId, user);
        return mapper.detail(course, false, true);
    }

    public CourseDetailDto create(CourseRequest request, AppUserPrincipal user) {
        Course course = new Course();
        course.setTrainer(users.getReferenceById(user.id()));
        course.setSlug(Slugs.unique(request.title(), courses::existsBySlug));
        apply(course, request, user);
        courses.save(course);
        return mapper.detail(course, false, true);
    }

    /**
     * Creates a draft course from a plan (proposed by the AI, reviewed by the trainer): its modules, and one text
     * lesson per planned lesson whose text starts with the lesson's summary, for the trainer to write.
     */
    public CourseDetailDto createFromOutline(CourseOutlineDto outline, AppUserPrincipal user) {
        Course course = new Course();
        course.setTrainer(users.getReferenceById(user.id()));
        course.setTitle(outline.title().trim());
        course.setSlug(Slugs.unique(outline.title(), courses::existsBySlug));
        course.setShortDescription(blankToNull(outline.shortDescription()));
        course.setDescription(blankToNull(outline.description()));
        course.setLevel(outline.level());
        if (outline.objectives() != null) {
            course.setObjectives(CourseTexts.joinLines(outline.objectives()));
        }
        if (outline.skills() != null) {
            course.setSkills(CourseTexts.joinSkills(outline.skills()));
        }
        for (CourseOutlineDto.Module planned : outline.modules()) {
            CourseModule module = new CourseModule(planned.title().trim(), blankToNull(planned.description()));
            course.addModule(module);
            for (CourseOutlineDto.Lesson plannedLesson : planned.lessons()) {
                String summary = blankToNull(plannedLesson.summary());
                String content = (summary == null ? "" : summary + "\n\n") + "*Leçon à rédiger.*";
                module.addLesson(new Lesson(plannedLesson.title().trim(), LessonType.TEXT, content, null));
            }
        }
        courses.save(course); // modules and lessons are saved with the course (cascade)
        return mapper.detail(course, false, true);
    }

    public CourseDetailDto update(Long courseId, CourseRequest request, AppUserPrincipal user) {
        Course course = editableCourse(courseId, user);
        // The URL follows the title until the course is first published, then stays stable for shared links.
        if (course.getPublishedAt() == null && !course.getTitle().equals(request.title().trim())) {
            course.setSlug(Slugs.unique(request.title(), slug -> !slug.equals(course.getSlug()) && courses.existsBySlug(slug)));
        }
        apply(course, request, user);
        return mapper.detail(course, false, true);
    }

    public CourseDetailDto publish(Long courseId, AppUserPrincipal user) {
        Course course = editableCourse(courseId, user);
        boolean hasLesson = course.getModules().stream().anyMatch(m -> !m.getLessons().isEmpty());
        if (!hasLesson) {
            throw ApiException.badRequest("Ajoutez au moins une leçon avant de publier le cours");
        }
        List<Lesson> withoutFile = lessonsWithoutFile(course);
        if (!withoutFile.isEmpty()) {
            throw ApiException.badRequest("Ajoutez le fichier de la leçon « " + withoutFile.getFirst().getTitle()
                    + " » avant de publier le cours");
        }
        course.setStatus(CourseStatus.PUBLISHED);
        if (course.getPublishedAt() == null) {
            course.setPublishedAt(Instant.now());
        }
        return mapper.detail(course, false, true);
    }

    /**
     * "Prêt à publier ?": nine points checked on a course. Two are required and block {@link #publish}
     * (a lesson; a file for every video or document lesson), the others make the course page convincing.
     */
    @Transactional(readOnly = true)
    public CourseReadinessDto readiness(Long courseId, AppUserPrincipal user) {
        Course course = editableCourse(courseId, user);
        List<Lesson> all = course.getModules().stream().flatMap(m -> m.getLessons().stream()).toList();
        boolean quiz = course.getModules().stream().flatMap(m -> m.getQuizzes().stream()).anyMatch(q -> !q.getQuestions().isEmpty());
        return CourseReadinessDto.of(List.of(
                new CourseReadinessDto.Item("HAS_LESSON", true, !all.isEmpty()),
                new CourseReadinessDto.Item("MEDIA_COMPLETE", true, lessonsWithoutFile(course).isEmpty()),
                new CourseReadinessDto.Item("SHORT_DESCRIPTION", false, course.getShortDescription() != null),
                new CourseReadinessDto.Item("DESCRIPTION", false, course.getDescription() != null),
                new CourseReadinessDto.Item("COVER", false, course.getThumbnail() != null),
                new CourseReadinessDto.Item("CATEGORY", false, course.getCategory() != null),
                new CourseReadinessDto.Item("OBJECTIVES", false, CourseTexts.lines(course.getObjectives()).size() >= 3),
                new CourseReadinessDto.Item("QUIZ", false, quiz),
                new CourseReadinessDto.Item("PREVIEW", false, all.stream().anyMatch(Lesson::isPreview))));
    }

    /** Video and document lessons whose file is missing (a draft made from an outline, a file removed). */
    private static List<Lesson> lessonsWithoutFile(Course course) {
        return course.getModules().stream().flatMap(m -> m.getLessons().stream())
                .filter(l -> l.getType() != LessonType.TEXT && l.getMedia() == null)
                .toList();
    }

    /** Back to draft: hidden from the catalog. Enrolled learners keep their enrollment. */
    public CourseDetailDto unpublish(Long courseId, AppUserPrincipal user) {
        Course course = editableCourse(courseId, user);
        course.setStatus(CourseStatus.DRAFT);
        return mapper.detail(course, false, true);
    }

    public void delete(Long courseId, AppUserPrincipal user) {
        Course course = editableCourse(courseId, user);
        if (enrollments.existsByCourseId(courseId) || quizAttempts.existsForCourse(courseId)) {
            throw ApiException.conflict("Des apprenants suivent ce cours : dépubliez-le plutôt que de le supprimer");
        }
        tutorMessages.deleteByCourseId(courseId); // the trainer's own test conversations
        courses.delete(course);
    }

    // ---------------------------------------------------------------- modules

    public ModuleDto addModule(Long courseId, ModuleRequest request, AppUserPrincipal user) {
        Course course = editableCourse(courseId, user);
        CourseModule module = new CourseModule(request.title().trim(), blankToNull(request.description()));
        course.addModule(module);
        modules.save(module);
        return mapper.module(module);
    }

    public ModuleDto updateModule(Long moduleId, ModuleRequest request, AppUserPrincipal user) {
        CourseModule module = editableModule(moduleId, user);
        module.setTitle(request.title().trim());
        module.setDescription(blankToNull(request.description()));
        return mapper.module(module);
    }

    public void deleteModule(Long moduleId, AppUserPrincipal user) {
        CourseModule module = editableModule(moduleId, user);
        if (quizAttempts.existsForModule(moduleId)) {
            throw ApiException.conflict("Ce module contient un quiz déjà passé par des apprenants");
        }
        List<Long> lessonIds = module.getLessons().stream().map(Lesson::getId).toList();
        if (!lessonIds.isEmpty()) {
            lessonProgress.deleteByLessonIds(lessonIds);
        }
        Course course = module.getCourse();
        course.getModules().remove(module); // orphanRemoval deletes the module, its lessons and quizzes
        renumber(course.getModules());
    }

    public List<ModuleDto> reorderModules(Long courseId, List<Long> ids, AppUserPrincipal user) {
        Course course = editableCourse(courseId, user);
        applyOrder(course.getModules(), ids, CourseModule::getId, CourseModule::setPosition);
        course.getModules().sort(Comparator.comparingInt(CourseModule::getPosition));
        return course.getModules().stream().map(mapper::module).toList();
    }

    // ---------------------------------------------------------------- lessons

    @Transactional(readOnly = true)
    public LessonDto lessonForEditor(Long lessonId, AppUserPrincipal user) {
        return mapper.lesson(editableLesson(lessonId, user));
    }

    public LessonDto addLesson(Long moduleId, LessonRequest request, AppUserPrincipal user) {
        CourseModule module = editableModule(moduleId, user);
        Lesson lesson = new Lesson();
        applyLesson(lesson, request, user);
        module.addLesson(lesson);
        lessons.save(lesson);
        return mapper.lesson(lesson);
    }

    public LessonDto updateLesson(Long lessonId, LessonRequest request, AppUserPrincipal user) {
        Lesson lesson = editableLesson(lessonId, user);
        applyLesson(lesson, request, user);
        return mapper.lesson(lesson);
    }

    public void deleteLesson(Long lessonId, AppUserPrincipal user) {
        Lesson lesson = editableLesson(lessonId, user);
        lessonProgress.deleteByLessonIds(List.of(lessonId));
        CourseModule module = lesson.getModule();
        module.getLessons().remove(lesson);
        renumberLessons(module.getLessons());
    }

    public ModuleDto reorderLessons(Long moduleId, List<Long> ids, AppUserPrincipal user) {
        CourseModule module = editableModule(moduleId, user);
        applyOrder(module.getLessons(), ids, Lesson::getId, Lesson::setPosition);
        module.getLessons().sort(Comparator.comparingInt(Lesson::getPosition));
        return mapper.module(module);
    }

    // ---------------------------------------------------------------- helpers

    private void apply(Course course, CourseRequest request, AppUserPrincipal user) {
        course.setTitle(request.title().trim());
        course.setShortDescription(blankToNull(request.shortDescription()));
        course.setDescription(blankToNull(request.description()));
        course.setLevel(request.level());
        course.setLanguage(request.language() == null || request.language().isBlank() ? "fr" : request.language());
        course.setEstimatedDurationMinutes(request.estimatedDurationMinutes());
        if (request.objectives() != null) {
            course.setObjectives(CourseTexts.joinLines(request.objectives()));
        }
        if (request.skills() != null) {
            course.setSkills(CourseTexts.joinSkills(request.skills()));
        }
        if (request.priceCents() != null) {
            if (request.priceCents() > 0 && request.priceCents() < 50) {
                throw ApiException.badRequest("Un cours payant coûte au moins 0,50 (minimum des paiements par carte)");
            }
            course.setPriceCents(request.priceCents() == 0 ? null : request.priceCents());
        }
        course.setCategory(request.categoryId() == null ? null
                : categories.findById(request.categoryId()).orElseThrow(() -> ApiException.badRequest("Catégorie inconnue")));
        if (request.thumbnailId() == null) {
            course.setThumbnail(null);
        } else {
            MediaFile image = usableMedia(request.thumbnailId(), user);
            if (!image.getContentType().startsWith("image/")) {
                throw ApiException.badRequest("L'image de couverture doit être une image (PNG, JPEG ou WebP)");
            }
            course.setThumbnail(image);
        }
    }

    private void applyLesson(Lesson lesson, LessonRequest request, AppUserPrincipal user) {
        lesson.setTitle(request.title().trim());
        lesson.setType(request.type());
        lesson.setContent(blankToNull(request.content()));
        lesson.setDurationSeconds(request.durationSeconds());
        lesson.setPreview(request.preview());

        if (request.type() == LessonType.TEXT) {
            if (lesson.getContent() == null) {
                throw ApiException.badRequest("Une leçon texte doit avoir un contenu");
            }
            lesson.setMedia(null);
            return;
        }
        if (request.mediaId() == null) {
            throw ApiException.badRequest(request.type() == LessonType.VIDEO
                    ? "Ajoutez une vidéo à cette leçon" : "Ajoutez un document à cette leçon");
        }
        MediaFile media = usableMedia(request.mediaId(), user);
        boolean isVideo = media.getContentType().startsWith("video/");
        if (request.type() == LessonType.VIDEO && !isVideo) {
            throw ApiException.badRequest("Le fichier d'une leçon vidéo doit être une vidéo (MP4, WebM ou Ogg)");
        }
        if (request.type() == LessonType.DOCUMENT && (isVideo || media.getContentType().startsWith("image/"))) {
            throw ApiException.badRequest("Le fichier d'une leçon document doit être un PDF, un Word ou un PowerPoint");
        }
        lesson.setMedia(media);
    }

    /** A trainer can only attach files they uploaded themselves (admins: any file). */
    private MediaFile usableMedia(Long mediaId, AppUserPrincipal user) {
        MediaFile media = mediaFiles.findById(mediaId).orElseThrow(() -> ApiException.badRequest("Fichier introuvable"));
        if (user.role() != Role.ADMIN && !media.getUploadedBy().getId().equals(user.id())) {
            throw ApiException.forbidden("Ce fichier appartient à un autre utilisateur");
        }
        return media;
    }

    private Course editableCourse(Long courseId, AppUserPrincipal user) {
        Course course = courses.findById(courseId).orElseThrow(() -> ApiException.notFound("Cours introuvable"));
        access.requireEdit(course, user);
        return course;
    }

    private CourseModule editableModule(Long moduleId, AppUserPrincipal user) {
        CourseModule module = modules.findById(moduleId).orElseThrow(() -> ApiException.notFound("Module introuvable"));
        access.requireEdit(module.getCourse(), user);
        return module;
    }

    private Lesson editableLesson(Long lessonId, AppUserPrincipal user) {
        Lesson lesson = lessons.findById(lessonId).orElseThrow(() -> ApiException.notFound("Leçon introuvable"));
        access.requireEdit(lesson.getModule().getCourse(), user);
        return lesson;
    }

    /**
     * Sets each item's position to its index in {@code ids}, which must contain every item exactly once.
     * The collections are mapped with @OrderBy("position"), so the new order is what the next read returns.
     */
    private static <T> void applyOrder(List<T> items, List<Long> ids, Function<T, Long> idOf, ObjIntConsumer<T> setPosition) {
        Map<Long, T> byId = items.stream().collect(Collectors.toMap(idOf, Function.identity()));
        if (ids.size() != items.size() || !byId.keySet().equals(new HashSet<>(ids))) {
            throw ApiException.badRequest("La liste doit contenir chaque élément exactement une fois");
        }
        for (int i = 0; i < ids.size(); i++) {
            setPosition.accept(byId.get(ids.get(i)), i);
        }
    }

    private static void renumber(List<CourseModule> list) {
        for (int i = 0; i < list.size(); i++) {
            list.get(i).setPosition(i);
        }
    }

    private static void renumberLessons(List<Lesson> list) {
        for (int i = 0; i < list.size(); i++) {
            list.get(i).setPosition(i);
        }
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
