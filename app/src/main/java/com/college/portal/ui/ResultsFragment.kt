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
import com.college.portal.data.SupabaseRepository
import com.college.portal.util.MarksheetPdfGenerator
import com.college.portal.util.SessionManager
import kotlinx.coroutines.launch

class ResultsFragment : Fragment() {

    private var _binding: FragmentResultsBinding? = null
    private val binding get() = _binding!!
    private lateinit var subjectAdapter: SubjectMarkAdapter
    private var currentResult: StudentResultData? = null

    private val examOptions = listOf("1st Terminal", "2nd Terminal", "Test", "Final")
    private val groupOptions = listOf("Science", "Humanities", "Business Studies", "BMT")
    private val classOptions = listOf("HSC 1st Year", "HSC 2nd Year", "HSC", "BMT")
    private val branchOptions = listOf("HSC", "BM")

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
        binding.spinnerGroup.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, groupOptions)
        binding.spinnerClass.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, classOptions)
        binding.spinnerBranch.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, branchOptions)

        val defaultRoll = if (isGuest) "" else student.studentId
        val defaultGroup = if (isGuest) "Science" else student.groupStream

        binding.etSearchRoll.setText(defaultRoll)
        if (!isGuest) binding.etSearchYear.setText(student.sessionYear)
        val classIdx = classOptions.indexOfFirst { it.equals(student.classYear, true) }
        if (!isGuest && classIdx >= 0) binding.spinnerClass.setSelection(classIdx)
        val branchIdx = branchOptions.indexOfFirst { it.equals(if (student.groupStream.equals("BMT", true)) "BM" else "HSC", true) }
        if (!isGuest && branchIdx >= 0) binding.spinnerBranch.setSelection(branchIdx)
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
            val selectedClass = binding.spinnerClass.selectedItem.toString()
            val selectedBranch = binding.spinnerBranch.selectedItem.toString()
            val selectedYear = binding.etSearchYear.text?.toString()?.trim().orEmpty()

            if (roll.isEmpty()) {
                Toast.makeText(requireContext(), "Enter a Student Roll", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            fetchResult(roll, selectedGroup, selectedExam, selectedClass, selectedYear, selectedBranch)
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

        if (defaultRoll.isNotBlank()) fetchResult(defaultRoll, defaultGroup, examOptions.first(), student.classYear.orEmpty(), student.sessionYear, if (student.groupStream.equals("BMT", true)) "BM" else "HSC")
    }

    private fun fetchResult(roll: String, group: String, exam: String, className: String = "", year: String = "", branch: String = "") {
        binding.progressResult.visibility = View.VISIBLE
        binding.cardMarksheet.visibility = View.GONE

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val result = SupabaseRepository.getPublishedResult(roll, exam, group, className, year, branch)
                bindMarksheet(result)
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
