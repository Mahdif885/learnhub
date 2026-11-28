package com.learnhub.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class StudyAidParserTest {

    private final ObjectMapper json = new ObjectMapper();

    @Test
    void readsSummaryPointsAndCardsAroundAFence() {
        String answer = """
                Voici les fiches :
                ```json
                {"summary": "Les props transmettent des données.", "keyPoints": ["Lecture seule", "lecture seule!", "Passées par le parent"],
                 "flashcards": [{"question": "Que sont les props ?", "answer": "Des paramètres."},
                                {"front": "Peut-on modifier une prop ?", "back": "Non."},
                                {"question": "Que sont les props ?", "answer": "Doublon"},
                                {"question": "", "answer": "Sans question"},
                                {"q": "Qui passe les props ?", "a": "Le composant parent."}]}
                ```""";

        StudyAidParser.Result result = StudyAidParser.parse(answer, json);

        assertThat(result.summary()).isEqualTo("Les props transmettent des données.");
        assertThat(result.keyPoints()).containsExactly("Lecture seule", "Passées par le parent");
        assertThat(result.flashcards()).extracting(c -> c.question())
                .containsExactly("Que sont les props ?", "Peut-on modifier une prop ?", "Qui passe les props ?");
        assertThat(result.usable()).isTrue();
    }

    @Test
    void rejectsAnswersWithoutEnoughCards() {
        assertThat(StudyAidParser.parse("pas de JSON", json).usable()).isFalse();
        assertThat(StudyAidParser.parse("{\"summary\": \"x\", \"flashcards\": [{\"question\": \"a\", \"answer\": \"b\"}]}", json).usable())
                .isFalse();
    }
}
