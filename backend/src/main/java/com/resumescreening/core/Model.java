package com.resumescreening.core;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** Framework-free data types shared by parsing, scoring and persistence (stored as JSON). */
public final class Model {
    private Model() {
    }

    public record Education(String degree, String department, String institution, Integer graduationYear, String evidence) {
    }

    public record Experience(String title, String company, String duration, int months, boolean internship,
                             List<String> details, List<String> technologies) {
    }

    public record Project(String title, List<String> details, List<String> technologies, List<String> links) {
    }

    public record SoftSkill(String name, String evidence) {
    }

    public record Profile(String name, String email, String phone, String location, String linkedin, String github,
                          String portfolio, BigDecimal cgpa, BigDecimal percentage, List<Education> education,
                          List<String> skills, Map<String, List<String>> skillGroups, List<Experience> experience,
                          List<Project> projects, List<String> certifications, List<String> achievements,
                          List<String> languages, List<SoftSkill> softSkills, Map<String, String> confidence) {
    }

    /** Everything a job asks for. Null collections and flags are treated as empty / false. */
    public record Requirements(String department, List<String> degrees, List<Integer> graduationYears,
                               Integer minExperienceMonths, String experienceLevel, List<String> preferredCertifications,
                               List<String> mandatoryCertifications, List<String> mandatorySkills, String location,
                               String employmentType, boolean cgpaMandatory, boolean degreeMandatory,
                               boolean graduationYearMandatory, boolean experienceMandatory, Map<String, Integer> weights) {
        public static Requirements empty() {
            return new Requirements(null, null, null, null, "FRESHER", null, null, null, null, null,
                    false, false, false, false, null);
        }
    }

    public record Job(String title, String description, BigDecimal minCgpa, List<String> requiredSkills,
                      List<String> preferredSkills, Requirements requirements) {
    }

    /** score is null when the job gives nothing to assess this category against. */
    public record Category(String key, String label, Integer score, int weight, String explanation) {
    }

    /** result: PASS, FAIL or UNKNOWN. Requirements that do not apply are not listed. */
    public record Check(String requirement, String result, String detail) {
    }

    public record Evaluation(int overallScore, int skillScore, Integer skillMatchPercent, List<Category> categories,
                             String eligibility, List<Check> checks, List<String> matchedRequired,
                             List<String> missingRequired, List<String> matchedPreferred, List<String> missingPreferred,
                             List<String> strengths, List<String> improvements, String recommendation,
                             List<String> reasons, int experienceMonths) {
    }
}
