package com.resumescreening.service;

import com.resumescreening.core.CgpaExtractor;
import com.resumescreening.core.ContactExtractor;
import com.resumescreening.core.Model;
import com.resumescreening.core.ProfileParser;
import com.resumescreening.core.ScoringEngine;
import com.resumescreening.domain.CandidateEvent;
import com.resumescreening.repository.CandidateEventRepository;
import jakarta.persistence.criteria.Predicate;
import java.time.Instant;
import java.time.YearMonth;
import com.resumescreening.domain.JobProfile;
import com.resumescreening.domain.Screening;
import com.resumescreening.domain.ScreeningSource;
import com.resumescreening.domain.ScreeningStatus;
import com.resumescreening.dto.PageResponse;
import com.resumescreening.dto.ScreeningResponse;
import com.resumescreening.exception.ApiException;
import com.resumescreening.repository.ScreeningRepository;
import jakarta.persistence.criteria.JoinType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
public class ScreeningService {

    private final ScreeningRepository screenings;
    private final JobProfileService jobProfiles;
    private final ResumeTextExtractor extractor;
    private final LanguageService languages;
    private final TranslationService translation;
    private final SkillVocabulary vocabulary;
    private final CandidateEventRepository events;

    public ScreeningService(ScreeningRepository screenings, JobProfileService jobProfiles,
                            ResumeTextExtractor extractor, LanguageService languages,
                            TranslationService translation, SkillVocabulary vocabulary,
                            CandidateEventRepository events) {
        this.events = events;
        this.screenings = screenings;
        this.jobProfiles = jobProfiles;
        this.extractor = extractor;
        this.languages = languages;
        this.translation = translation;
        this.vocabulary = vocabulary;
    }

    /** Full pipeline: extract text, detect language, translate, extract CGPA/skills, score, persist. */
    @Transactional
    public ScreeningResponse screenFile(MultipartFile file, Long jobProfileId) {
        JobProfile job = jobProfiles.getEntity(jobProfileId);

        String originalText = extractor.extract(file);
        String language = languages.detect(originalText);
        TranslationService.Outcome outcome = translation.translateToEnglish(originalText, language);
        String text = outcome.text();

        BigDecimal cgpa = CgpaExtractor.extract(originalText)
                .or(() -> CgpaExtractor.extract(text))
                .orElse(null);
        ContactExtractor.Contact contact = ContactExtractor.extract(originalText);

        List<String> warnings = new ArrayList<>();
        if (outcome.warning() != null) {
            warnings.add(outcome.warning());
        }

        Screening s = build(job, text, cgpa);
        s.setSource(ScreeningSource.RESUME_FILE);
        s.setCandidateName(truncate(contact.name() != null ? contact.name() : stripExtension(file.getOriginalFilename()), 150));
        s.setEmail(truncate(contact.email(), 160));
        s.setPhone(truncate(contact.phone(), 40));
        s.setFileName(truncate(file.getOriginalFilename(), 255));
        s.setDetectedLanguage(language);
        s.setTranslated(outcome.translated());
        s.setWarnings(warnings);
        s.setResumeText(text);
        return ScreeningMapper.toResponse(screenings.save(s), false);
    }

    /** Parses and scores text; shared by uploads, CSV import and re-screening. */
    Screening build(JobProfile job, String text, BigDecimal cgpa) {
        Screening s = new Screening();
        s.setJobProfile(job);
        apply(s, text, ProfileParser.parse(text, vocabulary.with(job.getRequiredSkills(), job.getPreferredSkills()),
                YearMonth.now()), cgpa);
        return s;
    }

    private void apply(Screening s, String text, Model.Profile p, BigDecimal cgpa) {
        JobProfile job = s.getJobProfile();
        if (cgpa != null && p.cgpa() == null) {
            p = new Model.Profile(p.name(), p.email(), p.phone(), p.location(), p.linkedin(), p.github(), p.portfolio(),
                    cgpa, p.percentage(), p.education(), p.skills(), p.skillGroups(), p.experience(), p.projects(),
                    p.certifications(), p.achievements(), p.languages(), p.softSkills(), p.confidence());
        }
        Model.Evaluation e = ScoringEngine.evaluate(p, text, new Model.Job(job.getTitle(), job.getDescription(),
                job.getMinCgpa(), List.copyOf(job.getRequiredSkills()), List.copyOf(job.getPreferredSkills()),
                job.getRequirements()));
        s.setProfile(p);
        s.setEvaluation(e);
        s.setCgpa(p.cgpa());
        s.setSkillScore(e.skillScore());
        s.setOverallScore(e.overallScore());
        s.setStatus(ScreeningStatus.valueOf(e.recommendation()));
        s.setEligibility(e.eligibility());
        s.setExperienceMonths(e.experienceMonths());
        s.setExtractedSkills(new ArrayList<>(p.skills()));
        s.setMatchedRequiredSkills(new ArrayList<>(e.matchedRequired()));
        s.setMissingRequiredSkills(new ArrayList<>(e.missingRequired()));
        s.setMatchedPreferredSkills(new ArrayList<>(e.matchedPreferred()));
        s.setReasons(new ArrayList<>(e.reasons()));
    }

    /** Re-scores stored text, e.g. after job requirements change. Recruiter decisions are kept. */
    @Transactional
    public int rescreenJob(Long jobProfileId) {
        JobProfile job = jobProfiles.getEntity(jobProfileId);
        int done = 0;
        for (Screening s : screenings.findByJobProfileId(job.getId())) {
            if (s.getResumeText() != null) {
                BigDecimal cgpa = s.getCgpa();
                apply(s, s.getResumeText(), ProfileParser.parse(s.getResumeText(),
                        vocabulary.with(job.getRequiredSkills(), job.getPreferredSkills()), YearMonth.now()), cgpa);
                done++;
            }
        }
        return done;
    }

    @Transactional
    public ScreeningResponse decide(Long id, String decision, String reason, String author) {
        if (decision == null || !List.of("PENDING", "SHORTLISTED", "REVIEW", "REJECTED").contains(decision)) {
            throw ApiException.badRequest("Unknown decision.");
        }
        Screening s = entity(id);
        CandidateEvent event = new CandidateEvent(id, "STATUS", author, s.getDecision(), decision, truncate(reason, 500));
        s.setDecision(decision);
        s.setDecisionReason(truncate(reason, 500));
        events.save(event);
        return ScreeningMapper.toResponse(s, true);
    }

    @Transactional
    public CandidateEvent addNote(Long id, String note, String author) {
        if (note == null || note.isBlank()) {
            throw ApiException.badRequest("The note is empty.");
        }
        entity(id);
        return events.save(new CandidateEvent(id, "NOTE", author, null, null, truncate(note.strip(), 2000)));
    }

    @Transactional(readOnly = true)
    public List<CandidateEvent> history(Long id) {
        entity(id);
        return events.findByScreeningIdOrderByCreatedAtDescIdDesc(id);
    }

    /** All screenings matching the filters, newest first. Used by analytics, export, comparison and the assistant. */
    @Transactional(readOnly = true)
    public List<ScreeningResponse> all(Long jobProfileId, Instant from, Instant to) {
        return screenings.findAll(filter(new Filter(null, jobProfileId, null, null, null, null, null, from, to)),
                        Sort.by(Sort.Direction.DESC, "createdAt"))
                .stream().map(s -> ScreeningMapper.toResponse(s, false)).toList();
    }

    public record Filter(ScreeningStatus status, Long jobProfileId, String q, String decision, String eligibility,
                         Integer minScore, Integer maxScore, Instant from, Instant to) {
    }

    private static Specification<Screening> filter(Filter f) {
        return (root, cq, cb) -> {
            if (cq.getResultType() != Long.class && cq.getResultType() != long.class) {
                root.fetch("jobProfile", JoinType.LEFT);
            }
            List<Predicate> p = new ArrayList<>();
            if (f.status() != null) p.add(cb.equal(root.get("status"), f.status()));
            if (f.jobProfileId() != null) p.add(cb.equal(root.get("jobProfile").get("id"), f.jobProfileId()));
            if (has(f.decision())) p.add(cb.equal(root.get("decision"), f.decision()));
            if (has(f.eligibility())) p.add(cb.equal(root.get("eligibility"), f.eligibility()));
            if (f.minScore() != null) p.add(cb.ge(root.get("overallScore"), f.minScore()));
            if (f.maxScore() != null) p.add(cb.le(root.get("overallScore"), f.maxScore()));
            if (f.from() != null) p.add(cb.greaterThanOrEqualTo(root.get("createdAt"), f.from()));
            if (f.to() != null) p.add(cb.lessThan(root.get("createdAt"), f.to()));
            if (has(f.q())) {
                String like = "%" + f.q().trim().toLowerCase() + "%";
                p.add(cb.or(cb.like(cb.lower(root.get("candidateName")), like),
                        cb.like(cb.lower(root.get("email")), like)));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
    }

    private static boolean has(String v) {
        return v != null && !v.isBlank();
    }

    private Screening entity(Long id) {
        return screenings.findById(id)
                .orElseThrow(() -> ApiException.notFound("Screening " + id + " was not found."));
    }

    @Transactional(readOnly = true)
    public PageResponse<ScreeningResponse> search(Filter f, String skill, String sort, boolean ascending,
                                                  int page, int size) {
        String field = List.of("overallScore", "candidateName", "experienceMonths", "createdAt").contains(sort)
                ? sort : "createdAt";
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by(ascending ? Sort.Direction.ASC : Sort.Direction.DESC, field)
                        .and(Sort.by(Sort.Direction.DESC, "id")));
        Page<Screening> result;
        if (has(skill)) {
            // skills live in a JSON column, so match them in memory and then paginate
            List<Screening> hits = screenings.findAll(filter(f), pageable.getSort()).stream()
                    .filter(x -> x.getExtractedSkills().stream().anyMatch(skill.trim()::equalsIgnoreCase)).toList();
            int start = (int) Math.min(pageable.getOffset(), hits.size());
            result = new PageImpl<>(hits.subList(start, Math.min(start + pageable.getPageSize(), hits.size())),
                    pageable, hits.size());
        } else {
            result = screenings.findAll(filter(f), pageable);
        }
        return PageResponse.of(result, s -> ScreeningMapper.toResponse(s, false));
    }

    @Transactional(readOnly = true)
    public ScreeningResponse get(Long id) {
        Screening s = screenings.findById(id)
                .orElseThrow(() -> ApiException.notFound("Screening " + id + " was not found."));
        return ScreeningMapper.toResponse(s, true);
    }

    @Transactional
    public void delete(Long id) {
        if (!screenings.existsById(id)) {
            throw ApiException.notFound("Screening " + id + " was not found.");
        }
        screenings.deleteById(id);
    }

    private static String stripExtension(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return "Unknown candidate";
        }
        int dot = fileName.lastIndexOf('.');
        return dot > 0 ? fileName.substring(0, dot) : fileName;
    }

    private static String truncate(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() <= max ? value : value.substring(0, max);
    }
}
