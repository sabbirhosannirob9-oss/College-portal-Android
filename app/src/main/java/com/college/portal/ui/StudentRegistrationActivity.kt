package com.college.portal.ui

import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.college.portal.data.SupabaseRepository
import com.college.portal.util.SessionManager
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.launch
import org.json.JSONObject

class StudentRegistrationActivity : AppCompatActivity() {
    private val fields = linkedMapOf<String, TextInputEditText>()
    private val selectors = linkedMapOf<String, Spinner>()
    private lateinit var progress: ProgressBar
    private lateinit var submitButton: MaterialButton
    private var submitting = false

    private val fallback = mapOf(
        "classes" to listOf("HSC 1st Year", "HSC 2nd Year", "HSC", "BMT"),
        "groups" to listOf("Science", "Humanities", "Business Studies", "BMT"),
        "academic_years" to listOf("2026", "2025", "2024"),
        "departments" to listOf("General", "Science", "Humanities", "Business Studies")
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        title = "Student Registration"
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(245, 247, 250))
            setPadding(dp(18), dp(16), dp(18), dp(12))
        }
        root.addView(TextView(this).apply {
            text = "Student Registration"
            textSize = 24f
            setTextColor(Color.rgb(23, 32, 51))
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        })
        root.addView(TextView(this).apply {
            text = "প্রয়োজনীয় তথ্যগুলো পূরণ করে আবেদন জমা দিন। অনুমোদনের পর Student Login ব্যবহার করতে পারবেন।"
            textSize = 14f
            setTextColor(Color.rgb(71, 85, 105))
            setPadding(0, dp(6), 0, dp(12))
        })

        val scroll = androidx.core.widget.NestedScrollView(this).apply {
            isFillViewport = false
            clipToPadding = false
            setPadding(0, 0, 0, dp(8))
        }
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        scroll.addView(form, ViewGroup.LayoutParams(-1, -2))

        val personalCard = card()
        val personal = cardContent(personalCard)
        addSectionTitle(personal, "Personal Information")
        addTextField(personal, "full_name", "পূর্ণ নাম", "textPersonName")
        addTextField(personal, "email", "ইমেইল ঠিকানা", "textEmailAddress")
        addTextField(personal, "phone", "মোবাইল নম্বর", "phone")
        addTextField(personal, "roll", "কলেজ রোল", "number")
        addTextField(personal, "password", "পাসওয়ার্ড (কমপক্ষে ৬ অক্ষর)", "textPassword")
        form.addView(personalCard)

        val academicCard = card()
        val academic = cardContent(academicCard)
        addSectionTitle(academic, "Academic Information")
        addSpinner(academic, "class_name", "শ্রেণি / প্রোগ্রাম", fallback.getValue("classes"))
        addSpinner(academic, "department", "বিভাগ / Department", fallback.getValue("departments"))
        addSpinner(academic, "academic_year", "শিক্ষাবর্ষ", fallback.getValue("academic_years"))
        addTextField(academic, "session", "শিক্ষাবর্ষ / Session (যেমন 2025-2026)", "text")
        addSpinner(academic, "branch", "শাখা", listOf("HSC", "BM"))
        addSpinner(academic, "group_name", "গ্রুপ / ট্রেড", fallback.getValue("groups"))
        form.addView(academic)

        progress = ProgressBar(this).apply {
            visibility = View.GONE
            isIndeterminate = true
        }
        submitButton = MaterialButton(this).apply {
            text = "Submit Registration"
            isAllCaps = false
            textSize = 16f
            minHeight = dp(56)
            setTextColor(Color.WHITE)
            backgroundTintList = android.content.res.ColorStateList.valueOf(Color.rgb(216, 67, 21))
            setCornerRadius(dp(14))
        }
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(progress, LinearLayout.LayoutParams(dp(32), dp(32)).apply { gravity = android.view.Gravity.CENTER })
        root.addView(submitButton, LinearLayout.LayoutParams(-1, dp(58)).apply {
            topMargin = dp(8)
            bottomMargin = dp(4)
        })
        setContentView(root)

        submitButton.setOnClickListener { if (!submitting) submitRegistration() }
        loadDynamicOptions()
    }

    private fun card() = MaterialCardView(this).apply {
        radius = dp(16).toFloat()
        cardElevation = dp(2).toFloat()
        setCardBackgroundColor(Color.WHITE)
        strokeWidth = dp(1)
        strokeColor = Color.rgb(226, 232, 240)
        val lp = LinearLayout.LayoutParams(-1, -2)
        lp.bottomMargin = dp(14)
        layoutParams = lp
    }

    private fun cardContent(card: MaterialCardView): LinearLayout {
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(18))
        }
        card.addView(content)
        return content
    }

    private fun addSectionTitle(parent: LinearLayout, title: String) {
        parent.addView(TextView(this).apply {
            text = title
            textSize = 17f
            setTextColor(Color.rgb(30, 41, 59))
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setPadding(0, 0, 0, dp(10))
        })
    }

    private fun addTextField(parent: LinearLayout, key: String, hint: String, type: String) {
        val layout = TextInputLayout(this).apply {
            this.hint = hint
            boxBackgroundMode = TextInputLayout.BOX_BACKGROUND_OUTLINE
            boxCornerRadiusTopStart = dp(12).toFloat()
            boxCornerRadiusTopEnd = dp(12).toFloat()
            boxCornerRadiusBottomStart = dp(12).toFloat()
            boxCornerRadiusBottomEnd = dp(12).toFloat()
            boxStrokeColor = Color.rgb(203, 213, 225)
            setBoxBackgroundColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) }
        }
        val edit = TextInputEditText(layout).apply {
            inputType = when (type) {
                "textEmailAddress" -> android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
                "phone" -> android.text.InputType.TYPE_CLASS_PHONE
                "number" -> android.text.InputType.TYPE_CLASS_NUMBER
                "textPassword" -> android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
                "textPersonName" -> android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_CAP_WORDS
                else -> android.text.InputType.TYPE_CLASS_TEXT
            }
            setTextSize(16f)
            minHeight = dp(56)
            maxLines = 1
            setTextColor(Color.rgb(23, 32, 51))
        }
        layout.addView(edit)
        parent.addView(layout)
        fields[key] = edit
    }

    private fun addSpinner(parent: LinearLayout, key: String, label: String, values: List<String>) {
        parent.addView(TextView(this).apply {
            text = label
            textSize = 14f
            setTextColor(Color.rgb(51, 65, 85))
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setPadding(0, dp(2), 0, dp(6))
        })
        val spinner = Spinner(this).apply {
            adapter = spinnerAdapter(values)
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(Color.WHITE)
                setStroke(dp(1), Color.rgb(203, 213, 225))
                cornerRadius = dp(12).toFloat()
            }
            setPadding(dp(12), 0, dp(12), 0)
            minimumHeight = dp(56)
            layoutParams = LinearLayout.LayoutParams(-1, dp(58)).apply { bottomMargin = dp(14) }
        }
        parent.addView(spinner)
        selectors[key] = spinner
    }

    private fun spinnerAdapter(items: List<String>) = ArrayAdapter(
        this, android.R.layout.simple_spinner_item, items
    ).also { it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }

    private fun loadDynamicOptions() {
        lifecycleScope.launch {
            val tables = listOf("classes", "groups", "academic_years", "departments")
            for (table in tables) {
                try {
                    val values = SupabaseRepository.getRegistrationOptions(table)
                    val key = when (table) {
                        "classes" -> "class_name"
                        "groups" -> "group_name"
                        "academic_years" -> "academic_year"
                        else -> "department"
                    }
                    selectors[key]?.adapter = spinnerAdapter(values.ifEmpty { fallback.getValue(table) })
                } catch (_: Exception) {
                    // Keep usable local choices when public lookup is unavailable.
                }
            }
        }
    }

    private fun submitRegistration() {
        val values = fields.mapValues { it.value.text?.toString()?.trim().orEmpty() }.toMutableMap()
        selectors.forEach { (key, spinner) -> values[key] = spinner.selectedItem?.toString().orEmpty() }
        val required = listOf("full_name", "email", "phone", "roll", "password", "class_name", "academic_year", "session", "branch", "group_name")
        val missing = required.firstOrNull { values[it].isNullOrBlank() }
        if (missing != null || (values["password"]?.length ?: 0) < 6) {
            Toast.makeText(this, "সব প্রয়োজনীয় তথ্য সঠিকভাবে পূরণ করুন। পাসওয়ার্ড কমপক্ষে ৬ অক্ষরের হতে হবে।", Toast.LENGTH_LONG).show()
            return
        }
        submitting = true
        submitButton.isEnabled = false
        progress.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                val auth = SupabaseRepository.signUp(values.getValue("email"), values.getValue("password"), values.getValue("full_name"))
                val payload = JSONObject().apply {
                    put("full_name", values["full_name"])
                    put("phone", values["phone"])
                    put("roll", values["roll"])
                    put("class_name", values["class_name"])
                    put("department", values["department"])
                    put("academic_year", values["academic_year"])
                    put("session", values["session"])
                    put("branch", values["branch"])
                    put("group_name", values["group_name"])
                }
                val store = SessionManager(this@StudentRegistrationActivity)
                store.savePendingRegistration(values.getValue("email"), payload.toString())
                if (auth == null) {
                    Toast.makeText(this@StudentRegistrationActivity, "অ্যাকাউন্ট তৈরি হয়েছে। ইমেইল যাচাই করে Student Login করুন; Login-এর পর আবেদন জমা হবে।", Toast.LENGTH_LONG).show()
                } else {
                    SupabaseRepository.submitRegistration(auth, payload)
                    store.clearPendingRegistration()
                    Toast.makeText(this@StudentRegistrationActivity, "আবেদন জমা হয়েছে। অনুমোদনের পর Student Login ব্যবহার করুন।", Toast.LENGTH_LONG).show()
                }
                finish()
            } catch (e: Exception) {
                Toast.makeText(this@StudentRegistrationActivity, e.message ?: "Registration failed", Toast.LENGTH_LONG).show()
                submitButton.isEnabled = true
                submitting = false
            } finally {
                progress.visibility = View.GONE
            }
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
