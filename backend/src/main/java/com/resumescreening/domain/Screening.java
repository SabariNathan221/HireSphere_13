package com.resumescreening.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "screenings")
public class Screening {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "job_profile_id", nullable = false)
    private JobProfile jobProfile;

    @Enumerated(EnumType.STRING)
    @Column(name = "source", nullable = false, length = 20)
    private ScreeningSource source;

    @Column(name = "candidate_name", nullable = false, length = 150)
    private String candidateName;

    @Column(name = "email", length = 160)
    private String email;

    @Column(name = "phone", length = 40)
    private String phone;

    @Column(name = "file_name", length = 255)
    private String fileName;

    @Column(name = "detected_language", length = 12)
    private String detectedLanguage;

    @Column(name = "translated", nullable = false)
    private boolean translated;

    @Column(name = "cgpa", precision = 4, scale = 2)
    private BigDecimal cgpa;

    @Column(name = "skill_score", nullable = false)
    private int skillScore;

    @Column(name = "overall_score", nullable = false)
    private int overallScore;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ScreeningStatus status;

    @Convert(converter = StringListConverter.class)
    @Column(name = "extracted_skills")
    private List<String> extractedSkills = new ArrayList<>();

    @Convert(converter = StringListConverter.class)
    @Column(name = "matched_required_skills")
    private List<String> matchedRequiredSkills = new ArrayList<>();

    @Convert(converter = StringListConverter.class)
    @Column(name = "missing_required_skills")
    private List<String> missingRequiredSkills = new ArrayList<>();

    @Convert(converter = StringListConverter.class)
    @Column(name = "matched_preferred_skills")
    private List<String> matchedPreferredSkills = new ArrayList<>();

    @Convert(converter = StringListConverter.class)
    @Column(name = "reasons")
    private List<String> reasons = new ArrayList<>();

    @Convert(converter = StringListConverter.class)
    @Column(name = "warnings")
    private List<String> warnings = new ArrayList<>();

    @Column(name = "resume_text")
    private String resumeText;

    @Convert(converter = JsonConverters.ProfileJson.class)
    @Column(name = "profile_json")
    private com.resumescreening.core.Model.Profile profile;

    @Convert(converter = JsonConverters.EvaluationJson.class)
    @Column(name = "evaluation_json")
    private com.resumescreening.core.Model.Evaluation evaluation;

    @Column(name = "eligibility", length = 20)
    private String eligibility;

    @Column(name = "decision", nullable = false, length = 20)
    private String decision = "PENDING";

    @Column(name = "decision_reason", length = 500)
    private String decisionReason;

    @Column(name = "experience_months")
    private Integer experienceMonths;

    public com.resumescreening.core.Model.Profile getProfile() { return profile; }
    public void setProfile(com.resumescreening.core.Model.Profile v) { profile = v; }
    public com.resumescreening.core.Model.Evaluation getEvaluation() { return evaluation; }
    public void setEvaluation(com.resumescreening.core.Model.Evaluation v) { evaluation = v; }
    public String getEligibility() { return eligibility; }
    public void setEligibility(String v) { eligibility = v; }
    public String getDecision() { return decision; }
    public void setDecision(String v) { decision = v; }
    public String getDecisionReason() { return decisionReason; }
    public void setDecisionReason(String v) { decisionReason = v; }
    public Integer getExperienceMonths() { return experienceMonths; }
    public void setExperienceMonths(Integer v) { experienceMonths = v; }

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public JobProfile getJobProfile() { return jobProfile; }
    public void setJobProfile(JobProfile jobProfile) { this.jobProfile = jobProfile; }
    public ScreeningSource getSource() { return source; }
    public void setSource(ScreeningSource source) { this.source = source; }
    public String getCandidateName() { return candidateName; }
    public void setCandidateName(String candidateName) { this.candidateName = candidateName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public String getDetectedLanguage() { return detectedLanguage; }
    public void setDetectedLanguage(String detectedLanguage) { this.detectedLanguage = detectedLanguage; }
    public boolean isTranslated() { return translated; }
    public void setTranslated(boolean translated) { this.translated = translated; }
    public BigDecimal getCgpa() { return cgpa; }
    public void setCgpa(BigDecimal cgpa) { this.cgpa = cgpa; }
    public int getSkillScore() { return skillScore; }
    public void setSkillScore(int skillScore) { this.skillScore = skillScore; }
    public int getOverallScore() { return overallScore; }
    public void setOverallScore(int overallScore) { this.overallScore = overallScore; }
    public ScreeningStatus getStatus() { return status; }
    public void setStatus(ScreeningStatus status) { this.status = status; }
    public List<String> getExtractedSkills() { return extractedSkills; }
    public void setExtractedSkills(List<String> v) { this.extractedSkills = v; }
    public List<String> getMatchedRequiredSkills() { return matchedRequiredSkills; }
    public void setMatchedRequiredSkills(List<String> v) { this.matchedRequiredSkills = v; }
    public List<String> getMissingRequiredSkills() { return missingRequiredSkills; }
    public void setMissingRequiredSkills(List<String> v) { this.missingRequiredSkills = v; }
    public List<String> getMatchedPreferredSkills() { return matchedPreferredSkills; }
    public void setMatchedPreferredSkills(List<String> v) { this.matchedPreferredSkills = v; }
    public List<String> getReasons() { return reasons; }
    public void setReasons(List<String> reasons) { this.reasons = reasons; }
    public List<String> getWarnings() { return warnings; }
    public void setWarnings(List<String> warnings) { this.warnings = warnings; }
    public String getResumeText() { return resumeText; }
    public void setResumeText(String resumeText) { this.resumeText = resumeText; }
    public Instant getCreatedAt() { return createdAt; }
}
