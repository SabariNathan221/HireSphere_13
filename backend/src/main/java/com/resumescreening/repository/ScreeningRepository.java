package com.resumescreening.repository;

import com.resumescreening.domain.Screening;
import com.resumescreening.domain.ScreeningStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ScreeningRepository extends JpaRepository<Screening, Long>, JpaSpecificationExecutor<Screening> {

    long countByStatus(ScreeningStatus status);

    long countByJobProfileId(Long jobProfileId);

    void deleteByJobProfileId(Long jobProfileId);

    List<Screening> findByJobProfileId(Long jobProfileId);

    @Query("select avg(s.overallScore) from Screening s")
    Double averageOverallScore();

    @Query("select s.jobProfile.id, count(s) from Screening s group by s.jobProfile.id")
    List<Object[]> countPerJobProfile();
}
