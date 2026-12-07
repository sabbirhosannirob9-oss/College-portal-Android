# Supabase Edge Function contracts used by the Android app

The Android APK contains only the Supabase publishable key. The service-role key and Firebase service-account JSON must remain in Supabase Edge Function secrets; never put either secret in the APK or GitHub repository.

## Functions the app calls

| Function | Method | Auth | Request body |
|---|---|---|---|
| `get-student-profile` | POST | Supabase user JWT | `{}` |
| `submit-student-registration` | POST | Supabase user JWT | `full_name, roll, class_name, academic_year, session, branch`; optional `phone, department, group_name` |
| `get-student-registrations` | POST | Admin JWT | `{ "status":"pending", "limit":100, "offset":0 }` |
| `review-student-registration` | POST | Admin JWT | `{ "request_id":123, "decision":"approve", "admin_note":"" }` |
| `create-student-account` | POST | Admin JWT | `name, email, password, roll, class_name, year, session, branch`; optional `department, group_name, trade_subject` |
| `manage-student-account` | POST | Admin JWT | `{ "student_id":"12", "action":"suspend" }`; actions: `suspend`, `reactivate`, `reset_password` (reset also requires `new_password` 8–128 chars) |
| `register-device` | POST | Student JWT | `{ "fcm_token":"FCM_TOKEN", "platform":"android" }` |
| `send-push` | POST | Active super-admin JWT | `{ "title":"...", "body":"...", "notification_type":"general", "target_type":"all" }`; for one student use `target_type:"student"` and positive `target_id` |

`get-student-profile` returns `{success:true,status:"active",profile:{id,name,roll,class_name,year,session,branch,group_name,trade_subject,department,is_active,created_at}}`. It returns 404 for `not_registered` and 403 for `suspended`.

## Deploy the included profile function

From the repository root, with Supabase CLI linked to the existing project:

```bash
supabase functions deploy get-student-profile
supabase functions deploy manage-student-account
```

Required Supabase function secrets: `SUPABASE_URL`, `SUPABASE_ANON_KEY`, `SUPABASE_SERVICE_ROLE_KEY`. The function source uses service role only server-side.

## Other backend requirements

- `send-push`, `register-device`, `submit-student-registration`, `get-student-registrations`, `review-student-registration`, and `create-student-account` must already be deployed and match the contracts above. The repository includes source for `get-student-profile` and `manage-student-account`.
- `device_tokens` must contain `fcm_token`, `platform`, `auth_user_id`, `student_id`, `is_active`, and timestamps; the `register-device` function handles the upsert.
- The public result lookup RPC `get_published_student_result(text,text)` is included in the active section of `backend/complete_database.sql`. It exposes only published HSC/BM results.
- Notices, routines, gallery, BNCC, Scouts, department heads, site settings, news, and calendar events are accessed through the existing public/admin RLS policies and table shapes preserved in the historical schema reference.
