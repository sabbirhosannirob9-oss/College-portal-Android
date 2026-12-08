package com.college.portal.ui

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.*
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.content.res.ColorStateList
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.result.contract.ActivityResultContracts
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.college.portal.data.CloudinaryUploader
import androidx.lifecycle.lifecycleScope
import com.college.portal.data.SupabaseRepository
import com.college.portal.util.SessionManager
import kotlinx.coroutines.launch
import org.json.JSONObject

class AdminDashboardActivity : AppCompatActivity() {
    private lateinit var sessions: SessionManager
    private lateinit var root: LinearLayout
    private lateinit var status: TextView
    private val input = mutableMapOf<String, EditText>()
    private var uploadTarget: String = "notice_attachment"
    private var managedContentTable: String = "gallery"
    private var memberTable: String = "bncc_members"
    private var activeSection: LinearLayout? = null
    private var expandedSection: LinearLayout? = null
    private var adminButtonColor: Int = 0xFF173B62.toInt()
    private var adminButtonTextColor: Int = Color.WHITE
    private var adminCardColor: Int = Color.WHITE
    private val filePicker = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            status.text = "Uploading to Cloudinary…"
            lifecycleScope.launch {
                try {
                    val folder = when {
                        uploadTarget.startsWith("teacher_") -> "teachers"
                        uploadTarget.startsWith("principal_") -> "principal"
                        uploadTarget.startsWith("login_") -> "login-appearance"
                        uploadTarget.startsWith("head_") -> "department-heads"
                        uploadTarget.startsWith("member_") -> if (memberTable == "scouts_members") "scouts" else "bncc"
                        uploadTarget.startsWith("gallery_") -> "gallery"
                        uploadTarget.startsWith("notice_") -> "notices"
                        uploadTarget.startsWith("managed_content_") -> when (managedContentTable) {
                            "bncc_members" -> "bncc"
                            "scouts_members" -> "scouts"
                            "department_heads" -> "department-heads"
                            "news" -> "news"
                            "calendar_events" -> "events"
                            else -> "gallery"
                        }
                        else -> "general"
                    }
                    val url = withContext(Dispatchers.IO) { CloudinaryUploader.upload(this@AdminDashboardActivity, uri, folder) }
                    input[uploadTarget]?.setText(url)
                    status.text = "Upload complete: $url"
                } catch (e: Exception) { status.text = e.message ?: "Upload failed" }
            }
        }
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sessions = SessionManager(this)
        if (sessions.role() !in listOf("admin", "super_admin") || sessions.accessToken().isBlank()) { goLogin(); return }
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(18), dp(16), dp(16))
            setBackgroundColor(0xFFF4F6FA.toInt())
            clipChildren = false
            clipToPadding = false
        }
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
            setPadding(0, 0, 0, dp(12))
            overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            clipChildren = false
            clipToPadding = false
            setPadding(0, 0, 0, dp(18))
        }
        scroll.addView(content, ViewGroup.LayoutParams(-1, -2))
        content.addView(TextView(this).apply {
            text = "College Administration"; textSize = 23f; setTextColor(0xFF17243A.toInt()); setTypeface(null, 1)
            includeFontPadding = true; maxLines = 2; setLineSpacing(dp(2).toFloat(), 1f)
        })
        content.addView(TextView(this).apply {
            text = "${sessions.getStudent().fullName.ifBlank { intent.getStringExtra("ADMIN_NAME") ?: "Administrator" }} • ${sessions.role()}"
            textSize = 13f; setTextColor(0xFF607087.toInt()); setPadding(0, dp(6), 0, dp(16))
            includeFontPadding = true; maxLines = 3; setLineSpacing(dp(2).toFloat(), 1f)
        })
        status = TextView(this).apply {
            textSize = 13f; setTextColor(0xFF315B48.toInt()); setPadding(dp(12), dp(10), dp(12), dp(10))
            setBackgroundColor(0xFFE5F3EC.toInt()); includeFontPadding = true
            maxLines = 6; setLineSpacing(dp(2).toFloat(), 1f); isSingleLine = false
        }
        content.addView(status)

        section(content, "Create Student Account")
        field(content, "email", "Student email")
        field(content, "password", "Initial password (min 6)", true)
        field(content, "full_name", "Student full name")
        field(content, "roll", "College roll")
        field(content, "class_name", "Class name (11 / 12)")
        field(content, "year", "Academic year")
        field(content, "session", "Session")
        field(content, "branch", "Branch (HSC / BM)")
        field(content, "group_name", "Group / Trade")
        field(content, "department", "Department")
        action(content, "Create Student Account") { createStudent() }

        section(content, "Student Registration Requests")
        action(content, "Load Pending Requests") { loadRequests() }

        section(content, "Manage Student Account")
        field(content, "manage_student_id", "Student database ID")
        field(content, "manage_password", "New password (8–128 characters)", true)
        action(content, "Suspend Student") { manageStudent("suspend") }
        action(content, "Reactivate Student") { manageStudent("reactivate") }
        action(content, "Reset Student Password") { manageStudent("reset_password") }

        section(content, "Official Notice")
        field(content, "notice_title", "Notice title")
        field(content, "notice_category", "Notice subject / category (Academic / Exam / Admission / General)")
        field(content, "notice_target", "Audience (ALL / HSC / BM / HSC 1st Year / HSC 2nd Year)")
        field(content, "notice_body", "Notice details", false, true)
        field(content, "notice_attachment", "Attachment URL (optional — Cloudinary / Google Drive)")
        action(content, "Copy Attachment URL") { copyUrl("notice_attachment") }
        action(content, "Upload Notice Image / PDF") { chooseUpload("notice_attachment", "*/*") }
        action(content, "Publish Notice") { publishNotice() }
        field(content, "notice_id", "Notice ID (for delete)")
        action(content, "Delete Notice") { deleteNotice() }

        section(content, "Result Publication")
        field(content, "result_id", "Result database ID")
        action(content, "Publish Result") { publishResult(true) }
        action(content, "Unpublish Result") { publishResult(false) }

        section(content, "Principal Information")
        field(content, "principal_name", "Principal name")
        field(content, "principal_designation", "Principal designation")
        field(content, "principal_phone", "Principal phone")
        field(content, "principal_email", "Principal email")
        field(content, "principal_photo_url", "Principal photo URL")
        action(content, "Upload Principal Photo") { chooseUpload("principal_photo_url", "image/*") }
        action(content, "Save Principal Information") { savePrincipal() }

        section(content, "Department Head")
        field(content, "head_id", "Existing Department Head ID (leave blank to add)")
        field(content, "head_department", "Department name")
        field(content, "head_name", "Department Head name")
        field(content, "head_designation", "Designation")
        field(content, "head_image_url", "Photo URL")
        action(content, "Upload Department Head Photo") { chooseUpload("head_image_url", "image/*") }
        field(content, "head_phone", "Phone")
        field(content, "head_email", "Email")
        action(content, "Save Department Head") { saveDepartmentHead() }

        section(content, "Teacher Profiles — Swipe Cards")
        field(content, "teacher_id", "Teacher ID (blank = new teacher)")
        field(content, "teacher_name", "Teacher full name")
        field(content, "teacher_designation", "Designation")
        field(content, "teacher_department", "Department")
        field(content, "teacher_qualification", "Educational qualification")
        field(content, "teacher_subject", "Teaching subject")
        field(content, "teacher_phone", "Phone")
        field(content, "teacher_email", "Email")
        field(content, "teacher_image", "Photo URL (Cloudinary / Google Drive)")
        action(content, "Copy Teacher Photo URL") { copyUrl("teacher_image") }
        action(content, "Choose & Upload Teacher Photo") { chooseUpload("teacher_image", "image/*") }
        field(content, "teacher_order", "Display order (0, 1, 2…)")
        action(content, "Save / Update Teacher") { saveTeacher() }
        action(content, "Load Teachers to Edit / Delete") { loadTeachers() }
        action(content, "Delete Selected Teacher") { deleteTeacher() }

        section(content, "College App Content & Contact Settings")
        field(content, "college_name", "College name")
        field(content, "college_tagline", "Home tagline / short description")
        field(content, "college_address", "College address")
        field(content, "college_phone", "College office phone")
        field(content, "college_email", "College email")
        field(content, "college_eiin", "EIIN")
        field(content, "college_code", "College / NU code")
        field(content, "college_established", "Established year")
        field(content, "college_about", "About college text", false, true)
        action(content, "Load Current College Content") { loadSiteSettings() }
        action(content, "Save College Content Settings") { saveCollegeSettings() }

        section(content, "Principal's Image Message")
        field(content, "principal_message_image_url", "Message image URL (image contains all text)")
        action(content, "Copy Principal Message URL") { copyUrl("principal_message_image_url") }
        action(content, "Upload Principal Message Image") { chooseUpload("principal_message_image_url", "image/*") }
        action(content, "Publish / Update Principal Message") { savePrincipalMessage(true) }
        action(content, "Hide Principal Message") { savePrincipalMessage(false) }

        section(content, "Login Appearance & App Theme")
        field(content, "login_header_image_url", "Login top campus image URL")
        action(content, "Copy Login Header URL") { copyUrl("login_header_image_url") }
        action(content, "Upload Login Header Image") { chooseUpload("login_header_image_url", "image/*") }
        field(content, "theme_primary", "Primary color HEX (e.g. #173B62)")
        field(content, "theme_button", "Button color HEX (e.g. #E65100)")
        field(content, "theme_button_text", "Button text color HEX (e.g. #FFFFFF)")
        field(content, "theme_background", "App background color HEX (e.g. #F5F7FA)")
        field(content, "theme_card", "Card color HEX (e.g. #FFFFFF)")
        action(content, "Load Theme & Login Appearance") { loadSiteSettings() }
        action(content, "Save Theme & Login Appearance") { saveVisualSettings() }

        section(content, "App Information Center — Bengali & English")
        field(content, "terms_en", "Terms & Conditions — English", false, true)
        field(content, "terms_bn", "ব্যবহারের শর্তাবলি — বাংলা", false, true)
        field(content, "privacy_en", "Privacy Policy — English", false, true)
        field(content, "privacy_bn", "গোপনীয়তা নীতি — বাংলা", false, true)
        field(content, "about_en", "About College — English", false, true)
        field(content, "about_bn", "কলেজ পরিচিতি — বাংলা", false, true)
        field(content, "help_en", "Help & Support — English", false, true)
        field(content, "help_bn", "সহায়তা — বাংলা", false, true)
        field(content, "faq_en", "FAQ — English", false, true)
        field(content, "faq_bn", "সাধারণ জিজ্ঞাসা — বাংলা", false, true)
        field(content, "support_phone", "Support phone number")
        field(content, "support_email", "Support email")
        field(content, "feedback_email", "Feedback email")
        field(content, "latest_version", "Latest app version (e.g. 2.2.6)")
        field(content, "update_url", "Update download URL")
        action(content, "Load Information & Support Content") { loadSiteSettings() }
        action(content, "Save Information & Support Content") { saveInformationContent() }

        section(content, "BNCC / Scouts Members")
        val memberType = Spinner(this).apply {
            adapter = ArrayAdapter(this@AdminDashboardActivity, android.R.layout.simple_spinner_dropdown_item, listOf("bncc_members", "scouts_members"))
            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                    memberTable = parent?.getItemAtPosition(position)?.toString() ?: "bncc_members"
                }
                override fun onNothingSelected(parent: AdapterView<*>?) { }
            }
        }
        activeSection?.addView(memberType)
        field(content, "member_name", "Member name")
        field(content, "member_designation", "Designation")
        field(content, "member_batch", "Batch")
        field(content, "member_image", "Image URL")
        action(content, "Upload Member Photo") { chooseUpload("member_image", "image/*") }
        action(content, "Add Member") { addMember(memberType.selectedItem.toString()) }

        section(content, "Edit / Hide Existing App Content")
        val managedType = Spinner(this).apply {
            adapter = ArrayAdapter(this@AdminDashboardActivity, android.R.layout.simple_spinner_dropdown_item,
                listOf("gallery", "news", "calendar_events", "bncc_members", "scouts_members", "department_heads", "notices", "class_routines_v2", "quick_cards", "departments"))
            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                    managedContentTable = parent?.getItemAtPosition(position)?.toString() ?: "gallery"
                }
                override fun onNothingSelected(parent: AdapterView<*>?) { }
            }
        }
        activeSection?.addView(managedType)
        field(content, "managed_content_id", "Record ID (filled when selected)")
        field(content, "managed_content_title", "Name / title")
        field(content, "managed_content_description", "Description / designation / summary", false, true)
        field(content, "managed_content_category", "Category / department / batch")
        field(content, "managed_content_image", "Image URL")
        action(content, "Upload / Replace Image or PDF") { chooseUpload("managed_content_image", "*/*") }
        action(content, "Copy Selected File URL") { copyUrl("managed_content_image") }
        field(content, "managed_content_date", "Event date (YYYY-MM-DD, if applicable)")
        action(content, "Load Existing Records") { loadManagedContent() }
        action(content, "Save Changes to Selected Record") { saveManagedContent() }
        action(content, "Hide Selected Record from App") { hideManagedContent() }
        action(content, "Restore Selected Record") { restoreManagedContent() }
        action(content, "Delete Selected Record Permanently") { deleteManagedContent() }

        section(content, "Campus Gallery")
        field(content, "gallery_title", "Photo title")
        field(content, "gallery_description", "Description")
        field(content, "gallery_category", "Category")
        field(content, "gallery_image", "Image URL (Cloudinary / Google Drive)")
        action(content, "Copy Gallery Image URL") { copyUrl("gallery_image") }
        action(content, "Upload Gallery Image") { chooseUpload("gallery_image", "image/*") }
        action(content, "Add Gallery Photo") { addGallery() }

        section(content, "News & Events")
        field(content, "content_title", "News / Event title")
        field(content, "content_description", "Description / details", false, true)
        field(content, "content_category", "Category")
        field(content, "content_date", "Date (YYYY-MM-DD)")
        val contentType = Spinner(this).apply { adapter = ArrayAdapter(this@AdminDashboardActivity, android.R.layout.simple_spinner_dropdown_item, listOf("news", "calendar_events")) }
        activeSection?.addView(contentType)
        action(content, "Publish News / Event") { addNewsOrEvent(contentType.selectedItem.toString()) }

        section(content, "Class Routine")
        field(content, "routine_class", "Class name (11 / 12)")
        field(content, "routine_group", "Group name (Science / Humanities / Business / BM-General)")
        field(content, "routine_day", "Day (Sunday / Monday …)")
        field(content, "routine_time", "Time slot")
        field(content, "routine_subject", "Subject")
        field(content, "routine_teacher", "Teacher")
        field(content, "routine_room", "Room")
        action(content, "Add Routine Slot") { addRoutine() }

        section(content, "Push Notification")
        field(content, "push_title", "Notification title")
        field(content, "push_body", "Notification message", false, true)
        field(content, "push_target_id", "Student database ID (only when target=student)")
        val target = Spinner(this).apply { adapter = ArrayAdapter(this@AdminDashboardActivity, android.R.layout.simple_spinner_dropdown_item, listOf("all", "student")) }
        activeSection?.addView(target)
        action(content, "Send Notification") { sendNotification(target.selectedItem.toString()) }

        val logout = Button(this).apply { text = "Sign Out"; isAllCaps = false }
        content.addView(logout); logout.setOnClickListener {
            lifecycleScope.launch {
                try { SupabaseRepository.signOut(sessions.accessToken()) } catch (_: Exception) { }
                sessions.clearSession(); goLogin()
            }
        }
        root.addView(scroll, LinearLayout.LayoutParams(-1, -1)); setContentView(root)
        PrincipalMessageDialog.loadAndShow(this)
        lifecycleScope.launch {
            try {
                val settings = SupabaseRepository.getSiteSettings(sessions.accessToken())
                val bg = settings["theme_background"].orEmpty()
                if (bg.matches(Regex("^#([A-Fa-f0-9]{6}|[A-Fa-f0-9]{8})$"))) root.setBackgroundColor(Color.parseColor(bg))
                val buttonColor = settings["theme_button"].orEmpty().ifBlank { settings["theme_primary"].orEmpty() }
                if (buttonColor.matches(Regex("^#([A-Fa-f0-9]{6}|[A-Fa-f0-9]{8})$"))) adminButtonColor = Color.parseColor(buttonColor)
                val buttonText = settings["theme_button_text"].orEmpty()
                if (buttonText.matches(Regex("^#([A-Fa-f0-9]{6}|[A-Fa-f0-9]{8})$"))) adminButtonTextColor = Color.parseColor(buttonText)
                val cardColor = settings["theme_card"].orEmpty()
                if (cardColor.matches(Regex("^#([A-Fa-f0-9]{6}|[A-Fa-f0-9]{8})$"))) adminCardColor = Color.parseColor(cardColor)
                applyAdminTheme(root)
                val refreshed = SupabaseRepository.refreshSession(sessions.refreshToken())
                sessions.updateTokens(refreshed.accessToken, refreshed.refreshToken)
            } catch (e: Exception) { status.text = "Session refresh failed. Please sign in again." }
        }
    }

    private fun applyAdminTheme(view: View) {
        if (view is Button) {
            view.backgroundTintList = ColorStateList.valueOf(adminButtonColor)
            view.setTextColor(adminButtonTextColor)
        }
        if (view is com.google.android.material.card.MaterialCardView) view.setCardBackgroundColor(adminCardColor)
        if (view is ViewGroup) for (i in 0 until view.childCount) applyAdminTheme(view.getChildAt(i))
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()

    private fun section(parent: LinearLayout, title: String) {
        val card = com.google.android.material.card.MaterialCardView(this).apply {
            radius = dp(14).toFloat(); cardElevation = dp(2).toFloat()
            setCardBackgroundColor(adminCardColor); strokeWidth = dp(1); strokeColor = 0xFFE3E8EF.toInt()
            useCompatPadding = true
        }
        val wrapper = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val header = TextView(this).apply {
            text = "▸  $title"; textSize = 15f; setTextColor(0xFF173B62.toInt()); setTypeface(null, 1)
            setPadding(dp(14), dp(16), dp(14), dp(16)); includeFontPadding = true
            maxLines = 3; isSingleLine = false
        }
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; visibility = View.GONE
            setPadding(dp(12), dp(4), dp(12), dp(14)); clipChildren = false; clipToPadding = false
        }
        wrapper.addView(header, LinearLayout.LayoutParams(-1, -2))
        wrapper.addView(body, LinearLayout.LayoutParams(-1, -2))
        card.addView(wrapper)
        val lp = LinearLayout.LayoutParams(-1, -2); lp.bottomMargin = dp(10)
        parent.addView(card, lp)
        header.setOnClickListener {
            if (expandedSection === body) {
                body.visibility = View.GONE; header.text = "▸  $title"; expandedSection = null
            } else {
                expandedSection?.visibility = View.GONE
                activeSection?.let { /* previous body remains collapsed */ }
                expandedSection = body; body.visibility = View.VISIBLE
                header.text = "▾  $title"
            }
        }
        activeSection = body
    }

    private fun sectionTarget(parent: LinearLayout): LinearLayout = activeSection ?: parent

    private fun field(parent: LinearLayout, key: String, hint: String, password: Boolean = false, multi: Boolean = false) {
        val e = EditText(this).apply {
            this.hint = hint
            inputType = if (password) 129 else if (multi) textMultiLineType() else 1
            if (multi) { minLines = 3; maxLines = 6; gravity = android.view.Gravity.TOP or android.view.Gravity.START }
            else { minLines = 1; maxLines = 3; isSingleLine = false }
            includeFontPadding = true; setPadding(dp(12), dp(10), dp(12), dp(10))
            setLineSpacing(dp(2).toFloat(), 1f); background = GradientDrawable().apply {
                setColor(0xFFF8FAFC.toInt()); cornerRadius = dp(9).toFloat(); setStroke(dp(1), 0xFFD7DEE8.toInt())
            }
        }
        val lp = LinearLayout.LayoutParams(-1, if (multi) dp(112) else dp(58))
        lp.bottomMargin = dp(9); sectionTarget(parent).addView(e, lp); input[key] = e
    }
    private fun textMultiLineType() = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
    private fun action(parent: LinearLayout, label: String, work: () -> Unit) {
        val b = Button(this).apply {
            text = label; isAllCaps = false; setTextColor(adminButtonTextColor); backgroundTintList = ColorStateList.valueOf(adminButtonColor)
            minHeight = dp(48); minimumHeight = dp(48); minLines = 1; maxLines = 3
            isSingleLine = false; gravity = android.view.Gravity.CENTER
            includeFontPadding = true; setPadding(dp(12), dp(8), dp(12), dp(8))
            setLineSpacing(dp(2).toFloat(), 1f)
        }
        val lp = LinearLayout.LayoutParams(-1, -2); lp.bottomMargin = dp(7)
        sectionTarget(parent).addView(b, lp); b.setOnClickListener { work() }
    }
    private fun value(key: String) = input[key]?.text?.toString()?.trim().orEmpty()
    private fun runTask(block: suspend () -> String, success: String) {
        status.text = "Processing…"
        lifecycleScope.launch {
            try { val result = block(); status.text = if (result.isBlank() || result == "[]") success else "$success\n$result"; Toast.makeText(this@AdminDashboardActivity, success, Toast.LENGTH_LONG).show() }
            catch (e: Exception) { status.text = e.message ?: "Request failed"; Toast.makeText(this@AdminDashboardActivity, status.text, Toast.LENGTH_LONG).show() }
        }
    }
    private fun copyUrl(key: String) {
        val url = value(key)
        if (url.isBlank()) { status.text = "আগে URL দিন অথবা File Picker দিয়ে Upload করুন।"; return }
        val clipboard = getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager
        clipboard.setPrimaryClip(android.content.ClipData.newPlainText("File URL", url))
        status.text = "URL copied to clipboard."
    }

    private fun chooseUpload(target: String, mime: String) { uploadTarget = target; filePicker.launch(mime) }
    private fun savePrincipal() {
        if (value("principal_name").isBlank()) { status.text = "Principal name দিন।"; return }
        runTask({
            SupabaseRepository.setSiteSetting(sessions.accessToken(), "principal_name", value("principal_name"), "College principal name")
            SupabaseRepository.setSiteSetting(sessions.accessToken(), "principal_designation", value("principal_designation"), "College principal designation")
            SupabaseRepository.setSiteSetting(sessions.accessToken(), "principal_phone", value("principal_phone"), "College principal phone")
            SupabaseRepository.setSiteSetting(sessions.accessToken(), "principal_email", value("principal_email"), "College principal email")
            SupabaseRepository.setSiteSetting(sessions.accessToken(), "principal_photo_url", value("principal_photo_url"), "College principal photo URL")
            "saved"
        }, "Principal information saved")
    }
    private fun savePrincipalMessage(publish: Boolean) {
        val url = value("principal_message_image_url")
        if (publish && !url.startsWith("https://")) { status.text = "একটি বৈধ HTTPS image URL দিন অথবা ছবি Upload করুন।"; return }
        runTask({
            SupabaseRepository.setSiteSetting(sessions.accessToken(), "principal_message_image_url", if (publish) url else "", "Image-only principal announcement")
            SupabaseRepository.setSiteSetting(sessions.accessToken(), "principal_message_active", publish.toString(), "Show principal image announcement")
            "saved"
        }, if (publish) "Principal message published" else "Principal message hidden")
    }

    private fun saveVisualSettings() {
        val keys = listOf("login_header_image_url", "theme_primary", "theme_button", "theme_button_text", "theme_background", "theme_card")
        val hexKeys = setOf("theme_primary", "theme_button", "theme_button_text", "theme_background", "theme_card")
        val bad = hexKeys.firstOrNull { key -> value(key).isNotBlank() && !value(key).matches(Regex("^#([A-Fa-f0-9]{6}|[A-Fa-f0-9]{8})$")) }
        if (bad != null) { status.text = "$bad-এ সঠিক HEX color দিন, যেমন #173B62"; return }
        runTask({
            keys.forEach { key -> SupabaseRepository.setSiteSetting(sessions.accessToken(), key, value(key), "Admin controlled app appearance") }
            adminButtonColor = try { Color.parseColor(value("theme_button").ifBlank { value("theme_primary") }) } catch (_: Exception) { 0xFF173B62.toInt() }
            "saved"
        }, "Theme and login appearance saved. Reopen the app to see all changes.")
    }

    private fun saveDepartmentHead() {
        if (value("head_department").isBlank() || value("head_name").isBlank()) { status.text = "Department ও Head name দিন।"; return }
        val data = JSONObject().put("department_name", value("head_department")).put("head_name", value("head_name"))
            .put("designation", value("head_designation")).put("image_url", value("head_image_url"))
            .put("phone", value("head_phone")).put("email", value("head_email")).put("is_active", true)
        val id = value("head_id").toLongOrNull()
        runTask({ SupabaseRepository.saveDepartmentHead(sessions.accessToken(), id, data) }, "Department head saved")
    }
    private fun addMember(table: String) {
        if (value("member_name").isBlank()) { status.text = "Member name দিন।"; return }
        val data = JSONObject().put("name", value("member_name")).put("designation", value("member_designation"))
            .put("batch", value("member_batch")).put("image_url", value("member_image")).put("is_active", true)
        runTask({ SupabaseRepository.insertManagedRow(sessions.accessToken(), table, data) }, "Member added")
    }
    private fun addGallery() {
        if (value("gallery_image").isBlank()) { status.text = "Gallery image upload বা URL দিন।"; return }
        val data = JSONObject().put("title", value("gallery_title")).put("description", value("gallery_description"))
            .put("category", value("gallery_category")).put("image_url", value("gallery_image")).put("is_active", true)
        runTask({ SupabaseRepository.insertManagedRow(sessions.accessToken(), "gallery", data) }, "Gallery photo added")
    }
    private fun addNewsOrEvent(table: String) {
        if (value("content_title").isBlank()) { status.text = "Title দিন।"; return }
        val data = if (table == "news") JSONObject().put("title", value("content_title")).put("summary", value("content_description"))
            .put("content", value("content_description")).put("category", value("content_category")).put("is_published", true).put("is_active", true)
        else JSONObject().put("title", value("content_title")).put("description", value("content_description"))
            .put("category", value("content_category")).put("event_date", value("content_date")).put("is_active", true)
        runTask({ SupabaseRepository.insertManagedRow(sessions.accessToken(), table, data) }, if (table == "news") "News published" else "Event created")
    }

    private fun loadManagedContent() {
        status.text = "Loading ${managedContentTable}…"
        lifecycleScope.launch {
            try {
                val rows = SupabaseRepository.getTableRows(managedContentTable, sessions.accessToken())
                if (rows.length() == 0) { status.text = "No records found in $managedContentTable."; return@launch }
                val labels = (0 until rows.length()).map { i ->
                    val r = rows.getJSONObject(i)
                    val title = listOf("title", "name", "head_name", "department_name").firstNotNullOfOrNull { k -> r.optString(k).takeIf { it.isNotBlank() && it != "null" } }.orEmpty()
                    "#${r.optString("id")} • ${title.ifBlank { "Untitled" }}"
                }.toTypedArray()
                AlertDialog.Builder(this@AdminDashboardActivity).setTitle("Select $managedContentTable record")
                    .setItems(labels) { _, index ->
                        val r = rows.getJSONObject(index)
                        input["managed_content_id"]?.setText(r.optString("id"))
                        val title = listOf("title", "name", "head_name", "department_name").firstNotNullOfOrNull { k -> r.optString(k).takeIf { it.isNotBlank() && it != "null" } }.orEmpty()
                        val desc = listOf("description", "summary", "subtitle", "designation", "content", "body", "details").firstNotNullOfOrNull { k -> r.optString(k).takeIf { it.isNotBlank() && it != "null" } }.orEmpty()
                        val category = listOf("category", "batch", "department_name", "group_name").firstNotNullOfOrNull { k -> r.optString(k).takeIf { it.isNotBlank() && it != "null" } }.orEmpty()
                        val image = listOf("image_url", "photo_url", "attachment_url", "file_url").firstNotNullOfOrNull { k -> r.optString(k).takeIf { it.isNotBlank() && it != "null" } }.orEmpty()
                        input["managed_content_title"]?.setText(title)
                        input["managed_content_description"]?.setText(desc)
                        input["managed_content_category"]?.setText(category)
                        input["managed_content_image"]?.setText(image)
                        input["managed_content_date"]?.setText(r.optString("event_date").takeUnless { it == "null" }.orEmpty())
                        status.text = "Loaded record #${r.optString("id")}. Edit and save, or hide it."
                    }.setNegativeButton("Close", null).show()
                status.text = "${rows.length()} records loaded from $managedContentTable."
            } catch (e: Exception) { status.text = e.message ?: "Could not load content" }
        }
    }

    private fun saveManagedContent() {
        val id = value("managed_content_id").toLongOrNull()
        if (id == null || id <= 0) { status.text = "Load and select a record first."; return }
        val title = value("managed_content_title")
        val desc = value("managed_content_description")
        val category = value("managed_content_category")
        val image = value("managed_content_image")
        val payload = when (managedContentTable) {
            "bncc_members", "scouts_members" -> JSONObject().put("name", title).put("designation", desc)
                .put("batch", category).put("image_url", image)
            "department_heads" -> JSONObject().put("head_name", title).put("designation", desc)
                .put("department_name", category).put("image_url", image)
            "gallery" -> JSONObject().put("title", title).put("description", desc)
                .put("category", category).put("image_url", image)
            "news" -> JSONObject().put("title", title).put("summary", desc).put("content", desc).put("category", category)
            "calendar_events" -> JSONObject().put("title", title).put("description", desc)
                .put("category", category).put("event_date", value("managed_content_date").takeIf { it.isNotBlank() } ?: JSONObject.NULL)
            "notices" -> JSONObject().put("title", title).put("details", desc).put("category", category)
                .put("file_url", if (image.lowercase().contains(".pdf")) image else "")
                .put("image_url", if (image.isNotBlank() && !image.lowercase().contains(".pdf")) image else "")
            "class_routines_v2" -> JSONObject().put("title", title).put("class_name", title.substringBefore(" •").removeSuffix(" Routine"))
                .put("group_name", category)
            "quick_cards" -> JSONObject().put("title", title).put("subtitle", desc).put("image_url", image)
            "departments" -> JSONObject().put("name", title).put("description", desc).put("image_url", image)
            else -> JSONObject()
        }
        runTask({ SupabaseRepository.updateManagedRow(sessions.accessToken(), managedContentTable, id, payload) }, "Content updated")
    }

    private fun deleteManagedContent() {
        val id = value("managed_content_id").toLongOrNull()
        if (id == null || id <= 0) { status.text = "Load and select a record first."; return }
        AlertDialog.Builder(this).setTitle("Delete selected content?")
            .setMessage("Record #$id will be permanently deleted from $managedContentTable.")
            .setPositiveButton("Delete") { _, _ -> runTask({ SupabaseRepository.deleteManagedRow(sessions.accessToken(), managedContentTable, id) }, "Selected content deleted") }
            .setNegativeButton("Cancel", null).show()
    }

    private fun hideManagedContent() {
        val id = value("managed_content_id").toLongOrNull()
        if (id == null || id <= 0) { status.text = "Load and select a record first."; return }
        AlertDialog.Builder(this).setTitle("Hide this content?")
            .setMessage("Record #$id will no longer appear in public app content. It will remain in the database.")
            .setPositiveButton("Hide") { _, _ ->
                runTask({ SupabaseRepository.updateManagedRow(sessions.accessToken(), managedContentTable, id, JSONObject().put("is_active", false)) }, "Content hidden")
            }.setNegativeButton("Cancel", null).show()
    }

    private fun restoreManagedContent() {
        val id = value("managed_content_id").toLongOrNull()
        if (id == null || id <= 0) { status.text = "Load and select a record first."; return }
        runTask({ SupabaseRepository.updateManagedRow(sessions.accessToken(), managedContentTable, id, JSONObject().put("is_active", true)) }, "Content restored")
    }

    private fun saveTeacher() {
        if (value("teacher_name").isBlank()) { status.text = "Teacher name দিন।"; return }
        val data = JSONObject().put("full_name", value("teacher_name"))
            .put("designation", value("teacher_designation")).put("department", value("teacher_department"))
            .put("qualification", value("teacher_qualification")).put("subject", value("teacher_subject"))
            .put("phone", value("teacher_phone")).put("email", value("teacher_email"))
            .put("image_url", value("teacher_image")).put("sort_order", value("teacher_order").toIntOrNull() ?: 0)
            .put("is_active", true)
        val id = value("teacher_id").toLongOrNull()
        runTask({
            if (id != null && id > 0) SupabaseRepository.updateManagedRow(sessions.accessToken(), "teacher_profiles", id, data)
            else SupabaseRepository.insertManagedRow(sessions.accessToken(), "teacher_profiles", data)
        }, if (id != null) "Teacher profile updated" else "Teacher profile created")
    }

    private fun loadTeachers() {
        status.text = "Loading teacher profiles…"
        lifecycleScope.launch {
            try {
                val rows = SupabaseRepository.getTableRows("teacher_profiles", sessions.accessToken())
                if (rows.length() == 0) { status.text = "No teacher profiles found. Add the first teacher above."; return@launch }
                val labels = (0 until rows.length()).map { i ->
                    val r = rows.getJSONObject(i)
                    "#${r.optString("id")} • ${r.optString("full_name")} — ${r.optString("department")}"
                }.toTypedArray()
                AlertDialog.Builder(this@AdminDashboardActivity).setTitle("Select a teacher to edit")
                    .setItems(labels) { _, index ->
                        val r = rows.getJSONObject(index)
                        input["teacher_id"]?.setText(r.optString("id"))
                        input["teacher_name"]?.setText(r.optString("full_name"))
                        input["teacher_designation"]?.setText(r.optString("designation"))
                        input["teacher_department"]?.setText(r.optString("department"))
                        input["teacher_qualification"]?.setText(r.optString("qualification"))
                        input["teacher_subject"]?.setText(r.optString("subject"))
                        input["teacher_phone"]?.setText(r.optString("phone"))
                        input["teacher_email"]?.setText(r.optString("email"))
                        input["teacher_image"]?.setText(r.optString("image_url"))
                        input["teacher_order"]?.setText(r.optString("sort_order"))
                        status.text = "Loaded ${r.optString("full_name")}. Edit fields, then Save / Update."
                    }.setNegativeButton("Close", null).show()
                status.text = "${rows.length()} teacher profiles loaded."
            } catch (e: Exception) { status.text = e.message ?: "Could not load teachers" }
        }
    }

    private fun deleteTeacher() {
        val id = value("teacher_id").toLongOrNull()
        if (id == null || id <= 0) { status.text = "Load a teacher first or enter a valid Teacher ID."; return }
        AlertDialog.Builder(this).setTitle("Delete teacher profile?")
            .setMessage("Teacher #$id will be removed from the app's teacher list.")
            .setPositiveButton("Delete") { _, _ -> runTask({ SupabaseRepository.deleteManagedRow(sessions.accessToken(), "teacher_profiles", id) }, "Teacher profile deleted") }
            .setNegativeButton("Cancel", null).show()
    }

    private fun loadSiteSettings() {
        status.text = "Loading current college settings…"
        lifecycleScope.launch {
            try {
                val rows = SupabaseRepository.getTableRows("site_settings", sessions.accessToken())
                val values = (0 until rows.length()).mapNotNull { i ->
                    val r = rows.optJSONObject(i) ?: return@mapNotNull null
                    r.optString("key").takeIf { it.isNotBlank() }?.let { it to r.optString("value").takeUnless { v -> v == "null" }.orEmpty() }
                }.toMap()
                val keys = listOf(
                    "principal_name", "principal_designation", "principal_phone", "principal_email", "principal_photo_url",
                    "principal_message_image_url", "login_header_image_url", "theme_primary", "theme_button", "theme_button_text", "theme_background", "theme_card",
                    "college_name", "college_tagline", "college_address", "college_phone", "college_email",
                    "college_eiin", "college_code", "college_established", "college_about",
                    "terms_en", "terms_bn", "privacy_en", "privacy_bn", "about_en", "about_bn",
                    "help_en", "help_bn", "faq_en", "faq_bn", "support_phone", "support_email",
                    "feedback_email", "latest_version", "update_url"
                )
                keys.forEach { key -> input[key]?.setText(values[key].orEmpty()) }
                adminButtonColor = try { Color.parseColor(values["theme_button"].orEmpty().ifBlank { values["theme_primary"].orEmpty() }) } catch (_: Exception) { 0xFF173B62.toInt() }
                status.text = "Current college and principal settings loaded."
            } catch (e: Exception) { status.text = e.message ?: "Could not load settings" }
        }
    }

    private fun saveCollegeSettings() {
        val values = listOf(
            "college_name" to "college_name", "college_tagline" to "college_tagline", "college_address" to "college_address",
            "college_phone" to "college_phone", "college_email" to "college_email",
            "college_eiin" to "college_eiin", "college_code" to "college_code",
            "college_established" to "college_established", "college_about" to "college_about"
        )
        runTask({
            values.forEach { (key, inputKey) -> SupabaseRepository.setSiteSetting(sessions.accessToken(), key, value(inputKey), "College app content") }
            "saved"
        }, "College content settings saved")
    }

    private fun saveInformationContent() {
        val keys = listOf(
            "terms_en", "terms_bn", "privacy_en", "privacy_bn", "about_en", "about_bn",
            "help_en", "help_bn", "faq_en", "faq_bn", "support_phone", "support_email",
            "feedback_email", "latest_version", "update_url"
        )
        runTask({
            keys.forEach { key ->
                SupabaseRepository.setSiteSetting(sessions.accessToken(), key, value(key), "Bilingual app information and support content")
            }
            "saved"
        }, "App information and support content saved")
    }

    private fun createStudent() {
        val required = listOf("email", "password", "full_name", "roll", "class_name", "year", "session", "branch")
        if (required.any { value(it).isBlank() } || value("password").length < 6) { status.text = "সব প্রয়োজনীয় Student তথ্য পূরণ করুন।"; return }
        val data = JSONObject().apply {
            put("email", value("email")); put("password", value("password")); put("name", value("full_name")); put("roll", value("roll"))
            put("class_name", value("class_name")); put("year", value("year")); put("session", value("session")); put("branch", value("branch"))
            put("group_name", value("group_name")); put("department", value("department"))
        }
        runTask({ SupabaseRepository.createStudent(sessions.accessToken(), data) }, "Student account created")
    }
    private fun manageStudent(action: String) {
        val id = value("manage_student_id")
        if (id.toLongOrNull()?.let { it > 0L } != true) { status.text = "সঠিক Student database ID দিন।"; return }
        val password = value("manage_password")
        if (action == "reset_password" && password.length !in 8..128) { status.text = "নতুন পাসওয়ার্ড ৮–১২৮ অক্ষরের হতে হবে।"; return }
        runTask({ SupabaseRepository.manageStudentAccount(sessions.accessToken(), id, action, password.takeIf { action == "reset_password" }) }, "Student account $action request completed")
    }
    private fun deleteNotice() {
        val id = value("notice_id").toLongOrNull()
        if (id == null || id <= 0L) { status.text = "সঠিক Notice ID দিন।"; return }
        AlertDialog.Builder(this).setTitle("Delete notice?").setMessage("Notice #$id স্থায়ীভাবে মুছে যাবে।")
            .setPositiveButton("Delete") { _, _ -> runTask({ SupabaseRepository.deleteNotice(sessions.accessToken(), id) }, "Notice deleted") }
            .setNegativeButton("Cancel", null).show()
    }
    private fun publishResult(publish: Boolean) {
        val id = value("result_id").toLongOrNull()
        if (id == null || id <= 0L) { status.text = "সঠিক Result database ID দিন।"; return }
        val action = if (publish) "প্রকাশ" else "অপ্রকাশ"
        AlertDialog.Builder(this).setTitle("Result $action করবেন?")
            .setPositiveButton("Confirm") { _, _ -> runTask({ SupabaseRepository.publishResult(sessions.accessToken(), id, publish, sessions.userId()) }, "Result $action সম্পন্ন হয়েছে") }
            .setNegativeButton("Cancel", null).show()
    }

    private fun loadRequests() {
        status.text = "Loading requests…"
        lifecycleScope.launch {
            try {
                val arr = SupabaseRepository.registrations(sessions.accessToken())
                if (arr.length() == 0) { status.text = "কোনো Pending Registration নেই।"; return@launch }
                val labels = (0 until arr.length()).map { i -> val x = arr.getJSONObject(i); "${x.optString("full_name")} • Roll ${x.optString("roll")} • ${x.optString("email")}" }.toTypedArray()
                AlertDialog.Builder(this@AdminDashboardActivity).setTitle("Pending Requests (${arr.length()})").setItems(labels) { _, index ->
                    val item = arr.getJSONObject(index); val id = item.optLong("id")
                    AlertDialog.Builder(this@AdminDashboardActivity).setTitle(item.optString("full_name"))
                        .setMessage("Roll: ${item.optString("roll")}\nClass: ${item.optString("class_name")}\nSession: ${item.optString("session")}\nEmail: ${item.optString("email")}")
                        .setPositiveButton("Approve") { _, _ -> review(id, "approve") }
                        .setNegativeButton("Reject") { _, _ -> review(id, "reject") }.setNeutralButton("Close", null).show()
                }.setNegativeButton("Close", null).show()
                status.text = "${arr.length()}টি Pending Request পাওয়া গেছে।"
            } catch (e: Exception) { status.text = e.message ?: "Could not load requests" }
        }
    }
    private fun review(id: Long, decision: String) = runTask({ SupabaseRepository.reviewRegistration(sessions.accessToken(), id, decision, "") }, "Registration $decision")
    private fun publishNotice() {
        if (value("notice_title").isBlank() || value("notice_body").isBlank()) { status.text = "Notice title ও details দিন।"; return }
        val url = value("notice_attachment")
        val data = JSONObject().apply { put("title", value("notice_title")); put("category", value("notice_category").ifBlank { "General" }); put("body", value("notice_body")); put("target_group", value("notice_target").ifBlank { "ALL" }); if (url.isNotBlank()) { put("attachment_url", url); put("attachment_type", if (url.lowercase().contains(".pdf")) "PDF" else "IMAGE") } }
        runTask({ SupabaseRepository.createNotice(sessions.accessToken(), data) }, "Notice publish request completed")
    }
    private fun addRoutine() {
        if (listOf("routine_class", "routine_group", "routine_day", "routine_time", "routine_subject").any { value(it).isBlank() }) { status.text = "Routine-এর প্রয়োজনীয় তথ্য পূরণ করুন।"; return }
        val data = JSONObject().put("class_name", value("routine_class")).put("group_name", value("routine_group"))
            .put("day_of_week", value("routine_day")).put("period_number", 1).put("time_slot", value("routine_time"))
            .put("subject_name", value("routine_subject")).put("teacher_name", value("routine_teacher")).put("room_number", value("routine_room"))
        runTask({ SupabaseRepository.addRoutine(sessions.accessToken(), data) }, "Routine slot saved")
    }
    private fun sendNotification(target: String) {
        if (value("push_title").isBlank() || value("push_body").isBlank()) { status.text = "Notification title ও message দিন।"; return }
        val targetId: Long? = if (target == "student") value("push_target_id").toLongOrNull() else null
        if (target == "student" && (targetId == null || targetId <= 0L)) { status.text = "Student target-এর জন্য database student ID দিন।"; return }
        runTask({ SupabaseRepository.sendPush(sessions.accessToken(), value("push_title"), value("push_body"), target, targetId) }, "Notification request sent")
    }
    private fun goLogin() { startActivity(Intent(this, LoginActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)); finish() }
}
