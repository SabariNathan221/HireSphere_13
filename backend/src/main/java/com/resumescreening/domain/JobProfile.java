package com.resumescreening.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(name = "job_profiles")
public class JobProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "title", nullable = false, length = 120)
    private String title;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "min_cgpa", nullable = false, precision = 4, scale = 2)
    private BigDecimal minCgpa;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "job_profile_required_skills", joinColumns = @JoinColumn(name = "job_profile_id"))
    @Column(name = "skill", nullable = false, length = 80)
    private Set<String> requiredSkills = new LinkedHashSet<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "job_profile_preferred_skills", joinColumns = @JoinColumn(name = "job_profile_id"))
    @Column(name = "skill", nullable = false, length = 80)
    private Set<String> preferredSkills = new LinkedHashSet<>();

    @jakarta.persistence.Convert(converter = JsonConverters.RequirementsJson.class)
    @Column(name = "details_json")
    private com.resumescreening.core.Model.Requirements requirements;

    @Column(name = "is_open", nullable = false)
    private boolean open = true;

    public com.resumescreening.core.Model.Requirements getRequirements() { return requirements; }
    public void setRequirements(com.resumescreening.core.Model.Requirements v) { requirements = v; }
    public boolean isOpen() { return open; }
    public void setOpen(boolean v) { open = v; }

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public BigDecimal getMinCgpa() { return minCgpa; }
    public void setMinCgpa(BigDecimal minCgpa) { this.minCgpa = minCgpa; }
    public Set<String> getRequiredSkills() { return requiredSkills; }
    public Set<String> getPreferredSkills() { return preferredSkills; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void replaceRequiredSkills(Collection<String> skills) {
        requiredSkills.clear();
        requiredSkills.addAll(skills);
    }

    public void replacePreferredSkills(Collection<String> skills) {
        preferredSkills.clear();
        preferredSkills.addAll(skills);
    }
}
