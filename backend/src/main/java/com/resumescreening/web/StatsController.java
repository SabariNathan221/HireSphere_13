package com.resumescreening.web;

import com.resumescreening.dto.StatsResponse;
import com.resumescreening.dto.SystemStatusResponse;
import com.resumescreening.service.LanguageService;
import com.resumescreening.service.StatsService;
import com.resumescreening.service.TranslationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class StatsController {

    private final StatsService stats;
    private final TranslationService translation;
    private final LanguageService languages;

    public StatsController(StatsService stats, TranslationService translation, LanguageService languages) {
        this.stats = stats;
        this.translation = translation;
        this.languages = languages;
    }

    @GetMapping("/stats")
    public StatsResponse stats() {
        return stats.compute();
    }

    @GetMapping("/system-status")
    public SystemStatusResponse systemStatus() {
        return new SystemStatusResponse(translation.isConfigured(), languages.isAvailable());
    }
}
