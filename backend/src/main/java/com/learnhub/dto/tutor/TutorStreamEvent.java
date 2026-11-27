package com.learnhub.dto.tutor;

/**
 * Pushed on {@code /user/queue/tutor} while the tutor writes its answer.
 *
 * <ul>
 *   <li>{@code DELTA}: {@code text} is the next piece of the answer</li>
 *   <li>{@code DONE}: {@code message} is the complete answer, as saved</li>
 *   <li>{@code ERROR}: {@code text} explains the problem; nothing was saved</li>
 * </ul>
 */
public record TutorStreamEvent(String replyId, Long courseId, String type, String text, TutorMessageDto message) {

    public static TutorStreamEvent delta(String replyId, Long courseId, String text) {
        return new TutorStreamEvent(replyId, courseId, "DELTA", text, null);
    }

    public static TutorStreamEvent done(String replyId, Long courseId, TutorMessageDto message) {
        return new TutorStreamEvent(replyId, courseId, "DONE", null, message);
    }

    public static TutorStreamEvent error(String replyId, Long courseId, String text) {
        return new TutorStreamEvent(replyId, courseId, "ERROR", text, null);
    }
}
