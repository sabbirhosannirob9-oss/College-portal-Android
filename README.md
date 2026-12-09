# Fulbariya College Portal — Native Android

**Package:** `com.college.portal`  
**Firebase project:** `collegeapp-87a53`  
**Minimum Android:** 7.0 (API 24)  
**Target / Compile SDK:** 34  
**Language:** Kotlin + XML Views (native Android; no WebView)

## Implemented app modules

- Edge-to-edge three-slide onboarding. It loads the college photos and logo from Android assets; if an image is missing, it uses a gradient fallback.
- Supabase Auth email/password sign-in for Students and Admins. Student accounts are verified through the `get-student-profile` Edge Function; Admins are checked against the active `admins` record and `admin` / `super_admin` role.
- Guest browsing, student registration request flow, and local session persistence.
- Home dashboard, public notices, class routines, published HSC/BM result lookup, QR digital student ID, and PDF marksheet export.
- About College, BNCC, Scouts, gallery, news, and events data views.
- Admin tools for creating student accounts, reviewing registration requests, publishing notices, adding class routine slots, updating principal and department-head details, managing BNCC/Scouts members and gallery entries, publishing news/events, and sending FCM notifications.
- Cloudinary unsigned image/PDF upload using the college preset.
- Firebase Cloud Messaging device registration and notification display.

## Firebase configuration

The supplied Firebase configuration is stored at `app/google-services.json`. Its package name matches `com.college.portal`. Do not replace it with a config for another Android package.

## Supabase configuration

The app uses the existing project URL and publishable key in `app/src/main/java/com/college/portal/Constants.kt`. The publishable key is safe to ship in the Android app; **never add a service-role key, database password, or Firebase service-account JSON to the app**.

The app requires the Edge Functions and RPC contracts documented in `backend/EDGE_FUNCTIONS.md`. The `get-student-profile` function source is included at `supabase/functions/get-student-profile/index.ts`.

### SQL

`backend/complete_database.sql` is the consolidated SQL reference. Its active opening section is a non-destructive migration for the existing project and adds the published-result RPC. The later archived sections are wrapped in a block comment and must not be executed; they preserve the previously generated fresh-database SQL and incompatible demo SQL for history. The fresh-database setup was not verified as the exact SQL executed on the live project.

**Do not reset or drop the existing Supabase database.** Export the current live schema and data before making structural changes. The active result RPC expects the existing `students`, `results`, `result_details`, `subjects`, and `exams` columns described in the SQL reference.

## Cloudinary

The admin screen uploads images and PDFs using:

- Cloud name: `awxusvtg`
- Unsigned preset: `college_unsigned`
- Folder: `fulbariya-college`

The preset must be enabled for unsigned uploads in Cloudinary. The app stores only the returned secure URL in Supabase.

## Onboarding assets

Copy the official files to these exact locations:

```text
app/src/main/assets/logo/logo1.png
app/src/main/assets/onboarding/image1.jpg
app/src/main/assets/onboarding/image2.jpg
app/src/main/assets/onboarding/image3.jpg
```

The uploaded ZIP did not contain the real logo or three onboarding photos, so the app includes fallback artwork rather than fabricated college photos.

## Build

Open the root folder in Android Studio and build the `app` module. Java 17 is required. GitHub Actions builds the debug APK using the repository workflow.

## Important integration notes

- Student login uses the email registered in Supabase Auth. A roll number alone cannot authenticate against Supabase Auth unless a secure roll-to-email resolver is deployed server-side.
- Students must be linked to `students.auth_user_id` and `students.is_active=true`; otherwise access is denied.
- The results screen displays only published HSC/BM results returned by the secure RPC.
- Admin permissions are enforced by Supabase RLS and Edge Functions, not by hiding buttons in the app.
- The repository does not include the real onboarding image assets; add them as listed above.


## Teacher profile cards migration

To enable the swipeable teacher profile carousel and admin CRUD, run `backend/migrations/department_heads.sql` once in the existing Supabase project's SQL Editor. This migration is additive and does not reset or delete existing tables. The app reads active teacher profiles ordered by `sort_order`, and admins can create, edit, and delete profiles from the Admin Dashboard. Photos are selected from the device, uploaded through the configured Cloudinary unsigned preset, and the returned HTTPS URL is stored in Supabase.

Teacher profile fields: full name, designation, department, qualification, subject, phone, email, photo URL, display order, active status.


## College website source details

The app's initial institution settings are seeded from the user-supplied `https://fulbariya-college.pages.dev/` website: institution name, EIIN 111516, college code 5215, establishment year 1972, National University affiliation, Fulbaria/Mymensingh address, office contact details, and the principal name/contact displayed on that site. These are defaults only; the Admin Dashboard can edit the college and principal settings. No individual teacher roster or teacher photo was fabricated.

## Update notes (v2.2.0)

- Added swipeable teacher / department-head profile cards with portrait, designation, department, qualification, subject and contact details.
- Added swipeable BNCC and Rover Scouts member cards.
- Added admin create/edit/delete and display ordering for teacher profiles.
- Added admin load/edit/hide/restore tools for existing gallery, news, events, BNCC, Scouts, department heads, notices, routine headers, quick cards and departments.
- Added admin-loadable/editable college and principal settings; the home screen tagline and About page institution details read these settings.
- Cloudinary uploads now use content-specific folders under `fulbariya-college/`, keep the returned HTTPS URL in Supabase, and accept image/PDF types with a 10 MB cap.
- Run `backend/migrations/department_heads.sql` once before using the new teacher directory. This is an additive migration; do not run legacy archived SQL files against the live database.

Build verification note: this workspace did not have a Gradle executable or Gradle wrapper, so a full Android Gradle build could not be run here. XML files were parsed successfully and Kotlin syntax was checked, but this ZIP must still be built in Android Studio / GitHub Actions before release.


## Version 2.2.6 additions

- Profile includes About, Terms, Privacy, Help, FAQ, Contact, Feedback, Report a Problem, Developer Information and App Version/Updates pages.
- Information pages support English and Bangla and load editable values from the existing `site_settings` table.
- Admin Dashboard includes bilingual content and support/update fields.
- Back from any main tab returns Home; Home requires a second Back press within two seconds to exit.
- The provided college logo is included at `app/src/main/assets/logo/logo1.png` and is used to generate the launcher icon.


## v2.3.0 update

- Apply `database/college_database_setup.sql` in Supabase SQL Editor. It is an additive migration: it does not drop existing tables or user data.
- Do not execute `backend/archive/legacy_demo_schema_DO_NOT_RUN.sql` on the live database.
- Admin dashboard sections are collapsed cards. Open a card to reveal its fields.
- Admin can set the principal announcement image (`principal_message_image_url`), login header image (`login_header_image_url`) and HEX theme colors in the Theme section. The principal announcement contains no separate text and closes only with its X control.
- Image/PDF File Picker uploads use the configured unsigned Cloudinary preset. Manual URL fields accept Cloudinary URLs or publicly shared Google Drive URLs; common Google Drive file share links are converted to direct download URLs for image display. Direct upload into Google Drive itself is not enabled in this build because Google Drive OAuth credentials and consent configuration are not included.
- Student and admin Supabase Auth sign-in still use their registered email plus password. Student profiles are now read directly from `students` using the signed-in Auth user ID and an own-row RLS policy. A roll-only login would require a separate secure identity-resolution/authentication design; the app does not expose student email addresses publicly to simulate roll login.
- Pending registration list uses direct authenticated PostgREST access protected by the existing RLS policies. Approval/rejection remains a privileged server operation because it may create or activate an Auth student account.
- Result lookup uses the new filtered RPC and requires running the SQL migration before the updated app can query class/branch/year filters.
- Build check: XML files were parsed successfully. This environment did not have the Android Gradle toolchain installed, so a full APK build/test is not claimed. Use the included GitHub Actions workflow to build the APK.


## v2.4.0 update notes

The v2.4.0 source integrates the Google Apps Script endpoint configured in `Constants.kt`.
The app requests the exam list from the endpoint root and requests a result with
`exam_sheet` and `roll` query parameters. If the deployed Apps Script URL changes,
update `GOOGLE_SCRIPT_URL` and redeploy the matching `backend/google_apps_script/Code.gs`.

Teacher and department-head content is managed through the existing `department_heads`
table. The obsolete `backend/migrations/teacher_profiles.sql` migration has been removed.
Notice writes use the existing `notices` columns and do not send `target_group`.

The registration form reads available class, group, academic-year and department
options from existing Supabase tables when public read policies allow it; safe local
choices remain available if those reads fail.

Before publishing, run the GitHub Actions Android build and test on an Android 10
device. A crash-free guarantee cannot be made without device testing and crash logs.

## v2.4.4 Smart Campus UI polish
- Reworked the built-in palette to a restrained navy / blue campus identity.
- Added a persistent Light / Dark appearance switch inside the Profile screen. The choice is stored locally on the device.
- Added night resource colors so layouts using the shared palette adapt in dark mode.
- Bottom navigation now uses the requested icon-only presentation.
- Onboarding image loader accepts PNG first and JPG as a fallback (`onboarding/image1.png` etc.).
- Removed remote admin-controlled theme color overrides from Login and Main screens; the admin can still manage the login header image. The app's visual theme is user-controlled.

### Asset filenames
- College logo: `app/src/main/assets/logo/logo1.png`
- Onboarding slides: `app/src/main/assets/onboarding/image1.png`, `image2.png`, `image3.png` (or `.jpg`)
- Add the dashboard hero/campus image to the existing home content/media manager; the uploaded reference is a UI concept sheet, not a campus photograph.

### Important verification note
This source update is not represented as a fully completed 12-screen redesign or a verified APK build. The ZIP preserves the existing v2.4.3 implementation and adds the UI/theme corrections listed above. A Gradle build could not be run in the editing environment because Gradle/Android SDK tooling is not installed. Review the remaining screens and test against the connected Supabase project before production release. Do not run legacy SQL under `backend/archive/` and do not reset the live database.
