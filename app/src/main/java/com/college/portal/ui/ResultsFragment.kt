package com.college.portal.ui

import android.graphics.Color
import android.graphics.BitmapFactory
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.LinearLayoutManager
import com.college.portal.adapter.SubjectMarkAdapter
import com.college.portal.data.SupabaseRepository
import com.college.portal.databinding.FragmentResultsBinding
import com.college.portal.model.StudentResultData
import com.college.portal.util.MarksheetPdfGenerator
import com.college.portal.util.SessionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ResultsFragment : Fragment() {
    private var _binding: FragmentResultsBinding? = null
    private val binding get() = _binding!!
    private lateinit var subjectAdapter: SubjectMarkAdapter
    private var currentResult: StudentResultData? = null
    private var examSheets: List<String> = emptyList()
    private var loading = false

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentResultsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val session = SessionManager(requireContext())
        val guest = session.isGuest()
        val student = session.getStudent()

        binding.spinnerExam.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, listOf("Loading exams…"))
        binding.etSearchRoll.setText(if (guest) "" else student.studentId)
        subjectAdapter = SubjectMarkAdapter(emptyList())
        binding.rvSubjects.layoutManager = LinearLayoutManager(requireContext())
        binding.rvSubjects.adapter = subjectAdapter
        binding.rvSubjects.addItemDecoration(DividerItemDecoration(requireContext(), DividerItemDecoration.VERTICAL))

        binding.btnFetchResult.setOnClickListener {
            val roll = binding.etSearchRoll.text?.toString()?.trim().orEmpty()
            if (roll.isBlank()) {
                Toast.makeText(requireContext(), "শিক্ষার্থীর রোল লিখুন", Toast.LENGTH_SHORT).show()
            } else if (examSheets.isEmpty()) {
                Toast.makeText(requireContext(), "পরীক্ষার তালিকা এখনো লোড হয়নি", Toast.LENGTH_SHORT).show()
            } else {
                fetchResult(roll, binding.spinnerExam.selectedItem?.toString().orEmpty())
            }
        }

        binding.btnDownloadPdf.setOnClickListener {
            val result = currentResult ?: return@setOnClickListener
            val safeContext = requireContext().applicationContext
            binding.btnDownloadPdf.isEnabled = false
            viewLifecycleOwner.lifecycleScope.launch {
                val saved = withContext(Dispatchers.IO) {
                    MarksheetPdfGenerator.generateAndSaveMarksheet(safeContext, result)
                }
                if (_binding != null) {
                    binding.btnDownloadPdf.isEnabled = true
                    Toast.makeText(requireContext(), saved?.let { "PDF সংরক্ষিত: $it" } ?: "PDF তৈরি করা যায়নি", Toast.LENGTH_LONG).show()
                }
            }
        }

        loadExamSheets(autoRoll = if (guest) "" else student.studentId)
    }

    private fun loadExamSheets(autoRoll: String) {
        if (loading) return
        loading = true
        binding.progressResult.visibility = View.VISIBLE
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val sheets = SupabaseRepository.getGoogleExamSheets()
                if (_binding == null) return@launch
                examSheets = sheets
                binding.spinnerExam.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, sheets)
                binding.progressResult.visibility = View.GONE
                if (autoRoll.isNotBlank()) fetchResult(autoRoll, sheets.first())
            } catch (e: Exception) {
                if (_binding != null) {
                    binding.progressResult.visibility = View.GONE
                    Toast.makeText(requireContext(), e.message ?: "পরীক্ষার তালিকা লোড হয়নি", Toast.LENGTH_LONG).show()
                }
            } finally { loading = false }
        }
    }

    private fun fetchResult(roll: String, exam: String) {
        binding.progressResult.visibility = View.VISIBLE
        binding.cardMarksheet.visibility = View.GONE
        binding.btnFetchResult.isEnabled = false
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val result = SupabaseRepository.getGoogleStudentResult(roll, exam)
                if (_binding != null) bindMarksheet(result)
            } catch (e: Exception) {
                if (_binding != null) Toast.makeText(requireContext(), e.message ?: "রেজাল্ট পাওয়া যায়নি", Toast.LENGTH_LONG).show()
            } finally {
                if (_binding != null) {
                    binding.progressResult.visibility = View.GONE
                    binding.btnFetchResult.isEnabled = true
                }
            }
        }
    }

    private fun bindMarksheet(data: StudentResultData) {
        currentResult = data
        binding.cardMarksheet.visibility = View.VISIBLE
        binding.tvResCollegeName.text = getString(com.college.portal.R.string.college_name)
        try {
            requireContext().assets.open("logo/logo1.png").use { stream ->
                val logoBitmap = BitmapFactory.decodeStream(stream)
                if (logoBitmap != null) binding.ivResCollegeLogo.setImageBitmap(logoBitmap)
            }
        } catch (_: Exception) {
            binding.ivResCollegeLogo.setImageResource(com.college.portal.R.drawable.ic_college_logo)
        }
        binding.tvResExamName.text = data.examSheet?.ifBlank { "OFFICIAL ACADEMIC MARKSHEET" } ?: "OFFICIAL ACADEMIC MARKSHEET"
        binding.tvResStudentName.text = data.name
        binding.tvResStudentMeta.text = "Roll: ${data.roll} • ${data.group} • Session: ${data.session.orEmpty()}"
        binding.tvResStatusBadge.text = data.status.uppercase()
        val passed = data.status.contains("PASS", true) && !data.status.contains("FAIL", true)
        binding.tvResStatusBadge.setTextColor(Color.WHITE)
        binding.tvResStatusBadge.setBackgroundColor(if (passed) Color.rgb(22, 163, 74) else Color.rgb(220, 38, 38))
        binding.tvResTotal.text = data.total
        binding.tvResGpaNo4th.text = data.gpaWithout4th ?: data.gpa
        binding.tvResFinalGpa.text = data.gpa
        subjectAdapter.updateData(data.subjects)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
