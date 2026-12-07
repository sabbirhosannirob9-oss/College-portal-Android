package com.college.portal.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.college.portal.R
import com.college.portal.adapter.ScheduleAdapter
import com.college.portal.databinding.FragmentScheduleBinding
import com.college.portal.model.RoutineItem
import com.college.portal.network.RetrofitClient
import com.college.portal.util.DemoDataProvider
import com.college.portal.util.SessionManager
import kotlinx.coroutines.launch

class ScheduleFragment : Fragment() {

    private var _binding: FragmentScheduleBinding? = null
    private val binding get() = _binding!!
    private lateinit var adapter: ScheduleAdapter
    private var allRoutines: List<RoutineItem> = emptyList()
    private var activeGroup: String = "Science"
    private var activeDay: String = "ALL"

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentScheduleBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val student = SessionManager(requireContext()).getStudent()
        activeGroup = student.groupStream

        when (activeGroup.lowercase()) {
            "humanities" -> binding.chipStreamHumanities.isChecked = true
            "business studies" -> binding.chipStreamBusiness.isChecked = true
            "bmt" -> binding.chipStreamBmt.isChecked = true
            else -> binding.chipStreamScience.isChecked = true
        }

        adapter = ScheduleAdapter(emptyList())
        binding.rvSchedule.layoutManager = LinearLayoutManager(requireContext())
        binding.rvSchedule.adapter = adapter

        binding.chipGroupStreams.setOnCheckedStateChangeListener { _, checkedIds ->
            activeGroup = when (checkedIds.firstOrNull()) {
                R.id.chipStreamHumanities -> "Humanities"
                R.id.chipStreamBusiness -> "Business Studies"
                R.id.chipStreamBmt -> "BMT"
                else -> "Science"
            }
            fetchRoutines(activeGroup)
        }

        binding.chipGroupDays.setOnCheckedStateChangeListener { _, checkedIds ->
            activeDay = when (checkedIds.firstOrNull()) {
                R.id.chipSun -> "Sunday"
                R.id.chipMon -> "Monday"
                R.id.chipTue -> "Tuesday"
                R.id.chipWed -> "Wednesday"
                R.id.chipThu -> "Thursday"
                else -> "ALL"
            }
            applyDayFilter()
        }

        fetchRoutines(activeGroup)
    }

    private fun fetchRoutines(group: String) {
        binding.tvScheduleGroupSubtitle.text = "Routine for $group Group/Trade"
        binding.progressSchedule.visibility = View.VISIBLE
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                allRoutines = if (RetrofitClient.isSupabaseConfigured) {
                    RetrofitClient.supabaseService.getRoutines("eq.$group")
                } else {
                    DemoDataProvider.getDemoRoutines(group)
                }
                applyDayFilter()
            } catch (e: Exception) {
                allRoutines = DemoDataProvider.getDemoRoutines(group)
                applyDayFilter()
            } finally {
                binding.progressSchedule.visibility = View.GONE
            }
        }
    }

    private fun applyDayFilter() {
        if (activeDay == "ALL") {
            adapter.updateData(allRoutines)
        } else {
            adapter.updateData(allRoutines.filter { it.dayOfWeek.equals(activeDay, ignoreCase = true) })
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
