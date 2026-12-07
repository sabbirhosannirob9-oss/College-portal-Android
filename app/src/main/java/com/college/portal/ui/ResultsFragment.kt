package com.college.portal.ui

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
import com.college.portal.databinding.FragmentResultsBinding
import com.college.portal.model.StudentResultData
import com.college.portal.network.RetrofitClient
import com.college.portal.util.DemoDataProvider
import com.college.portal.util.MarksheetPdfGenerator
import com.college.portal.util.SessionManager
import kotlinx.coroutines.launch

class ResultsFragment : Fragment() {

    private var _binding: FragmentResultsBinding? = null
    private val binding get() = _binding!!
    private lateinit var subjectAdapter: SubjectMarkAdapter
    private var currentResult: StudentResultData? = null

    private val examOptions = listOf("PreTest_2026", "Test_2026", "HalfYearly_2026", "Annual_2026")
    private val groupOptions = listOf("Science", "Humanities", "Business Studies", "BMT")

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentResultsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val sessionManager = SessionManager(requireContext())
        val isGuest = sessionManager.isGuest()
        val student = sessionManager.getStudent()

        binding.spinnerExam.adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            examOptions
        )
        binding.spinnerGroup.adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            groupOptions
        )

        val defaultRoll = if (isGuest) "2026101" else student.studentId
        val defaultGroup = if (isGuest) "Science" else student.groupStream

        binding.etSearchRoll.setText(defaultRoll)
        val groupIdx = groupOptions.indexOfFirst {
            it.equals(defaultGroup, ignoreCase = true)
        }
        if (groupIdx >= 0) binding.spinnerGroup.setSelection(groupIdx)

        subjectAdapter = SubjectMarkAdapter(emptyList())
        binding.rvSubjects.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = subjectAdapter
            addItemDecoration(DividerItemDecoration(requireContext(), DividerItemDecoration.VERTICAL))
        }

        binding.btnFetchResult.setOnClickListener {
            val roll = binding.etSearchRoll.text?.toString()?.trim().orEmpty()
            val selectedGroup = binding.spinnerGroup.selectedItem.toString()
            val selectedExam = binding.spinnerExam.selectedItem.toString()

            if (roll.isEmpty()) {
                Toast.makeText(requireContext(), "Enter a Student Roll", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            fetchResult(roll, selectedGroup, selectedExam)
        }

        binding.btnDownloadPdf.setOnClickListener {
            val res = currentResult ?: return@setOnClickListener
            val path = MarksheetPdfGenerator.generateAndSaveMarksheet(requireContext(), res)
            if (path != null) {
                Toast.makeText(
                    requireContext(),
                    "Marksheet PDF saved to $path",
                    Toast.LENGTH_LONG
                ).show()
            } else {
                Toast.makeText(
                    requireContext(),
                    "Failed to export PDF",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        fetchResult(defaultRoll, defaultGroup, examOptions.first())
    }

    private fun fetchResult(roll: String, group: String, exam: String) {
        binding.progressResult.visibility = View.VISIBLE
        binding.cardMarksheet.visibility = View.GONE

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                if (RetrofitClient.isAppsScriptConfigured) {
                    val response = RetrofitClient.appsScriptService.getStudentResult(
                        roll = roll,
                        group = group,
                        exam = exam
                    )
                    if (response.success && response.data != null) {
                        bindMarksheet(response.data)
                    } else {
                        Toast.makeText(
                            requireContext(),
                            response.message ?: "Result not found",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                } else {
                    val demoRes = DemoDataProvider.getDemoResult(roll, group, exam)
                    bindMarksheet(demoRes)
                }
            } catch (e: Exception) {
                Toast.makeText(
                    requireContext(),
                    "Error loading result: ${e.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            } finally {
                binding.progressResult.visibility = View.GONE
            }
        }
    }

    private fun bindMarksheet(data: StudentResultData) {
        currentResult = data
        binding.cardMarksheet.visibility = View.VISIBLE
        binding.tvResStudentName.text = data.name
        binding.tvResStudentMeta.text =
            "Roll: ${data.roll} • ${data.group} • Session: ${data.session ?: "2025-2026"}"
        binding.tvResStatusBadge.text = data.status.uppercase()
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
