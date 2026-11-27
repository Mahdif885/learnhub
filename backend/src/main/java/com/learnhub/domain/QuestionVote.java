package com.learnhub.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

/** "I have the same question": one vote per user and question, used to bring common questions up. */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "question_votes", uniqueConstraints = @UniqueConstraint(name = "uk_vote_question_user", columnNames = {"question_id", "user_id"}))
public class QuestionVote extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private LessonQuestion question;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private User user;

    public QuestionVote(LessonQuestion question, User user) {
        this.question = question;
        this.user = user;
    }
}
