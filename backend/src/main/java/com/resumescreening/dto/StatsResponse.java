package com.resumescreening.dto;

import java.util.List;

public record StatsResponse(
        long total,
        long shortlisted,
        long review,
        long rejected,
        Double averageScore,
        List<JobCount> perJobProfile) {

    public record JobCount(Long jobProfileId, String title, long count) {
    }
}
