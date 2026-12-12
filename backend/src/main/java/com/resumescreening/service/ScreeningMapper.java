package com.resumescreening.service;

import com.resumescreening.domain.Screening;
import com.resumescreening.dto.ScreeningResponse;

final class ScreeningMapper {

    private ScreeningMapper() {
    }

    /** Must be called inside a transaction (jobProfile is lazy). */
    static ScreeningResponse toResponse(Screening s, boolean includeText) {
        return new ScreeningResponse(
                s.getId(),
                s.getJobProfile().getId(),
                s.getJobProfile().getTitle(),
                s.getSource(),
                s.getCandidateName(),
                s.getEmail(),
                s.getPhone(),
                s.getFileName(),
                s.getDetectedLanguage(),
                s.isTranslated(),
                s.getCgpa(),
                s.getSkillScore(),
                s.getOverallScore(),
                s.getStatus(),
                s.getExtractedSkills(),
                s.getMatchedRequiredSkills(),
                s.getMissingRequiredSkills(),
                s.getMatchedPreferredSkills(),
                s.getReasons(),
                s.getWarnings(),
                s.getCreatedAt(),
                includeText ? s.getResumeText() : null,
                s.getEligibility(),
                s.getDecision(),
                s.getDecisionReason(),
                s.getExperienceMonths(),
                s.getProfile(),
                s.getEvaluation());
    }
}
