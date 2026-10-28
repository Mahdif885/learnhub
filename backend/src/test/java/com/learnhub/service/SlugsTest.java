package com.learnhub.service;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class SlugsTest {

    @Test
    void removesAccentsPunctuationAndCase() {
        assertThat(Slugs.slugify("Introduction à React !")).isEqualTo("introduction-a-react");
        assertThat(Slugs.slugify("  Java EE & JAX-RS : l'essentiel  ")).isEqualTo("java-ee-jax-rs-l-essentiel");
    }

    @Test
    void neverReturnsAnEmptySlug() {
        assertThat(Slugs.slugify("!!!")).isEqualTo("cours");
        assertThat(Slugs.slugify(null)).isEqualTo("cours");
    }

    @Test
    void addsASuffixWhenTheSlugIsTaken() {
        Set<String> taken = Set.of("react", "react-2");
        assertThat(Slugs.unique("React", taken::contains)).isEqualTo("react-3");
        assertThat(Slugs.unique("Vue", taken::contains)).isEqualTo("vue");
    }

    @Test
    void limitsTheLength() {
        assertThat(Slugs.slugify("a".repeat(500))).hasSize(200);
    }
}
