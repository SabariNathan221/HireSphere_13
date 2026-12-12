package com.resumescreening.core;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SkillMatcherTest {

    @Test
    void doesNotMatchPartOfAnotherWord() {
        assertThat(SkillMatcher.contains("Experienced in JavaScript", "Java")).isFalse();
        assertThat(SkillMatcher.contains("C++ developer", "C")).isFalse();
    }

    @Test
    void matchesCaseInsensitivelyAndWithPunctuation() {
        assertThat(SkillMatcher.contains("Skills: java, SQL.", "Java")).isTrue();
        assertThat(SkillMatcher.contains("Built with Node.js and CI/CD", "Node.js")).isTrue();
        assertThat(SkillMatcher.contains("Built with Node.js and CI/CD", "CI/CD")).isTrue();
    }

    @Test
    void findAllKeepsVocabularyOrder() {
        assertThat(SkillMatcher.findAll("SQL and Python", List.of("Python", "Java", "SQL")))
                .containsExactly("Python", "SQL");
    }
}
