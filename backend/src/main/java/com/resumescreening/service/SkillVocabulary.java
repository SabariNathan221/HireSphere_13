package com.resumescreening.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Built-in skill list (derived from the project's dataset) used to show which skills were found in a resume. */
@Component
public class SkillVocabulary {

    private static final Logger log = LoggerFactory.getLogger(SkillVocabulary.class);

    private final List<String> builtIn;

    public SkillVocabulary() {
        List<String> loaded = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                new ClassPathResource("skills.txt").getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String skill = line.trim();
                if (!skill.isEmpty()) {
                    loaded.add(skill);
                }
            }
        } catch (IOException e) {
            log.warn("Could not load skills.txt; only job-profile skills will be detected", e);
        }
        this.builtIn = List.copyOf(loaded);
    }

    /** Built-in skills plus any extra skills (e.g. from a job profile), de-duplicated case-insensitively. */
    public List<String> with(Collection<String> first, Collection<String> second) {
        Map<String, String> merged = new LinkedHashMap<>();
        for (String s : builtIn) {
            merged.putIfAbsent(s.toLowerCase(), s);
        }
        for (Collection<String> extra : List.of(first, second)) {
            for (String s : extra) {
                merged.putIfAbsent(s.toLowerCase(), s);
            }
        }
        return new ArrayList<>(merged.values());
    }
}
