package com.learnhub.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.learnhub.domain.CourseLevel;
import com.learnhub.domain.LessonType;
import com.learnhub.domain.QuestionType;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import java.io.InputStream;
import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/** The demo catalog (seed/demo-courses.json) is read at startup: a mistake in it must fail here, not in the demo. */
class DemoCatalogTest {

    @Test
    void demoCatalogIsValid() throws Exception {
        DataSeeder.Catalog catalog;
        try (InputStream in = new ClassPathResource("seed/demo-courses.json").getInputStream()) {
            catalog = new ObjectMapper().readValue(in, DataSeeder.Catalog.class);
        }
        Set<String> categories = new HashSet<>();
        catalog.categories().forEach(c -> categories.add(c.slug()));
        Set<String> trainers = new HashSet<>(Set.of("formateur@learnhub.local"));
        catalog.trainers().forEach(t -> trainers.add(t.email()));

        assertThat(catalog.courses()).hasSizeGreaterThanOrEqualTo(7);
        Set<String> slugs = new HashSet<>();
        for (DataSeeder.CourseSeed course : catalog.courses()) {
            assertThat(slugs.add(course.slug())).as("unique slug %s", course.slug()).isTrue();
            assertThat(categories).contains(course.category());
            assertThat(trainers).contains(course.trainer());
            CourseLevel.valueOf(course.level());
            assertThat(course.modules()).isNotEmpty();
            assertThat(course.objectives()).as("objectives of %s", course.slug()).isNotEmpty().allMatch(o -> o.length() <= 200);
            assertThat(course.skills()).as("skills of %s", course.slug()).isNotEmpty().allMatch(k -> k.length() <= 40);

            Set<String> lessonTitles = new HashSet<>();
            for (DataSeeder.ModuleSeed module : course.modules()) {
                assertThat(module.lessons()).isNotEmpty();
                for (DataSeeder.LessonSeed lesson : module.lessons()) {
                    // Titles identify lessons when an existing database is upgraded
                    assertThat(lessonTitles.add(lesson.title())).as("unique lesson %s", lesson.title()).isTrue();
                    LessonType type = LessonType.valueOf(lesson.type());
                    assertThat(lesson.content()).isNotBlank();
                    if (type != LessonType.TEXT) {
                        assertThat(lesson.file()).as("file of %s", lesson.title()).isNotNull();
                        assertThat(new ClassPathResource("seed/" + lesson.file()).exists()).isTrue();
                    }
                }
                if (module.quizzes() == null) {
                    continue;
                }
                for (DataSeeder.QuizSeed quiz : module.quizzes()) {
                    assertThat(quiz.passingScore()).isBetween(1, 100);
                    for (DataSeeder.QuestionSeed question : quiz.questions()) {
                        long correct = question.choices().stream().filter(DataSeeder.ChoiceSeed::correct).count();
                        QuestionType type = QuestionType.valueOf(question.type());
                        assertThat(correct).as(question.text()).isEqualTo(type == QuestionType.MULTIPLE_CHOICE ? correct : 1L)
                                .isGreaterThanOrEqualTo(1L);
                        if (type == QuestionType.TRUE_FALSE) {
                            assertThat(question.choices()).extracting(DataSeeder.ChoiceSeed::text).containsExactly("Vrai", "Faux");
                        }
                    }
                }
            }
        }
    }
}
