package com.resumescreening.repository;

import com.resumescreening.domain.CandidateEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface CandidateEventRepository extends JpaRepository<CandidateEvent, Long> {
    List<CandidateEvent> findByScreeningIdOrderByCreatedAtDescIdDesc(Long screeningId);
}
