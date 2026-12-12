package com.resumescreening.repository;

import com.resumescreening.domain.JobProfile;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JobProfileRepository extends JpaRepository<JobProfile, Long> {

    boolean existsByTitleIgnoreCase(String title);

    boolean existsByTitleIgnoreCaseAndIdNot(String title, Long id);
}
