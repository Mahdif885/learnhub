package com.learnhub.service;

import com.learnhub.domain.Lesson;
import com.learnhub.domain.LessonNote;
import com.learnhub.dto.note.NoteDto;
import com.learnhub.dto.note.NoteRequest;
import com.learnhub.exception.ApiException;
import com.learnhub.repository.LessonNoteRepository;
import com.learnhub.repository.LessonRepository;
import com.learnhub.repository.UserRepository;
import com.learnhub.security.AppUserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Personal lesson notes: private to their author, on any lesson the author may open. */
@Service
@Transactional
public class NoteService {

    private final LessonNoteRepository notes;
    private final LessonRepository lessons;
    private final UserRepository users;
    private final CourseAccess access;

    public NoteService(LessonNoteRepository notes, LessonRepository lessons, UserRepository users, CourseAccess access) {
        this.notes = notes;
        this.lessons = lessons;
        this.users = users;
        this.access = access;
    }

    @Transactional(readOnly = true)
    public NoteDto get(Long lessonId, AppUserPrincipal user) {
        Lesson lesson = openable(lessonId, user);
        return notes.findByUserIdAndLessonId(user.id(), lessonId).map(NoteService::toDto)
                .orElse(new NoteDto(lessonId, lesson.getTitle(), "", null));
    }

    public NoteDto save(Long lessonId, NoteRequest request, AppUserPrincipal user) {
        Lesson lesson = openable(lessonId, user);
        var existing = notes.findByUserIdAndLessonId(user.id(), lessonId);
        String content = request.content().strip();
        if (content.isEmpty()) {
            existing.ifPresent(notes::delete);
            return new NoteDto(lessonId, lesson.getTitle(), "", null);
        }
        LessonNote note = existing.orElseGet(() -> {
            LessonNote n = new LessonNote();
            n.setUser(users.getReferenceById(user.id()));
            n.setLesson(lesson);
            return n;
        });
        note.setContent(content);
        notes.saveAndFlush(note);
        return toDto(note);
    }

    @Transactional(readOnly = true)
    public List<NoteDto> forCourse(Long courseId, AppUserPrincipal user) {
        return notes.forCourse(user.id(), courseId).stream().map(NoteService::toDto).toList();
    }

    private Lesson openable(Long lessonId, AppUserPrincipal user) {
        Lesson lesson = lessons.findById(lessonId).orElseThrow(() -> ApiException.notFound("Leçon introuvable"));
        if (!access.canOpenLesson(lesson, user)) {
            throw ApiException.forbidden("Cette leçon est réservée aux inscrits");
        }
        return lesson;
    }

    private static NoteDto toDto(LessonNote n) {
        return new NoteDto(n.getLesson().getId(), n.getLesson().getTitle(), n.getContent(), n.getUpdatedAt());
    }
}
