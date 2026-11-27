# JobShield — Evidence-Based Job Opportunity Verification and Risk Assessment System

> **MCA Phase 1 Project Demonstration**  
> **Backend:** Java 21 / Spring Boot 3.4.2 (Monolithic Architecture)  
> **Frontend:** Semantic HTML5, CSS3, Vanilla JavaScript (ES6)  
> **Database:** In-Memory H2 (Local Demo) / MySQL Ready  
> **Security:** Spring Security 6 with BCrypt Password Hashing  

---

## 1. Project Introduction & Problem Statement

Online job fraud has grown dramatically with fake recruitment campaigns, impersonated corporate HRs, advance-fee scams, and deceptive work-from-home vacancies on LinkedIn, Telegram, and WhatsApp. Fresh graduates and students are particularly vulnerable to scams demanding "mandatory registration fees", "laptop security deposits", or confidential banking OTPs under the pretense of immediate appointment letters.

**JobShield** is an explainable, evidence-based verification system. It accepts job advertisement text, scans it against **6 weighted fraudulent pattern indicators**, extracts surrounding textual context as verifiable evidence, calculates a normalized risk score ($0$ to $100$), classifies the vacancy into one of three risk tiers, and provides concrete safety recommendations.

### Key Highlights:
- **Zero External AI / Cloud Dependency:** 100% deterministic, explainable, and reproducible scoring.
- **Fair Trial Access Model:** 2 free trial analyses per guest browser session; unlimited analyses and personal scan history upon user registration and login.
- **Explainable Evidence:** Verbatim snippets ($\pm 40$ characters) extracted from the advertisement showing exactly where each red flag occurred.

---

## 2. Technology Stack

| Layer | Technology | Purpose & Educational Note |
|---|---|---|
| **Language** | Java 21 LTS | Strongly-typed, robust memory management, enterprise industry standard. |
| **Framework** | Spring Boot 3.4.2 | Inversion of Control (IoC), Dependency Injection, embedded Tomcat server. |
| **Web Layer** | Spring Web (MVC REST) | Serves static frontend files and exposes RESTful JSON endpoints. |
| **Security Layer** | Spring Security 6 & BCrypt | BCrypt password hashing (cost factor 10), server-side HTTP session management. |
| **Persistence** | Spring Data JPA (Hibernate) | Object-Relational Mapping (ORM) and repository queries. |
| **Database** | In-Memory H2 (Default) | Embedded zero-setup database for evaluation demo (MySQL configured in properties). |
| **Build Tool** | Apache Maven Wrapper (`mvnw.cmd`) | Reproducible build lifecycle without requiring global Maven installation. |
| **Frontend** | HTML5, CSS3, Vanilla JavaScript (ES6) | Lightweight, responsive single-page application with zero framework bloat. |
| **Testing** | JUnit 5, Mockito, MockMvc | Automated unit and integration test suite (25 passing tests). |

---

## 3. Software Prerequisites

To run and evaluate this project, you only need:
1. **Java Development Kit (JDK) 21 or later** installed (`java -version`).
2. An internet connection on first run (so Maven can resolve dependencies if needed).
3. Any modern web browser (Google Chrome, Microsoft Edge, Mozilla Firefox).

---

## 4. Standardized Project Directory Structure

```text
JobShield/
├── pom.xml                               # Maven project configuration & dependencies
├── mvnw / mvnw.cmd                       # Maven Wrapper executable scripts
├── .mvn/                                 # Maven Wrapper binary & configuration
├── .gitignore                            # Standard git ignore file
├── README.md                             # Project documentation & evaluation guide
│
└── src/
    ├── main/
    │   ├── java/com/jobshield/
    │   │   ├── JobShieldApplication.java # Application entry point (@SpringBootApplication)
    │   │   │
    │   │   ├── config/
    │   │   │   └── SecurityConfig.java   # Spring Security filter chain, CSRF config, public routes
    │   │   │
    │   │   ├── controller/
    │   │   │   ├── HealthCheckController.java # Diagnostic ping endpoint (GET /api/ping)
    │   │   │   ├── AnalysisController.java    # Job analysis, guest rate-limiting, history API
    │   │   │   └── AuthController.java        # Registration, login, logout, session status
    │   │   │
    │   │   ├── service/
    │   │   │   ├── RiskAnalysisService.java   # 6 regex rules, snippet extraction, scoring engine
    │   │   │   ├── UserService.java           # BCrypt hashing, credential validation & lookup
    │   │   │   └── AnalysisHistoryService.java# Scan persistence, snippet truncation, queries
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
    │       ├── application.properties    # Server port, database URL, JPA configuration
    │       └── static/
    │           ├── index.html            # Main single-page application & risk report UI
    │           ├── login.html            # Candidate login interface
    │           ├── register.html         # Candidate registration interface
    │           ├── css/
    │           │   └── style.css         # Responsive styling with risk-level colour coding
    │           └── js/
    │               └── script.js         # Frontend controller, API calls, quota badge, history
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

## 5. How to Open the Project in VS Code

1. Open **VS Code**.
2. Click **File** &rarr; **Open Folder...** (or press `Ctrl + K, Ctrl + O`).
3. Select the folder: `C:\Users\ADMIN\Project\JobShield`.
4. VS Code with the Java Extension Pack will automatically detect `pom.xml` and recognize the Spring Boot project.

---

## 6. How to Run the Application

Open PowerShell in the project directory (`C:\Users\ADMIN\Project\JobShield`):

### Option A: Run using Maven Wrapper (Recommended for Development)
```powershell
.\mvnw.cmd spring-boot:run
```

### Option B: Build and Run the Packaged JAR
```powershell
.\mvnw.cmd package -DskipTests
java -jar target/jobshield-backend-1.0.0.jar
```

Once started, open your web browser and navigate to:
👉 **`http://localhost:8080`**

To stop the server, press `Ctrl + C` in your terminal.

---

## 7. How to Run Automated Tests

To execute the complete automated test suite (25 unit and integration tests):

```powershell
.\mvnw.cmd clean test
```

Expected result:
```text
[INFO] Results:
[INFO] Tests run: 25, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

---

## 8. Database Configuration (H2 vs. MySQL)

JobShield comes pre-configured with an **in-memory H2 database** for zero-setup demonstration. It also includes ready-to-use MySQL configuration in `src/main/resources/application.properties`.

### Active Default (H2 In-Memory):
```properties
spring.datasource.url=jdbc:h2:mem:jobshield;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE
spring.datasource.driverClassName=org.h2.Driver
spring.jpa.database-platform=org.hibernate.dialect.H2Dialect
spring.jpa.hibernate.ddl-auto=update
```

### To Switch to External MySQL:
1. Open `src/main/resources/application.properties`.
2. Comment out the H2 lines and uncomment the MySQL section:
```properties
spring.datasource.url=jdbc:mysql://localhost:3306/jobshield?createDatabaseIfNotExist=true&useSSL=false&serverTimezone=UTC
spring.datasource.username=root
spring.datasource.password=your_password
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver
spring.jpa.database-platform=org.hibernate.dialect.MySQLDialect
spring.jpa.hibernate.ddl-auto=update
```
3. Restart the application. Hibernate will automatically create all tables (`users` and `analysis_history`).

---

## 9. Main REST API Endpoints

| HTTP Method | Endpoint | Purpose | Request Body / Parameters | Access |
|---|---|---|---|---|
| `GET` | `/api/ping` | Health check endpoint | None | Public |
| `GET` | `/api/quota` | Checks current session checks remaining | None | Public |
| `POST` | `/api/analyze` | Evaluates job ad risk score & evidence | `{"job_text": "..."}` | 2 Free for Guest; Unlimited for Logged In |
| `POST` | `/api/auth/register` | Registers a new user with BCrypt | `{"username": "...", "password": "..."}` | Public |
| `POST` | `/api/auth/login` | Authenticates user & creates session | `{"username": "...", "password": "..."}` | Public |
| `POST` | `/api/auth/logout` | Invalidates current HTTP session | None | Authenticated |
| `GET` | `/api/auth/me` | Returns current login status | None | Public |
| `GET` | `/api/history` | Returns personal scan history | None | User specific (Empty for guest) |

---

## 10. How Frontend Communicates with Backend

JobShield uses a clean, decoupled architecture:
1. The browser loads static files (`index.html`, `style.css`, `script.js`) served by Spring Boot's embedded Tomcat server.
2. When the user enters job text and clicks **Analyze Advertisement**, JavaScript's native `fetch()` sends an asynchronous HTTP `POST` request to `/api/analyze` with a JSON payload:
   ```json
   { "job_text": "Immediate opening! Pay registration fee of Rs 1000..." }
   ```
3. Spring Boot's `AnalysisController` receives the request, delegates scoring to `RiskAnalysisService`, logs the result if the user is authenticated, and responds with a JSON object:
   ```json
   {
       "score": 30,
       "category": "Needs Verification",
       "categorySlug": "needs-verification",
       "findings": [ ... ],
       "checks_remaining": 1,
       "unlimited": false
   }
   ```
4. JavaScript dynamically renders the risk meter, badges, and verbatim evidence snippets without reloading the page.

---

## 11. Explanation of Important Java Packages (For MCA Viva)

- **`com.jobshield`**: Contains `JobShieldApplication.java`, the main entry point annotated with `@SpringBootApplication`. It bootstraps Spring's IoC container and starts Tomcat.
- **`com.jobshield.controller`**: Handles HTTP web requests and maps URLs to handler methods. Validates inputs, handles HTTP status codes (such as HTTP `429 Too Many Requests` when guest quota is exceeded), and returns JSON data.
- **`com.jobshield.service`**: Holds core business logic.
  - `RiskAnalysisService`: Evaluates the 6 regex rules, extracts surrounding $\pm 40$-character evidence snippets, calculates deduplicated scores, and classifies into risk categories.
  - `UserService`: Manages BCrypt password hashing and user validation.
  - `AnalysisHistoryService`: Saves analysis results to the database and retrieves user-specific history.
- **`com.jobshield.model`**: Entity classes and Data Transfer Objects.
  - `User`: JPA entity mapped to the `users` table.
  - `AnalysisHistory`: JPA entity mapped to the `analysis_history` table (with `@ManyToOne` relationship to `User`).
  - `RiskResult` & `IndicatorMatch`: Clean data holders for scores, categories, and findings.
- **`com.jobshield.repository`**: Spring Data JPA interfaces extending `JpaRepository`. Spring dynamically generates SQL implementations at runtime based on method names (e.g., `findByUserIdOrderByIdDesc`).
- **`com.jobshield.config`**: Contains `SecurityConfig.java`, which configures Spring Security's `SecurityFilterChain`, disables CSRF for REST APIs, permits public static assets, and manages session creation.
