package com.college.portal.ui

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.college.portal.data.SupabaseRepository
import com.college.portal.util.SessionManager
import kotlinx.coroutines.launch
import org.json.JSONArray

class AdminStudentDirectoryActivity : AppCompatActivity() {
    private lateinit var query: EditText; private lateinit var list: LinearLayout; private lateinit var status: TextView
    private var rows = JSONArray()
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState)
        val root=LinearLayout(this).apply { orientation=1; setPadding(dp(16),dp(16),dp(16),dp(12)); setBackgroundColor(0xFFF3F6FA.toInt()) }
        root.addView(TextView(this).apply { text="‹  Student Directory"; textSize=22f; setTextColor(0xFF102B49.toInt()); setTypeface(null,Typeface.BOLD); setOnClickListener{finish()} })
        query=EditText(this).apply { hint="Search name, roll, session or class"; isSingleLine=true; background=box() }; root.addView(query,LinearLayout.LayoutParams(-1,dp(50)).apply{topMargin=dp(12)})
        status=TextView(this).apply { text="Loading student records…"; setTextColor(0xFF607087.toInt()); setPadding(0,dp(8),0,dp(8)) }; root.addView(status)
        val scroll=ScrollView(this); list=LinearLayout(this).apply{orientation=1}; scroll.addView(list); root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f)); setContentView(root)
        query.addTextChangedListener(object:android.text.TextWatcher{override fun beforeTextChanged(s:CharSequence?,st:Int,c:Int,a:Int){};override fun onTextChanged(s:CharSequence?,st:Int,b:Int,c:Int){render()};override fun afterTextChanged(s:android.text.Editable?) {}})
        lifecycleScope.launch { try { rows=SupabaseRepository.getTableRows("students",SessionManager(this@AdminStudentDirectoryActivity).accessToken()); render() } catch(e:Exception){status.text="Student data unavailable: ${e.message}"} }
    }
    private fun render() {
        list.removeAllViews()
        val q = query.text.toString().lowercase()
        var count = 0
        for (i in 0 until rows.length()) {
            val r = rows.optJSONObject(i) ?: continue
            fun value(key: String): String = r.optString(key).takeUnless { it == "null" }.orEmpty()
            val name = value("name").ifBlank { value("full_name") }
            val roll = value("roll")
            val meta = listOf(value("class_name"), value("group_name"), value("session"), value("year"))
                .filter { it.isNotBlank() }.joinToString(" • ")
            val searchable = "$name $roll $meta".lowercase()
            if (q.isNotBlank() && !searchable.contains(q)) continue

            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), dp(12), dp(14), dp(12))
                background = box()
            }
            card.addView(TextView(this).apply {
                text = name.ifBlank { "Student" }
                textSize = 15f
                setTextColor(0xFF102B49.toInt())
                setTypeface(null, Typeface.BOLD)
            })
            card.addView(TextView(this).apply {
                text = "Roll: ${roll.ifBlank { "—" }}   •   ID: ${value("id").ifBlank { "—" }}"
                textSize = 12f
                setTextColor(0xFF4C6077.toInt())
                setPadding(0, dp(4), 0, dp(2))
            })
            card.addView(TextView(this).apply {
                text = meta
                textSize = 12f
                setTextColor(0xFF6C7B8C.toInt())
            })
            list.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
            count++
        }
        status.text = "$count matching records"
    }
    private fun box()=GradientDrawable().apply{setColor(Color.WHITE);cornerRadius=dp(14).toFloat();setStroke(dp(1),0xFFDDE5ED.toInt())}
    private fun dp(v:Int)=(v*resources.displayMetrics.density+.5f).toInt()
}
