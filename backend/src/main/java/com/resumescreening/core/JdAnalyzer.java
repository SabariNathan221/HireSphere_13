package com.resumescreening.core;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Suggests requirements from a job description. The recruiter reviews them before saving. */
public final class JdAnalyzer {
    private JdAnalyzer() {
    }

    public record Analysis(List<String> requiredSkills, List<String> preferredSkills, List<String> degrees,
                           Integer minExperienceMonths, Double minCgpa, List<String> keywords,
                           List<String> mandatoryConditions) {
    }

    private static final Set<String> STOP = Set.of(("a an and are as at be by for from has have in is it its of on or our "
            + "that the their this to we will with you your who what can should must may etc using use work working team "
            + "role job candidate candidates experience skills skill strong good knowledge ability required preferred "
            + "looking join years year plus including such well also about into within per more other new").split(" "));

    public static List<String> keywords(String description, int limit) {
        if (description == null) return List.of();
        Map<String, Integer> count = new LinkedHashMap<>();
        for (String w : description.toLowerCase(Locale.ROOT).split("[^a-z0-9+#.]+")) {
            String word = w.replaceAll("^\\.+|\\.+$", "");
            if (word.length() > 2 && !STOP.contains(word) && !word.matches("\\d+")) count.merge(word, 1, Integer::sum);
        }
        return count.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(limit)
                .map(Map.Entry::getKey).toList();
    }

    public static Analysis analyze(String description, Collection<String> vocabulary) {
        String text = description == null ? "" : description;
        Set<String> required = new LinkedHashSet<>(), preferred = new LinkedHashSet<>();
        List<String> mandatory = new ArrayList<>();
        boolean preferredBlock = false;
        for (String line : text.split("\\R|(?<=\\.)\\s+")) {
            String low = line.toLowerCase(Locale.ROOT);
            boolean optional = low.matches(".*\\b(preferred|nice to have|good to have|bonus|a plus)\\b.*");
            if (low.matches("\\s*(preferred|nice to have|good to have|bonus)[^.]{0,30}:?\\s*")) preferredBlock = true;
            else if (low.matches("\\s*(required|requirements|must have|mandatory)[^.]{0,30}:?\\s*")) preferredBlock = false;
            if (low.matches(".*\\b(must|mandatory|minimum|at least)\\b.*")) mandatory.add(line.strip());
            (optional || preferredBlock ? preferred : required).addAll(SkillMatcher.findAll(line, vocabulary));
        }
        preferred.removeAll(required);

        List<String> degrees = new ArrayList<>();
        for (String d : List.of("B.Tech", "B.E", "M.Tech", "MCA", "BCA", "B.Sc", "M.Sc", "MBA"))
            if (Pattern.compile("(?i)(?<![a-z])" + d.replace(".", "\\.?") + "(?![a-z])").matcher(text).find()
                    && !(d.equals("B.E") && !text.matches("(?s).*\\b(B\\.E|BE/|BE\\b).*"))) degrees.add(d);
        Matcher y = Pattern.compile("(?i)(\\d{1,2})\\s*(?:\\+|-\\s*\\d+)?\\s*years?").matcher(text);
        Integer months = y.find() ? Integer.parseInt(y.group(1)) * 12 : null;
        Double cgpa = CgpaExtractor.extract(text).map(java.math.BigDecimal::doubleValue).orElse(null);
        return new Analysis(List.copyOf(required), List.copyOf(preferred), degrees, months, cgpa,
                keywords(text, 20), mandatory);
    }
}
