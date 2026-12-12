package com.resumescreening.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.resumescreening.domain.ScreeningSource;
import com.resumescreening.domain.ScreeningStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** resumeText is only filled in the detail view. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ScreeningResponse(
        Long id,
        Long jobProfileId,
        String jobProfileTitle,
        ScreeningSource source,
        String candidateName,
        String email,
        String phone,
        String fileName,
        String detectedLanguage,
        boolean translated,
        BigDecimal cgpa,
        int skillScore,
        int overallScore,
        ScreeningStatus status,
        List<String> extractedSkills,
        List<String> matchedRequiredSkills,
        List<String> missingRequiredSkills,
        List<String> matchedPreferredSkills,
        List<String> reasons,
        List<String> warnings,
        Instant createdAt,
        String resumeText,
        String eligibility,
        String decision,
        String decisionReason,
        Integer experienceMonths,
        com.resumescreening.core.Model.Profile profile,
        com.resumescreening.core.Model.Evaluation evaluation) {
}
