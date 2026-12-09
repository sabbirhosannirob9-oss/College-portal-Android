package com.college.portal.ui

import android.app.AlertDialog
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
import org.json.JSONObject

/** Destructive batch deletion is intentionally server-authorized and requires a second confirmation. */
class BatchDangerZoneActivity:AppCompatActivity(){
 private lateinit var session:SessionManager;private lateinit var year:EditText;private lateinit var klass:EditText;private lateinit var status:TextView
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);session=SessionManager(this);if(session.role() !in listOf("admin","super_admin")||session.accessToken().isBlank()){finish();return}
 val root=LinearLayout(this).apply{orientation=1;setPadding(dp(18),dp(18),dp(18),dp(18));setBackgroundColor(0xFFF4F6FA.toInt())}
 root.addView(TextView(this).apply{text="‹  Batch Delete & Danger Zone";textSize=21f;setTextColor(0xFF102B49.toInt());setTypeface(null,Typeface.BOLD);setOnClickListener{finish()}})
 root.addView(TextView(this).apply{text="PERMANENT DATA DELETION";textSize=12f;setTextColor(0xFFB3261E.toInt());setTypeface(null,Typeface.BOLD);setPadding(0,dp(18),0,dp(8))})
 root.addView(TextView(this).apply{text="এই কাজ নির্বাচিত ব্যাচের শিক্ষার্থী রেকর্ড এবং সংশ্লিষ্ট Auth account স্থায়ীভাবে মুছে ফেলতে পারে। আগে Database backup নিন। ভুল session/class নির্বাচন করলে তথ্য ফেরত পাওয়া নাও যেতে পারে।";textSize=14f;setTextColor(0xFF5C3440.toInt());setPadding(dp(12),dp(12),dp(12),dp(12));background=round(0xFFFFE9E7.toInt())})
 year=EditText(this).apply{hint="Exact session / batch (e.g. 2023-24)";background=round(Color.WHITE)};root.addView(year,LinearLayout.LayoutParams(-1,dp(54)).apply{topMargin=dp(14)})
 klass=EditText(this).apply{hint="Exact class (e.g. HSC)";background=round(Color.WHITE)};root.addView(klass,LinearLayout.LayoutParams(-1,dp(54)).apply{topMargin=dp(8)})
 status=TextView(this).apply{text="প্রথমে ব্যাকআপ নিশ্চিত করুন। তারপর Preview করুন।";textSize=13f;setTextColor(0xFF52657A.toInt());setPadding(0,dp(12),0,dp(12))};root.addView(status)
 val preview=Button(this).apply{text="Preview Matching Batch";isAllCaps=false};root.addView(preview);preview.setOnClickListener{previewBatch()}
 val delete=Button(this).apply{text="PERMANENTLY DELETE BATCH";isAllCaps=false;backgroundTintList=android.content.res.ColorStateList.valueOf(0xFFB3261E.toInt());setTextColor(Color.WHITE)};root.addView(delete);delete.setOnClickListener{confirmDelete()}
 root.addView(TextView(this).apply{text="নিরাপত্তা: Delete action কেবল `delete-student-batch` Edge Function দিয়ে হবে। Function deploy না থাকলে কোনো রেকর্ড মুছবে না।";textSize=12f;setTextColor(0xFF65758A.toInt());setPadding(0,dp(16),0,0)});setContentView(root)
 }
 private fun previewBatch(){val s=year.text.toString().trim();val c=klass.text.toString().trim();if(s.isBlank()||c.isBlank()){status.text="Session এবং Class দুটোই পূরণ করুন।";return};status.text="Checking…";lifecycleScope.launch{try{val rows=SupabaseRepository.getTableRows("students",session.accessToken());var n=0;for(i in 0 until rows.length()){val r=rows.optJSONObject(i)?:continue;if(r.optString("session")==s&&r.optString("class_name").equals(c,true))n++};status.text="Preview: $n student record(s) match Session '$s' and Class '$c'. Auth account count must be confirmed by the secure server function."}catch(e:Exception){status.text=e.message?:"Preview failed"}}}
 private fun confirmDelete(){val s=year.text.toString().trim();val c=klass.text.toString().trim();if(s.isBlank()||c.isBlank()){status.text="Session ও Class দিন।";return};AlertDialog.Builder(this).setTitle("Permanent deletion confirmation").setMessage("Session: $s\nClass: $c\n\nএটি স্থায়ীভাবে মুছে ফেলার অনুরোধ। আপনি কি নিশ্চিত?").setNegativeButton("Cancel",null).setPositiveButton("Continue"){_,_->secondConfirm(s,c)}.show()}
 private fun secondConfirm(s:String,c:String){val input=EditText(this).apply{hint="Type DELETE to confirm"};AlertDialog.Builder(this).setTitle("Final confirmation").setMessage("এই পদক্ষেপ Undo করা যাবে না।").setView(input).setNegativeButton("Cancel",null).setPositiveButton("DELETE"){_,_->if(input.text.toString().trim()!="DELETE"){status.text="Confirmation text mismatch."}else runDelete(s,c)}.show()}
 private fun runDelete(s:String,c:String){status.text="Secure deletion request…";lifecycleScope.launch{try{val payload=JSONObject().put("session",s).put("class_name",c).put("confirmation","DELETE");val result=SupabaseRepository.invokeFunction("delete-student-batch",session.accessToken(),payload);status.text="Server response: $result"}catch(e:Exception){status.text="Deletion was not completed: ${e.message}"}}}
 private fun round(color:Int)=GradientDrawable().apply{setColor(color);cornerRadius=dp(12).toFloat();setStroke(dp(1),0xFFDDE5ED.toInt())};private fun dp(v:Int)=(v*resources.displayMetrics.density+.5f).toInt()
}
