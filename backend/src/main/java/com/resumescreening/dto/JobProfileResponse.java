package com.resumescreening.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record JobProfileResponse(
        Long id,
        String title,
        String description,
        BigDecimal minCgpa,
        List<String> requiredSkills,
        List<String> preferredSkills,
        long screeningCount,
        Instant createdAt,
        Instant updatedAt,
        com.resumescreening.core.Model.Requirements requirements,
        boolean open) {
}
