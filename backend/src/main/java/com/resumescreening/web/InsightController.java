package com.resumescreening.web;

import com.resumescreening.config.AuthConfig;
import com.resumescreening.core.JdAnalyzer;
import com.resumescreening.domain.CandidateEvent;
import com.resumescreening.dto.ScreeningResponse;
import com.resumescreening.exception.ApiException;
import com.resumescreening.service.*;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class InsightController {
    public record Text(String text) {
    }

    public record Decision(String decision, String reason) {
    }

    private final InsightService insights;
    private final ScreeningService screenings;
    private final SkillVocabulary vocabulary;

    public InsightController(InsightService insights, ScreeningService screenings, SkillVocabulary vocabulary) {
        this.insights = insights;
        this.screenings = screenings;
        this.vocabulary = vocabulary;
    }

    @GetMapping("/analytics")
    public InsightService.Analytics analytics(@RequestParam(required = false) Long jobProfileId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return insights.analytics(jobProfileId, start(from), start(to == null ? null : to.plusDays(1)));
    }

    private static Instant start(LocalDate d) {
        return d == null ? null : d.atStartOfDay().toInstant(ZoneOffset.UTC);
    }

    /** Every candidate of one job, ranked by multi-factor score (used for skill gaps and comparison). */
    @GetMapping("/job-profiles/{id}/ranking")
    public List<ScreeningResponse> ranking(@PathVariable Long id) {
        return screenings.all(id, null, null).stream()
                .sorted((a, b) -> b.overallScore() - a.overallScore()).toList();
    }

    @PostMapping("/job-profiles/{id}/rescreen")
    public Map<String, Integer> rescreen(@PathVariable Long id) {
        return Map.of("updated", screenings.rescreenJob(id));
    }

    @PostMapping("/job-analysis")
    public JdAnalyzer.Analysis analyze(@RequestBody Text body) {
        if (body.text() == null || body.text().isBlank() || body.text().length() > 8000) {
            throw ApiException.badRequest("Provide a job description of up to 8000 characters.");
        }
        return JdAnalyzer.analyze(body.text(), vocabulary.with(List.of(), List.of()));
    }

    @PostMapping("/assistant")
    public InsightService.Reply assistant(@RequestBody Text body) {
        if (body.text() == null || body.text().isBlank() || body.text().length() > 500) {
            throw ApiException.badRequest("Ask a question of up to 500 characters.");
        }
        return insights.ask(body.text());
    }

    @PutMapping("/screenings/{id}/decision")
    public ScreeningResponse decide(@PathVariable Long id, @RequestBody Decision d,
                                    @RequestAttribute(AuthConfig.USER) AuthService.User user) {
        return screenings.decide(id, d.decision(), d.reason(), user.username());
    }

    @PostMapping("/screenings/{id}/notes")
    public CandidateEvent note(@PathVariable Long id, @RequestBody Text body,
                               @RequestAttribute(AuthConfig.USER) AuthService.User user) {
        return screenings.addNote(id, body.text(), user.username());
    }

    @GetMapping("/screenings/{id}/history")
    public List<CandidateEvent> history(@PathVariable Long id) {
        return screenings.history(id);
    }
}
