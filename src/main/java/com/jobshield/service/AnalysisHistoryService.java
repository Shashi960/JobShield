package com.jobshield.service;

import com.jobshield.model.AnalysisHistory;
import com.jobshield.model.User;
import com.jobshield.repository.AnalysisHistoryRepository;
import com.jobshield.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * AnalysisHistoryService — Handles saving and retrieving analysis history records.
 */
@Service
public class AnalysisHistoryService {

    private static final Logger logger = LoggerFactory.getLogger(AnalysisHistoryService.class);

    private final AnalysisHistoryRepository historyRepository;
    private final UserRepository userRepository;

    public AnalysisHistoryService(AnalysisHistoryRepository historyRepository, UserRepository userRepository) {
        this.historyRepository = historyRepository;
        this.userRepository = userRepository;
    }

    /**
     * Saves an analysis record to the database, optionally linking to a registered user.
     */
    @Transactional
    public boolean saveHistory(Long userId, String fullText, int score, String category, String categorySlug, int indicatorCount) {
        try {
            User user = null;
            if (userId != null) {
                Optional<User> userOpt = userRepository.findById(userId);
                if (userOpt.isPresent()) {
                    user = userOpt.get();
                }
            }

            // Create a preview snippet from first 80 characters
            String cleanText = fullText.replaceAll("\\s+", " ").trim();
            String snippet = cleanText.length() > 80 ? cleanText.substring(0, 80) + "..." : cleanText;

            AnalysisHistory record = new AnalysisHistory(user, snippet, score, category, categorySlug, indicatorCount);
            historyRepository.save(record);
            return true;
        } catch (Exception e) {
            // Fail-safe error handling: never crash the core assessment workflow
            logger.warn("Could not save analysis history: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Retrieves the saved history records for a specific user, newest first.
     */
    @Transactional(readOnly = true)
    public List<AnalysisHistory> getUserHistory(Long userId) {
        if (userId == null) {
            return new ArrayList<>();
        }
        try {
            return historyRepository.findByUserIdOrderByIdDesc(userId);
        } catch (Exception e) {
            logger.warn("Could not retrieve user history for user {}: {}", userId, e.getMessage());
            return new ArrayList<>();
        }
    }
}
