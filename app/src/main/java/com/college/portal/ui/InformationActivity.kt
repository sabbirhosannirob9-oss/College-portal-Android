package com.college.portal.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.college.portal.data.SupabaseRepository
import com.college.portal.util.SessionManager
import kotlinx.coroutines.launch
import org.json.JSONArray

class InformationActivity : AppCompatActivity() {
    private lateinit var body: TextView
    private lateinit var titleView: TextView
    private lateinit var status: TextView
    private var page = "about"
    private var language = "en"
    private var settings = mutableMapOf<String, String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        page = intent.getStringExtra("page") ?: "about"
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(0xFFF4F6FA.toInt()) }
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(dp(16), dp(14), dp(16), dp(14)); setBackgroundColor(0xFF173B62.toInt()) }
        val back = TextView(this).apply { text = "‹"; textSize = 32f; setTextColor(-1); setPadding(0,0,dp(16),0); setOnClickListener { goHome() } }
        titleView = TextView(this).apply { textSize = 18f; setTextColor(-1); typeface = android.graphics.Typeface.DEFAULT_BOLD; layoutParams = LinearLayout.LayoutParams(0, -2, 1f) }
        top.addView(back); top.addView(titleView)
        val langs = LinearLayout(this).apply { gravity = Gravity.END; setPadding(dp(16), dp(10), dp(16), dp(10)) }
        val en = Button(this).apply { text = "English"; isAllCaps = false; setOnClickListener { language = "en"; render() } }
        val bn = Button(this).apply { text = "বাংলা"; isAllCaps = false; setOnClickListener { language = "bn"; render() } }
        langs.addView(en); langs.addView(bn)
        val scroll = ScrollView(this)
        val panel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(12), dp(20), dp(32)) }
        body = TextView(this).apply { textSize = 15f; setTextColor(0xFF26364A.toInt()); setLineSpacing(dp(5).toFloat(), 1f); includeFontPadding = true }
        status = TextView(this).apply { textSize = 12f; setTextColor(0xFF607087.toInt()); setPadding(0, dp(16), 0, 0) }
        panel.addView(body); panel.addView(status); scroll.addView(panel)
        root.addView(top); root.addView(langs); root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f)); setContentView(root)
        loadContent()
    }

    private fun loadContent() {
        lifecycleScope.launch {
            try {
                val token = SessionManager(this@InformationActivity).accessToken().takeIf { it.isNotBlank() }
                val rows: JSONArray = SupabaseRepository.getTableRows("site_settings", token)
                for (i in 0 until rows.length()) {
                    val row = rows.optJSONObject(i) ?: continue
                    val key = row.optString("key")
                    if (key.isNotBlank()) settings[key] = row.optString("value").takeUnless { it == "null" }.orEmpty()
                }
            } catch (_: Exception) { status.text = "Showing built-in information. Connect to the internet to load the latest college information." }
            render()
        }
    }

    private fun render() {
        val bn = language == "bn"
        val key = when (page) { "terms" -> "terms"; "privacy" -> "privacy"; "about" -> "about"; "help" -> "help"; "faq" -> "faq"; else -> "about" }
        titleView.text = when (page) {
            "terms" -> if (bn) "ব্যবহারের শর্তাবলি" else "Terms & Conditions"
            "privacy" -> if (bn) "গোপনীয়তা নীতি" else "Privacy Policy"
            "about" -> if (bn) "ফুলবাড়ীয়া কলেজ সম্পর্কে" else "About Fulbariya College"
            "help" -> if (bn) "সহায়তা ও সাপোর্ট" else "Help & Support"
            "faq" -> if (bn) "সাধারণ জিজ্ঞাসা" else "Frequently Asked Questions"
            "contact" -> if (bn) "যোগাযোগ" else "Contact & Support"
            "version" -> if (bn) "অ্যাপ সংস্করণ" else "App Version"
            "report" -> if (bn) "সমস্যা জানান" else "Report a Problem"
            "developer" -> if (bn) "ডেভেলপার তথ্য" else "Developer Information"
            else -> if (bn) "তথ্য" else "Information"
        }
        clearExtraActions()
        val content = settings["${key}_${language}"]?.takeIf { it.isNotBlank() } ?: defaultContent(page, bn)
        body.text = content
        if (page == "version") {
            val v = packageManager.getPackageInfo(packageName, 0).versionName ?: "Unknown"
            val latest = settings["latest_version"]?.takeIf { it.isNotBlank() } ?: v
            val updateAvailable = isNewerVersion(latest, v)
            body.text = (if (bn) "ইনস্টল করা সংস্করণ: " else "Installed version: ") + v + "\n\n" + (if (bn) "সর্বশেষ সংস্করণ: " else "Latest version: ") + latest + "\n\n" +
                if (updateAvailable) { if (bn) "নতুন আপডেট পাওয়া গেছে।" else "A newer update is available." }
                else { if (bn) "আপনার অ্যাপ সর্বশেষ সংস্করণে রয়েছে।" else "Your app is up to date." }
            val url = settings["update_url"].orEmpty()
            if (updateAvailable && url.isNotBlank()) {
                val button = Button(this).apply { text = if (bn) "আপডেট ডাউনলোড" else "Download Update"; isAllCaps = false; setOnClickListener { openUrl(url) } }
                (body.parent as? LinearLayout)?.let { it.addView(button, it.childCount - 1) }
            }
        }
        if (page == "contact" || page == "help" || page == "report") addContactActions(bn)
        if (page == "report") body.text = if (bn) "অ্যাপে কোনো সমস্যা, ভুল তথ্য বা ত্রুটি পেলে নিচের সাপোর্ট ইমেইল ব্যবহার করে জানান। সম্ভব হলে সমস্যার বিবরণ ও স্ক্রিনশট সংযুক্ত করুন।" else "If you find an app issue, incorrect information or a bug, report it using the support email below. Include a short description and a screenshot when possible."
        if (page == "developer") body.text = if (bn) "Fulbariya College App\n\nএই অ্যাপটি কলেজের শিক্ষার্থী ও অভিভাবকদের ডিজিটাল তথ্যসেবা দেওয়ার জন্য তৈরি। অ্যাপের প্রযুক্তিগত সহায়তা ও রক্ষণাবেক্ষণ সংক্রান্ত তথ্য কলেজ কর্তৃপক্ষের মাধ্যমে পাওয়া যাবে।" else "Fulbariya College App\n\nThis app provides digital information services for College students and guardians. For technical support and maintenance information, please contact the College administration."
        status.text = if (bn) "ফুলবাড়ীয়া কলেজ অ্যাপ" else "Fulbariya College App"
    }

    private fun clearExtraActions() {
        val parent = body.parent as? LinearLayout ?: return
        while (parent.childCount > 1) parent.removeViewAt(1)
        parent.addView(status)
    }

    private fun addContactActions(bn: Boolean) {
        val parent = body.parent as? LinearLayout ?: return
        // Add action controls immediately before the status footer.
        val phone = settings["support_phone"].orEmpty()
        val email = settings["support_email"].orEmpty()
        val feedback = settings["feedback_email"].orEmpty().ifBlank { email }
        if (phone.isNotBlank()) parent.addView(Button(this).apply { text = if (bn) "কল করুন: $phone" else "Call: $phone"; isAllCaps = false; setOnClickListener { startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))) } }, parent.childCount - 1)
        if (email.isNotBlank()) parent.addView(Button(this).apply { text = if (bn) "ইমেইল করুন" else "Email Support"; isAllCaps = false; setOnClickListener { emailTo(email, "College App Support") } }, parent.childCount - 1)
        if (feedback.isNotBlank()) parent.addView(Button(this).apply { text = if (bn) "মতামত পাঠান" else "Send Feedback"; isAllCaps = false; setOnClickListener { emailTo(feedback, "App Feedback") } }, parent.childCount - 1)
    }

    private fun isNewerVersion(latest: String, installed: String): Boolean {
        fun parts(value: String) = value.substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }
        val a = parts(latest); val b = parts(installed)
        for (i in 0 until maxOf(a.size, b.size)) {
            val av = a.getOrElse(i) { 0 }; val bv = b.getOrElse(i) { 0 }
            if (av != bv) return av > bv
        }
        return false
    }

    private fun emailTo(address: String, subject: String) {
        val i = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${Uri.encode(address)}?subject=${Uri.encode(subject)}"))
        try { startActivity(i) } catch (_: Exception) { Toast.makeText(this, "No email app found", Toast.LENGTH_SHORT).show() }
    }
    private fun openUrl(url: String) { try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } catch (_: Exception) { Toast.makeText(this, "Invalid update link", Toast.LENGTH_SHORT).show() } }
    private fun defaultContent(p: String, bn: Boolean): String = when (p) {
        "terms" -> if (bn) "ব্যবহারের শর্তাবলি\n\n১. এই অ্যাপটি ফুলবাড়ীয়া কলেজের শিক্ষার্থী, অভিভাবক ও সংশ্লিষ্ট ব্যক্তিদের তথ্যসেবা দেওয়ার জন্য তৈরি।\n২. অ্যাকাউন্টের তথ্য সঠিক ও নিজের ব্যবহারের জন্য সংরক্ষণ করুন।\n৩. অন্যের অ্যাকাউন্টে অননুমোদিত প্রবেশ, তথ্যের অপব্যবহার বা অ্যাপের স্বাভাবিক কার্যক্রমে বিঘ্ন সৃষ্টি করা যাবে না।\n৪. নোটিশ, রুটিন ও ফলাফলের ক্ষেত্রে কলেজের প্রকাশিত চূড়ান্ত তথ্য অনুসরণ করুন।\n৫. প্রয়োজন অনুযায়ী কলেজ কর্তৃপক্ষ এই শর্তাবলি হালনাগাদ করতে পারে।\n\nবিস্তারিত জানতে কলেজ কর্তৃপক্ষের সঙ্গে যোগাযোগ করুন।" else "Terms & Conditions\n\n1. This app provides information and digital services for students, guardians and the community of Fulbariya College.\n2. Keep your account credentials secure and use only your own account.\n3. Unauthorized access, misuse of information, or disruption of the app is prohibited.\n4. For official notices, routines and results, follow the final information published by the College.\n5. The College may update these terms when necessary.\n\nContact the College for clarification."
        "privacy" -> if (bn) "গোপনীয়তা নীতি\n\nঅ্যাপটি লগইন, শিক্ষার্থী পরিচয়, নোটিশ ও অন্যান্য প্রয়োজনীয় সেবা দিতে সীমিত ব্যক্তিগত ও ডিভাইস-সংক্রান্ত তথ্য ব্যবহার করতে পারে।\n\n• অ্যাকাউন্ট ও শিক্ষার্থী-সংক্রান্ত তথ্য অনুমোদিত কলেজ সেবার জন্য ব্যবহৃত হয়।\n• প্রোফাইল ছবি ও সংযুক্ত ফাইল ক্লাউড সেবায় সংরক্ষিত হতে পারে।\n• নোটিফিকেশন পাঠাতে ডিভাইস টোকেন ব্যবহার হতে পারে।\n• অ্যাপের তথ্য তৃতীয় পক্ষের কাছে বিক্রি করার জন্য সংগ্রহ করা হয় না।\n• তথ্য সংশোধন বা সহায়তার জন্য কলেজ কর্তৃপক্ষের সঙ্গে যোগাযোগ করুন।\n\nএই নীতিমালা অ্যাডমিন কর্তৃক হালনাগাদ হতে পারে।" else "Privacy Policy\n\nThe app may process limited personal and device information to provide sign-in, student identity, notices and related services.\n\n• Account and student information is used for authorized College services.\n• Profile photos and uploaded files may be stored through cloud services.\n• Device tokens may be used to deliver notifications.\n• Information is not collected for sale to third parties.\n• Contact the College to request assistance or correction of information.\n\nThis policy may be updated by the administrator."
        "about" -> if (bn) "ফুলবাড়ীয়া কলেজ, ময়মনসিংহ\n\nপ্রতিষ্ঠিত: ১৫ আগস্ট ১৯৭২\nEIIN: 111516\nজাতীয় বিশ্ববিদ্যালয় কোড: 5215\nঠিকানা: কলেজ রোড, ফুলবাড়ীয়া, ময়মনসিংহ ২২১৬\n\nফুলবাড়ীয়া কলেজের শিক্ষার্থী ও অভিভাবকদের জন্য এই অ্যাপের মাধ্যমে নোটিশ, ক্লাস রুটিন, ফলাফল, শিক্ষক পরিচিতি, ক্যাম্পাস তথ্য এবং অন্যান্য প্রয়োজনীয় সেবা পাওয়া যাবে।" else "Fulbariya College, Mymensingh\n\nEstablished: 15 August 1972\nEIIN: 111516\nNational University Code: 5215\nAddress: College Road, Fulbaria, Mymensingh 2216, Bangladesh\n\nThis app provides students and guardians with access to notices, class routines, results, teacher information, campus updates and other College services."
        "help" -> if (bn) "অ্যাপ ব্যবহারে সমস্যা হলে প্রথমে ইন্টারনেট সংযোগ পরীক্ষা করুন এবং অ্যাপটি আপডেট রাখুন। লগইন সমস্যা, ভুল তথ্য, নোটিশ বা ফলাফল-সংক্রান্ত সমস্যার জন্য নিচের সাপোর্ট অপশন ব্যবহার করুন।" else "If you experience an issue, check your internet connection and make sure the app is up to date. Use the support options below for sign-in issues, incorrect information, notices or results."
        "faq" -> if (bn) "প্রশ্ন: লগইন করতে পারছি না কেন?\nউত্তর: আপনার অনুমোদিত শিক্ষার্থী অ্যাকাউন্ট ও সঠিক পাসওয়ার্ড ব্যবহার করুন।\n\nপ্রশ্ন: ফলাফল কোথায় পাব?\nউত্তর: Results ট্যাব থেকে প্রকাশিত ফলাফল দেখুন।\n\nপ্রশ্ন: নোটিশ ডাউনলোড করা যাবে?\nউত্তর: নোটিশে সংযুক্ত PDF থাকলে সেটি খুলে ডাউনলোড করুন।\n\nপ্রশ্ন: তথ্য ভুল থাকলে কী করব?\nউত্তর: কলেজ অফিস বা অ্যাপ সাপোর্টে যোগাযোগ করুন।" else "Q: Why can't I sign in?\nA: Use an authorized student account and the correct password.\n\nQ: Where can I find results?\nA: Open the Results tab to view published results.\n\nQ: Can I download notices?\nA: Open the attached PDF in a notice and download it.\n\nQ: What if my information is incorrect?\nA: Contact the College office or app support."
        else -> ""
    }

    private fun goHome() {
        startActivity(Intent(this, MainActivity::class.java).putExtra("return_to_home", true).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP))
        finish()
    }
    override fun onBackPressed() { goHome() }
    private fun dp(v: Int) = (v * resources.displayMetrics.density + .5f).toInt()
}
