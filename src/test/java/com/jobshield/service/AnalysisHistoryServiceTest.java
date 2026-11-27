package com.jobshield.service;

import com.jobshield.model.AnalysisHistory;
import com.jobshield.model.User;
import com.jobshield.repository.AnalysisHistoryRepository;
import com.jobshield.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * AnalysisHistoryServiceTest — Unit tests for history persistence and retrieval.
 */
@ExtendWith(MockitoExtension.class)
public class AnalysisHistoryServiceTest {

    @Mock
    private AnalysisHistoryRepository historyRepository;

    @Mock
    private UserRepository userRepository;

    private AnalysisHistoryService historyService;

    @BeforeEach
    public void setUp() {
        historyService = new AnalysisHistoryService(historyRepository, userRepository);
    }

    @Test
    public void testSaveHistoryTruncatesSnippetAt80Chars() {
        String longText = "This is a very long job advertisement text designed to test whether the snippet generator properly clips at 80 characters with an ellipsis indicator.";

        boolean result = historyService.saveHistory(null, longText, 50, "High Verification Risk", "high", 2);

        assertTrue(result);
        ArgumentCaptor<AnalysisHistory> captor = ArgumentCaptor.forClass(AnalysisHistory.class);
        verify(historyRepository).save(captor.capture());

        AnalysisHistory saved = captor.getValue();
        assertEquals(50, saved.getScore());
        assertEquals("High Verification Risk", saved.getCategory());
        assertEquals(83, saved.getSnippet().length()); // 80 chars + "..."
        assertTrue(saved.getSnippet().endsWith("..."));
    }

    @Test
    public void testSaveHistoryLinksUserWhenUserIdProvided() {
        User mockUser = new User("alice", "hashed");
        when(userRepository.findById(10L)).thenReturn(Optional.of(mockUser));

        boolean result = historyService.saveHistory(10L, "Short ad text", 0, "Low Risk", "low", 0);

        assertTrue(result);
        ArgumentCaptor<AnalysisHistory> captor = ArgumentCaptor.forClass(AnalysisHistory.class);
        verify(historyRepository).save(captor.capture());

        AnalysisHistory saved = captor.getValue();
        assertNotNull(saved.getUser());
        assertEquals("alice", saved.getUser().getUsername());
        assertEquals("Short ad text", saved.getSnippet());
    }

    @Test
    public void testGetUserHistoryReturnsEmptyListForNullUser() {
        List<AnalysisHistory> list = historyService.getUserHistory(null);
        assertNotNull(list);
        assertTrue(list.isEmpty());
        verifyNoInteractions(historyRepository);
    }

    @Test
    public void testGetUserHistoryReturnsSavedRecords() {
        AnalysisHistory item = new AnalysisHistory(null, "Ad snippet", 20, "Low Risk", "low", 1);
        when(historyRepository.findByUserIdOrderByIdDesc(5L)).thenReturn(List.of(item));

        List<AnalysisHistory> list = historyService.getUserHistory(5L);
        assertEquals(1, list.size());
        assertEquals("Ad snippet", list.get(0).getSnippet());
        assertEquals(20, list.get(0).getScore());
    }
}
