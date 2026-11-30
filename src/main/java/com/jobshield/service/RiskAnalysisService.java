package com.jobshield.service;

import com.jobshield.model.IndicatorMatch;
import com.jobshield.model.RiskResult;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * RiskAnalysisService — Core rule-based risk evaluation engine for JobShield.
 *
 * Faithfully ports the rule definitions, regular expressions, weights,
 * evidence extraction, and threshold logic from the Python prototype.
 */
@Service
public class RiskAnalysisService {

    /**
     * Internal definition for an indicator rule.
     */
    private static class RuleDefinition {
        final String id;
        final String name;
        final String severity;
        final int weight;
        final String description;
        final List<Pattern> compiledPatterns;

        RuleDefinition(String id, String name, String severity, int weight, String description, List<String> regexes) {
            this.id = id;
            this.name = name;
            this.severity = severity;
            this.weight = weight;
            this.description = description;
            this.compiledPatterns = new ArrayList<>();
            for (String regex : regexes) {
                this.compiledPatterns.add(Pattern.compile(regex, Pattern.CASE_INSENSITIVE));
            }
        }
    }

    private final List<RuleDefinition> rules = new ArrayList<>();

    public RiskAnalysisService() {
        initRules();
    }

    /**
     * Initializes the 6 suspicious indicator categories with their exact regex patterns.
     */
    private void initRules() {
        // 1. Sensitive Financial Information (Weight: 30, High)
        rules.add(new RuleDefinition(
                "financial_info_request",
                "Sensitive Financial Information Requested",
                "high",
                30,
                "Legitimate employers never ask for bank passwords, debit/credit card numbers, or OTPs during recruitment.",
                List.of(
                        "\\b(?:bank\\s+password|net\\s*banking\\s+password)\\b",
                        "\\b(?:atm\\s*pin|debit\\s*card\\s*pin|credit\\s*card\\s*pin)\\b",
                        "\\b(?:otp|one\\s*time\\s*password)\\b",
                        "\\b(?:cvv|card\\s*cvv)\\b",
                        "\\b(?:share|send|provide)\\s+(?:your\\s+)?(?:bank\\s+account\\s+password|upi\\s*pin)\\b"
                )
        ));

        // 2. Upfront Payment or Registration Charge (Weight: 30, High)
        rules.add(new RuleDefinition(
                "upfront_payment",
                "Upfront Fee or Registration Charge",
                "high",
                30,
                "Legitimate companies bear hiring costs themselves and never charge candidates for registration, processing, or application kits.",
                List.of(
                        "\\b(?:registration|application|processing|interview|document\\s*verification)\\s+(?:fee|charge|charges|amount|cost)\\b",
                        "\\bpay\\s+(?:rs\\.?|inr|\\$|\\d+)\\s*(?:before|prior\\s+to|for)\\s+(?:interview|joining|offer|kit|laptop)\\b",
                        "\\b(?:mandatory|compulsory)\\s+(?:training|registration)\\s+fee\\b",
                        "\\bpay\\s+upfront\\b"
                )
        ));

        // 3. Security Deposit Required (Weight: 25, High)
        rules.add(new RuleDefinition(
                "security_deposit",
                "Security Deposit Required",
                "high",
                25,
                "Demanding a refundable or non-refundable deposit for equipment, laptops, or placement is a common advance-fee scam tactic.",
                List.of(
                        "\\b(?:refundable|non-refundable)?\\s*security\\s+deposit\\b",
                        "\\bdeposit\\s+(?:amount|money|cash)\\s+(?:for|towards)\\s+(?:laptop|equipment|id\\s*card|training)\\b",
                        "\\bcake\\s*money|caution\\s*deposit\\b"
                )
        ));

        // 4. Guaranteed Placement or No-Interview Offer (Weight: 20, Medium)
        rules.add(new RuleDefinition(
                "guaranteed_placement",
                "Guaranteed Job or No-Interview Offer",
                "medium",
                20,
                "Guarantees of 100% placement or direct appointment letters without a formal technical or HR interview are deceptive indicators.",
                List.of(
                        "\\b(?:100%|guaranteed)\\s+(?:job|placement|selection)\\b",
                        "\\bdirect\\s+(?:joining|selection|appointment)\\s+(?:letter|without\\s+interview)\\b",
                        "\\bno\\s+interview\\s+(?:required|needed|direct\\s+joining)\\b",
                        "\\boffer\\s+letter\\s+issued\\s+immediately\\b",
                        "\\b(?:zero|no)\\s+experience\\s+(?:needed|required)\\b",
                        "\\bearn\\s+(?:rs\\.?|inr|\\$)?\\s*[\\d,]+\\s*(?:to\\s+(?:rs\\.?|inr|\\$)?\\s*[\\d,]+)?\\s*(?:daily|per\\s+day)\\b",
                        "\\bjoining\\s+bonus\\b"
                )
        ));

        // 5. Artificial Urgency & Pressure Tactics (Weight: 15, Medium)
        rules.add(new RuleDefinition(
                "artificial_urgency",
                "Artificial Urgency & Pressure Tactics",
                "medium",
                15,
                "Creating manufactured panic (e.g. 'transfer money within 2 hours') pressures candidates into acting before verifying authenticity.",
                List.of(
                        "\\b(?:transfer|deposit|pay)\\s+(?:within|in)\\s+\\d+\\s*(?:hours|mins|minutes)\\b",
                        "\\boffer\\s+(?:expires|valid)\\s+(?:today\\s+only|in\\s+\\d+\\s*(?:hours|mins))\\b",
                        "\\bonly\\s+\\d+\\s*(?:seats|vacancies|slots)\\s+left\\b",
                        "\\b(?:limited|few)\\s+(?:slots|seats|vacancies)\\s+(?:available|left)\\b",
                        "\\btoday'?s?\\s+shift\\b",
                        "\\burgent\\s+hiring\\s+hurry\\b",
                        "\\bimmediate\\s+payment\\s+required\\b"
                )
        ));

        // 6. Unprofessional Contact or Free Domain (Weight: 15, Low)
        rules.add(new RuleDefinition(
                "unprofessional_contact",
                "Unprofessional Contact or Free Email Domain",
                "low",
                15,
                "Reputable corporate recruiters typically correspond from verified organizational email domains rather than anonymous messaging apps or free mail providers.",
                List.of(
                        "\\bcontact\\s+(?:only\\s+)?(?:via|on)\\s+(?:whatsapp|telegram)\\s+(?:only|number)?\\b",
                        "\\bcontact\\s+.*?(?:via|on)\\s+(?:whatsapp|telegram)\\b",
                        "\\b(?:message|msg|dm|chat|contact|reach|connect|ping)\\s+.*?(?:via|on)\\s+(?:whatsapp|telegram)\\b",
                        "\\btelegram\\s+@[\\w_]+\\b",
                        "\\b(?:send|forward)\\s+(?:your\\s+)?(?:resume|cv)\\s+to\\s+[\\w\\.-]+@(?:gmail|yahoo|hotmail|outlook)\\.com\\b",
                        "\\bmsg\\s+(?:me\\s+)?on\\s+telegram\\b"
                )
        ));
    }

    /**
     * Extracts a readable snippet around the matched keyword to provide clear evidence.
     */
    public String extractSnippet(String text, int matchStart, int matchEnd, int contextChars) {
        int start = Math.max(0, matchStart - contextChars);
        int end = Math.min(text.length(), matchEnd + contextChars);

        String snippet = text.substring(start, end).trim();
        String prefix = (start > 0) ? "..." : "";
        String suffix = (end < text.length()) ? "..." : "";
        return prefix + snippet + suffix;
    }

    /**
     * Analyzes job advertisement text and returns the complete RiskResult.
     */
    public RiskResult analyze(String text) {
        if (text == null || text.trim().isEmpty()) {
            return new RiskResult(
                    0,
                    "Low Risk",
                    "low",
                    new ArrayList<>(),
                    "No content provided to analyze.",
                    "Paste the complete text of the job opportunity to run the risk assessment."
            );
        }

        int rawScore = 0;
        List<IndicatorMatch> findings = new ArrayList<>();

        for (RuleDefinition rule : rules) {
            boolean matched = false;
            String matchedEvidence = "";

            for (Pattern pattern : rule.compiledPatterns) {
                Matcher matcher = pattern.matcher(text);
                if (matcher.find()) {
                    matched = true;
                    matchedEvidence = extractSnippet(text, matcher.start(), matcher.end(), 40);
                    break; // Count each rule only once, avoid duplicate scoring
                }
            }

            if (matched) {
                rawScore += rule.weight;
                findings.add(new IndicatorMatch(
                        rule.id,
                        rule.name,
                        rule.severity,
                        rule.weight,
                        rule.description,
                        matchedEvidence
                ));
            }
        }

        // Normalized score capped at 100
        int finalScore = Math.min(100, rawScore);

        String category;
        String categorySlug;
        String summary;
        String recommendation;

        if (finalScore >= 50) {
            category = "High Verification Risk";
            categorySlug = "high";
            summary = "Multiple critical red flags were detected. There is a high probability this advertisement is suspicious or deceptive.";
            recommendation = "Do NOT make any payments or disclose financial credentials. Verify this entity thoroughly with official government registries and corporate channels before responding.";
        } else if (finalScore >= 25) {
            category = "Needs Verification";
            categorySlug = "needs-verification";
            summary = "Moderate warning signs detected. The posting contains practices that diverge from standard recruitment norms.";
            recommendation = "Exercise caution. Confirm the recruiter's identity through official company directories and avoid paying any fees.";
        } else {
            category = "Low Risk";
            categorySlug = "low";
            summary = "Few or no standard scam indicators were found in the provided text.";
            recommendation = "Proceed with normal diligence. Always ensure communication is conducted via verified company channels.";
        }

        return new RiskResult(finalScore, category, categorySlug, findings, summary, recommendation);
    }
}
