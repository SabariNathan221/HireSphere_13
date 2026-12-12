package com.resumescreening.service;

import com.resumescreening.domain.JobProfile;
import com.resumescreening.domain.ScreeningStatus;
import com.resumescreening.dto.StatsResponse;
import com.resumescreening.repository.JobProfileRepository;
import com.resumescreening.repository.ScreeningRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class StatsService {

    private final ScreeningRepository screenings;
    private final JobProfileRepository profiles;

    public StatsService(ScreeningRepository screenings, JobProfileRepository profiles) {
        this.screenings = screenings;
        this.profiles = profiles;
    }

    @Transactional(readOnly = true)
    public StatsResponse compute() {
        long total = screenings.count();
        Double average = screenings.averageOverallScore();

        Map<Long, Long> counts = new HashMap<>();
        for (Object[] row : screenings.countPerJobProfile()) {
            counts.put((Long) row[0], (Long) row[1]);
        }
        List<StatsResponse.JobCount> perJob = profiles.findAll(Sort.by("title")).stream()
                .map((JobProfile p) -> new StatsResponse.JobCount(p.getId(), p.getTitle(), counts.getOrDefault(p.getId(), 0L)))
                .toList();

        return new StatsResponse(
                total,
                screenings.countByStatus(ScreeningStatus.SHORTLISTED),
                screenings.countByStatus(ScreeningStatus.REVIEW),
                screenings.countByStatus(ScreeningStatus.REJECTED),
                average == null ? null : Math.round(average * 10.0) / 10.0,
                perJob);
    }
}
