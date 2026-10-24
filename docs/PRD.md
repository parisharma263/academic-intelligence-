# University Academic Intelligence Platform
## Product Requirements Document (PRD) & Technical Specification

> **File Location:** `docs/PRD.md`  
> **Institution:** Chitkara University Institute of Engineering and Technology, Department of Computer Science and Engineering  
> **Project Team (Group 22):** Pari (2310992253), Seerat Kaur (2310992285), Tanisha Singhal (2310992463), Vivek Kumar (2310992323)  
> **Supervisor:** Dr. Preeti Saini, Assistant Professor, Department of CSE  
> **Status:** Approved Baseline — Full-Fledged Multi-Page Platform with PostgreSQL & Machine Learning  

---

## 1. Executive Summary and Product Vision

The **University Academic Intelligence Platform** is a production-quality, data-driven academic intelligence and predictive analytics platform engineered to transform higher education record management from a retrospective post-mortem into a forward-looking, proactive guidance system.

Higher education institutions generate massive volumes of student data each semester—semester grade point averages (SGPA), cumulative grade point averages (CGPA), attendance percentages, subject-level marks, backlog statuses, technical certifications, and skill indices. In typical institutional setups, these records remain siloed in disparate spreadsheets and legacy ERP tables. Academic interventions occur too late: students discover placement disqualifications after placement drives conclude, and mentors discover academic distress only after a student has accumulated severe backlogs or dropped out.

The University Academic Intelligence Platform solves these challenges through:
1. **A Secure Java Spring Boot REST Backend:** Enforcing strict JWT-based Role-Based Access Control (RBAC), multi-entity relational persistence backed by **PostgreSQL** (with H2 in-memory test/demo fallback), and robust CSV data ingestion pipelines.
2. **A Python Scikit-Learn Machine Learning Microservice:** Delivering dual predictive engines for **Dropout Risk Classification** and **Placement Probability Estimation**, augmented by **Weak Subject Analytics** and **Attendance-Performance Correlation Mapping**.
3. **A Resilient Fallback Heuristic Engine:** An internal statistical engine in the Java backend ensuring that even if the Python ML microservice is disconnected, the platform continues to generate deterministic, explainable risk calculations without throwing 500 errors.
4. **"The Academic Observatory" Full-Fledged Multi-Page Web Platform:** An editorial, data-dense, fully responsive web application with dedicated portals and sub-pages for **Students**, **Faculty/Mentors**, and **Administrators**, supplemented by automated early-warning alerts, CSV bulk preview/commit workflows, and exportable academic dossiers (PDF/CSV).

---

## 2. Problem Statement and Intended Outcomes

### 2.1 Problem Statement
1. **Siloed Academic Records:** Marks, attendance, backlogs, and professional credentials reside in independent databases or departmental spreadsheets, preventing holistic analysis.
2. **Delayed Intervention (The After-the-Fact Dilemma):** Faculty mentors typically discover student struggle only after end-term results are published, forfeiting the 8-to-12-week window during the semester when remedial intervention could prevent failure.
3. **Placement Readiness Blindspots:** Pre-final and final-year students lack real-time visibility into how their current academic trajectory, backlog record, and technical skill index align with competitive campus placement criteria.
4. **Administrative Spreadsheet Lag:** Deans and heads of departments rely on aggregated semester reports compiled manually weeks after term completion, obscuring macro-level attrition trends and curriculum bottlenecks.

### 2.2 Intended Outcomes
- **Quantitative Early Warning:** Flag students at risk of academic failure or dropout with at least 4–6 weeks of lead time prior to semester examinations.
- **Transparent, Explainable Feedback:** Deliver personalized recommendations grounded in verified metrics (e.g., subject-specific score deltas, attendance thresholds) rather than black-box assumptions.
- **Role-Gated Privacy Preserving Analytics:** Guarantee that students access exclusively their own individual records, faculty access actionable mentoring queues for their assigned academic scope, and administrators evaluate de-identified, aggregated departmental trends.

---

## 3. Target Users and Role-Specific Needs

| Role | Primary Objectives | Critical Pain Points Solved | Permitted Scope |
| :--- | :--- | :--- | :--- |
| **Student** | • View academic trajectory across semesters.<br>• Understand dropout risk and placement readiness with plain-language explanations.<br>• Identify weak subjects and receive actionable study recommendations.<br>• Download personal academic intelligence summaries. | Eliminates anxiety and uncertainty regarding placement eligibility and academic standing; identifies specific subjects pulling down CGPA. | **Self-Profile Only.** Strictly forbidden from querying or viewing any other student's records or raw batch data. |
| **Faculty / Mentor** | • Scan a prioritized early-warning queue of at-risk students.<br>• Filter students by risk tier, low attendance (<75%), and active backlogs.<br>• Access detailed student performance drill-downs.<br>• Record counseling notes and export counseling reports (PDF/CSV). | Eliminates manual hunting through spreadsheets; highlights students needing urgent counseling before exams. | **Assigned Department / Batch.** Can access operational student profiles; cannot alter system security configurations. |
| **Administrator (Dean / HOD)** | • Monitor department-wide and batch-level performance distributions.<br>• Evaluate attendance-to-CGPA correlations across cohorts.<br>• Identify structural subject failure patterns (bottleneck courses).<br>• Ingest batch data via CSV and review audit summaries. | Replaces lagged static reports with dynamic, aggregated intelligence for data-driven curriculum adjustments. | **Institutional Aggregations.** Anonymized/aggregated cohort analytics; student records accessed only for verified administrative auditing. |

---

## 4. Technical Architecture & Database Strategy

```mermaid
flowchart TB
    subgraph ClientLayer ["Client Interface — The Academic Observatory"]
        UI_Home["Public Landing & About"]
        UI_Auth["Auth Portal (Login / Register / Demo Switcher)"]
        UI_Student["Student Portal (Dashboard, Academics, Attendance, Skills, Weak Subjects, Dossier)"]
        UI_Faculty["Faculty Portal (Early Warning Queue, Student Directory, Mentoring Drawer, CSV Export)"]
        UI_Admin["Admin Observatory (Aggregations, Correlation Studio, CSV Bulk Ingestion, Audit)"]
    end

    subgraph BackendLayer ["Spring Boot REST Core (Port 8080)"]
        Security["Spring Security + JJWT Filter"]
        Controllers["REST Controllers (Auth, Student, Academics, Analytics, Ingestion, Reports)"]
        Services["Business Services & Validations"]
        FallbackML["Internal Heuristic Engine (Resilient Fallback)"]
        JPA["Spring Data JPA / Hibernate"]
    end

    subgraph MLLayer ["Python ML Microservice (FastAPI, Port 8000)"]
        FastAPI["FastAPI Inference Server"]
        Models["Scikit-Learn Models (Random Forest, Logistic Regression)"]
        FeatureEngine["Feature Preprocessing & Explainability Engine"]
    end

    subgraph DataLayer ["Data Persistence"]
        Postgres[(PostgreSQL Database)]
        H2[(H2 Embedded Database - Test/Demo Profile)]
    end

    UI_Student -->|REST + Bearer JWT| Security
    UI_Faculty -->|REST + Bearer JWT| Security
    UI_Admin -->|REST + Bearer JWT| Security
    UI_Auth -->|Credentials| Security
    Security --> Controllers
    Controllers --> Services
    Services -->|HTTP POST /predict| FastAPI
    Services -.->|Fallback if Offline| FallbackML
    FastAPI --> Models
    Services --> JPA
    JPA --> Postgres
    JPA -.-> H2
```

### 4.1 Database Configuration (PostgreSQL Primary)
- **Primary Database:** **PostgreSQL 14+**
  - Dependency: `org.postgresql:postgresql`
  - URL format: `jdbc:postgresql://${DB_HOST:localhost}:${DB_PORT:5432}/${DB_NAME:academic_intelligence}`
  - Hibernate Dialect: `org.hibernate.dialect.PostgreSQLDialect`
  - Connection Pool: HikariCP with active leak detection and auto-reconnect
- **Embedded Database (H2 In-Memory Fallback):** Configured under `dev` / `test` profiles to enable instant out-of-the-box evaluation and automated test execution without external setup blockers.
- **Automatic Seed Data (`DataInitializer`):** Auto-provisions realistic Chitkara University sample data (students, marks, attendance, backlogs, certifications, predictions) across all 3 roles for seamless demonstration.

---

## 5. Functional Requirements

### Module 1: Data Ingestion & Student Management
- **FR-01 (Manual Record Management):** Authenticated faculty and administrators can create, view, update, and soft-delete student profiles, semester records, attendance logs, subject marks, backlogs, and certifications.
- **FR-02 (CSV Template Provision):** Platform provides a downloadable CSV sample template with standard headers: `student_id, name, email, department, semester, cgpa, attendance_percentage, backlogs, total_credits, earned_credits`.
- **FR-03 (CSV Validation & Error Feedback):** Validates uploaded CSV files against header schema, data types, numeric ranges (CGPA 0.0–10.0, Attendance 0.0–100.0, Semester 1–12), reporting exact row numbers and errors.
- **FR-04 (CSV Import Preview):** Supports a two-stage ingestion workflow: Stage 1 inspects and previews valid/invalid rows; Stage 2 commits records upon user confirmation.

### Module 2: Machine Learning & Predictive Engines
- **FR-05 (Dropout Risk Prediction):** Evaluates student metrics (CGPA, attendance, backlogs, credit completion ratio, average subject marks) to compute a dropout risk score (0.0 to 1.0) and categorize into `LOW` (< 0.35), `MODERATE` (0.35–0.65), and `HIGH` (> 0.65).
- **FR-06 (Placement Probability Estimation):** Evaluates academic performance, completed credits, active backlogs, and skill certifications to compute an estimated placement probability score (0.0 to 1.0) and readiness status (`READY`, `DEVELOPING`, `AT_RISK`).
- **FR-07 (Explainable Risk Attribution):** Returns top 3 contributing factors with quantitative influence and direction (e.g., "Attendance below 75% threshold (-28% impact)").
- **FR-08 (Prediction Persistence & Historical Audit):** Logs predictions in `prediction_histories` with timestamp, inputs snapshot, and generated recommendations.

### Module 3: Academic Analytics & Recommendations
- **FR-09 (Weak Subject Identification):** Analyzes subject marks to identify subjects with marks < 50%, grades of 'D'/'F', or a >15% drop compared to prerequisite subjects, pairing each with a tailored remedial study recommendation.
- **FR-10 (Attendance-Performance Correlation):** Calculates cohort-level and student-level correlation coefficients between attendance percentages and SGPA, providing scatter plot data points for visualization.
- **FR-11 (Actionable, Evidence-Grounded Recommendations):** Generates rule- and model-driven recommendations addressing the student's primary risk driver.

### Module 4: Role-Based Dashboards & Multi-Page Platform
- **FR-12 (Student Portal):** Dedicated views for Dashboard, Semester Academics, Attendance Tracking, Skills & Certifications, Weak Subjects, and Academic Dossier Export.
- **FR-13 (Faculty Portal):** Dedicated views for Early-Warning Triage Queue, Student Directory, Deep-Dive Student Profile Drawer, and Batch CSV Export.
- **FR-14 (Administrator Observatory):** Dedicated views for Department Aggregations, Attendance Correlation Studio, Bulk CSV Ingestion Hub, and Audit Log.

### Module 5: Reporting & Dossier Export
- **FR-15 (Student Dossier PDF Export):** Generates printable/downloadable high-resolution academic dossiers with Chitkara University branding.
- **FR-16 (Batch Counseling CSV Export):** Exports filtered at-risk student cohorts as CSV files for offline counseling scheduling.

---

## 6. Non-Functional Requirements

- **NFR-01 (Security & Principle of Least Privilege):** All protected endpoints require a valid JWT bearer token. Student users attempting to query other student identifiers receive HTTP 403 Forbidden.
- **NFR-02 (Password Hashing):** Passwords hashed using BCrypt. No plaintext credentials in logs or responses.
- **NFR-03 (Performance):** Dashboard APIs respond in <200ms; ML inference in <400ms.
- **NFR-04 (Resilience & Graceful Degradation):** Internal Java fallback heuristic engine guarantees seamless predictions even if the Python ML service is offline.
- **NFR-05 (Accessibility):** WCAG 2.1 AA compliant color contrast, readable typography, and accessible interactive states.
- **NFR-06 (Multi-Page Navigation):** Clean HTML5 push-state/URL routing supporting distinct bookmarked URLs for every screen.

---

## 7. Complete Screen-by-Screen Specification (Full-Fledged Multi-Page Website)

1. **Public Landing & About Page (`/` and `/about`):** Overview of the Chitkara University Academic Intelligence initiative, problem statement, dual ML engines, and supervisor attribution.
2. **Authentication Portal (`/login` & `/register`):** Secure login with role-detection, registration with automatic student linking, and instant demo account switcher (Student / Faculty / Admin).
3. **Student Observatory (`/student/dashboard`):** Real-time CGPA KPI, semester progression line chart, explainable dropout risk gauge, placement probability metric, and high-priority action alerts.
4. **Student Semester Academics (`/student/academics`):** Semester-wise breakdown of SGPA, total/earned credits, and detailed course marks.
5. **Student Attendance Analytics (`/student/attendance`):** Subject-by-subject attendance meter with visual warning indicators for courses falling below the 75% mandatory threshold.
6. **Student Skills & Certifications (`/student/skills`):** Verified skill portfolio, industry certifications, and placement skill gap analysis.
7. **Student Weak Subjects & Action Plan (`/student/weak-subjects`):** Pinpointed struggling subjects with specific concepts to revisit and tutoring schedules.
8. **Student Academic Dossier (`/student/dossier`):** Printable, high-resolution academic summary dossier ready for advising sessions.
9. **Faculty Early-Warning Queue (`/faculty/queue`):** Triage table of at-risk students with urgency badges, risk tier filters, and attendance thresholds.
10. **Faculty Student Directory (`/faculty/students`):** Complete searchable student roster with department filtering and performance summaries.
11. **Faculty Mentoring Detail View (`/faculty/student/:id`):** Deep-dive profile drawer with historical charts, backlog records, and counseling notes recorder.
12. **Admin Aggregated Analytics (`/admin/analytics`):** Department-wide CGPA averages, attrition risk breakdowns, and pass/fail distributions.
13. **Admin Attendance-Performance Correlation Studio (`/admin/correlations`):** Interactive scatter plot with Pearson correlation coefficient and regression trendline.
14. **Admin CSV Bulk Ingestion Studio (`/admin/ingestion`):** Template downloader, drag-and-drop file uploader, row-level validation preview, and batch commit button.
15. **Admin System & Audit Activity (`/admin/audit`):** Log of generated predictions, system events, and database health metrics.

---

## 8. Implementation Checklist & Verification Gates

- [x] Phase 1: Comprehensive Codebase Audit & Gap Analysis
- [ ] Phase 2.1: Dependencies, PostgreSQL Driver, Configuration & Build Resolution
- [ ] Phase 2.2: User-Student Linkage & Seed Data Auto-Provisioning
- [ ] Phase 2.3: Analytics Services (Weak Subjects, Correlation, Early Warning, Aggregations)
- [ ] Phase 2.4: Python ML Microservice & Resilient Java Heuristic Engine
- [ ] Phase 2.5: Full-Fledged Multi-Page Web Interface ("The Academic Observatory")
- [ ] Phase 2.6: Reporting (PDF Dossier & CSV Cohort Export)
- [ ] Phase 2.7: Verification, Automated Testing & Documentation
