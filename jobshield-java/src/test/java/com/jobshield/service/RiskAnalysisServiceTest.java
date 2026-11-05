package com.jobshield.service;

import com.jobshield.model.RiskResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * RiskAnalysisServiceTest — Unit tests verifying that the Java engine produces
 * exact score parity with the Python prototype.
 */
public class RiskAnalysisServiceTest {

    private RiskAnalysisService service;

    @BeforeEach
    public void setUp() {
        service = new RiskAnalysisService();
    }

    @Test
    public void testEmptyAndNullInput() {
        RiskResult nullRes = service.analyze(null);
        assertEquals(0, nullRes.getScore());
        assertEquals("Low Risk", nullRes.getCategory());
        assertTrue(nullRes.getFindings().isEmpty());

        RiskResult emptyRes = service.analyze("   \n\t  ");
        assertEquals(0, emptyRes.getScore());
        assertEquals("Low Risk", emptyRes.getCategory());
        assertTrue(emptyRes.getFindings().isEmpty());
    }

    @Test
    public void testCleanJobAdvertisement() {
        String cleanAd = """
                Position: Junior Python / Java Developer
                Company: Apex Innovations Pvt. Ltd.
                Location: Bengaluru (Hybrid)

                About the Role:
                We are seeking a motivated developer to join our backend engineering team.
                You will assist in writing REST APIs, working with databases, and collaborating in agile sprints.

                Requirements:
                - MCA or B.Tech degree in Computer Science.
                - Familiarity with Java, Spring Boot or Python, and SQL.
                - Basic understanding of Git version control.

                Selection Process:
                1. Online technical coding test.
                2. Technical interview with engineering leads.
                3. HR discussion.

                To apply, visit our careers portal at https://careers.apexinnovations.example.com.
                Apex Innovations does not charge any application or interview fees.
                """;

        RiskResult result = service.analyze(cleanAd);
        assertEquals(0, result.getScore());
        assertEquals("Low Risk", result.getCategory());
        assertEquals("low", result.getCategorySlug());
        assertTrue(result.getFindings().isEmpty());
    }

    @Test
    public void testRegistrationFeeOnly() {
        String feeAd = """
                Immediate Opening for Customer Support Executive.
                Candidate must pay a mandatory registration fee of Rs. 1,500 for interview badge
                and documentation processing prior to onboarding.
                """;

        RiskResult result = service.analyze(feeAd);
        assertEquals(30, result.getScore());
        assertEquals("Needs Verification", result.getCategory());
        assertEquals("needs-verification", result.getCategorySlug());
        assertEquals(1, result.getFindings().size());
        assertEquals("upfront_payment", result.getFindings().get(0).getId());
        assertTrue(result.getFindings().get(0).getMatchedText().contains("registration fee"));
    }

    @Test
    public void testGuaranteedPlacementOnly() {
        String guaranteedAd = """
                We offer 100% guaranteed placement in top MNCs. Direct joining letter without interview.
                Freshers welcome to join our fast-track executive programme.
                """;

        RiskResult result = service.analyze(guaranteedAd);
        assertEquals(20, result.getScore());
        assertEquals("Low Risk", result.getCategory()); // 20 is strictly < 25 threshold
        assertEquals(1, result.getFindings().size());
        assertEquals("guaranteed_placement", result.getFindings().get(0).getId());
    }

    @Test
    public void testModerateAdUrgencyAndContact() {
        String moderateAd = """
                URGENT HIRING: Data Entry Operator & Back Office Executive!
                Part-time / Work from home available. Earn Rs. 25,000 to Rs. 40,000 per month.
                Only 5 seats left for this week's batch! Offer valid today only!

                Immediate joining today!
                Contact our HR manager exclusively via WhatsApp only at +91-9876543210.
                Send your resume to quickhire101@gmail.com immediately.
                """;

        RiskResult result = service.analyze(moderateAd);
        // Urgency (+15) + Unofficial Contact (+15) = 30
        assertEquals(30, result.getScore());
        assertEquals("Needs Verification", result.getCategory());
        assertEquals(2, result.getFindings().size());
    }

    @Test
    public void testCompoundHighRiskScamCappedAt100() {
        String scamAd = """
                CONFIRMED SELECTION NOTICE — Direct Appointment Letter!

                Dear Candidate,
                Congratulations! You have been selected for the post of Assistant Manager
                with a guaranteed placement package without interview.

                Due to company policy, candidates must transfer a refundable security deposit of Rs. 4,500
                for the company laptop before joining. In addition, a mandatory registration fee of Rs. 1,200 must be paid upfront.

                Offer expires in 2 hours! Transfer money within 2 hours to avoid seat cancellation.
                After making payment, send your bank account password and OTP to hr-onboarding@yahoo.com so our accounts department can verify salary credit link.
                """;

        RiskResult result = service.analyze(scamAd);
        // Weights: guaranteed (20) + deposit (25) + upfront (30) + urgency (15) + financial (30) = 120. Capped at 100!
        assertEquals(100, result.getScore());
        assertEquals("High Verification Risk", result.getCategory());
        assertEquals("high", result.getCategorySlug());
        assertEquals(5, result.getFindings().size());
        assertNotNull(result.getSummary());
        assertNotNull(result.getRecommendation());
    }

    @Test
    public void testKeywordDeduplicationPreventsInflation() {
        String repeatingAd = """
                Please pay the registration fee. The application fee must be cleared.
                The processing fee is mandatory. Pay registration fee now.
                """;

        RiskResult result = service.analyze(repeatingAd);
        // The 'upfront_payment' rule must only be counted ONCE (+30), not 4 times!
        assertEquals(30, result.getScore());
        assertEquals(1, result.getFindings().size());
    }
}
