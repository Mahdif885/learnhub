package com.learnhub.dto.tutor;

/**
 * Answer to a question: the saved question, and the id under which the reply is streamed
 * on {@code /user/queue/tutor}.
 */
public record TutorQuestionAccepted(TutorMessageDto question, String replyId) {}
