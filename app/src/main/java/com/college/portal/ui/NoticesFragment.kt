package com.college.portal.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.college.portal.adapter.NoticeAdapter
import com.college.portal.databinding.FragmentNoticesBinding
import com.college.portal.data.SupabaseRepository
import com.college.portal.util.SessionManager
import kotlinx.coroutines.launch

class NoticesFragment : Fragment() {

    private var _binding: FragmentNoticesBinding? = null
    private val binding get() = _binding!!
    private lateinit var adapter: NoticeAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentNoticesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = NoticeAdapter(emptyList()) { attachmentUrl ->
            try {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(attachmentUrl))
                startActivity(intent)
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Cannot open attachment URL", Toast.LENGTH_SHORT).show()
            }
        }

        binding.rvNotices.layoutManager = LinearLayoutManager(requireContext())
        binding.rvNotices.adapter = adapter

        loadNotices()
    }

    private fun loadNotices() {
        binding.progressNotices.visibility = View.VISIBLE
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val token = SessionManager(requireContext()).accessToken().takeIf { it.isNotBlank() }
                val notices = SupabaseRepository.getNotices(token)
                adapter.updateData(notices)
            } catch (e: Exception) {
                Toast.makeText(requireContext(), e.message ?: "Notice load failed", Toast.LENGTH_LONG).show()
                adapter.updateData(emptyList())
            } finally {
                binding.progressNotices.visibility = View.GONE
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
