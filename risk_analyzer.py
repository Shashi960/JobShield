"""
risk_analyzer.py — Core rule-based risk evaluation engine for JobShield.

This module evaluates job advertisement text against defined suspicious indicators,
extracts matching evidence snippets, and calculates an explainable risk score (0-100).
"""

import re
from typing import Dict, List, Any


# ---------------------------------------------------------------------------
# Indicator Catalog
# Each rule contains:
# - id: Unique identifier
# - name: Human-readable name of the warning sign
# - severity: 'high', 'medium', or 'low'
# - weight: Points contributed to the raw risk score
# - description: Educational explanation of why this is suspicious
# - patterns: List of regex patterns designed to catch suspicious phrases
# ---------------------------------------------------------------------------
RULES = [
    {
        "id": "financial_info_request",
        "name": "Sensitive Financial Information Requested",
        "severity": "high",
        "weight": 30,
        "description": "Legitimate employers never ask for bank passwords, debit/credit card numbers, or OTPs during recruitment.",
        "patterns": [
            r"\b(?:bank\s+password|net\s*banking\s+password)\b",
            r"\b(?:atm\s*pin|debit\s*card\s*pin|credit\s*card\s*pin)\b",
            r"\b(?:otp|one\s*time\s*password)\b",
            r"\b(?:cvv|card\s*cvv)\b",
            r"\b(?:share|send|provide)\s+(?:your\s+)?(?:bank\s+account\s+password|upi\s*pin)\b",
        ],
    },
    {
        "id": "upfront_payment",
        "name": "Upfront Fee or Registration Charge",
        "severity": "high",
        "weight": 30,
        "description": "Legitimate companies bear hiring costs themselves and never charge candidates for registration, processing, or application kits.",
        "patterns": [
            r"\b(?:registration|application|processing|interview|document\s*verification)\s+(?:fee|charge|charges|amount|cost)\b",
            r"\bpay\s+(?:rs\.?|inr|\$|\d+)\s*(?:before|prior\s+to|for)\s+(?:interview|joining|offer|kit|laptop)\b",
            r"\b(?:mandatory|compulsory)\s+(?:training|registration)\s+fee\b",
            r"\bpay\s+upfront\b",
        ],
    },
    {
        "id": "security_deposit",
        "name": "Security Deposit Required",
        "severity": "high",
        "weight": 25,
        "description": "Demanding a refundable or non-refundable deposit for equipment, laptops, or placement is a common advance-fee scam tactic.",
        "patterns": [
            r"\b(?:refundable|non-refundable)?\s*security\s+deposit\b",
            r"\bdeposit\s+(?:amount|money|cash)\s+(?:for|towards)\s+(?:laptop|equipment|id\s*card|training)\b",
            r"\bcake\s*money|caution\s*deposit\b",
        ],
    },
    {
        "id": "guaranteed_placement",
        "name": "Guaranteed Job or No-Interview Offer",
        "severity": "medium",
        "weight": 20,
        "description": "Guarantees of 100% placement or direct appointment letters without a formal technical or HR interview are deceptive indicators.",
        "patterns": [
            r"\b(?:100%|guaranteed)\s+(?:job|placement|selection)\b",
            r"\bdirect\s+(?:joining|selection|appointment)\s+(?:letter|without\s+interview)\b",
            r"\bno\s+interview\s+(?:required|needed|direct\s+joining)\b",
            r"\boffer\s+letter\s+issued\s+immediately\b",
        ],
    },
    {
        "id": "artificial_urgency",
        "name": "Artificial Urgency & Pressure Tactics",
        "severity": "medium",
        "weight": 15,
        "description": "Creating manufactured panic (e.g. 'transfer money within 2 hours') pressures candidates into acting before verifying authenticity.",
        "patterns": [
            r"\b(?:transfer|deposit|pay)\s+(?:within|in)\s+\d+\s*(?:hours|mins|minutes)\b",
            r"\boffer\s+(?:expires|valid)\s+(?:today\s+only|in\s+\d+\s*(?:hours|mins))\b",
            r"\bonly\s+\d+\s*(?:seats|vacancies|slots)\s+left\b",
            r"\burgent\s+hiring\s+hurry\b",
            r"\bimmediate\s+payment\s+required\b",
        ],
    },
    {
        "id": "unprofessional_contact",
        "name": "Unprofessional Contact or Free Email Domain",
        "severity": "low",
        "weight": 15,
        "description": "Reputable corporate recruiters typically correspond from verified organizational email domains rather than anonymous messaging apps or free mail providers.",
        "patterns": [
            r"\bcontact\s+(?:only\s+)?(?:via|on)\s+(?:whatsapp|telegram)\s+(?:only|number)?\b",
            r"\b(?:send|forward)\s+(?:resume|cv)\s+to\s+[\w\.-]+@(?:gmail|yahoo|hotmail|outlook)\.com\b",
            r"\bmsg\s+(?:me\s+)?on\s+telegram\b",
        ],
    },
]


def extract_snippet(text: str, match_start: int, match_end: int, context_chars: int = 40) -> str:
    """
    Extracts a readable snippet around the matched keyword to provide clear evidence.
    """
    start = max(0, match_start - context_chars)
    end = min(len(text), match_end + context_chars)
    
    snippet = text[start:end].strip()
    prefix = "..." if start > 0 else ""
    suffix = "..." if end < len(text) else ""
    return f"{prefix}{snippet}{suffix}"


def analyze_job_text(text: str) -> Dict[str, Any]:
    """
    Analyzes job advertisement text and returns risk assessment results.

    Returns:
        dict: {
            "score": int (0-100),
            "category": str ("Low Risk" | "Needs Verification" | "High Verification Risk"),
            "category_slug": str ("low" | "needs-verification" | "high"),
            "findings": list of matched indicator details,
            "summary": str,
            "recommendation": str
        }
    """
    if not text or not text.strip():
        return {
            "score": 0,
            "category": "Low Risk",
            "category_slug": "low",
            "findings": [],
            "summary": "No content provided to analyze.",
            "recommendation": "Paste the complete text of the job opportunity to run the risk assessment."
        }

    raw_score = 0
    findings = []

    for rule in RULES:
        matched = False
        matched_evidence = ""

        for pattern in rule["patterns"]:
            match = re.search(pattern, text, re.IGNORECASE)
            if match:
                matched = True
                matched_evidence = extract_snippet(text, match.start(), match.end())
                break  # Count each rule only once, avoid duplicate scoring

        if matched:
            raw_score += rule["weight"]
            findings.append({
                "id": rule["id"],
                "name": rule["name"],
                "severity": rule["severity"],
                "weight": rule["weight"],
                "description": rule["description"],
                "matched_text": matched_evidence
            })

    # Normalized score capped at 100
    final_score = min(100, raw_score)

    # Category Thresholds
    # 0 - 24: Low Risk
    # 25 - 49: Needs Verification
    # 50 - 100: High Verification Risk
    if final_score >= 50:
        category = "High Verification Risk"
        category_slug = "high"
        summary = "Multiple critical red flags were detected. There is a high probability this advertisement is suspicious or deceptive."
        recommendation = "Do NOT make any payments or disclose financial credentials. Verify this entity thoroughly with official government registries and corporate channels before responding."
    elif final_score >= 25:
        category = "Needs Verification"
        category_slug = "needs-verification"
        summary = "Moderate warning signs detected. The posting contains practices that diverge from standard recruitment norms."
        recommendation = "Exercise caution. Confirm the recruiter's identity through official company directories and avoid paying any fees."
    else:
        category = "Low Risk"
        category_slug = "low"
        summary = "Few or no standard scam indicators were found in the provided text."
        recommendation = "Proceed with normal diligence. Always ensure communication is conducted via verified company channels."

    return {
        "score": final_score,
        "category": category,
        "category_slug": category_slug,
        "findings": findings,
        "summary": summary,
        "recommendation": recommendation
    }
