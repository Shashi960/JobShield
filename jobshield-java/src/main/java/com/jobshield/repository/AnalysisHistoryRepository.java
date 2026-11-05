package com.jobshield.repository;

import com.jobshield.model.AnalysisHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * AnalysisHistoryRepository — Spring Data JPA repository for the AnalysisHistory entity.
 */
@Repository
public interface AnalysisHistoryRepository extends JpaRepository<AnalysisHistory, Long> {

    /**
     * Retrieves all saved analyses for a specific user, sorted from newest to oldest.
     */
    List<AnalysisHistory> findByUserIdOrderByIdDesc(Long userId);
}
