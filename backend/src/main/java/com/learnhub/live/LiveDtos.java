package com.learnhub.live;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Requests and views of a live classroom quiz. */
public final class LiveDtos {

    private LiveDtos() {
    }

    public record StartRequest(@NotNull Long quizId) {}

    public record JoinRequest(@NotBlank @Size(max = 40) String nickname) {}

    public record JoinResponse(String participantId, String nickname) {}

    public record AnswerRequest(@NotBlank String participantId, int questionIndex, @NotNull @Size(max = 10) List<Long> choiceIds) {}

    /** A choice; {@code correct} and {@code count} are null when the viewer may not know them yet. */
    public record ChoiceView(long id, String text, Boolean correct, Integer count) {}

    /** The current question; {@code explanation} only once revealed. */
    public record QuestionView(int index, String text, String type, List<ChoiceView> choices, String explanation) {}

    public record ParticipantView(String id, String nickname) {}

    /** Share of exact answers to each question, for the end screen. Never per person. */
    public record QuestionSummary(int index, String text, int answered, int correct) {}

    /** What the trainer's screen (often projected) shows. */
    public record HostView(String code, long quizId, String quizTitle, String state, int questionIndex, int questionCount,
                           List<ParticipantView> participants, int answered, QuestionView question,
                           List<QuestionSummary> summary, long version) {}

    /** What a phone shows; {@code myChoiceIds} is what this participant sent; {@code myResult} CORRECT, WRONG or NONE once revealed. */
    public record PlayerView(String code, String quizTitle, String state, int questionIndex, int questionCount,
                             int participantCount, String nickname, boolean joined, QuestionView question,
                             List<Long> myChoiceIds, String myResult, long version) {}
}
