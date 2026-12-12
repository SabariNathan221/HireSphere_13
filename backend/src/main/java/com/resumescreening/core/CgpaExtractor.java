package com.resumescreening.core;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Finds a CGPA/GPA value in free text and normalises it to a 10-point scale.
 * Pure Java, no framework dependencies.
 */
public final class CgpaExtractor {

    private static final Pattern PATTERN = Pattern.compile(
            "\\b(cgpa|gpa)\\b[\\s:=\\-]*(?:is\\s+)?([0-9]{1,2}(?:\\.[0-9]{1,2})?)(?:\\s*/\\s*(10|4|5)(?:\\.0+)?)?",
            Pattern.CASE_INSENSITIVE);

    private static final BigDecimal TEN = BigDecimal.TEN;

    private CgpaExtractor() {
    }

    /**
     * Returns the first plausible value, scaled to /10 and rounded to two decimals.
     * "8.5", "8.5/10" stay as-is; "3.6/4" becomes 9.00; "4.2/5" becomes 8.40.
     * A bare "GPA" (not "CGPA") at or below 4.0 with no scale is assumed to be on a 4-point scale.
     */
    public static Optional<BigDecimal> extract(String text) {
        if (text == null || text.isBlank()) {
            return Optional.empty();
        }
        Matcher m = PATTERN.matcher(text);
        while (m.find()) {
            BigDecimal value = new BigDecimal(m.group(2));
            String scale = m.group(3);
            boolean bareGpa = m.group(1).equalsIgnoreCase("gpa");

            BigDecimal normalised;
            if (scale != null) {
                BigDecimal outOf = new BigDecimal(scale);
                if (value.compareTo(outOf) > 0) {
                    continue;
                }
                normalised = value.multiply(TEN).divide(outOf, 2, RoundingMode.HALF_UP);
            } else if (bareGpa && value.compareTo(new BigDecimal("4.0")) <= 0) {
                normalised = value.multiply(TEN).divide(new BigDecimal("4"), 2, RoundingMode.HALF_UP);
            } else {
                normalised = value.setScale(2, RoundingMode.HALF_UP);
            }
            if (normalised.signum() >= 0 && normalised.compareTo(TEN) <= 0) {
                return Optional.of(normalised);
            }
        }
        return Optional.empty();
    }
}
