package com.aspartame.remindme.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.aspartame.remindme.AppSettings
import com.aspartame.remindme.R
import com.aspartame.remindme.TimeFormatters
import com.aspartame.remindme.data.ReminderEntity
import com.aspartame.remindme.databinding.ItemReminderBinding
import com.aspartame.remindme.scheduler.RepeatType

class ReminderListAdapter(
    private val onReminderClicked: (ReminderEntity) -> Unit,
    private val onDeleteClicked: (ReminderEntity) -> Unit
) : RecyclerView.Adapter<ReminderListAdapter.ReminderViewHolder>() {

    private var items: List<ReminderEntity> = emptyList()

    fun submitList(reminders: List<ReminderEntity>) {
        items = reminders
        notifyDataSetChanged()
    }

    fun refreshPresentation() {
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ReminderViewHolder {
        val binding = ItemReminderBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ReminderViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ReminderViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class ReminderViewHolder(
        private val binding: ItemReminderBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(reminder: ReminderEntity) {
            val context = binding.root.context
            val dateTime = TimeFormatters.formatDateTime(context, reminder.triggerAtMillis)

            binding.reminderDescription.text =
                reminder.description.ifBlank { context.getString(R.string.no_description) }
            binding.reminderDateTime.text = dateTime
            binding.reminderRepeat.text = when (RepeatType.fromStoredValue(reminder.repeatType)) {
                RepeatType.ONE_TIME -> context.getString(R.string.repeat_one_time)
                RepeatType.DAILY -> context.getString(R.string.repeat_daily)
                RepeatType.WEEKLY -> context.getString(R.string.repeat_weekly)
                RepeatType.MONTHLY -> context.getString(R.string.repeat_monthly)
                RepeatType.CUSTOM -> context.getString(
                    R.string.repeat_custom_template,
                    formatCustom(reminder.repeatIntervalMillis ?: 0L)
                )
            }

            binding.reminderStatus.text = if (reminder.awaitingAcknowledgement) {
                context.getString(R.string.status_waiting_acknowledgement)
            } else if (reminder.enabled) {
                context.getString(R.string.status_scheduled)
            } else {
                context.getString(R.string.status_done)
            }

            binding.root.setOnClickListener { onReminderClicked(reminder) }
            binding.deleteButton.setOnClickListener { onDeleteClicked(reminder) }
        }
    }

    private fun formatCustom(intervalMillis: Long): String {
        val totalHours = intervalMillis / (60L * 60L * 1000L)
        val days = totalHours / 24L
        val hours = totalHours % 24L
        return buildList {
            if (days > 0) add("$days d")
            if (hours > 0) add("$hours h")
        }.joinToString(" ").ifBlank { "0 h" }
    }
}
