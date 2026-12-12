<<<<<<< HEAD
# AI-Assisted Resume Screening

A resume screening project that processes PDF and DOCX resumes in multiple languages, extracts CGPA automatically and classifies candidates. It began as a Python machine learning prototype and was later extended into a web application.

## Features

- Text extraction from PDF and DOCX resumes
- Language detection and translation to English
- Automated CGPA extraction
- Candidate classification
- Experiment with TF-IDF and Random Forest on a candidate dataset

## Part 1: Python prototype

Location: `legacy-colab-notebook/resumescreening_ml_model_final.py`

### Workflow

**Resume (PDF/DOCX):** extract text → detect language → translate to English → extract CGPA → match if CGPA ≥ 8.0

**Dataset (CSV):** TF-IDF on `Skills` + `CGPA` → SMOTE balancing → Random Forest → accuracy, classification report and confusion matrix

### Tech stack

Python, pandas, NumPy, scikit-learn, imbalanced-learn, langdetect, deep-translator, PyPDF2, python-docx, chardet

### How to run

1. Open [Google Colab](https://colab.research.google.com) and create a notebook.
2. Paste the script into a cell. Its first line installs extra packages.
3. Run the cell and upload a PDF or DOCX resume, or the CSV dataset.

### Limitations

- Resume decisions use the CGPA rule, not the Random Forest model.
- In the 100-row dataset, the label matches `CGPA ≥ 8.0` exactly, so the model only relearns that threshold.
- SMOTE runs before the train/test split, so the reported accuracy is not reliable.

## Part 2: Web application (Resume Intelligence)

The web version replaces the ML model with transparent, rule-based scoring.

- Recruiter sign-in and job openings with configurable requirements
- Scoring on skills, projects, experience, job description match, education, certifications, achievements and soft skills
- Separate mandatory eligibility checks
- Candidate search, comparison, skill gap analysis and analytics

**Tech stack:** React, TypeScript, Vite, Java 21, Spring Boot, Spring Data JPA, Flyway, MySQL, Apache PDFBox, Apache POI

### How to run (Windows PowerShell)

Requires JDK 21, Maven 3.9+, Node 20+ and MySQL 8.

```powershell
# Terminal 1
cd backend
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your-mysql-password"
mvn spring-boot:run

# Terminal 2
cd frontend
npm ci
npm run dev
```

Open http://localhost:5173 and create the administrator account.

Translation in the web version needs a LibreTranslate server. Set `LIBRETRANSLATE_URL` to enable it.

### Status

The scoring and parsing tests pass and the frontend builds. The Spring Boot backend and the full upload-to-result flow still need to be verified.

## Project structure

```
backend/                 Spring Boot API
frontend/                React app
legacy-colab-notebook/   Python prototype and datasets
sample-data/             Sample resume and CSV
```
=======
# HireSphere_13
Created an AI-assisted resume screening prototype with multilingual document processing, automated  CGPA extraction, and candidate classification. Applied language detection and translation to process resumes in different languages, alongside  Python-based machine learning using TF-IDF and Random Forest.
>>>>>>> 2c5acea17628a3f1e89f9d470519e47514689bf4
