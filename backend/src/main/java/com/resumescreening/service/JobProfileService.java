package com.resumescreening.service;

import com.resumescreening.domain.JobProfile;
import com.resumescreening.dto.JobProfileRequest;
import com.resumescreening.dto.JobProfileResponse;
import com.resumescreening.exception.ApiException;
import com.resumescreening.repository.JobProfileRepository;
import com.resumescreening.repository.ScreeningRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class JobProfileService {

    private static final int MAX_SKILL_LENGTH = 80;

    private final JobProfileRepository profiles;
    private final ScreeningRepository screenings;

    public JobProfileService(JobProfileRepository profiles, ScreeningRepository screenings) {
        this.profiles = profiles;
        this.screenings = screenings;
    }

    @Transactional(readOnly = true)
    public List<JobProfileResponse> list() {
        Map<Long, Long> counts = new HashMap<>();
        for (Object[] row : screenings.countPerJobProfile()) {
            counts.put((Long) row[0], (Long) row[1]);
        }
        return profiles.findAll(Sort.by(Sort.Direction.ASC, "title")).stream()
                .map(p -> toResponse(p, counts.getOrDefault(p.getId(), 0L)))
                .toList();
    }

    @Transactional(readOnly = true)
    public JobProfileResponse get(Long id) {
        JobProfile profile = getEntity(id);
        return toResponse(profile, screenings.countByJobProfileId(id));
    }

    @Transactional(readOnly = true)
    public JobProfile getEntity(Long id) {
        return profiles.findById(id)
                .orElseThrow(() -> ApiException.notFound("Job profile " + id + " was not found."));
    }

    @Transactional
    public JobProfileResponse create(JobProfileRequest request) {
        String title = request.title().trim();
        if (profiles.existsByTitleIgnoreCase(title)) {
            throw ApiException.conflict("A job profile named '" + title + "' already exists.");
        }
        JobProfile profile = new JobProfile();
        apply(profile, request, title);
        return toResponse(profiles.save(profile), 0);
    }

    @Transactional
    public JobProfileResponse update(Long id, JobProfileRequest request) {
        JobProfile profile = getEntity(id);
        String title = request.title().trim();
        if (profiles.existsByTitleIgnoreCaseAndIdNot(title, id)) {
            throw ApiException.conflict("A job profile named '" + title + "' already exists.");
        }
        apply(profile, request, title);
        JobProfile saved = profiles.saveAndFlush(profile);
        return toResponse(saved, screenings.countByJobProfileId(id));
    }

    /** Deletes the profile together with all screenings that were made against it. */
    @Transactional
    public void delete(Long id) {
        JobProfile profile = getEntity(id);
        screenings.deleteByJobProfileId(id);
        profiles.delete(profile);
    }

    private void apply(JobProfile profile, JobProfileRequest request, String title) {
        profile.setTitle(title);
        String description = request.description() == null ? null : request.description().trim();
        profile.setDescription(description == null || description.isEmpty() ? null : description);
        profile.setMinCgpa(request.minCgpa());
        validate(request.requirements());
        profile.setRequirements(request.requirements());
        profile.setOpen(request.open() == null || request.open());

        List<String> required = normalise(request.requiredSkills());
        List<String> preferred = normalise(request.preferredSkills());
        preferred.removeIf(p -> required.stream().anyMatch(r -> r.equalsIgnoreCase(p)));
        profile.replaceRequiredSkills(required);
        profile.replacePreferredSkills(preferred);
    }

    private static void validate(com.resumescreening.core.Model.Requirements r) {
        if (r == null || r.weights() == null || r.weights().isEmpty()) {
            return;
        }
        if (r.weights().values().stream().anyMatch(w -> w == null || w < 0 || w > 100)
                || r.weights().values().stream().mapToInt(Integer::intValue).sum() != 100) {
            throw ApiException.badRequest("Scoring weights must be between 0 and 100 and add up to 100.");
        }
    }

    /** Trims, collapses whitespace, drops blanks and case-insensitive duplicates. */
    static List<String> normalise(List<String> skills) {
        Map<String, String> unique = new LinkedHashMap<>();
        if (skills != null) {
            for (String raw : skills) {
                if (raw == null) {
                    continue;
                }
                String skill = raw.trim().replaceAll("\\s+", " ");
                if (skill.isEmpty()) {
                    continue;
                }
                if (skill.length() > MAX_SKILL_LENGTH) {
                    throw ApiException.badRequest("A skill name must be at most " + MAX_SKILL_LENGTH + " characters.");
                }
                unique.putIfAbsent(skill.toLowerCase(), skill);
            }
        }
        return new ArrayList<>(unique.values());
    }

    private JobProfileResponse toResponse(JobProfile p, long screeningCount) {
        return new JobProfileResponse(
                p.getId(), p.getTitle(), p.getDescription(), p.getMinCgpa(),
                sorted(p.getRequiredSkills()), sorted(p.getPreferredSkills()),
                screeningCount, p.getCreatedAt(), p.getUpdatedAt(),
                p.getRequirements() == null ? com.resumescreening.core.Model.Requirements.empty() : p.getRequirements(),
                p.isOpen());
    }

    private static List<String> sorted(java.util.Collection<String> skills) {
        return skills.stream().sorted(Comparator.comparing(String::toLowerCase)).toList();
    }
}
