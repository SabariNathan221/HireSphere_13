package com.resumescreening.core;

import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Best-effort extraction of name, email and phone from resume text. */
public final class ContactExtractor {

    public record Contact(String name, String email, String phone) {
    }

    private static final Pattern EMAIL = Pattern.compile("[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}");
    private static final Pattern PHONE = Pattern.compile("(?<![\\d])(\\+?\\d[\\d\\s().\\-]{8,18}\\d)(?![\\d])");
    private static final Pattern NAME_LINE = Pattern.compile(
            "^\\p{L}[\\p{L}.'\\-]*(?:\\s+\\p{L}[\\p{L}.'\\-]*){0,4}$");
    private static final Set<String> NOT_NAMES = Set.of(
            "resume", "curriculum vitae", "cv", "education", "skills", "experience", "profile",
            "summary", "contact", "objective", "work experience", "projects", "certifications");

    private ContactExtractor() {
    }

    public static Contact extract(String text) {
        if (text == null) {
            return new Contact(null, null, null);
        }
        return new Contact(findName(text), findEmail(text), findPhone(text));
    }

    static String findEmail(String text) {
        Matcher m = EMAIL.matcher(text);
        return m.find() ? m.group() : null;
    }

    static String findPhone(String text) {
        Matcher m = PHONE.matcher(text);
        while (m.find()) {
            String candidate = m.group(1).trim();
            long digits = candidate.chars().filter(Character::isDigit).count();
            if (digits >= 10 && digits <= 15) {
                return candidate;
            }
        }
        return null;
    }

    static String findName(String text) {
        int inspected = 0;
        for (String raw : text.split("\\R")) {
            String line = raw.trim();
            if (line.isEmpty()) {
                continue;
            }
            if (++inspected > 8) {
                break;
            }
            if (line.length() <= 60 && NAME_LINE.matcher(line).matches()
                    && !NOT_NAMES.contains(line.toLowerCase())) {
                return line;
            }
        }
        return null;
    }
}
