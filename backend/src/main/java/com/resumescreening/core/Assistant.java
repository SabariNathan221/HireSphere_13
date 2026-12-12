package com.resumescreening.core;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Answers supported recruiting questions from stored data only. It never changes a candidate's status. */
public final class Assistant {
    private Assistant() {
    }

    public record Candidate(long id, String name, String job, int score, String eligibility, String decision,
                            List<String> skills, List<String> missing, String breakdown) {
    }

    public record Answer(String text, List<Long> candidateIds) {
    }

    private static final String HELP = "I can answer: \"top 5 candidates for <job>\", \"candidates with score above 80\", "
            + "\"find candidates with Java and MySQL\", \"explain <name>\", \"compare <name> and <name>\", "
            + "\"common missing skills\", \"summarize <job>\".";

    private static Answer answer(String intro, List<Candidate> list, boolean detail) {
        if (list.isEmpty()) return new Answer("No stored candidate matches that.", List.of());
        String body = list.stream().map(c -> "• " + c.name() + " (" + c.job() + "): " + c.score() + "/100, "
                        + c.eligibility().replace('_', ' ').toLowerCase()
                        + (detail ? "\n  " + c.breakdown() + (c.missing().isEmpty() ? "" : "\n  Missing: " + String.join(", ", c.missing())) : ""))
                .collect(Collectors.joining("\n"));
        return new Answer(intro + "\n" + body, list.stream().map(Candidate::id).toList());
    }

    public static Answer ask(String question, List<Candidate> all, Collection<String> vocabulary) {
        String q = question == null ? "" : question.toLowerCase(Locale.ROOT);
        if (all.isEmpty()) return new Answer("There are no screened candidates yet.", List.of());
        List<Candidate> ranked = all.stream().sorted(Comparator.comparingInt(Candidate::score).reversed()).toList();
        String job = ranked.stream().map(Candidate::job).distinct()
                .filter(j -> q.contains(j.toLowerCase(Locale.ROOT))).max(Comparator.comparingInt(String::length)).orElse(null);
        List<Candidate> scope = job == null ? ranked : ranked.stream().filter(c -> c.job().equals(job)).toList();
        String where = job == null ? "across all jobs" : "for " + job;
        List<Candidate> named = scope.stream().filter(c -> SkillMatcher.contains(q, c.name())).toList();

        if (q.contains("missing")) {
            Map<String, Long> gaps = scope.stream().flatMap(c -> c.missing().stream())
                    .collect(Collectors.groupingBy(x -> x, Collectors.counting()));
            if (gaps.isEmpty()) return new Answer("No missing required skills are recorded " + where + ".", List.of());
            return new Answer("Most common missing required skills " + where + ":\n" + gaps.entrySet().stream()
                    .sorted((a, b) -> Long.compare(b.getValue(), a.getValue())).limit(8)
                    .map(e -> "• " + e.getKey() + ": " + e.getValue() + " of " + scope.size() + " candidates")
                    .collect(Collectors.joining("\n")), List.of());
        }
        if (q.contains("summar") || q.contains("status")) {
            Map<String, Long> d = scope.stream().collect(Collectors.groupingBy(Candidate::decision, TreeMap::new, Collectors.counting()));
            return new Answer("Recruitment status " + where + ": " + scope.size() + " candidates, average score "
                    + Math.round(scope.stream().mapToInt(Candidate::score).average().orElse(0))
                    + ". Recruiter decisions: " + d + ".", List.of());
        }
        if (!named.isEmpty()) return answer("Score breakdown:", named, true);

        Matcher above = Pattern.compile("(?:above|over|greater than|at least|>)\\s*(\\d{1,3})").matcher(q);
        List<String> skills = SkillMatcher.findAll(job == null ? q : q.replace(job.toLowerCase(Locale.ROOT), " "), vocabulary);
        if (above.find()) {
            int min = Integer.parseInt(above.group(1));
            boolean inclusive = above.group().startsWith("at least");
            return answer("Candidates " + where + " scoring " + (inclusive ? "at least " : "above ") + min + ":",
                    scope.stream().filter(c -> inclusive ? c.score() >= min : c.score() > min).limit(25).toList(), false);
        }
        if (!skills.isEmpty()) {
            return answer("Candidates " + where + " with " + String.join(" and ", skills) + ":",
                    scope.stream().filter(c -> skills.stream().allMatch(s -> c.skills().stream().anyMatch(s::equalsIgnoreCase)))
                            .limit(25).toList(), false);
        }
        if (q.contains("top") || q.contains("best") || q.contains("rank")) {
            Matcher n = Pattern.compile("\\b(\\d{1,2})\\b").matcher(q);
            int limit = n.find() ? Integer.parseInt(n.group(1))
                    : q.contains("five") ? 5 : q.contains("three") ? 3 : q.contains("ten") ? 10 : 5;
            return answer("Top candidates " + where + " by match score:", scope.stream().limit(limit).toList(), false);
        }
        return new Answer(HELP, List.of());
    }
}
