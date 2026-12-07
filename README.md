# Native Android College Management & Student Portal App

Complete Kotlin + XML Android project designed to compile directly into an APK via **GitHub Actions** without local Android Studio setup.

## Quick Setup Guide

1. **Supabase Setup:**
   - Open your Supabase SQL Editor and execute `backend/supabase_schema.sql`.
   - Copy your **Project URL** and **Anon Public Key**.

2. **Google Sheets + Apps Script Result Engine:**
   - Create a Google Sheet with tabs named `<Group>_<Exam>` (e.g., `Science_PreTest_2026`, `BMT_PreTest_2026`).
   - Row 1 columns: `Roll | Name | Group | Session | <Dynamic Subjects...> | Total | GPA_Without_4th | Final_GPA | Status`.
   - Mark optional subjects with `(4th)` or `(Optional)` in the header (e.g., `Higher Math (4th)`).
   - Open **Extensions -> Apps Script**, paste `backend/google_apps_script/Code.gs`, and deploy as a **Web App** (Execute as: *Me*, Who has access: *Anyone*).

3. **Configure App Keys:**
   - Edit `app/src/main/java/com/college/portal/Constants.kt` and replace:
     - `YOUR_SUPABASE_PROJECT_ID`
     - `YOUR_SUPABASE_ANON_KEY`
     - `YOUR_GOOGLE_SCRIPT_DEPLOYMENT_ID`

4. **Build APK on GitHub:**
   - Push this repository to GitHub (`main` or `master` branch).
   - Go to **Actions -> Build Android Debug APK** and download `CollegePortal-Debug-APK`.
