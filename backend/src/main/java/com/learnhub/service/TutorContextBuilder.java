package com.learnhub.service;

import com.learnhub.domain.Course;
import com.learnhub.domain.CourseModule;
import com.learnhub.domain.Lesson;
import com.learnhub.domain.LessonType;
import com.learnhub.domain.MediaFile;
import com.learnhub.domain.Quiz;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Turns a course into the text the AI tutor answers from.
 *
 * <ul>
 *   <li>Course description and program (modules, lessons, quiz titles)</li>
 *   <li>Content of text lessons, and text extracted from PDF lessons with PDFBox</li>
 *   <li>Videos appear by title only: there is no transcript</li>
 *   <li>Quiz questions and answers are never included, so the tutor cannot leak them</li>
 * </ul>
 *
 * <p>The content is capped at {@code app.tutor.context-chars}. The open lesson always comes first, then
 * the others in program order until the budget is used.</p>
 */
@Component
public class TutorContextBuilder {

    private static final Logger log = LoggerFactory.getLogger(TutorContextBuilder.class);
    static final int MAX_DOCUMENT_CHARS = 40_000;
    private static final int CACHE_SIZE = 200;

    private final StorageService storage;
    /** Text of PDF documents by media id: extraction is slow and the files never change. */
    private final Map<Long, String> pdfText = new ConcurrentHashMap<>();

    public TutorContextBuilder(StorageService storage) {
        this.storage = storage;
    }

    /** Must run inside a transaction: walks the course's lazy collections. */
    public String build(Course course, Lesson currentLesson, int budget) {
        StringBuilder out = new StringBuilder();
        out.append("<cours>\n");
        out.append("Titre : ").append(course.getTitle()).append('\n');
        if (course.getShortDescription() != null) {
            out.append("Résumé : ").append(course.getShortDescription()).append('\n');
        }
        if (course.getDescription() != null) {
            out.append("Description :\n").append(course.getDescription()).append('\n');
        }
        out.append("Formateur : ").append(course.getTrainer().getFirstName()).append(' ')
                .append(course.getTrainer().getLastName()).append('\n');

        out.append("\n<programme>\n");
        List<Lesson> ordered = new ArrayList<>();
        int moduleNumber = 1;
        for (CourseModule module : course.getModules()) {
            out.append("Module ").append(moduleNumber++).append(" : ").append(module.getTitle()).append('\n');
            for (Lesson lesson : module.getLessons()) {
                out.append("  - Leçon : ").append(lesson.getTitle()).append(" (").append(label(lesson.getType())).append(")\n");
                ordered.add(lesson);
            }
            for (Quiz quiz : module.getQuizzes()) {
                out.append("  - Quiz : ").append(quiz.getTitle()).append('\n');
            }
        }
        out.append("</programme>\n");

        // The open lesson first, so it is always there even when the course is too long for the budget
        if (currentLesson != null) {
            ordered.removeIf(l -> l.getId().equals(currentLesson.getId()));
            ordered.addFirst(currentLesson);
        }
        int remaining = budget - out.length();
        List<String> skipped = new ArrayList<>();
        for (Lesson lesson : ordered) {
            String text = lessonText(lesson);
            if (text.isBlank()) {
                continue;
            }
            String block = "\n<lecon titre=\"" + lesson.getTitle().replace("\"", "'") + "\" module=\""
                    + lesson.getModule().getTitle().replace("\"", "'") + "\">\n" + text.strip() + "\n</lecon>\n";
            if (block.length() > remaining) {
                if (remaining > 2_000) {
                    // Keep the beginning of a long lesson rather than nothing
                    out.append(block, 0, remaining - 40).append("\n[… suite non incluse]\n</lecon>\n");
                    remaining = 0;
                } else {
                    skipped.add(lesson.getTitle());
                }
                continue;
            }
            out.append(block);
            remaining -= block.length();
        }
        if (!skipped.isEmpty()) {
            out.append("\nLeçons dont le contenu n'est pas fourni (cours trop long) : ")
                    .append(String.join(", ", skipped)).append('\n');
        }
        out.append("</cours>");
        return out.toString();
    }

    /** Text of one lesson: the trainer's text, then the PDF content for documents. */
    String lessonText(Lesson lesson) {
        StringBuilder text = new StringBuilder();
        if (lesson.getContent() != null) {
            text.append(lesson.getContent());
        }
        MediaFile media = lesson.getMedia();
        if (lesson.getType() == LessonType.DOCUMENT && media != null && "application/pdf".equals(media.getContentType())) {
            String pdf = pdfText(media);
            if (!pdf.isBlank()) {
                text.append(text.isEmpty() ? "" : "\n\n").append("Contenu du document « ")
                        .append(media.getOriginalName()).append(" » :\n").append(pdf);
            }
        }
        if (lesson.getType() == LessonType.VIDEO && text.isEmpty()) {
            return "(Vidéo sans transcription : seul son titre est connu.)";
        }
        return text.toString();
    }

    private String pdfText(MediaFile media) {
        String cached = pdfText.get(media.getId());
        if (cached != null) {
            return cached;
        }
        String text;
        try (InputStream in = storage.download(media.getObjectKey());
             PDDocument document = Loader.loadPDF(in.readAllBytes())) {
            text = new PDFTextStripper().getText(document);
            text = text.replaceAll("[ \\t]+", " ").replaceAll("\\n{3,}", "\n\n").strip();
            if (text.length() > MAX_DOCUMENT_CHARS) {
                text = text.substring(0, MAX_DOCUMENT_CHARS) + "\n[… suite du document non incluse]";
            }
        } catch (IOException | RuntimeException e) {
            // A scanned PDF, an unreadable file or storage down: answer without it rather than fail
            log.warn("No text extracted from document {}: {}", media.getId(), e.getMessage());
            return "";
        }
        if (pdfText.size() >= CACHE_SIZE) {
            pdfText.clear();
        }
        pdfText.put(media.getId(), text);
        return text;
    }

    private static String label(LessonType type) {
        return switch (type) {
            case VIDEO -> "vidéo";
            case DOCUMENT -> "document";
            default -> "texte";
        };
    }
}
