package com.resumescreening.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Whole-term, case-insensitive skill matching. "Java" does not match "JavaScript",
 * and terms such as "C++", "CI/CD" and "Node.js" are handled literally.
 */
public final class SkillMatcher {

    private static final Map<String, Pattern> CACHE = new ConcurrentHashMap<>();

    private SkillMatcher() {
    }

    public static boolean contains(String text, String skill) {
        if (text == null || skill == null || skill.isBlank()) {
            return false;
        }
        Pattern p = CACHE.computeIfAbsent(skill.trim().toLowerCase(), key -> Pattern.compile(
                "(?<![\\p{L}\\p{N}+#])" + Pattern.quote(key) + "(?![\\p{L}\\p{N}+#])",
                Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE));
        return p.matcher(text).find();
    }

    /** Skills from the vocabulary that occur in the text, in vocabulary order. */
    public static List<String> findAll(String text, Collection<String> vocabulary) {
        List<String> found = new ArrayList<>();
        for (String skill : vocabulary) {
            if (contains(text, skill)) {
                found.add(skill);
            }
        }
        return found;
    }
}
