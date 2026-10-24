# University Academic Intelligence Platform

[![Build Status](https://img.shields.io/badge/Build-125%2F125%20Tests%20Passing-success?style=for-the-badge&logo=apachemaven)](pom.xml)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1.1-brightgreen?style=for-the-badge&logo=springboot)](pom.xml)
[![Python ML](https://img.shields.io/badge/Python%20ML-Scikit--Learn%20%7C%20Random%20Forest-blue?style=for-the-badge&logo=scikitlearn)](ml-service/)
[![Database](https://img.shields.io/badge/Database-PostgreSQL%20%7C%20H2%20Fallback-336791?style=for-the-badge&logo=postgresql)](src/main/resources/application.properties)
[![Design System](https://img.shields.io/badge/Design%20System-The%20Academic%20Observatory-0F172A?style=for-the-badge)](src/main/resources/static/css/academic-observatory.css)

> **Department of Computer Science and Engineering**  
> **Chitkara University Institute of Engineering and Technology**  
> **Project Group 22:** Pari Sharma (`2310992253`), Seerat Kaur (`2310992285`), Tanisha Singhal (`2310992463`), Vivek Kumar (`2310992323`)  
> **Project Supervisor:** Dr. Preeti Saini  

---

## 🏛️ Executive Summary & Product Vision

The **University Academic Intelligence Platform** is an enterprise-grade, predictive academic intelligence system that bridges the gap between fragmented institutional records and timely pedagogical intervention. 

By unifying student course marks, semester credit progress, continuous attendance telemetry, backlog tracking, and extracurricular skill certifications, the platform delivers dual machine learning predictions (Dropout Risk and Placement Readiness) accompanied by explainable root-cause factors. It empowers students with self-correcting pathways, faculty mentors with an early-warning triage queue, and administrators with university-wide macro analytics, account provisioning, and bulk CSV ingestion workflows.

---

## 🚀 Key Functional Modules

| Module | Purpose & Core Capabilities | Primary Stakeholders |
| :--- | :--- | :--- |
| **1. Dual ML Prediction Engine** | Random Forest classifiers delivering real-time **Dropout Risk** ($ROC-AUC = 0.952$) and **Placement Likelihood** ($ROC-AUC = 0.916$) with explainable SHAP-style diagnostic factor lists. Automatic resilient fallback to statistical heuristics if microservice is offline. | Students, Faculty, Admin |
| **2. Weak-Subject Diagnostic Matrix** | Multi-criteria identification of struggling subjects (Marks $< 50\%$, Attendance $< 75\%$, or Active Backlog) paired with actionable remediation prompts. | Students, Faculty Mentors |
| **3. Attendance-Performance Correlation** | Real-time computation of Pearson correlation coefficient ($r$) accompanied by an interactive SVG scatter studio mapping attendance vs. CGPA across departments. | Department Deans, Academic Admins |
| **4. Faculty Early-Warning Queue** | Institutional triage table prioritized by predictive risk level (`CRITICAL`, `MODERATE`, `LOW`) with dynamic threshold filters, quick-drill slide-out drawer, and persistent mentor counseling notes. | Faculty Mentors, HoDs |
| **5. Bulk CSV Ingestion Hub** | Two-phase upload pipeline with pre-commit schema and boundary validation, row-by-row error diagnosis, and atomic database transaction commits. | Academic Administrators |
| **6. Account Provisioning Studio** | Administrator-exclusive user creation engine where the single Master Administrator creates new Student and Faculty accounts with baseline academic profiles. | Master Administrator |
| **7. Academic Progress Dossier** | Clean, formatted printable student dossier featuring radar charts, credit distribution breakdown, and ML advisory summary optimized for parent-teacher conferences. | Students, Faculty Mentors |

---

## 📂 Where & How Student Data Can Be Added

The platform provides three official entry points for adding and managing student academic records:

1. **Admin Account Provisioning Studio (`admin.html` -> Tab 4: "Account Provisioning Studio"):**
   - The Institutional Administrator creates new Student or Faculty accounts individually.
   - For students, entering their Roll Number, Name, Email, Department, Active Semester, and CGPA automatically provisions their `User` credentials, their `Student` profile, and baseline foundational academic records.

2. **Bulk CSV Ingestion Hub (`admin.html` -> Tab 3: "CSV Bulk Data Ingestion Hub"):**
   - The Administrator can ingest hundreds of student records in one click.
   - Click **"Download Official CSV Template"** to get the standard schema (`student_id`, `name`, `email`, `department`, `semester`, `cgpa`, `attendance_percentage`, `backlogs`).
   - Drag and drop the filled CSV to preview row-by-row validation before committing directly to the database.

3. **Enterprise REST APIs:**
   - `POST /api/students` (Add/Register Student profile)
   - `POST /api/academics/{studentId}` (Add Semester SGPA and Credits)
   - `POST /api/academics/{studentId}/subject-marks` (Add Course Marks and Grades)
   - `POST /api/attendance/{studentId}` (Record Attendance percentages)
   - `POST /api/backlogs/{studentId}` (Log active academic backlogs)
   - `POST /api/skills/{studentId}` (Register technical certifications)

---

## 🏗️ System Architecture

```
                                  +------------------------------------------------------+
                                  |            "The Academic Observatory" UI             |
                                  |   index.html | login.html | student.html | etc.      |
                                  +---------------------------+--------------------------+
                                                              |  HTTPS / REST + JWT
                                                              v
+--------------------------------------------------------------------------------------------------------------------+
|                                         Spring Boot 4 Application (Port 8085)                                     |
|                                                                                                                    |
|   +-----------------------+     +-----------------------+     +------------------------+     +------------------+  |
|   |  Security & JWT Auth  |     |   Analytics Service   |     |    Ingestion Service   |     | Prediction Engine|  |
|   |  Role-Based (RBAC)    |     |   - Weak Subjects     |     |    - CSV Validator     |     | - Feature Builder|  |
|   |  Student/Faculty/Admin|     |   - Correlation (r)   |     |    - 2-Phase Preview   |     | - Fallback Model |  |
|   +-----------------------+     +-----------------------+     +------------------------+     +--------+---------+  |
+---------------------------------------------+---------------------------------------------------------|------------+
                                              | JPA / Hibernate                                         | HTTP POST
                                              v                                                         v
                 +--------------------------------------------+                     +---------------------------------------+
                 |              Database Layer                |                     |   Python 3.12 ML Microservice (8000)   |
                 |  - Primary: PostgreSQL (Production)       |                     |   - Scikit-Learn Random Forest        |
                 |  - Standalone: H2 In-Memory (Active Demo)  |                     |   - Models: dropout & placement       |
                 +--------------------------------------------+                     +---------------------------------------+
```

---

## ⚡ Quick Start & Setup Instructions

### Prerequisites
- **Java Development Kit (JDK):** 17 or 21+ (`java -version`)
- **Apache Maven:** 3.8+ (`mvn -v`)
- **Python:** 3.10+ with `pip` (`python --version`)
- **PostgreSQL:** (Optional, required only for production database profile)

---

### Step 1: Start the Python Machine Learning Microservice

The predictive engine uses Scikit-Learn models pre-trained on standardized academic datasets (`ml-service/models/`).

```bash
# Navigate to the ML microservice directory
cd ml-service

# Install dependencies
pip install -r requirements.txt

# Start the microservice (runs on port 8000)
python app.py
```
*Healthcheck verification:* Visit `http://localhost:8000/health` (Returns `{"status": "UP", "models_loaded": true}`).

---

### Step 2: Build & Start the Spring Boot Backend

The backend is configured to run on **Port 8085** (avoiding any potential local port collisions).

#### Option A: Standalone Demo Mode (Zero-Config In-Memory Database)
Pre-populates realistic Chitkara University sample data (Seerat Kaur, Pari Sharma, Vivek Kumar, Tanisha Singhal, faculty mentors, and department cohorts).

```bash
# Run all 125 unit and integration tests and build the fat JAR
mvn clean package

# Launch application with the standalone H2 profile
java -Dspring.profiles.active=h2 -jar target/academic-intelligence-0.0.1-SNAPSHOT.jar
```

#### Option B: Production Mode with PostgreSQL
1. Ensure PostgreSQL is running on your machine:
   ```sql
   CREATE DATABASE academic_intelligence;
   ```
2. Check or edit credentials in `src/main/resources/application.properties`:
   ```properties
   spring.datasource.url=jdbc:postgresql://localhost:5432/academic_intelligence
   spring.datasource.username=postgres
   spring.datasource.password=postgres
   ```
3. Run the application:
   ```bash
   mvn spring-boot:run
   ```

---

## 🌐 Demonstration & Demo Credentials

Once the backend is running, open your web browser and navigate to:  
👉 **`http://localhost:8085/index.html`**

The login portal at `http://localhost:8085/login.html` features **Show/Hide Password Eye Toggle** and **1-Click Demo Buttons**:

| Persona | Username | Password | Role | Demonstrates |
| :--- | :--- | :--- | :--- | :--- |
| **Seerat Kaur** | `2310992285` | `student123` | `STUDENT` | High Academic Standing (CGPA: 8.65, Attendance: 88.5%, 0 Backlogs, 94% Placement Chance) |
| **Vivek Kumar** | `2310992323` | `student123` | `STUDENT` | Academic At-Risk Case (CGPA: 6.15, Attendance: 66.5%, 2 Backlogs, 78% Dropout Risk) |
| **Dr. Preeti Saini**| `faculty_preeti` | `faculty123`| `FACULTY` | Faculty Early-Warning Queue, Risk Filtering, Counseling Notes Drawer |
| **Administrator** | `admin` | `admin123` | `ADMIN` | Account Provisioning Studio, Institutional Overview, Correlation Studio, CSV Hub |

---

## 🔬 Predictive Machine Learning Performance

The models were evaluated against test splits of academic trajectories with the following performance metrics:

| Predictive Task | Model Architecture | Accuracy | ROC-AUC | Key Predictive Drivers |
| :--- | :--- | :---: | :---: | :--- |
| **Dropout Risk** | `RandomForestClassifier` (100 estimators) | **92.9%** | **0.952** | Attendance %, Cumulative GPA, Active Backlog Count |
| **Placement Probability**| `RandomForestClassifier` (100 estimators) | **87.1%** | **0.916** | CGPA, Core Subject Mastery %, Technical Certifications |

*Note: In the event that the Python service is offline, the Spring Boot backend seamlessly falls back to an internal mathematical heuristic prediction engine without interrupting the user experience.*

---

## 📡 Core API Reference

All protected endpoints require an `Authorization: Bearer <JWT>` header obtained via `POST /api/auth/login`.

| Method | Endpoint | Access Role | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/auth/login` | Public | Authenticates user; returns JWT token, role, and profile details |
| `GET` | `/api/students/{identifier}` | Student/Faculty/Admin | Fetches student profile by Roll Number or ID |
| `GET` | `/api/predictions/{studentId}/advisory` | Student/Faculty/Admin | Fetches ML dropout risk, placement chance, and contributing factors |
| `GET` | `/api/analytics/weak-subjects/{studentId}`| Student/Faculty/Admin | Lists subjects triggering academic warning thresholds |
| `GET` | `/api/analytics/early-warning-queue` | Faculty/Admin | Returns student cohort sorted by predictive risk priority |
| `GET` | `/api/analytics/correlation` | Faculty/Admin | Computes Pearson correlation $r$ between attendance and CGPA |
| `GET` | `/api/analytics/overview` | Admin | Delivers university-level aggregated performance metrics |
| `POST` | `/api/admin/accounts` | Admin Only | Provisions new Student and Faculty accounts with baseline academic data |
| `GET` | `/api/admin/accounts` | Admin Only | Returns directory of all registered system accounts |
| `GET` | `/api/ingestion/template` | Admin | Downloads official CSV bulk import template |
| `POST` | `/api/ingestion/preview` | Admin | Validates uploaded CSV without mutating database; returns errors |
| `POST` | `/api/ingestion/commit` | Admin | Atomically commits validated CSV batch into the database |

---

## 🧪 Automated Test Suite

The test suite validates controller endpoints, JWT authentication filters, service layer business logic, and security constraints:

```bash
mvn test
```

```
[INFO] Results:
[INFO] 
[INFO] Tests run: 125, Failures: 0, Errors: 0, Skipped: 0
[INFO] ------------------------------------------------------------------------
[INFO] BUILD SUCCESS
[INFO] ------------------------------------------------------------------------
```

---

## 📄 License & Academic Attribution
Developed as part of the **Industry Oriented Research Project (IROP)**, Chitkara University.  
All rights reserved © 2026 Project Group 22.
