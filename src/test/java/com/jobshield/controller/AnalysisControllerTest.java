package com.jobshield.controller;

import com.jobshield.config.SecurityConfig;
import com.jobshield.model.AnalysisHistory;
import com.jobshield.service.AnalysisHistoryService;
import com.jobshield.service.RiskAnalysisService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.mock.web.MockMultipartFile;
import java.io.ByteArrayOutputStream;

/**
 * AnalysisControllerTest — Automated web-layer tests for POST /api/analyze, rate limiting, and scan history.
 */
@WebMvcTest(AnalysisController.class)
@Import({RiskAnalysisService.class, SecurityConfig.class})
public class AnalysisControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AnalysisHistoryService analysisHistoryService;

    @Test
    public void testEmptyPayloadReturnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"job_text\": \"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Please enter or paste job advertisement text before clicking Analyze."));
    }

    @Test
    public void testCleanAdvertisementReturnsLowRisk() throws Exception {
        String cleanJson = "{\"job_text\": \"Junior Software Developer opening. Apply via our official careers website. Technical interview required.\"}";

        mockMvc.perform(post("/api/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cleanJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.score").value(0))
                .andExpect(jsonPath("$.category").value("Low Risk"))
                .andExpect(jsonPath("$.categorySlug").value("low"))
                .andExpect(jsonPath("$.findings").isArray())
                .andExpect(jsonPath("$.findings.length()").value(0));
    }

    @Test
    public void testScamAdvertisementReturnsHighRiskWithEvidence() throws Exception {
        String scamJson = "{\"job_text\": \"Guaranteed placement without interview. Pay mandatory registration fee of Rs 1500 and laptop security deposit of Rs 4000. Offer expires in 2 hours! Transfer money today. Send bank password and OTP to hr@yahoo.com.\"}";

        mockMvc.perform(post("/api/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(scamJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.score").value(100))
                .andExpect(jsonPath("$.category").value("High Verification Risk"))
                .andExpect(jsonPath("$.categorySlug").value("high"))
                .andExpect(jsonPath("$.findings.length()").value(5));
    }

    @Test
    public void testTwoFreeChecksLimitEnforcedForGuests() throws Exception {
        MockHttpSession session = new MockHttpSession();
        String json = "{\"job_text\": \"Software developer position at XYZ Solutions.\"}";

        // 1. Initial Quota Check (2 remaining)
        mockMvc.perform(get("/api/quota").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(false))
                .andExpect(jsonPath("$.checks_remaining").value(2));

        // 2. Guest Check 1 -> Succeeds, 1 remaining
        mockMvc.perform(post("/api/analyze").session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.checks_remaining").value(1))
                .andExpect(jsonPath("$.limit_reached").value(false));

        // 3. Guest Check 2 -> Succeeds, 0 remaining
        mockMvc.perform(post("/api/analyze").session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.checks_remaining").value(0))
                .andExpect(jsonPath("$.limit_reached").value(false));

        // 4. Guest Check 3 -> Blocked by server! HTTP 429 Too Many Requests
        mockMvc.perform(post("/api/analyze").session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.limit_reached").value(true))
                .andExpect(jsonPath("$.checks_remaining").value(0))
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    public void testAuthenticatedUserHasUnlimitedChecks() throws Exception {
        MockHttpSession session = new MockHttpSession();
        Map<String, Object> user = new HashMap<>();
        user.put("id", 1L);
        user.put("username", "vipcandidate");
        session.setAttribute("user", user);

        String json = "{\"job_text\": \"Backend developer position at Enterprise Corp.\"}";

        // Quota check shows unlimited
        mockMvc.perform(get("/api/quota").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(true))
                .andExpect(jsonPath("$.unlimited").value(true));

        // Run 4 consecutive checks as logged-in user: none are blocked!
        for (int i = 0; i < 4; i++) {
            mockMvc.perform(post("/api/analyze").session(session)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.unlimited").value(true))
                    .andExpect(jsonPath("$.limit_reached").value(false));
        }
    }

    @Test
    public void testGuestHistoryReturnsEmptyList() throws Exception {
        mockMvc.perform(get("/api/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    public void testAuthenticatedUserHistoryReturnsRecords() throws Exception {
        MockHttpSession session = new MockHttpSession();
        Map<String, Object> user = new HashMap<>();
        user.put("id", 42L);
        user.put("username", "testuser");
        session.setAttribute("user", user);

        AnalysisHistory historyItem = new AnalysisHistory(null, "Junior Java Developer...", 15, "Low Risk", "low", 1);
        when(analysisHistoryService.getUserHistory(42L)).thenReturn(List.of(historyItem));

        mockMvc.perform(get("/api/history").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].snippet").value("Junior Java Developer..."))
                .andExpect(jsonPath("$[0].score").value(15))
                .andExpect(jsonPath("$[0].category").value("Low Risk"))
                .andExpect(jsonPath("$[0].categorySlug").value("low"));
    }

    @Test
    public void testAnalyzeCallsSaveHistoryWhenAuthenticated() throws Exception {
        MockHttpSession session = new MockHttpSession();
        Map<String, Object> user = new HashMap<>();
        user.put("id", 99L);
        user.put("username", "scanlogger");
        session.setAttribute("user", user);

        String json = "{\"job_text\": \"Software engineer position.\"}";

        mockMvc.perform(post("/api/analyze").session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk());

        verify(analysisHistoryService).saveHistory(
                org.mockito.ArgumentMatchers.eq(99L),
                org.mockito.ArgumentMatchers.eq("Software engineer position."),
                org.mockito.ArgumentMatchers.eq(0),
                org.mockito.ArgumentMatchers.eq("Low Risk"),
                org.mockito.ArgumentMatchers.eq("low"),
                org.mockito.ArgumentMatchers.eq(0)
        );
    }

    @Test
    public void testExtractPdfWithNonPdfFileFails() throws Exception {
        MockMultipartFile textFile = new MockMultipartFile("file", "offer.txt", "text/plain", "Some text".getBytes());

        mockMvc.perform(multipart("/api/extract-pdf").file(textFile))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error").value("Invalid file type. Only .pdf documents are supported."));
    }

    @Test
    public void testExtractPdfSuccess() throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (PDDocument doc = new PDDocument()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                cs.beginText();
                cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                cs.showText("Senior Java Developer Offer");
                cs.endText();
            }
            doc.save(baos);
        }

        MockMultipartFile pdfFile = new MockMultipartFile("file", "appointment_letter.pdf", "application/pdf", baos.toByteArray());

        mockMvc.perform(multipart("/api/extract-pdf").file(pdfFile))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.filename").value("appointment_letter.pdf"))
                .andExpect(jsonPath("$.text").value("Senior Java Developer Offer"));
    }
}
