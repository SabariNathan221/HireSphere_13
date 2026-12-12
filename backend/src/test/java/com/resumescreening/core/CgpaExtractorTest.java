package com.resumescreening.core;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class CgpaExtractorTest {

    @Test
    void extractsDecimalCgpa() {
        assertThat(CgpaExtractor.extract("Education\nCGPA: 8.5")).contains(new BigDecimal("8.50"));
    }

    @Test
    void extractsIntegerCgpa() {
        assertThat(CgpaExtractor.extract("cgpa 9")).contains(new BigDecimal("9.00"));
    }

    @Test
    void normalisesFourPointScale() {
        assertThat(CgpaExtractor.extract("CGPA: 3.6/4")).contains(new BigDecimal("9.00"));
    }

    @Test
    void bareGpaUpToFourIsTreatedAsFourPointScale() {
        assertThat(CgpaExtractor.extract("GPA 3.2")).contains(new BigDecimal("8.00"));
    }

    @Test
    void rejectsOutOfRangeValues() {
        assertThat(CgpaExtractor.extract("CGPA: 15.0")).isEmpty();
    }

    @Test
    void ignoresUnrelatedNumbers() {
        assertThat(CgpaExtractor.extract("Years of Experience: 1")).isEmpty();
        assertThat(CgpaExtractor.extract(null)).isEmpty();
        assertThat(CgpaExtractor.extract("  ")).isEmpty();
    }
}
