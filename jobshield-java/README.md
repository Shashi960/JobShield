# JobShield (Java Spring Boot Edition)
## Evidence-Based Job Opportunity Verification and Risk Assessment System

> **Academic Project — MCA Degree Evaluation**  
> **Backend:** Java 21 / Spring Boot 3.4.2  
> **Frontend:** Semantic HTML5, CSS3, Vanilla JavaScript (ES6)  
> **Database:** MySQL / In-Memory H2 (Dual-Profile Ready)  
> **Security:** Spring Security 6 with BCrypt Password Hashing  

---

## 1. Project Overview & Architectural Problem Statement

Online job fraud has grown exponentially with fraudulent recruitment campaigns, impersonated corporate HRs, advance-fee scams, and deceptive work-from-home offers across LinkedIn, Telegram, and WhatsApp. Fresh college graduates are disproportionately victimized by demands for "mandatory registration fees", "laptop security deposits", or confidential banking OTPs under the pretense of immediate appointment letters.

**JobShield** is an explainable, evidence-based verification system. It accepts job advertisement text, scans it against 6 weighted fraudulent pattern indicators, extracts surrounding textual context as verifiable evidence, calculates a normalized risk score ($0$ to $100$), classifies the vacancy into one of three risk tiers, and provides concrete safety recommendations.

The project features:
- **Zero External AI / Cloud Dependency:** 100% deterministic, explainable, and reproducible scoring.
- **Fair Access Model:** 2 free trial analyses per guest browser session; unlimited analyses and personal scan history upon user registration and login.
- **Defensive Multi-Layer Architecture:** Monolithic, industry-standard Controller-Service-Repository separation.

---

## 2. Technology Stack & Key Libraries

| Component | Technology | Rationale / Viva Defense |
|---|---|---|
| **Language** | Java 21 LTS (compiles on Java 21–25) | Strongly typed, robust memory management, enterprise standard. |
| **Framework** | Spring Boot 3.4.2 | Production-grade IoC (Inversion of Control), autoconfiguration, embedded Tomcat. |
| **Web Layer** | Spring Web (Spring MVC REST) | Handles HTTP endpoints, JSON serialization/deserialization via Jackson. |
| **Security Layer** | Spring Security 6 & BCrypt | Industry-standard password hashing (cost factor 10), server-side HTTP session management. |
| **Persistence** | Spring Data JPA (Hibernate) | Object-Relational Mapping (ORM), type-safe repository queries, automatic DDL creation. |
| **Database** | MySQL (Production) / H2 (Local Demo) | Configured in `application.properties` with seamless profile switching. |
| **Build Tool** | Apache Maven 3.9.9 + Maven Wrapper (`mvnw`) | Reproducible dependency management and lifecycle builds without local installation. |
| **Frontend** | HTML5, CSS3, Vanilla JavaScript (ES6) | Zero framework bloat (no React/Node/Webpack needed). Fast, lightweight browser rendering. |
| **Testing** | JUnit 5, Mockito, MockMvc, AssertJ | Automated unit testing and web-slice integration testing. |

---

## 3. Monolithic Package & Directory Structure

```text
jobshield-java/
├── pom.xml                               # Maven project configuration & dependency declarations
├── mvnw.cmd / mvnw                       # Maven wrapper scripts for Windows and POSIX
└── src/
    ├── main/
    │   ├── java/com/jobshield/
    │   │   ├── JobShieldApplication.java # Spring Boot main entry point (@SpringBootApplication)
    │   │   │
    │   │   ├── config/
    │   │   │   └── SecurityConfig.java   # Spring Security filter chain, CSRF config, public routes
    │   │   │
    │   │   ├── controller/
    │   │   │   ├── HealthCheckController.java # Diagnostic ping endpoint (GET /api/ping)
    │   │   │   ├── AnalysisController.java    # Risk assessment, guest rate-limiting, history API
    │   │   │   └── AuthController.java        # Registration, login, logout, session status
    │   │   │
    │   │   ├── service/
    │   │   │   ├── RiskAnalysisService.java   # 6 regex rules, snippet extraction, scoring engine
    │   │   │   ├── UserService.java           # User validation, BCrypt password hashing & lookup
    │   │   │   └── AnalysisHistoryService.java# Scan logging, snippet truncation (80 chars), query
    │   │   │
    │   │   ├── model/
    │   │   │   ├── User.java             # JPA Entity representing the 'users' table
    │   │   │   ├── AnalysisHistory.java  # JPA Entity representing the 'analysis_history' table
    │   │   │   ├── IndicatorMatch.java   # Value Object: rule identifier, title, weight, snippet
    │   │   │   └── RiskResult.java       # DTO: score, category, summary, findings list
    │   │   │
    │   │   └── repository/
    │   │       ├── UserRepository.java            # Spring Data JPA interface for User queries
    │   │       └── AnalysisHistoryRepository.java # JPA interface for history ordered by ID desc
    │   │
    │   └── resources/
    │       ├── application.properties    # Server port, database URL, JPA & logging configuration
    │       └── static/
    │           ├── index.html            # Main single-page application & risk report UI
    │           ├── login.html            # Candidate login interface
    │           ├── register.html         # Candidate registration interface
    │           ├── css/
    │           │   └── style.css         # Responsive styling with risk-level colour coding
    │           └── js/
    │               └── script.js         # Frontend controller, API calls, quota badge, history table
    │
    └── test/java/com/jobshield/
        ├── controller/
        │   ├── AnalysisControllerTest.java    # WebMvc tests for quotas, analyze, and history
        │   ├── AuthControllerTest.java        # WebMvc tests for register, login, logout, and /me
        │   └── HealthCheckControllerTest.java # Unit test for health ping
        └── service/
            ├── RiskAnalysisServiceTest.java   # 7 unit tests covering rules, bounds, and deduplication
            └── AnalysisHistoryServiceTest.java# 4 unit tests verifying persistence and truncation
```

---

## 4. Risk Scoring Engine & Mathematical Formulation

### 4.1 The 6 Fraud Indicators & Weights

Each rule checks for distinct, recognized indicators of recruitment fraud. To prevent score inflation from repetitive text (e.g., an ad mentioning "fee" ten times), each rule is evaluated **at most once per advertisement**:

$$\text{Raw Score} = \sum_{i=1}^{6} w_i \cdot \mathbb{I}(\text{Rule } i \text{ matched}), \quad \text{where } \mathbb{I} \in \{0, 1\}$$

$$\text{Final Score} = \min(100, \text{Raw Score})$$

| Indicator ID | Rule Name | Weight ($w_i$) | Regex Pattern Summary |
|---|---|:---:|---|
| `financial_info_request` | Sensitive Financial Info | **30** | Requests for bank account details, credit card numbers, CVV, passwords, net banking credentials, or OTPs. |
| `upfront_payment` | Upfront Fee / Training Charge | **30** | Demands for registration fees, processing charges, interview fees, training fees, or payment transfers. |
| `security_deposit` | Security Deposit | **25** | Requests for refundable/non-refundable deposits for laptops, training materials, ID cards, or equipment. |
| `guaranteed_placement` | Guaranteed Job / No Interview | **20** | Unrealistic claims: "100% placement guarantee", "direct selection without interview", "immediate appointment". |
| `artificial_urgency` | Artificial Urgency & Pressure | **15** | Pressure tactics: "apply within 2 hours", "offer expires today", "limited slots left", "urgent immediate requirement". |
| `unprofessional_contact` | Unprofessional Communication | **15** | Directing candidates to unofficial personal email providers (`@gmail.com`, `@yahoo.com`) or WhatsApp/Telegram interviews. |

### 4.2 Risk Category Thresholds

| Risk Score Range | Category | Category Slug | Meaning & Recommended Action |
|:---:|---|:---:|---|
| **0 – 24** | **Low Risk** | `low` | No blatant fraud patterns detected. Proceed with standard professional verification. |
| **25 – 49** | **Needs Verification** | `medium` | One or more warning flags identified. Verify company registry, corporate email domain, and physical office. |
| **50 – 100** | **High Verification Risk** | `high` | Critical red flags (upfront fee, bank details, or deposit). Do **not** transfer money or disclose personal data. |

### 4.3 Evidence Extraction Algorithm

When a regex pattern matches an advertisement, `RiskAnalysisService` computes the match span $[start, end]$ and extracts a snippet with a $\pm 40$-character contextual window:

$$\text{snippet\_start} = \max(0, start - 40)$$
$$\text{snippet\_end} = \min(\text{length}, end + 40)$$

The extracted snippet is trimmed and formatted with ellipses (`"... <snippet> ..."`) so the user can see exactly which sentence triggered the warning.

---

## 5. Request Lifecycle (Step-by-Step Architecture)

```mermaid
sequenceDiagram
    autonumber
    actor User as Candidate / Browser
    participant JS as script.js
    participant AC as AnalysisController
    participant RS as RiskAnalysisService
    participant HS as AnalysisHistoryService
    participant DB as MySQL / H2 Database

    User->>JS: Enters Job Text & clicks "Analyze Job Post"
    JS->>AC: POST /api/analyze { "job_text": "..." }
    AC->>AC: Check HttpSession for guest quota
    alt Guest Quota Exceeded (used >= 2)
        AC-->>JS: HTTP 429 Too Many Requests { limit_reached: true }
        JS-->>User: Displays Registration Barrier Banner
    else Quota Available or User Authenticated
        AC->>RS: analyze(jobText)
        RS->>RS: Evaluate 6 Regex Rules & extract snippets
        RS->>RS: Calculate weighted score & classify tier
        RS-->>AC: Returns RiskResult object
        opt User is Logged In
            AC->>HS: saveHistory(userId, jobText, score, category, count)
            HS->>DB: INSERT INTO analysis_history
        end
        AC-->>JS: HTTP 200 OK { score, category, findings, checks_remaining }
        JS-->>User: Renders Meter, Badge, Findings & Updates Quota
    end
```

---

## 6. How to Run and Test

### 6.1 Prerequisites
- **Java Development Kit (JDK):** Version 21 or later (`java -version`).
- **Operating System:** Windows, macOS, or Linux.
- **Port 8080** must be available.

### 6.2 Running the Application
From the `jobshield-java` directory:

```powershell
# Windows
.\mvnw.cmd spring-boot:run

# Linux / macOS
./mvnw spring-boot:run
```

Once started, open your web browser and navigate to:
```
http://localhost:8080
```

### 6.3 Running the Automated Test Suite
To execute all 25 unit and integration tests:

```powershell
.\mvnw.cmd test
```

Expected output:
```text
[INFO] Results:
[INFO] Tests run: 25, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

### 6.4 Building the Standalone Production JAR
```powershell
.\mvnw.cmd package -DskipTests
java -jar target/jobshield-backend-1.0.0.jar
```

---

## 7. Database Configuration (H2 vs. MySQL)

JobShield comes pre-configured with an **in-memory H2 database** for zero-setup local demonstration. It also includes ready-to-use MySQL configuration in `src/main/resources/application.properties`.

### Switching to MySQL:
1. Open `src/main/resources/application.properties`.
2. Comment out the H2 section and uncomment the MySQL section:

```properties
# ===================================================================
# Active MySQL Configuration
# ===================================================================
spring.datasource.url=jdbc:mysql://localhost:3306/jobshield?createDatabaseIfNotExist=true&useSSL=false&serverTimezone=UTC
spring.datasource.username=root
spring.datasource.password=your_mysql_password
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver
spring.jpa.database-platform=org.hibernate.dialect.MySQLDialect
spring.jpa.hibernate.ddl-auto=update
```
3. Restart the Spring Boot application. Hibernate will automatically create the `users` and `analysis_history` tables.

---

## 8. Viva Voce Examination Guide (10 Core MCA Questions)

### Q1: What is Spring Boot and why did you use it over standard Spring Framework?
> **Model Answer:** Standard Spring Framework requires extensive boilerplate XML or Java configuration to set up DispatcherServlet, view resolvers, transaction managers, and external web servers. Spring Boot introduces **opinionated defaults**, **starter dependencies** (like `spring-boot-starter-web`), **automatic configuration** based on classpath jars, and an **embedded Tomcat web server**, allowing a production-ready application to run directly with `java -jar`.

### Q2: What is Inversion of Control (IoC) and Dependency Injection (DI)?
> **Model Answer:** In traditional programming, an object creates its own dependencies using `new ClassName()`, leading to tight coupling. In Spring Boot, the Spring IoC Container manages the lifecycle of objects (called **Beans**). We use **Constructor Injection** in our controllers (e.g. `public AnalysisController(RiskAnalysisService service)`) so the container supplies the instance at runtime. This makes our classes loosely coupled, maintainable, and easily mockable for unit testing.

### Q3: Explain the 3-tier monolithic architecture used in JobShield.
> **Model Answer:**
> 1. **Controller Layer (`controller`):** Handles incoming HTTP requests, validates payloads, enforces session authorization and rate limits, and returns JSON responses or HTTP status codes.
> 2. **Service Layer (`service`):** Contains the business logic (regex pattern matching, score calculation, BCrypt hashing, and history persistence).
> 3. **Repository Layer (`repository`):** Extends Spring Data JPA's `JpaRepository` to perform CRUD database queries on MySQL/H2 entities.

### Q4: How is password security implemented? Why not MD5 or SHA-256?
> **Model Answer:** Passwords in JobShield are hashed using **BCrypt** (`BCryptPasswordEncoder` in Spring Security). Simple hashing algorithms like MD5 or SHA-256 are fast and vulnerable to rainbow table attacks and GPU-accelerated brute force. BCrypt incorporates a 128-bit salt automatically and uses a configurable **work factor** (cost factor 10, meaning $2^{10}$ iterations of the Blowfish-based key derivation algorithm), making offline brute-force attacks computationally infeasible.

### Q5: How does the Guest Rate-Limiting (2 free checks) work technically?
> **Model Answer:** It uses **HTTP Session State**. When a guest calls `POST /api/analyze`, the server inspects `request.getSession(true)`. A session attribute `guest_scan_count` tracks the number of successful analyses. On the first scan, it is set to 1; on the second, 2. On the third scan, the controller detects `guest_scan_count >= 2` and immediately rejects the request with HTTP `429 Too Many Requests` without executing the scoring engine. When a user registers or logs in, their session stores their `user` credentials, and the controller bypasses the counter entirely.

### Q6: What is Spring Data JPA and how does it generate SQL queries?
> **Model Answer:** Spring Data JPA is an abstraction built on top of JPA (Java Persistence API) and Hibernate. By extending `JpaRepository<AnalysisHistory, Long>`, Spring dynamically creates query implementations at runtime. When we declare the method `findByUserIdOrderByIdDesc(Long userId)`, Spring parses the method name keyword tokens (`findBy`, `UserId`, `OrderByIdDesc`) and generates the underlying SQL: `SELECT * FROM analysis_history WHERE user_id = ? ORDER BY id DESC`.

### Q7: Why are risk scores capped at 100, and how is score inflation prevented?
> **Model Answer:** If an advertisement contains the word "fee" ten times, a naive algorithm might sum the weight ten times, leading to an artificially inflated score. JobShield uses a **rule deduplication mechanism**: regardless of how many times a regex pattern triggers within an advertisement, the indicator is added to the findings list only once, contributing its assigned weight once. Finally, `Math.min(100, rawScore)` guarantees the final score remains strictly on the $0$ to $100$ scale.

### Q8: What is the purpose of `@WebMvcTest` versus `@SpringBootTest`?
> **Model Answer:** `@SpringBootTest` starts the complete Spring application context including data repositories, entities, and services. `@WebMvcTest` is a specialized slice test that only initializes the Spring MVC infrastructure (Controllers, filters, JSON serialization), mocking the service dependencies. This results in unit tests that execute in milliseconds while thoroughly verifying HTTP status codes, JSON response paths, and session security.

### Q9: Why was CSRF protection disabled for the REST API?
> **Model Answer:** In our `SecurityConfig`, CSRF is disabled (`csrf.disable()`) because JobShield's endpoints are stateless REST APIs invoked programmatically via JSON payloads from JavaScript `fetch()`, not traditional HTML multipart form submissions. Furthermore, cross-origin requests are blocked by browser Same-Origin Policy.

### Q10: How does JobShield handle data isolation between registered users?
> **Model Answer:** Every `AnalysisHistory` entity has a `@ManyToOne` relationship with the `User` entity, persisting the foreign key `user_id`. When `GET /api/history` is called, the controller extracts the authenticated user's ID from the session and calls `analysisHistoryRepository.findByUserIdOrderByIdDesc(userId)`. A user can never view or retrieve another candidate's scan history.
