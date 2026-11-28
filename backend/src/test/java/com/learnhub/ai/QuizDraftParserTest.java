package com.learnhub.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.learnhub.domain.QuestionType;
import com.learnhub.dto.quiz.ChoiceRequest;
import com.learnhub.dto.quiz.QuestionRequest;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class QuizDraftParserTest {

    private final ObjectMapper json = new ObjectMapper();
    private static final Set<QuestionType> ALL = EnumSet.allOf(QuestionType.class);

    @Test
    void keepsWellFormedQuestionsOfEachType() {
        String answer = """
                Voici le quiz :
                ```json
                {"questions": [
                  {"text": "Que renvoie une jointure INNER JOIN ?", "type": "SINGLE_CHOICE",
                   "choices": [{"text": "Les lignes qui correspondent des deux côtés", "correct": true},
                               {"text": "Toutes les lignes de gauche", "correct": false},
                               {"text": "Toutes les lignes de droite", "correct": false}],
                   "explanation": "Seules les correspondances sont gardées."},
                  {"question": "Quelles clauses filtrent ?", "type": "multiple choice",
                   "answers": [{"text": "WHERE", "isCorrect": true}, {"text": "HAVING", "isCorrect": true},
                               {"text": "ORDER BY", "isCorrect": false}]},
                  {"text": "GROUP BY regroupe des lignes.", "type": "vrai/faux",
                   "choices": [{"text": "true", "correct": true}, {"text": "false", "correct": false}]}
                ]}
                ```""";
        QuizDraftParser.Result result = QuizDraftParser.parse(answer, json, List.of(), ALL, 10);

        assertThat(result.rejected()).isZero();
        assertThat(result.questions()).extracting(QuestionRequest::type)
                .containsExactly(QuestionType.SINGLE_CHOICE, QuestionType.MULTIPLE_CHOICE, QuestionType.TRUE_FALSE);
        assertThat(result.questions().get(0).explanation()).isEqualTo("Seules les correspondances sont gardées.");
        assertThat(result.questions().get(1).points()).isEqualTo(2.0);
        // True/false choices are normalized to "Vrai" then "Faux"
        assertThat(result.questions().get(2).choices())
                .containsExactly(new ChoiceRequest(null, "Vrai", true), new ChoiceRequest(null, "Faux", false));
    }

    @Test
    void dropsBrokenDuplicatedOrUnwantedQuestions() {
        String answer = """
                {"questions": [
                  {"text": "Deux bonnes réponses en choix unique ?", "type": "SINGLE_CHOICE",
                   "choices": [{"text": "A", "correct": true}, {"text": "B", "correct": true}, {"text": "C", "correct": false}]},
                  {"text": "Aucune bonne réponse", "type": "SINGLE_CHOICE",
                   "choices": [{"text": "A", "correct": false}, {"text": "B", "correct": false}]},
                  {"text": "Toutes cochées", "type": "MULTIPLE_CHOICE",
                   "choices": [{"text": "A", "correct": true}, {"text": "B", "correct": true}, {"text": "C", "correct": true}]},
                  {"text": "Qu'est-ce qu'une clé primaire ?", "type": "SINGLE_CHOICE",
                   "choices": [{"text": "Un identifiant unique", "correct": true}, {"text": "Un index", "correct": false}]},
                  {"text": "Qu’est-ce qu’une CLÉ primaire ?", "type": "SINGLE_CHOICE",
                   "choices": [{"text": "Un identifiant unique", "correct": true}, {"text": "Un index", "correct": false}]},
                  {"text": "Une table a une seule clé primaire.", "type": "TRUE_FALSE", "answer": true}
                ]}""";
        QuizDraftParser.Result result = QuizDraftParser.parse(answer, json, List.of("Qu'est-ce qu'une clé étrangère ?"),
                EnumSet.of(QuestionType.SINGLE_CHOICE), 10);

        // Kept: the primary key question once; the true/false one is of a type not asked for
        assertThat(result.questions()).extracting(QuestionRequest::text).containsExactly("Qu'est-ce qu'une clé primaire ?");
        assertThat(result.rejected()).isEqualTo(5);
    }

    @Test
    void avoidsExistingQuestionsAndRespectsTheCount() {
        String answer = """
                [{"text": "Question A", "choices": [{"text": "x", "correct": true}, {"text": "y", "correct": false}]},
                 {"text": "Question B", "choices": [{"text": "x", "correct": true}, {"text": "y", "correct": false}]},
                 {"text": "Question C", "choices": [{"text": "x", "correct": true}, {"text": "y", "correct": false}]}]""";
        QuizDraftParser.Result result = QuizDraftParser.parse(answer, json, List.of("question a"), ALL, 1);
        assertThat(result.questions()).extracting(QuestionRequest::text).containsExactly("Question B");
    }

    @Test
    void notJsonGivesNothing() {
        assertThat(QuizDraftParser.parse("Désolé, je ne peux pas.", json, List.of(), ALL, 5).questions()).isEmpty();
        assertThat(QuizDraftParser.parse("{\"questions\": [", json, List.of(), ALL, 5).questions()).isEmpty();
    }
}
