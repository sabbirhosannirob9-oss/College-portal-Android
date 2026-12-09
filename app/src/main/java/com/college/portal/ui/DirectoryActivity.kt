package com.college.portal.ui

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.college.portal.data.SupabaseRepository
import com.college.portal.util.SessionManager
import kotlinx.coroutines.launch
import org.json.JSONArray

/** Native searchable directory for faculty, BNCC and Scouts. */
class DirectoryActivity : AppCompatActivity() {
    private lateinit var list: LinearLayout
    private lateinit var search: EditText
    private lateinit var status: TextView
    private var selected = "department_heads"
    private var cached = JSONArray()
    private val navy = 0xFF102B49.toInt()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(0xFFF3F6FA.toInt()) }
        val header = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(18), dp(18), dp(18), dp(16)); background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(0xFF0B1E34.toInt(), 0xFF1B4268.toInt())).apply { cornerRadii = floatArrayOf(0f,0f,dp(22).toFloat(),dp(22).toFloat(),dp(22).toFloat(),dp(22).toFloat(),0f,0f) } }
        val back = TextView(this).apply { text = "‹   Campus Directory"; textSize = 21f; setTextColor(Color.WHITE); setTypeface(null, Typeface.BOLD); setOnClickListener { finish() } }
        header.addView(back)
        header.addView(TextView(this).apply { text = "Teachers, BNCC Cadets & Rover Scouts"; textSize = 13f; setTextColor(0xFFD9E5F1.toInt()); setPadding(0, dp(7), 0, 0) })
        root.addView(header)
        val tabs = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(dp(10), dp(12), dp(10), dp(8)) }
        fun tab(label: String, table: String) { val b = Button(this).apply { text = label; isAllCaps = false; textSize = 12f; setOnClickListener { selected = table; load() } }; tabs.addView(b, LinearLayout.LayoutParams(0, dp(44), 1f).apply { setMargins(dp(3),0,dp(3),0) }) }
        tab("Teachers", "department_heads"); tab("BNCC", "bncc_members"); tab("Scouts", "scouts_members")
        root.addView(tabs)
        search = EditText(this).apply { hint = "Search by name, department or designation"; isSingleLine = true; setPadding(dp(14),0,dp(14),0); background = rounded(0xFFFFFFFF.toInt(), 0xFFD9E1EA.toInt()) }
        root.addView(search, LinearLayout.LayoutParams(-1, dp(50)).apply { setMargins(dp(14),0,dp(14),dp(8)) })
        status = TextView(this).apply { text = "Loading directory…"; setTextColor(0xFF65758A.toInt()); textSize = 13f; setPadding(dp(16),dp(6),dp(16),dp(6)) }
        root.addView(status)
        val scroll = ScrollView(this); list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12),dp(4),dp(12),dp(20)) }; scroll.addView(list); root.addView(scroll, LinearLayout.LayoutParams(-1,0,1f))
        setContentView(root)
        search.addTextChangedListener(object : android.text.TextWatcher { override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}; override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { render() }; override fun afterTextChanged(s: android.text.Editable?) {} })
        load()
    }
    private fun load() { status.text = "Loading…"; list.removeAllViews(); lifecycleScope.launch { try { cached = SupabaseRepository.getTableRows(selected, SessionManager(this@DirectoryActivity).accessToken().takeIf { it.isNotBlank() }); render() } catch (e: Exception) { status.text = "তথ্য লোড করা যায়নি: ${e.message ?: "Network error"}" } } }
    private fun render() {
        list.removeAllViews(); val q = search.text.toString().trim().lowercase(); var shown = 0
        for (i in 0 until cached.length()) { val row = cached.optJSONObject(i) ?: continue
            val name = first(row, "name", "full_name", "teacher_name", "member_name", "title")
            val role = first(row, "designation", "role", "position", "department", "unit")
            val detail = listOf(first(row,"department","subject","qualification","batch"), first(row,"phone","mobile","email")).filter { it.isNotBlank() }.joinToString("  •  ")
            if (q.isNotBlank() && !listOf(name,role,detail).joinToString(" ").lowercase().contains(q)) continue
            val card = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(dp(12),dp(12),dp(12),dp(12)); background = rounded(Color.WHITE,0xFFE0E7EF.toInt()) }
            val photo = ImageView(this).apply { scaleType = ImageView.ScaleType.CENTER_CROP; background = rounded(0xFFE7EEF6.toInt(),0xFFE7EEF6.toInt()) }
            val url = first(row,"image_url","photo_url","image","photo")
            if (url.isNotBlank()) Glide.with(this).load(url).circleCrop().into(photo)
            card.addView(photo, LinearLayout.LayoutParams(dp(64),dp(64)))
            val texts = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12),0,0,0) }
            texts.addView(TextView(this).apply { text = name.ifBlank { "Campus Member" }; textSize = 15f; setTextColor(navy); setTypeface(null,Typeface.BOLD) })
            texts.addView(TextView(this).apply { text = role; textSize = 12f; setTextColor(0xFF47627F.toInt()); setPadding(0,dp(3),0,dp(3)) })
            if (detail.isNotBlank()) texts.addView(TextView(this).apply { text = detail; textSize = 11f; setTextColor(0xFF6B7888.toInt()) })
            card.addView(texts, LinearLayout.LayoutParams(0,-2,1f)); list.addView(card,LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=dp(9) }); shown++
        }
        status.text = if (shown == 0) "কোনো তথ্য পাওয়া যায়নি।" else "$shown জনের তথ্য"
    }
    private fun first(o: org.json.JSONObject, vararg keys: String): String { for (k in keys) { val v=o.optString(k).takeUnless { it=="null" }.orEmpty(); if(v.isNotBlank()) return v }; return "" }
    private fun rounded(color:Int,stroke:Int)=GradientDrawable().apply { setColor(color); cornerRadius=dp(14).toFloat(); setStroke(dp(1),stroke) }
    private fun dp(v:Int)=(v*resources.displayMetrics.density+.5f).toInt()
}
