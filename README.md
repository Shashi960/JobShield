# JobShield — Evidence-Based Job Opportunity Verification and Risk Assessment System

> **Interim Project Prototype (Day 2)**  
> Built for MCA Interim Project Evaluation

---

## 1. Project Introduction & Problem Statement

Online job fraud has grown dramatically with the proliferation of fraudulent job postings, impersonated corporate recruiters, advance-fee scams, and deceptive data entry vacancies on social media and messaging channels. Fresh graduates and students are particularly vulnerable to scams demanding "registration fees", "laptop security deposits", or confidential banking credentials under the guise of direct appointment letters.

**JobShield** is an evidence-based risk assessment system that scans recruitment text, identifies suspicious indicators, calculates an explainable risk score (0–100), presents matched textual evidence, and guides users through practical verification steps before they share money or sensitive information.

> **Disclaimer:** JobShield performs a preliminary, rule-based screening based on common scam patterns. It does not provide legal advice or guarantee whether a job posting is genuine or fraudulent.

---

## 2. Technology Stack

- **Backend:** Python 3.14, Flask 3.1
- **Database:** SQLite 3 (Python standard library `sqlite3` — zero external database dependencies)
- **Frontend:** Semantic HTML5, Responsive CSS3, Vanilla JavaScript (ES6)
- **Text Processing:** Python standard library `re` (Regular Expressions)
- **Architecture:** Modular, transparent, explainable rule engine with zero external AI APIs or bloated dependencies.

---

## 3. Directory Structure and File Roles

```text
JobShield/
├── app.py                # Flask application routes, auth sessions & HTTP request handling
├── database.py           # SQLite user authentication & analysis history persistence
├── risk_analyzer.py      # Core rule engine, regex matching, evidence extraction & scoring formula
├── test_jobshield.py     # Automated test suite executing 6 mandatory test scenarios
├── jobshield.db          # SQLite database storing users and history (auto-created on startup)
├── requirements.txt      # Minimal dependency declaration (Flask)
├── README.md             # Project documentation, architecture & evaluation guide
├── templates/
│   ├── index.html        # Clean, accessible user interface with presets & result cards
│   ├── login.html        # Candidate sign-in interface
│   └── register.html     # Candidate registration interface
└── static/
    ├── style.css         # Responsive styling with risk level color cues & auth forms
    └── script.js         # Demonstration sample loaders, client validation & auto-scrolling
```

### File Purposes
- **`app.py`**: Accepts `GET /`, `POST /analyze`, `/register`, `/login`, and `/logout`. Handles session authentication, invokes `risk_analyzer.py`, logs to `database.py`, and renders templates.
- **`risk_analyzer.py`**: Standalone module containing the rule catalog, pattern matching functions, snippet extractor (`extract_snippet`), and scoring/threshold logic.
- **`database.py`**: Provides fail-safe database calls (`create_user`, `authenticate_user`, `save_analysis`, `get_recent_analyses`) using Python's built-in `sqlite3` and `werkzeug.security` password hashing.
- **`test_jobshield.py`**: Standalone automated test script that runs 6 distinct scenarios (genuine ad, fee request, guaranteed placement, compound scam, empty input, and authentication) and asserts reproducible outcomes.

---

## 4. Risk Scoring Formula & Mathematical Model

Each detected indicator contributes a fixed weight to a raw score. To prevent score inflation from repeated keywords, each rule is evaluated and counted **at most once per advertisement**.

### Indicator Catalog & Weights
| Indicator ID | Warning Sign | Severity | Weight | Why It Is Suspicious |
|---|---|---|---|---|
| `financial_info_request` | Sensitive Financial Information Requested | High | +30 | Legitimate employers never ask for bank passwords, ATM PINs, CVVs, or OTPs. |
| `upfront_payment` | Upfront Fee or Registration Charge | High | +30 | Legitimate companies bear hiring costs and never charge candidates to apply or interview. |
| `security_deposit` | Security Deposit Required | High | +25 | Demanding caution money for equipment or laptops is a classic advance-fee tactic. |
| `guaranteed_placement` | Guaranteed Job / Direct Offer Without Interview | Medium | +20 | 100% placement guarantees and direct appointment letters without interviews are deceptive. |
| `artificial_urgency` | Artificial Urgency & Pressure Tactics | Medium | +15 | "Pay within 2 hours" or "only 2 seats left" panic candidates into acting before verifying. |
| `unprofessional_contact` | Unofficial Contact or Free Domain | Low | +15 | Corporate recruiters use corporate domains, not WhatsApp-only or free @gmail.com accounts. |

### Mathematical Normalization
Let $M$ be the set of unique rules matched against the input text. Each rule $r_i$ has a weight $w_i$.

$$\text{Raw Score} = \sum_{r_i \in M} w_i$$
$$\text{Final Risk Score} = \min(100, \text{Raw Score})$$

### Risk Category Thresholds
- **0 – 24 (Low Risk):** Minimal or no common scam patterns detected.
  *Note:* A low score indicates the absence of configured red flags, but does not certify that a job is genuine.
- **25 – 49 (Needs Verification):** Moderate warning signs detected (e.g. artificial urgency, unofficial contact channels). Detailed verification required.
- **50 – 100 (High Verification Risk):** Severe warning signs detected (e.g. upfront fee, deposit, or sensitive financial requests). Strong probability of deceptive recruitment.

---

## 5. Installation and Execution Instructions

### Prerequisites
- Python 3.10+ installed

### Step 1: Install Dependencies
Open terminal / command prompt in the `JobShield` directory:
```powershell
pip install -r requirements.txt
```

### Step 2: Run the Automated Test Suite
Verify that all rules, thresholds, and server handlers pass:
```powershell
python test_jobshield.py
```

### Step 3: Start the Web Application
```powershell
python app.py
```

### Step 4: Open in Web Browser
Navigate to:
```
http://127.0.0.1:5000
```

---

## 6. Test Cases and Actual Results

These seven scenarios are permanently codified in `test_jobshield.py` and have been executed with 100% pass rate:

| Test Case | Description & Input Features | Expected Score & Formula | Actual Result | Status |
|---|---|---|---|---|
| **Test Case 1** | Genuine Tech Job (Apex Innovations / TechCorp, formal interview stages, official portal link) | Score: 0 (No rules matched)<br>Category: Low Risk | Score: 0/100<br>Category: Low Risk | **PASSED** |
| **Test Case 2** | Registration Fee Request ("mandatory registration fee of Rs. 1,500") | Score: 30 (`upfront_payment` = 30)<br>Category: Needs Verification | Score: 30/100<br>Category: Needs Verification | **PASSED** |
| **Test Case 3** | Guaranteed Placement Claim ("100% guaranteed placement without interview") | Score: 20 (`guaranteed_placement` = 20)<br>Category: Low Risk (Threshold < 25) | Score: 20/100<br>Category: Low Risk | **PASSED** |
| **Test Case 4** | Compound Scam Ad (Guaranteed job + deposit + registration fee + urgency + bank OTP) | Raw: $20+25+30+15+30=120$<br>Capped: $\min(100, 120) = 100$<br>Category: High Verification Risk | Score: 100/100<br>Category: High Verification Risk | **PASSED** |
| **Test Case 5** | Empty / Whitespace-only Input (`"   \n\t  "`) | Rejection with alert notice; no false 0-score badge | Form re-rendered with alert banner | **PASSED** |
| **Test Case 6** | User Authentication & History Binding | Register account, sign in, verify personal history saved to user | Session established; personal history bound | **PASSED** |
| **Test Case 7** | 2-Free-Check Limit for Unregistered Guests | Guest scans allowed for first 2 checks; 3rd check blocked with sign-in prompt | 2 checks allowed, 3rd blocked with sign-in call-to-action | **PASSED** |

---

## 7. Current Limitations

1. **Text-Only Evaluation**: Analyzes pasted text; does not yet extract text from uploaded PDF offer letters or screenshot images (OCR).
2. **Rule-Based Regex Coverage**: Detects patterns defined in the indicator catalog. Sophisticated scammers who use novel phrasing without typical keywords may not be flagged.
3. **No External Network Probing**: Does not perform live WHOIS domain age lookups or live company verification against national business registries (e.g. MCA portal).

---

## 8. Completed vs. Pending Features

### Completed Features (Day 1 & Day 2)
- [x] Responsive web interface (HTML5, CSS3, Vanilla JavaScript).
- [x] Flask backend with validated `GET` and `POST` routes.
- [x] Rule-based risk analyzer with 6 red-flag categories and regex pattern matching.
- [x] Contextual evidence snippet extractor.
- [x] Documented mathematical normalization formula (capped at 100).
- [x] Transparent explanation of Risk Score vs. Matched Evidence.
- [x] Clear disclaimer that Low Risk does not equal guaranteed authentic.
- [x] SQLite analysis history logging (`database.py`) and recent history table.
- [x] User authentication (Registration, Login, Password Hashing, Logout) and personal history isolation.
- [x] Freemium rate-limiting: 2 free trial checks for unregistered guests; unlimited checks upon sign in / registration.
- [x] 1-click demonstration sample loader toolbar.
- [x] Automated test suite (`test_jobshield.py`) covering all 7 core scenarios.

### Pending Features (Remaining 2-Month Plan)
- [ ] **Month 1 (Sprint 1): Document & File Parsing**: Add PDF and image upload support (using `pypdf` and `pytesseract` for OCR).
- [ ] **Month 1 (Sprint 2): Domain & Email Verification**: Add automated domain age checking (WHOIS) and MX record lookup to catch newly created fake company domains.
- [ ] **Month 2 (Sprint 3): Machine Learning Ensemble**: Train a complementary Naive Bayes / Logistic Regression text classifier on verified scam corpora to work alongside the rule engine.
- [ ] **Month 2 (Sprint 4): PDF Report Export**: Allow users to download a formatted PDF verification report to share with student counseling cells or authorities.
