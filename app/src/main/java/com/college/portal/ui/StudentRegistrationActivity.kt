package com.college.portal.ui

import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.college.portal.data.AuthSession
import com.college.portal.data.SupabaseRepository
import com.college.portal.util.SessionManager
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.launch
import org.json.JSONObject

class StudentRegistrationActivity : AppCompatActivity() {
    private val fields = linkedMapOf<String, EditText>()
    private lateinit var progress: ProgressBar
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(24, 30, 24, 24); setBackgroundColor(0xFFF5F6FA.toInt()) }
        root.addView(TextView(this).apply { text = "Student Registration"; textSize = 25f; setTextColor(0xFF17243A.toInt()); setTypeface(null, 1) })
        root.addView(TextView(this).apply { text = "তথ্য দিয়ে আবেদন জমা দিন। কলেজ কর্তৃপক্ষ অনুমোদন করলে Student Account সক্রিয় হবে।"; textSize = 14f; setTextColor(0xFF657187.toInt()); setPadding(0, 8, 0, 18) })
        val scroll = ScrollView(this); val form = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }; scroll.addView(form)
        addField(form, "full_name", "পূর্ণ নাম", "textPersonName")
        addField(form, "email", "ইমেইল", "textEmailAddress")
        addField(form, "phone", "মোবাইল নম্বর", "phone")
        addField(form, "roll", "কলেজ রোল", "number")
        addField(form, "password", "পাসওয়ার্ড (কমপক্ষে ৬ অক্ষর)", "textPassword")
        addField(form, "class_name", "শ্রেণি (HSC 1st Year / HSC 2nd Year)", "text")
        addField(form, "department", "বিভাগ", "text")
        addField(form, "academic_year", "শিক্ষাবর্ষ (যেমন: 2026)", "text")
        addField(form, "session", "সেশন (যেমন: 2025-2026)", "text")
        addField(form, "branch", "শাখা (HSC / BM)", "text")
        addField(form, "group_name", "গ্রুপ / ট্রেড (Science / Humanities / Business Studies / BMT)", "text")
        val submit = Button(this).apply { text = "Submit Registration"; isAllCaps = false; setTextColor(-1); setBackgroundColor(0xFF173B62.toInt()) }
        progress = ProgressBar(this).apply { visibility = android.view.View.GONE }
        form.addView(submit, ViewGroup.LayoutParams.MATCH_PARENT, 52)
        form.addView(progress)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        submit.setOnClickListener { submit.isEnabled = false; submitRegistration(submit) }
    }
    private fun addField(parent: LinearLayout, key: String, hint: String, type: String) {
        val e = EditText(this).apply { this.hint = hint; inputType = when(type) { "textEmailAddress" -> 33; "phone" -> 3; "number" -> 2; "textPassword" -> 129; "textPersonName" -> 97; else -> 1 }; setSingleLine(true); setPadding(14, 12, 14, 12); setBackgroundColor(-1) }
        val lp = LinearLayout.LayoutParams(-1, 54); lp.bottomMargin = 9; parent.addView(e, lp); fields[key] = e
    }
    private fun submitRegistration(button: Button) {
        val data = fields.mapValues { it.value.text.toString().trim() }
        val required = listOf("full_name", "email", "phone", "roll", "password", "class_name", "academic_year", "session", "branch", "group_name")
        val missing = required.firstOrNull { data[it].isNullOrBlank() }
        if (missing != null || (data["password"]?.length ?: 0) < 6) { Toast.makeText(this, "সব প্রয়োজনীয় তথ্য সঠিকভাবে পূরণ করুন", Toast.LENGTH_LONG).show(); button.isEnabled = true; return }
        progress.visibility = android.view.View.VISIBLE
        lifecycleScope.launch {
            try {
                val auth = SupabaseRepository.signUp(data["email"]!!, data["password"]!!, data["full_name"]!!)
                val payload = JSONObject().apply {
                    put("full_name", data["full_name"]); put("phone", data["phone"]); put("roll", data["roll"])
                    put("class_name", data["class_name"]); put("department", data["department"])
                    put("academic_year", data["academic_year"]); put("session", data["session"])
                    put("branch", data["branch"]); put("group_name", data["group_name"])
                }
                val sessionStore = SessionManager(this@StudentRegistrationActivity)
                sessionStore.savePendingRegistration(data["email"]!!, payload.toString())
                if (auth == null) {
                    Toast.makeText(this@StudentRegistrationActivity, "অ্যাকাউন্ট তৈরি হয়েছে। ইমেইল যাচাই করে Student Login করুন; Login-এর পর Registration স্বয়ংক্রিয়ভাবে জমা হবে।", Toast.LENGTH_LONG).show()
                } else {
                    SupabaseRepository.submitRegistration(auth, payload)
                    sessionStore.clearPendingRegistration()
                    Toast.makeText(this@StudentRegistrationActivity, "আবেদন জমা হয়েছে। অনুমোদনের পর Student Login ব্যবহার করুন।", Toast.LENGTH_LONG).show()
                }
                finish()
            } catch (e: Exception) { Toast.makeText(this@StudentRegistrationActivity, e.message ?: "Registration failed", Toast.LENGTH_LONG).show(); button.isEnabled = true }
            finally { progress.visibility = android.view.View.GONE }
        }
    }
}
