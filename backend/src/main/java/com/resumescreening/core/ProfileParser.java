package com.resumescreening.core;

import com.resumescreening.core.Model.*;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Rule-based resume parser. It only reports text that is present; anything not found stays null or empty. */
public final class ProfileParser {
    private ProfileParser() {
    }

    private static final Map<String, String> HEADINGS = new HashMap<>();

    static {
        head("education", "education", "academic background", "academics", "academic qualifications", "qualifications");
        head("skills", "skills", "technical skills", "core competencies", "technologies", "key skills");
        head("experience", "experience", "work experience", "professional experience", "employment history",
                "internship", "internships", "internship experience", "employment");
        head("projects", "projects", "academic projects", "personal projects", "key projects");
        head("certifications", "certifications", "certificates", "courses", "licenses and certifications");
        head("achievements", "achievements", "awards", "awards and achievements", "honors", "hackathons",
                "publications", "accomplishments");
        head("languages", "languages", "languages known");
        head("other", "summary", "profile", "objective", "career objective", "contact", "interests", "hobbies",
                "declaration", "additional details", "additional information", "personal details", "soft skills", "extracurricular activities", "activities", "references");
    }

    private static void head(String section, String... names) {
        for (String n : names) HEADINGS.put(n, section);
    }

    private static final Pattern BULLET = Pattern.compile("^\\s*(?:[•▪●◦‣∙*\\-–>]|\\d+[.)])\\s+");
    private static final String MONTH = "(?:jan|feb|mar|apr|may|jun|jul|aug|sep|oct|nov|dec)[a-z]*\\.?";
    private static final String DATE = "(?:(?:" + MONTH + "\\s*'?|\\d{1,2}/)?(?:19|20)\\d{2})";
    private static final Pattern RANGE = Pattern.compile(
            "(" + DATE + ")\\s*(?:-|–|—|to)\\s*(" + DATE + "|present|current|till date|now)", Pattern.CASE_INSENSITIVE);
    private static final Pattern DURATION = Pattern.compile("(\\d{1,2})\\s*\\+?\\s*(months?|years?|yrs?)\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern DEGREE = Pattern.compile(
            "(?<![\\p{L}])(B\\.?\\s?Tech|B\\.E\\.?|BE(?=\\s+(?:in|-|\\())|B\\.?\\s?Sc|BCA|BBA|B\\.?\\s?Com|M\\.?\\s?Tech|M\\.E\\.|M\\.?\\s?Sc|MCA|MBA|Ph\\.?D|Bachelor(?:'s)?(?:\\s+of\\s+[A-Za-z]+)?|Master(?:'s)?(?:\\s+of\\s+[A-Za-z]+)?|Diploma)(?![\\p{L}])",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern DEPARTMENT = Pattern.compile(
            "(computer science(?: (?:and|&) engineering)?|information technology|electronics(?: (?:and|&) communication)?(?: engineering)?|electrical(?: and electronics)? engineering|mechanical engineering|civil engineering|artificial intelligence(?: (?:and|&) (?:data science|machine learning))?|data science|computer applications|\\bCSE\\b|\\bECE\\b|\\bEEE\\b)",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern YEAR = Pattern.compile("(?<!\\d)(19[89]\\d|20[0-4]\\d)(?!\\d)");
    private static final Pattern PERCENT = Pattern.compile("(?<![\\d.])(\\d{2}(?:\\.\\d{1,2})?)\\s*%");
    private static final Pattern URL = Pattern.compile(
            "(?:https?://|www\\.|linkedin\\.com/|github\\.com/)[^\\s|,;)<>]*", Pattern.CASE_INSENSITIVE);
    private static final Pattern LOCATION = Pattern.compile("(?:location|address)\\s*[:\\-]\\s*([^|\\n]{2,80})",
            Pattern.CASE_INSENSITIVE);

    private static final Map<String, Pattern> SOFT = new LinkedHashMap<>();

    static {
        SOFT.put("Leadership", soft("\\b(led|headed|mentored|coordinated|captain(?:ed)?|organi[sz]ed)\\b"));
        SOFT.put("Teamwork", soft("\\b(collaborated|team of \\d+|cross-functional|pair programm\\w+|worked with .{0,20}team)\\b"));
        SOFT.put("Communication", soft("\\b(presented|conducted (?:a )?(?:workshop|session|training)|public speaking|documented)\\b"));
        SOFT.put("Problem-solving", soft("\\b(solved|resolved|debugged|optimi[sz]ed|reduced .{0,40}by \\d+)"));
        SOFT.put("Adaptability", soft("\\b(adapted|quickly learn\\w+|self[- ]taught|migrated)\\b"));
    }

    private static Pattern soft(String regex) {
        return Pattern.compile(regex, Pattern.CASE_INSENSITIVE);
    }

    private static final Map<String, Set<String>> GROUPS = new LinkedHashMap<>();

    static {
        group("Programming languages", "java,python,c++,go,kotlin,javascript,typescript,sql,bash scripting,html,css");
        group("Frameworks", "spring boot,react,angular,vue,next.js,node.js,express,django,flask,fastapi,hibernate,tailwind,redux,junit");
        group("Databases", "mysql,postgresql,mongodb,redis");
        group("Cloud platforms", "aws,azure,gcp,cloud computing");
        group("Development tools", "git,github,docker,kubernetes,jenkins,jira,maven,postman,ansible,terraform,linux,ci/cd,selenium");
        group("Machine learning", "machine learning,deep learning,tensorflow,pytorch,keras,scikit-learn,nlp,computer vision,neural networks");
        group("Data analytics", "data analysis,data visualization,power bi,tableau,excel,pandas,numpy,spark,hadoop,statistics,power query,big data");
    }

    private static void group(String name, String csv) {
        GROUPS.put(name, Set.of(csv.split(",")));
    }

    static Map<String, List<String>> sections(String text) {
        Map<String, List<String>> out = new HashMap<>();
        String current = "header";
        for (String raw : text.split("\\R")) {
            String line = raw.strip();
            if (line.isEmpty()) continue;
            String key = line.toLowerCase(Locale.ROOT).replace("&", "and").replaceAll("[:\\-–_|]+$", "").strip();
            String inline = null;
            int colon = key.indexOf(':');
            if (colon > 0 && HEADINGS.containsKey(key.substring(0, colon).strip())) {
                inline = line.substring(line.indexOf(':') + 1).strip();
                key = key.substring(0, colon).strip();
            }
            if (HEADINGS.containsKey(key)) {
                current = HEADINGS.get(key);
                if (inline != null && !inline.isEmpty()) out.computeIfAbsent(current, k -> new ArrayList<>()).add(inline);
                continue;
            }
            out.computeIfAbsent(current, k -> new ArrayList<>()).add(line);
        }
        return out;
    }

    public static Profile parse(String text, Collection<String> vocabulary, YearMonth asOf) {
        String t = text == null ? "" : text;
        Map<String, List<String>> s = sections(t);
        ContactExtractor.Contact contact = ContactExtractor.extract(t);

        String linkedin = null, github = null, portfolio = null;
        Matcher u = URL.matcher(String.join("\n", s.getOrDefault("header", List.of()) ) + "\n"
                + String.join("\n", s.getOrDefault("other", List.of())));
        while (u.find()) {
            String url = u.group().replaceAll("[.]+$", "");
            String low = url.toLowerCase(Locale.ROOT);
            if (low.contains("linkedin.com")) linkedin = linkedin == null ? url : linkedin;
            else if (low.contains("github.com")) github = github == null ? url : github;
            else portfolio = portfolio == null ? url : portfolio;
        }
        Matcher loc = LOCATION.matcher(t);
        String location = loc.find() ? loc.group(1).strip() : null;

        BigDecimal cgpa = CgpaExtractor.extract(t).orElse(null);
        BigDecimal percentage = null;
        for (String line : s.getOrDefault("education", List.of())) {
            Matcher m = PERCENT.matcher(line);
            if (m.find()) {
                percentage = new BigDecimal(m.group(1));
                break;
            }
        }

        List<String> skills = SkillMatcher.findAll(t, vocabulary);
        Map<String, List<String>> groups = new LinkedHashMap<>();
        for (String skill : skills) {
            String g = GROUPS.entrySet().stream().filter(e -> e.getValue().contains(skill.toLowerCase(Locale.ROOT)))
                    .map(Map.Entry::getKey).findFirst().orElse("Other");
            groups.computeIfAbsent(g, k -> new ArrayList<>()).add(skill);
        }

        List<Education> education = education(s.getOrDefault("education", List.of()));
        List<Experience> experience = experience(s.getOrDefault("experience", List.of()), vocabulary, asOf);
        List<Project> projects = projects(s.getOrDefault("projects", List.of()), vocabulary);
        List<String> languages = new ArrayList<>();
        for (String line : s.getOrDefault("languages", List.of()))
            for (String part : strip(line).split("[,;|]")) if (!part.isBlank()) languages.add(part.strip());

        List<SoftSkill> soft = new ArrayList<>();
        List<String> actions = new ArrayList<>();
        for (String sec : List.of("experience", "projects", "achievements")) actions.addAll(s.getOrDefault(sec, List.of()));
        SOFT.forEach((name, p) -> actions.stream().filter(l -> p.matcher(l).find()).findFirst()
                .ifPresent(l -> soft.add(new SoftSkill(name, strip(l)))));

        Map<String, String> confidence = new LinkedHashMap<>();
        confidence.put("name", contact.name() == null ? "NOT_FOUND" : "MEDIUM");
        confidence.put("email", contact.email() == null ? "NOT_FOUND" : "HIGH");
        confidence.put("phone", contact.phone() == null ? "NOT_FOUND" : "MEDIUM");
        confidence.put("cgpa", cgpa == null ? "NOT_FOUND" : "HIGH");
        confidence.put("education", education.isEmpty() ? "NOT_FOUND" : "MEDIUM");
        confidence.put("experience", experience.isEmpty() ? "NOT_FOUND" : "MEDIUM");
        confidence.put("projects", projects.isEmpty() ? "NOT_FOUND" : "MEDIUM");
        confidence.put("skills", skills.isEmpty() ? "NOT_FOUND" : "HIGH");

        return new Profile(contact.name(), contact.email(), contact.phone(), location, linkedin, github, portfolio,
                cgpa, percentage, education, skills, groups, experience, projects,
                lines(s.get("certifications")), lines(s.get("achievements")), languages, soft, confidence);
    }

    private static String strip(String line) {
        return BULLET.matcher(line).replaceFirst("").strip();
    }

    private static List<String> lines(List<String> in) {
        return in == null ? List.of() : in.stream().map(ProfileParser::strip).filter(x -> !x.isEmpty()).toList();
    }

    private static List<Education> education(List<String> lines) {
        List<List<String>> blocks = new ArrayList<>();
        boolean hasDegree = false;
        for (String line : lines) {
            boolean degree = DEGREE.matcher(line).find();
            if (blocks.isEmpty() || (degree && hasDegree)) {
                blocks.add(new ArrayList<>());
                hasDegree = false;
            }
            hasDegree |= degree;
            blocks.get(blocks.size() - 1).add(strip(line));
        }
        List<Education> out = new ArrayList<>();
        for (List<String> b : blocks) {
            String all = String.join(" | ", b);
            Matcher d = DEGREE.matcher(all), dep = DEPARTMENT.matcher(all), y = YEAR.matcher(all);
            String degree = d.find() ? d.group(1) : null;
            Integer year = null;
            while (y.find()) year = Math.max(year == null ? 0 : year, Integer.parseInt(y.group(1)));
            String institution = Arrays.stream(all.split("\\s*[|,]\\s*"))
                    .filter(p -> p.matches("(?i).*\\b(college|institute|university|school|academy)\\b.*"))
                    .findFirst().orElse(null);
            if (degree != null || institution != null)
                out.add(new Education(degree, dep.find() ? dep.group(1) : null, institution, year, all));
        }
        return out;
    }

    private static YearMonth month(String value, YearMonth asOf, boolean end) {
        String v = value.toLowerCase(Locale.ROOT).strip();
        if (!v.matches(".*\\d.*")) return asOf;
        Matcher y = YEAR.matcher(v);
        int year = y.find() ? Integer.parseInt(y.group(1)) : asOf.getYear();
        int month = end ? 12 : 1;
        String[] names = {"jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov", "dec"};
        for (int i = 0; i < 12; i++) if (v.startsWith(names[i])) month = i + 1;
        Matcher n = Pattern.compile("^(\\d{1,2})/").matcher(v);
        if (n.find()) month = Math.max(1, Math.min(12, Integer.parseInt(n.group(1))));
        return YearMonth.of(year, month);
    }

    private static List<Experience> experience(List<String> lines, Collection<String> vocabulary, YearMonth asOf) {
        List<Experience> out = new ArrayList<>();
        List<String> header = new ArrayList<>(), details = new ArrayList<>();
        String[] duration = {null};
        int[] months = {0};
        Runnable flush = () -> {
            if (header.isEmpty() && details.isEmpty()) return;
            String head = String.join(" | ", header);
            String[] parts = head.split("\\s*(?:\\||,| at | - | – | — )\\s*");
            String all = head + "\n" + String.join("\n", details);
            out.add(new Experience(parts.length > 0 && !parts[0].isBlank() ? parts[0] : null,
                    parts.length > 1 ? parts[1] : null, duration[0], months[0],
                    all.toLowerCase(Locale.ROOT).contains("intern"), List.copyOf(details),
                    SkillMatcher.findAll(all, vocabulary)));
            header.clear();
            details.clear();
            duration[0] = null;
            months[0] = 0;
        };
        for (String line : lines) {
            if (BULLET.matcher(line).find() || line.length() > 110) {
                details.add(strip(line));
                continue;
            }
            Matcher r = RANGE.matcher(line);
            Matcher d = DURATION.matcher(line);
            boolean range = r.find();
            boolean dated = range || d.find();
            if (!details.isEmpty() || (dated && duration[0] != null)) flush.run();
            if (dated) {
                if (range) {
                    duration[0] = r.group();
                    YearMonth from = month(r.group(1), asOf, false), to = month(r.group(2), asOf, true);
                    if (to.isAfter(asOf)) to = asOf;
                    months[0] = (int) Math.max(0, from.until(to, java.time.temporal.ChronoUnit.MONTHS) + 1);
                } else {
                    duration[0] = d.group();
                    months[0] = Integer.parseInt(d.group(1)) * (d.group(2).toLowerCase().startsWith("y") ? 12 : 1);
                }
                String rest = line.replace(duration[0], "").replaceAll("[()\\[\\]]", "").replaceAll("^[\\s|,\\-–—]+|[\\s|,\\-–—]+$", "");
                if (!rest.isBlank()) header.add(rest);
            } else {
                header.add(line);
            }
        }
        flush.run();
        return out;
    }

    private static List<Project> projects(List<String> lines, Collection<String> vocabulary) {
        List<Project> out = new ArrayList<>();
        String title = null;
        List<String> details = new ArrayList<>();
        for (int i = 0; i <= lines.size(); i++) {
            String line = i < lines.size() ? lines.get(i) : null;
            boolean isTitle = line != null && !BULLET.matcher(line).find() && line.length() <= 90
                    && !line.endsWith(".") && !line.matches("(?i)^(tech|technologies|stack|tools|link|github|live|demo)\\b.*")
                    && !line.matches("(?i)^https?://.*");
            if ((line == null || isTitle) && (title != null || !details.isEmpty())) {
                String all = (title == null ? "" : title) + "\n" + String.join("\n", details);
                List<String> links = new ArrayList<>();
                Matcher u = URL.matcher(all);
                while (u.find()) links.add(u.group().replaceAll("[.]+$", ""));
                out.add(new Project(title == null ? "Untitled project" : title, List.copyOf(details),
                        SkillMatcher.findAll(all, vocabulary), links));
                details.clear();
                title = null;
            }
            if (isTitle) title = strip(line);
            else if (line != null) details.add(strip(line));
        }
        return out;
    }
}
