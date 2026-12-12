package com.resumescreening.core;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ContactExtractorTest {

    private static final String RESUME = """
            John Doe
            Software Engineer | AI Enthusiast
            Email: johndoe@example.com | Phone: +1234567890
            """;

    @Test
    void extractsNameEmailAndPhone() {
        ContactExtractor.Contact c = ContactExtractor.extract(RESUME);
        assertThat(c.name()).isEqualTo("John Doe");
        assertThat(c.email()).isEqualTo("johndoe@example.com");
        assertThat(c.phone()).isEqualTo("+1234567890");
    }

    @Test
    void returnsNullsWhenNothingFound() {
        ContactExtractor.Contact c = ContactExtractor.extract("RESUME\n2019 - 2023\n");
        assertThat(c.name()).isNull();
        assertThat(c.email()).isNull();
        assertThat(c.phone()).isNull();
    }
}
