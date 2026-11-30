package com.learnhub.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.learnhub.domain.CourseLevel;
import com.learnhub.dto.course.CourseOutlineDto;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CourseOutlineParserTest {

    private final ObjectMapper json = new ObjectMapper();

    private CourseOutlineParser.Result parse(String answer) {
        return CourseOutlineParser.parse(answer, json, "Les bases de SQL", CourseLevel.BEGINNER, "qwen2.5:3b");
    }

    @Test
    void readsAPlanAroundAFence() {
        String answer = """
                Voici le plan :
                ```json
                {"title": "SQL pour débuter", "shortDescription": "Interrogez une base en une semaine.",
                 "description": "Un cours pratique.", "objectives": ["Écrire une requête SELECT", "Filtrer avec WHERE"],
                 "skills": ["SQL", "Jointures", "sql"],
                 "modules": [
                   {"title": "Premières requêtes", "description": "Lire des données",
                    "lessons": [{"title": "SELECT", "summary": "Choisir des colonnes."}, {"title": "WHERE", "summary": "Filtrer des lignes."}]},
                   {"title": "Relier les tables", "lessons": [{"title": "INNER JOIN", "summary": "Associer deux tables."}]}]}
                ```
                Bonne préparation !""";

        CourseOutlineParser.Result result = parse(answer);

        assertThat(result.usable()).isTrue();
        CourseOutlineDto outline = result.outline();
        assertThat(outline.title()).isEqualTo("SQL pour débuter");
        assertThat(outline.level()).isEqualTo(CourseLevel.BEGINNER);
        assertThat(outline.model()).isEqualTo("qwen2.5:3b");
        assertThat(outline.objectives()).containsExactly("Écrire une requête SELECT", "Filtrer avec WHERE");
        assertThat(outline.skills()).containsExactly("SQL", "Jointures");
        assertThat(outline.modules()).extracting(CourseOutlineDto.Module::title).containsExactly("Premières requêtes", "Relier les tables");
        assertThat(outline.modules().get(0).lessons()).extracting(CourseOutlineDto.Lesson::title).containsExactly("SELECT", "WHERE");
        assertThat(outline.modules().get(0).lessons().get(0).summary()).isEqualTo("Choisir des colonnes.");
        assertThat(result.rejected()).isZero();
    }

    @Test
    void acceptsFrenchNamesAndLessonsAsPlainTexts() {
        CourseOutlineParser.Result result = parse("""
                {"cours": {"titre": "Découvrir React", "objectifs": ["Créer un composant"], "competences": ["React"],
                 "chapitres": [{"titre": "Les composants", "lecons": ["JSX", "Les props", {"titre": "L'état", "resume": "useState."}]}]}}""");

        assertThat(result.usable()).isTrue();
        assertThat(result.outline().title()).isEqualTo("Découvrir React");
        assertThat(result.outline().modules().get(0).lessons()).extracting(CourseOutlineDto.Lesson::title)
                .containsExactly("JSX", "Les props", "L'état");
        assertThat(result.outline().modules().get(0).lessons().get(0).summary()).isNull();
        assertThat(result.outline().modules().get(0).lessons().get(2).summary()).isEqualTo("useState.");
    }

    @Test
    void dropsEmptyModulesAndRepeatedTitles() {
        CourseOutlineParser.Result result = parse("""
                {"modules": [
                  {"title": "Module vide", "lessons": []},
                  {"title": "Requêtes", "lessons": [{"title": "SELECT"}, {"title": "select"}, {"summary": "sans titre"}]},
                  {"title": "requêtes", "lessons": [{"title": "Doublon de module"}]}]}""");

        assertThat(result.usable()).isTrue();
        // No title in the answer: the trainer's topic is used
        assertThat(result.outline().title()).isEqualTo("Les bases de SQL");
        assertThat(result.outline().modules()).hasSize(1);
        assertThat(result.outline().modules().get(0).lessons()).extracting(CourseOutlineDto.Lesson::title).containsExactly("SELECT");
        // Two lessons (duplicate, untitled) and two modules (empty, duplicate)
        assertThat(result.rejected()).isEqualTo(4);
        assertThat(result.outline().objectives()).isEmpty();
    }

    @Test
    void rejectsAnswersWithoutAnyModule() {
        assertThat(parse("pas de JSON").usable()).isFalse();
        assertThat(parse("{\"title\": \"Un titre seul\"}").usable()).isFalse();
        assertThat(parse("{\"title\": \"x\", \"modules\": [{\"title\": \"Sans leçon\"}]}").usable()).isFalse();
        assertThat(parse(null).usable()).isFalse();
    }
}
