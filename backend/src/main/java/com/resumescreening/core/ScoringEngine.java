package com.resumescreening.core;

import com.resumescreening.core.Model.*;

import java.util.*;
import java.util.regex.Pattern;

/**
 * Deterministic, explainable multi-factor scoring. No AI model takes part.
 * A category the job gives nothing to assess against is excluded and the remaining weights are renormalised.
 */
public final class ScoringEngine {
    private ScoringEngine() {
    }

    private static final String[][] CATEGORIES = {
            {"skills", "Technical skills"}, {"projects", "Project relevance"}, {"experience", "Internship and experience"},
            {"jdMatch", "Job description match"}, {"education", "Education and CGPA"}, {"certifications", "Certifications"},
            {"achievements", "Achievements"}, {"softSkills", "Evidence-based soft skills"}};
    private static final int[] FRESHER = {25, 20, 15, 15, 10, 5, 5, 5};
    private static final int[] EXPERIENCED = {30, 15, 30, 15, 5, 3, 2, 0};
    private static final Pattern CONTRIBUTION = Pattern.compile(
            "\\b(built|designed|implemented|developed|created|integrated|deployed|optimi[sz]ed|led|automated)\\b",
            Pattern.CASE_INSENSITIVE);

    public static Map<String, Integer> defaultWeights(String level) {
        int[] w = "EXPERIENCED".equalsIgnoreCase(level) ? EXPERIENCED : FRESHER;
        Map<String, Integer> out = new LinkedHashMap<>();
        for (int i = 0; i < CATEGORIES.length; i++) out.put(CATEGORIES[i][0], w[i]);
        return out;
    }

    private static <T> List<T> list(List<T> l) {
        return l == null ? List.of() : l;
    }

    private static int pct(double fraction) {
        return (int) Math.round(Math.max(0, Math.min(1, fraction)) * 100);
    }

    private static boolean has(Profile p, String text, String skill) {
        return p.skills().stream().anyMatch(skill::equalsIgnoreCase) || SkillMatcher.contains(text, skill);
    }

    private static String degreeKey(String d) {
        return d.toLowerCase(Locale.ROOT).replaceAll("[^a-z]", "")
                .replace("bacheloroftechnology", "btech").replace("bachelorofengineering", "be")
                .replace("masteroftechnology", "mtech").replace("bachelorofscience", "bsc")
                .replace("masterofcomputerapplications", "mca").replace("bachelorofcomputerapplications", "bca");
    }

    private static boolean degreeMatches(Profile p, List<String> wanted) {
        for (Education e : p.education()) {
            for (String w : wanted) {
                if (e.degree() != null && (degreeKey(e.degree()).equals(degreeKey(w))
                        || degreeKey(e.degree()).startsWith(degreeKey(w)))) return true;
                if (e.department() != null && e.department().equalsIgnoreCase(w)) return true;
            }
        }
        return false;
    }

    public static Evaluation evaluate(Profile p, String text, Job job) {
        Requirements r = job.requirements() == null ? Requirements.empty() : job.requirements();
        List<String> required = list(job.requiredSkills()), preferred = list(job.preferredSkills());
        List<String> mandatory = list(r.mandatorySkills());
        Set<String> jobSkills = new LinkedHashSet<>(required);
        jobSkills.addAll(mandatory);
        List<String> allRequired = List.copyOf(jobSkills);
        jobSkills.addAll(preferred);

        List<String> matched = allRequired.stream().filter(x -> has(p, text, x)).toList();
        List<String> missing = allRequired.stream().filter(x -> !has(p, text, x)).toList();
        List<String> matchedPref = preferred.stream().filter(x -> has(p, text, x)).toList();
        List<String> missingPref = preferred.stream().filter(x -> !has(p, text, x)).toList();

        Map<String, Integer> scores = new LinkedHashMap<>();
        Map<String, String> why = new HashMap<>();

        Integer skillScore = null;
        if (!jobSkills.isEmpty()) {
            double req = allRequired.isEmpty() ? 0 : (double) matched.size() / allRequired.size();
            double pref = preferred.isEmpty() ? 0 : (double) matchedPref.size() / preferred.size();
            skillScore = pct(allRequired.isEmpty() ? pref : preferred.isEmpty() ? req : 0.8 * req + 0.2 * pref);
            why.put("skills", "Matched " + matched.size() + "/" + allRequired.size() + " required and "
                    + matchedPref.size() + "/" + preferred.size() + " preferred skills.");
        }
        scores.put("skills", skillScore);

        int target = Math.max(1, Math.min(4, jobSkills.size()));
        if (jobSkills.isEmpty()) {
            scores.put("projects", null);
        } else {
            List<Integer> each = new ArrayList<>();
            int relevant = 0;
            for (Project pr : p.projects()) {
                String body = pr.title() + " " + String.join(" ", pr.details());
                long hit = jobSkills.stream().filter(x -> SkillMatcher.contains(body, x)).count();
                if (hit == 0) {
                    each.add(0);
                    continue;
                }
                relevant++;
                double v = 70 * Math.min(1.0, (double) hit / target);
                if (CONTRIBUTION.matcher(body).find()) v += 15;
                if (!pr.links().isEmpty() || body.matches("(?s).*\\d+\\s*(%|users|requests|records).*")) v += 15;
                each.add((int) Math.round(v));
            }
            each.sort(Comparator.reverseOrder());
            double best = each.isEmpty() ? 0 : each.get(0), second = each.size() < 2 ? 0 : each.get(1);
            scores.put("projects", (int) Math.round(0.7 * best + 0.3 * second));
            why.put("projects", p.projects().isEmpty() ? "No project section was found in the resume."
                    : relevant + " of " + p.projects().size() + " projects use job skills (best counts 70%, second best 30%).");
        }

        int months = p.experience().stream().mapToInt(Experience::months).sum();
        int minMonths = r.minExperienceMonths() == null ? 0 : r.minExperienceMonths();
        int targetMonths = Math.max(minMonths, "EXPERIENCED".equalsIgnoreCase(r.experienceLevel()) ? 24 : 6);
        if (p.experience().isEmpty()) {
            scores.put("experience", 0);
            why.put("experience", "No internship or work experience was found in the resume.");
        } else {
            Set<String> used = new HashSet<>();
            p.experience().forEach(x -> x.technologies().forEach(t -> used.add(t.toLowerCase(Locale.ROOT))));
            long hit = jobSkills.stream().filter(x -> used.contains(x.toLowerCase(Locale.ROOT))).count();
            double duration = Math.min(1.0, (double) months / targetMonths);
            double relevance = jobSkills.isEmpty() ? duration : Math.min(1.0, (double) hit / target);
            scores.put("experience", pct(0.6 * duration + 0.4 * relevance));
            why.put("experience", months + " months found against a " + targetMonths + "-month target; "
                    + hit + " job skills appear in the roles.");
        }

        List<String> keywords = JdAnalyzer.keywords(job.description(), 20);
        if (keywords.isEmpty()) {
            scores.put("jdMatch", null);
        } else {
            long hit = keywords.stream().filter(k -> SkillMatcher.contains(text, k)).count();
            scores.put("jdMatch", pct((double) hit / keywords.size() / 0.7));
            why.put("jdMatch", hit + " of " + keywords.size() + " job description keywords appear (70% earns full marks).");
        }

        List<String> degrees = list(r.degrees());
        Double academic = null;
        if (p.cgpa() != null) academic = p.cgpa().doubleValue() / 10;
        else if (p.percentage() != null) academic = p.percentage().doubleValue() / 100;
        Double degreePart = p.education().stream().noneMatch(e -> e.degree() != null) ? 0.0
                : degrees.isEmpty() || degreeMatches(p, degrees) ? 1.0 : 0.3;
        scores.put("education", pct(academic == null ? 0.5 * degreePart : 0.4 * degreePart + 0.6 * academic));
        why.put("education", (degreePart == 0 ? "No degree found" : degreePart == 1 ? "Degree is relevant" : "Degree differs from the requirement")
                + (academic == null ? "; no CGPA or percentage found." : "; academic score " + pct(academic) + "%."));

        List<String> wantedCerts = new ArrayList<>(list(r.preferredCertifications()));
        wantedCerts.addAll(list(r.mandatoryCertifications()));
        String certText = String.join("\n", p.certifications());
        if (!wantedCerts.isEmpty()) {
            long hit = wantedCerts.stream().filter(c -> SkillMatcher.contains(certText, c)).count();
            scores.put("certifications", pct((double) hit / wantedCerts.size()));
            why.put("certifications", hit + " of " + wantedCerts.size() + " listed certifications found.");
        } else if (!jobSkills.isEmpty()) {
            long hit = p.certifications().stream()
                    .filter(c -> jobSkills.stream().anyMatch(x -> SkillMatcher.contains(c, x))).count();
            scores.put("certifications", pct(hit / 2.0));
            why.put("certifications", hit + " job-related certifications (two earn full marks).");
        } else {
            scores.put("certifications", null);
        }
        scores.put("achievements", pct(p.achievements().size() * 0.4));
        why.put("achievements", p.achievements().size() + " achievements listed.");
        scores.put("softSkills", pct(p.softSkills().size() / 3.0));
        why.put("softSkills", p.softSkills().size() + " soft skills backed by a resume statement.");

        Map<String, Integer> weights = r.weights() == null || r.weights().isEmpty()
                ? defaultWeights(r.experienceLevel()) : r.weights();
        List<Category> categories = new ArrayList<>();
        double total = 0, used = 0;
        for (String[] c : CATEGORIES) {
            Integer score = scores.get(c[0]);
            int weight = weights.getOrDefault(c[0], 0);
            categories.add(new Category(c[0], c[1], score, weight,
                    score == null ? "Not assessed: the job defines nothing to compare against." : why.get(c[0])));
            if (score != null) {
                total += score * weight;
                used += weight;
            }
        }
        int overall = used == 0 ? 0 : (int) Math.round(total / used);

        List<Check> checks = checks(p, text, job, r, mandatory, months);
        String eligibility = checks.stream().anyMatch(c -> c.result().equals("FAIL")) ? "NOT_ELIGIBLE"
                : checks.stream().anyMatch(c -> c.result().equals("UNKNOWN")) ? "UNVERIFIED" : "ELIGIBLE";

        List<String> strengths = new ArrayList<>(), improvements = new ArrayList<>();
        for (Category c : categories) {
            if (c.score() == null || c.weight() == 0) continue;
            if (c.score() >= 70) strengths.add(c.label() + ": " + c.explanation());
            else if (c.score() < 40) improvements.add(c.label() + ": " + c.explanation());
        }
        if (!missing.isEmpty()) improvements.add("Missing required skills: " + String.join(", ", missing) + ".");

        List<String> reasons = new ArrayList<>();
        String recommendation;
        if (eligibility.equals("NOT_ELIGIBLE")) {
            recommendation = "REJECTED";
            reasons.add("A mandatory requirement is not met.");
        } else if (jobSkills.isEmpty()) {
            recommendation = "REVIEW";
            reasons.add("The job lists no skills, so it cannot rank candidates reliably. Add required skills.");
        } else if (eligibility.equals("UNVERIFIED")) {
            recommendation = "REVIEW";
            reasons.add("A mandatory requirement could not be verified from the resume.");
        } else if (overall >= 70 && (allRequired.isEmpty() || matched.size() * 2 >= allRequired.size())) {
            recommendation = "SHORTLISTED";
            reasons.add("Score of " + overall + " meets the shortlist guide of 70.");
        } else {
            recommendation = overall >= 45 ? "REVIEW" : "REJECTED";
            reasons.add("Score of " + overall + (overall >= 45 ? " is between 45 and the shortlist guide." : " is below 45."));
        }
        checks.stream().filter(c -> !c.result().equals("PASS"))
                .forEach(c -> reasons.add(c.requirement() + ": " + c.detail()));

        return new Evaluation(overall, skillScore == null ? 0 : skillScore,
                allRequired.isEmpty() ? null : pct((double) matched.size() / allRequired.size()), categories,
                eligibility, checks, matched, missing, matchedPref, missingPref, strengths, improvements,
                recommendation, reasons, months);
    }

    private static List<Check> checks(Profile p, String text, Job job, Requirements r, List<String> mandatory, int months) {
        List<Check> out = new ArrayList<>();
        if (r.cgpaMandatory() && job.minCgpa() != null && job.minCgpa().signum() > 0) {
            String name = "Minimum CGPA " + job.minCgpa().toPlainString();
            if (p.cgpa() == null) out.add(new Check(name, "UNKNOWN", "No CGPA found in the resume."));
            else out.add(new Check(name, p.cgpa().compareTo(job.minCgpa()) >= 0 ? "PASS" : "FAIL",
                    "Resume states " + p.cgpa().toPlainString() + "."));
        }
        if (r.degreeMandatory() && !list(r.degrees()).isEmpty()) {
            String name = "Degree: " + String.join(" or ", r.degrees());
            boolean none = p.education().stream().allMatch(e -> e.degree() == null);
            out.add(none ? new Check(name, "UNKNOWN", "No degree found in the resume.")
                    : new Check(name, degreeMatches(p, r.degrees()) ? "PASS" : "FAIL", "Compared with listed education."));
        }
        if (r.graduationYearMandatory() && !list(r.graduationYears()).isEmpty()) {
            Integer year = p.education().stream().map(Education::graduationYear).filter(Objects::nonNull)
                    .max(Integer::compare).orElse(null);
            String name = "Graduation year " + r.graduationYears();
            out.add(year == null ? new Check(name, "UNKNOWN", "No graduation year found.")
                    : new Check(name, r.graduationYears().contains(year) ? "PASS" : "FAIL", "Resume shows " + year + "."));
        }
        if (r.experienceMandatory() && r.minExperienceMonths() != null && r.minExperienceMonths() > 0) {
            String name = "Experience of " + r.minExperienceMonths() + " months";
            out.add(p.experience().isEmpty() || months == 0 ? new Check(name, "UNKNOWN", "No dated experience found.")
                    : new Check(name, months >= r.minExperienceMonths() ? "PASS" : "FAIL", months + " months found."));
        }
        for (String cert : list(r.mandatoryCertifications())) {
            String name = "Certification: " + cert;
            if (SkillMatcher.contains(String.join("\n", p.certifications()), cert)) out.add(new Check(name, "PASS", "Listed."));
            else if (p.certifications().isEmpty()) out.add(new Check(name, "UNKNOWN", "No certifications section found."));
            else out.add(new Check(name, "FAIL", "Not among the listed certifications."));
        }
        for (String skill : mandatory) {
            String name = "Mandatory skill: " + skill;
            if (has(p, text, skill)) out.add(new Check(name, "PASS", "Found in the resume."));
            else if (p.skills().isEmpty()) out.add(new Check(name, "UNKNOWN", "No skills could be read from the resume."));
            else out.add(new Check(name, "FAIL", "Not mentioned in the resume."));
        }
        return out;
    }
}
