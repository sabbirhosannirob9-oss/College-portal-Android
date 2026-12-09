Fulbariya College Portal — Smart Campus Upgrade (based on uploaded v2.4.3 ResultsFragment Fix2)

এই আপডেটে যোগ/পরিবর্তন:
1. Campus Directory native screen: Teachers / BNCC / Scouts tab, search, photo, designation, department, contact details. Data sources: department_heads, bncc_members, scouts_members.
2. Admin Student Directory: students table থেকে search করে নাম, roll, ID, class, group, session ও year দেখা।
3. Admin Quick Access: Student Directory, Batch Delete & Danger Zone, Admin Notice & Help Center shortcut.
4. Batch Danger Zone: exact session/class preview, দুই ধাপ confirmation, DELETE text confirmation এবং secure Edge Function call.
5. delete-student-batch Edge Function source included. এটি deploy না করলে batch deletion সফল হবে না।
6. Main campus header palette Navy/Blue করা হয়েছে। Admin remote site_settings থেকে app theme colors আর প্রয়োগ করে না; user device-এর Light/Dark preference-ই থিম নিয়ন্ত্রণ করে।
7. Home-এ Campus Directory shortcut যুক্ত হয়েছে।

Backend deployment:
- supabase/functions/delete-student-batch/index.ts
- supabase functions deploy delete-student-batch
- backend/edge-functions/DELETE_STUDENT_BATCH_SETUP.md পড়ুন।

গুরুত্বপূর্ণ:
- SQL schema live project-এর সঙ্গে মিলিয়ে নিন। Function ধরে নেয় admins(auth_user_id, role, is_active) এবং students(id, auth_user_id, session, class_name, roll) আছে।
- Danger Zone চালানোর আগে backup আবশ্যক।
- APK/Gradle build এই পরিবেশে Android SDK/Gradle না থাকায় যাচাই করা যায়নি।
- Existing login, notices, schedules, results, PDF, QR, FCM, media uploader এবং existing admin content management source files অক্ষত রাখা হয়েছে।
