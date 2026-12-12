package com.resumescreening.core;

import com.resumescreening.core.Model.*;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ScoringScenariosTest {
    private static final List<String> VOCAB = List.of("Java", "Spring Boot", "MySQL", "Docker", "React", "Python", "Photoshop");

    private static Job job(Requirements r) {
        return new Job("Java Developer", "Build REST services with Java, Spring Boot and MySQL.", new BigDecimal("7.0"),
                List.of("Java", "Spring Boot", "MySQL"), List.of("Docker"), r);
    }

    private static Requirements req(boolean cgpa, List<String> mustSkills, List<String> certs) {
        return new Requirements(null, List.of("B.Tech"), null, 12, "FRESHER", null, certs, mustSkills, null, null,
                cgpa, false, false, false, null);
    }

    private static Evaluation run(String resume, Requirements r) {
        return ScoringEngine.evaluate(ProfileParser.parse(resume, VOCAB, YearMonth.of(2026, 1)), resume, job(r));
    }

    private static final String STRONG = """
            Asha Rao
            asha@example.com | +91 98765 43210 | github.com/asha
            Education
            B.Tech in Computer Science, ABC Institute of Technology, 2025
            CGPA: 6.2
            Skills
            Java, Spring Boot, MySQL, Docker
            Experience
            Software Intern | Acme Labs | Jan 2025 - Jun 2025
            - Built REST services with Java, Spring Boot and MySQL
            - Collaborated with a team of 4
            Projects
            Order Service
            - Developed a Spring Boot and MySQL API with Docker, serving 500 users
            Certifications
            Oracle Certified Java Programmer
            Achievements
            Winner, college hackathon 2024
            """;

    private static final String WEAK = """
            Ravi Kumar
            ravi@example.com
            Education
            B.Tech in Computer Science, XYZ College, 2025
            CGPA: 9.6
            Skills
            Photoshop
            """;

    @Test
    void parsesStructuredSections() {
        Profile p = ProfileParser.parse(STRONG, VOCAB, YearMonth.of(2026, 1));
        assertEquals("Asha Rao", p.name());
        assertEquals("B.Tech", p.education().get(0).degree());
        assertEquals(2025, p.education().get(0).graduationYear());
        assertEquals(6, p.experience().get(0).months());
        assertTrue(p.experience().get(0).internship());
        assertEquals("Order Service", p.projects().get(0).title());
        assertEquals(1, p.certifications().size());
        assertNull(p.location());
    }

    @Test
    void lowCgpaStrongSkillsOutranksHighCgpaWeakSkills() {
        Evaluation strong = run(STRONG, req(false, null, null));
        Evaluation weak = run(WEAK, req(false, null, null));
        assertTrue(strong.overallScore() >= 70, "strong=" + strong.overallScore());
        assertTrue(weak.overallScore() < 45, "weak=" + weak.overallScore());
        assertEquals("ELIGIBLE", strong.eligibility());
    }

    @Test
    void cgpaGatesOnlyWhenMandatory() {
        assertEquals("NOT_ELIGIBLE", run(STRONG, req(true, null, null)).eligibility());
        assertEquals("ELIGIBLE", run(STRONG, req(false, null, null)).eligibility());
    }

    @Test
    void missingInformationIsUnverifiedNotFailed() {
        Evaluation e = run(STRONG.replace("CGPA: 6.2", ""), req(true, null, null));
        assertEquals("UNVERIFIED", e.eligibility());
        assertEquals("REVIEW", e.recommendation());
    }

    @Test
    void missingMandatorySkillAndCertification() {
        Evaluation e = run(WEAK, req(false, List.of("Java"), List.of("AWS Certified")));
        assertEquals("NOT_ELIGIBLE", e.eligibility());
        assertTrue(e.missingRequired().contains("Java"));
        assertTrue(e.checks().stream().anyMatch(c -> c.requirement().startsWith("Certification") && c.result().equals("UNKNOWN")));
    }

    @Test
    void projectsCountWithoutInternship() {
        String noIntern = STRONG.substring(0, STRONG.indexOf("Experience")) + STRONG.substring(STRONG.indexOf("Projects"));
        Evaluation e = run(noIntern, req(false, null, null));
        assertEquals(0, score(e, "experience"));
        assertTrue(score(e, "projects") >= 50);
    }

    @Test
    void experiencedCandidateAndDifferentSpecialisation() {
        String senior = "Meera Iyer\nExperience\nBackend Engineer | Foo Corp | 2019 - Present\n- Built Java Spring Boot MySQL services\n"
                + "Education\nB.Sc in Mechanical Engineering, City College, 2018\n";
        Evaluation e = run(senior, req(false, null, null));
        assertTrue(e.experienceMonths() > 60);
        assertTrue(score(e, "experience") >= 90);
        assertTrue(score(e, "education") < 50);
    }

    @Test
    void longDegreeNameSatisfiesShortRequirement() {
        String resume = STRONG.replace("B.Tech in", "Bachelor of Technology in");
        Requirements r = new Requirements(null, List.of("B.Tech"), null, null, "FRESHER", null, null, null, null, null,
                false, true, false, false, null);
        assertEquals("ELIGIBLE", run(resume + "Additional Details\nExpected Salary: none\n", r).eligibility());
    }

    @Test
    void malformedTextDoesNotFail() {
        Evaluation e = run("@@@ ???\n\n---", req(true, List.of("Java"), null));
        assertEquals("UNVERIFIED", e.eligibility());
        assertTrue(e.overallScore() < 20);
    }

    @Test
    void jobDescriptionAnalysisAndPasswords() {
        JdAnalyzer.Analysis a = JdAnalyzer.analyze(
                "Requirements:\nJava and MySQL. Minimum 2 years. B.Tech.\nNice to have: Docker", VOCAB);
        assertEquals(List.of("Java", "MySQL"), a.requiredSkills());
        assertEquals(List.of("Docker"), a.preferredSkills());
        assertEquals(24, a.minExperienceMonths());
        String hash = Passwords.hash("correct horse");
        assertTrue(Passwords.matches("correct horse", hash));
        assertFalse(Passwords.matches("wrong", hash));
    }

    @Test
    void assistantUsesStoredDataOnly() {
        var a = new Assistant.Candidate(1, "Asha Rao", "Java Developer", 82, "ELIGIBLE", "PENDING",
                List.of("Java", "MySQL"), List.of(), "Technical skills 100");
        var b = new Assistant.Candidate(2, "Ravi Kumar", "Java Developer", 30, "ELIGIBLE", "PENDING",
                List.of("Photoshop"), List.of("Java"), "Technical skills 0");
        List<Assistant.Candidate> all = List.of(a, b);
        assertEquals(List.of(1L), Assistant.ask("Show candidates with a match score above 80", all, VOCAB).candidateIds());
        assertEquals(List.of(1L), Assistant.ask("Find candidates with Java and MySQL", all, VOCAB).candidateIds());
        assertEquals(List.of(1L, 2L), Assistant.ask("top five for Java Developer", all, VOCAB).candidateIds());
        assertEquals(List.of(1L), Assistant.ask("Why did Asha Rao receive 82?", all, VOCAB).candidateIds());
        assertTrue(Assistant.ask("common missing skills", all, VOCAB).text().contains("Java: 1 of 2"));
    }

    private static int score(Evaluation e, String key) {
        return e.categories().stream().filter(c -> c.key().equals(key)).findFirst().orElseThrow().score();
    }
}
