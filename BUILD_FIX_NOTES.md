# Build correction notes (v2.2.1)

## Changes made
- Added Retrofit 2.11.0 and Gson converter dependencies as compatibility dependencies.
- Kept the latest app's existing OkHttp-based Supabase implementation unchanged.
- Confirmed all five session keys referenced by SessionManager exist in Constants.kt: KEY_AUTH_USER_ID, KEY_ACCESS_TOKEN, KEY_REFRESH_TOKEN, KEY_ROLE, KEY_ONBOARDING_DONE.
- Added an empty optional GOOGLE_SCRIPT_URL constant for compatibility with older API interfaces; it is not a valid deployment URL and must be configured only if that legacy interface is used.

## Important source mismatch
The uploaded GitHub Actions log was generated from commit b1a60fca5622af6e6ffb7032879e9878fb7a2670. That build contains old files `app/src/main/java/com/college/portal/network/ApiServices.kt` and `app/src/main/java/com/college/portal/util/DemoDataProvider.kt`. Those files are not present in the latest v2.2.0 ZIP, which uses the newer OkHttp-based `SupabaseRepository.kt` architecture.

When updating GitHub, replace the repository contents with this ZIP (or explicitly delete those two obsolete files). Do not keep the old DemoDataProvider/API architecture mixed with the latest app. The Retrofit dependencies are included for compatibility, but the old DemoDataProvider should be removed because it contains demo content and placeholder Cloudinary URLs.

## Validation
- ZIP integrity checked.
- Resource references checked against resource files.
- The provided log is not a build log for this ZIP; it references a different source tree/commit.
- A fresh Gradle build could not be executed in this environment because Gradle is not installed and external network access is unavailable. Therefore this package is not represented as build-verified.
