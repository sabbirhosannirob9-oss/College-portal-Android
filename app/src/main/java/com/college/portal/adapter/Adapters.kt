package com.college.portal.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.college.portal.R
import com.college.portal.databinding.ItemNoticeBinding
import com.college.portal.databinding.ItemScheduleBinding
import com.college.portal.databinding.ItemSliderImageBinding
import com.college.portal.databinding.ItemSubjectMarkBinding
import com.college.portal.model.NoticeItem
import com.college.portal.model.RoutineItem
import com.college.portal.model.SubjectMark
import com.college.portal.model.TeacherProfile
import com.college.portal.util.MediaUrlResolver
import com.college.portal.databinding.ItemTeacherProfileBinding

class ScheduleAdapter(private var items: List<RoutineItem>) :
    RecyclerView.Adapter<ScheduleAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemScheduleBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemScheduleBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.binding.tvDayBadge.text = "${item.dayOfWeek} • Period ${item.periodNumber}"
        holder.binding.tvTimeSlot.text = item.timeSlot
        holder.binding.tvSubjectName.text = item.subjectName
        holder.binding.tvTeacherRoom.text = "${item.teacherName} • ${item.roomNumber}"
    }

    override fun getItemCount(): Int = items.size

    fun updateData(newItems: List<RoutineItem>) {
        items = newItems
        notifyDataSetChanged()
    }
}

class SubjectMarkAdapter(private var items: List<SubjectMark>) :
    RecyclerView.Adapter<SubjectMarkAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemSubjectMarkBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemSubjectMarkBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.binding.tvSubjectTitle.text = item.name
        holder.binding.tvSubjectMark.text = if (item.paperOne.isNotBlank() || item.paperTwo.isNotBlank()) {
            listOf(
                item.paperOne.takeIf { it.isNotBlank() }?.let { "1st: $it" },
                item.paperTwo.takeIf { it.isNotBlank() }?.let { "2nd: $it" }
            ).filterNotNull().joinToString(" • ") +
                (if (item.mark.isNotBlank()) "  |  Total: ${item.mark}" else "")
        } else {
            item.mark
        }
        holder.binding.tvSubjectGrade.text = if (item.gradePoint.isNotBlank()) "${item.grade} (GP ${item.gradePoint})" else item.grade
        holder.binding.tvOptionalTag.visibility =
            if (item.isOptional) View.VISIBLE else View.GONE
    }

    override fun getItemCount(): Int = items.size

    fun updateData(newItems: List<SubjectMark>) {
        items = newItems
        notifyDataSetChanged()
    }
}

class NoticeAdapter(
    private var items: List<NoticeItem>,
    private val onAttachmentClick: (String) -> Unit
) : RecyclerView.Adapter<NoticeAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemNoticeBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemNoticeBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.binding.tvNoticeCategory.text = (item.category ?: "NOTICE").uppercase()
        holder.binding.tvNoticeDate.text = item.publishedAt?.take(10) ?: ""
        holder.binding.tvNoticeTitle.text = item.title
        holder.binding.tvNoticeBody.text = item.body

        val url = item.attachmentUrl
        if (!url.isNullOrBlank()) {
            holder.binding.btnViewAttachment.visibility = View.VISIBLE
            holder.binding.btnViewAttachment.setOnClickListener { onAttachmentClick(url) }
        } else {
            holder.binding.btnViewAttachment.visibility = View.GONE
        }
    }

    override fun getItemCount(): Int = items.size

    fun updateData(newItems: List<NoticeItem>) {
        items = newItems
        notifyDataSetChanged()
    }
}

class ImageSliderAdapter(private val imageUrls: List<String>) :
    RecyclerView.Adapter<ImageSliderAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemSliderImageBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemSliderImageBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        Glide.with(holder.binding.ivSliderPhoto.context)
            .load(MediaUrlResolver.direct(imageUrls[position]))
            .placeholder(R.drawable.bg_badge_pill)
            .centerCrop()
            .into(holder.binding.ivSliderPhoto)
    }

    override fun getItemCount(): Int = imageUrls.size
}


class TeacherProfileAdapter(private val items: List<TeacherProfile>) :
    RecyclerView.Adapter<TeacherProfileAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemTeacherProfileBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemTeacherProfileBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        with(holder.binding) {
            tvTeacherName.text = item.fullName
            tvTeacherDesignation.text = item.designation
            tvTeacherDepartment.text = if (item.department.isBlank()) "" else "Department: ${item.department}"
            tvTeacherQualification.text = if (item.qualification.isBlank()) "" else "Qualification: ${item.qualification}"
            tvTeacherSubject.text = if (item.subject.isBlank()) "" else "Subject: ${item.subject}"
            tvTeacherContact.text = listOf(item.phone, item.email).filter { it.isNotBlank() }.joinToString("  •  ")
            Glide.with(ivTeacherPhoto.context)
                .load(item.imageUrl.takeIf { it.startsWith("https://") }?.let { MediaUrlResolver.direct(it) })
                .placeholder(R.drawable.bg_badge_pill)
                .centerCrop()
                .into(ivTeacherPhoto)
        }
    }

    override fun getItemCount(): Int = items.size
}
