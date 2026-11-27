package com.jobshield.controller;

import com.jobshield.model.AnalysisHistory;
import com.jobshield.model.RiskResult;
import com.jobshield.service.AnalysisHistoryService;
import com.jobshield.service.RiskAnalysisService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * AnalysisController — Handles job advertisement risk assessments, guest rate-limiting,
 * and user-specific history persistence.
 */
@RestController
@RequestMapping("/api")
public class AnalysisController {

    public static final int GUEST_FREE_CHECK_LIMIT = 2;
    public static final String GUEST_SCAN_COUNT_ATTR = "guest_scan_count";

    private final RiskAnalysisService riskAnalysisService;
    private final AnalysisHistoryService analysisHistoryService;

    public AnalysisController(RiskAnalysisService riskAnalysisService, AnalysisHistoryService analysisHistoryService) {
        this.riskAnalysisService = riskAnalysisService;
        this.analysisHistoryService = analysisHistoryService;
    }

    /**
     * Returns the quota status for the current session.
     */
    @GetMapping("/quota")
    public ResponseEntity<Map<String, Object>> getQuotaStatus(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        boolean isAuthenticated = (session != null && session.getAttribute("user") != null);

        Map<String, Object> quota = new HashMap<>();
        quota.put("authenticated", isAuthenticated);

        if (isAuthenticated) {
            quota.put("unlimited", true);
            quota.put("checks_remaining", null);
        } else {
            int used = (session != null && session.getAttribute(GUEST_SCAN_COUNT_ATTR) != null)
                    ? (int) session.getAttribute(GUEST_SCAN_COUNT_ATTR)
                    : 0;
            int remaining = Math.max(0, GUEST_FREE_CHECK_LIMIT - used);
            quota.put("unlimited", false);
            quota.put("checks_remaining", remaining);
            quota.put("checks_used", used);
            quota.put("limit", GUEST_FREE_CHECK_LIMIT);
        }

        return ResponseEntity.ok(quota);
    }

    /**
     * Returns the saved scan history for the currently logged-in user.
     * Guests receive an empty list to preserve data privacy.
     */
    @GetMapping("/history")
    public ResponseEntity<List<AnalysisHistory>> getHistory(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("user") == null) {
            return ResponseEntity.ok(new ArrayList<>());
        }

        @SuppressWarnings("unchecked")
        Map<String, Object> user = (Map<String, Object>) session.getAttribute("user");
        Long userId = ((Number) user.get("id")).longValue();

        List<AnalysisHistory> history = analysisHistoryService.getUserHistory(userId);
        return ResponseEntity.ok(history);
    }

    /**
     * Accepts a JSON payload containing 'job_text', enforces guest quota limits,
     * evaluates risk, logs to database history if user is logged in, and returns the result.
     */
    @PostMapping("/analyze")
    public ResponseEntity<?> analyzeJobAdvertisement(
            @RequestBody(required = false) Map<String, String> payload,
            HttpServletRequest request
    ) {
        if (payload == null || !payload.containsKey("job_text")) {
            Map<String, String> error = new HashMap<>();
            error.put("error", "Please provide a 'job_text' field in the request payload.");
            return ResponseEntity.badRequest().body(error);
        }

        String jobText = payload.get("job_text");
        if (jobText == null || jobText.trim().isEmpty()) {
            Map<String, String> error = new HashMap<>();
            error.put("error", "Please enter or paste job advertisement text before clicking Analyze.");
            return ResponseEntity.badRequest().body(error);
        }

        // Safety limit check (max 100,000 characters)
        if (jobText.length() > 100000) {
            Map<String, String> error = new HashMap<>();
            error.put("error", "The submitted text is too large (maximum 100,000 characters). Please provide a concise excerpt.");
            return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE).body(error);
        }

        HttpSession session = request.getSession(true);
        boolean isAuthenticated = (session.getAttribute("user") != null);
        Integer checksRemaining = null;
        Long userId = null;

        if (isAuthenticated) {
            @SuppressWarnings("unchecked")
            Map<String, Object> user = (Map<String, Object>) session.getAttribute("user");
            userId = ((Number) user.get("id")).longValue();
        } else {
            // Enforce 2-free-check limit for unregistered guests
            int used = (session.getAttribute(GUEST_SCAN_COUNT_ATTR) != null)
                    ? (int) session.getAttribute(GUEST_SCAN_COUNT_ATTR)
                    : 0;

            if (used >= GUEST_FREE_CHECK_LIMIT) {
                Map<String, Object> limitResponse = new HashMap<>();
                limitResponse.put("limit_reached", true);
                limitResponse.put("checks_remaining", 0);
                limitResponse.put("error", "You have used your 2 free guest checks. Please sign in or create a free account to unlock unlimited verifications.");
                return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(limitResponse);
            }

            // Increment guest scan counter
            session.setAttribute(GUEST_SCAN_COUNT_ATTR, used + 1);
            checksRemaining = GUEST_FREE_CHECK_LIMIT - (used + 1);
        }

        // Evaluate risk
        RiskResult result = riskAnalysisService.analyze(jobText);

        // Save to database history (linked to user if logged in)
        analysisHistoryService.saveHistory(
                userId,
                jobText,
                result.getScore(),
                result.getCategory(),
                result.getCategorySlug(),
                result.getFindings().size()
        );

        // Package result with quota information
        Map<String, Object> response = new HashMap<>();
        response.put("score", result.getScore());
        response.put("category", result.getCategory());
        response.put("categorySlug", result.getCategorySlug());
        response.put("findings", result.getFindings());
        response.put("summary", result.getSummary());
        response.put("recommendation", result.getRecommendation());
        response.put("unlimited", isAuthenticated);
        response.put("checks_remaining", checksRemaining);
        response.put("limit_reached", false);

        return ResponseEntity.ok(response);
    }

    /**
     * Extracts text content from an uploaded PDF job offer or appointment letter.
     */
    @PostMapping("/extract-pdf")
    public ResponseEntity<?> extractPdfText(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("error", "Please select a valid PDF file to upload.");
            return ResponseEntity.badRequest().body(error);
        }

        String filename = file.getOriginalFilename();
        if (filename == null || !filename.toLowerCase().endsWith(".pdf")) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("error", "Invalid file type. Only .pdf documents are supported.");
            return ResponseEntity.badRequest().body(error);
        }

        try (PDDocument document = Loader.loadPDF(file.getBytes())) {
            PDFTextStripper stripper = new PDFTextStripper();
            String extractedText = stripper.getText(document);

            if (extractedText == null || extractedText.trim().isEmpty()) {
                Map<String, Object> error = new HashMap<>();
                error.put("success", false);
                error.put("error", "No readable text found in the PDF. It may be a scanned image-only PDF.");
                return ResponseEntity.badRequest().body(error);
            }

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("filename", filename);
            response.put("text", extractedText.trim());
            response.put("char_count", extractedText.trim().length());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("error", "Could not parse PDF document: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }
}
