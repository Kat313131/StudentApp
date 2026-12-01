package com.student.scheduler.adapters

import android.graphics.Paint
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.student.scheduler.R
import com.student.scheduler.model.TaskUi

/**
 * ListAdapter + DiffUtil: когда задание отмечают выполненным, Room присылает список с новым порядком
 * (выполненные — внизу), и карточка плавно «уезжает» вниз, не сбрасывая прокрутку.
 */
class TaskAdapter(
    private val onCheckedChange: (taskId: Long, isChecked: Boolean) -> Unit,
    private val onItemClick: ((taskId: Long) -> Unit)? = null,
    private val onItemLongClick: ((taskId: Long) -> Unit)? = null
) : ListAdapter<TaskUi, TaskAdapter.TaskViewHolder>(DIFF) {

    inner class TaskViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val checkbox: CheckBox = itemView.findViewById(R.id.checkbox_done)
        val title: TextView = itemView.findViewById(R.id.text_task_title)
        val due: TextView = itemView.findViewById(R.id.text_due_label)
        val tag: TextView = itemView.findViewById(R.id.text_tag)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TaskViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_task_card, parent, false)
        return TaskViewHolder(view)
    }

    override fun onBindViewHolder(holder: TaskViewHolder, position: Int) {
        val task = getItem(position)

        holder.title.text = task.title
        holder.due.text = task.dueLabel
        holder.tag.text = task.tagName

        val pill = holder.tag.background.mutate() as GradientDrawable
        pill.setColor(holder.itemView.context.getColor(task.tagColor))

        applyDoneStyle(holder, task.isDone)

        holder.checkbox.setOnCheckedChangeListener(null)
        holder.checkbox.isChecked = task.isDone
        holder.checkbox.setOnCheckedChangeListener { _, isChecked ->
            applyDoneStyle(holder, isChecked)
            onCheckedChange(task.id, isChecked)
        }

        holder.itemView.setOnClickListener { onItemClick?.invoke(task.id) }
        holder.itemView.setOnLongClickListener {
            onItemLongClick?.invoke(task.id)
            onItemLongClick != null
        }
    }

    private fun applyDoneStyle(holder: TaskViewHolder, isDone: Boolean) {
        if (isDone) {
            holder.title.paintFlags = holder.title.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
        } else {
            holder.title.paintFlags = holder.title.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
        }
        holder.title.alpha = if (isDone) 0.5f else 1f
        holder.due.alpha = if (isDone) 0.5f else 1f
    }

    private companion object {
        val DIFF = object : DiffUtil.ItemCallback<TaskUi>() {
            override fun areItemsTheSame(a: TaskUi, b: TaskUi) = a.id == b.id
            override fun areContentsTheSame(a: TaskUi, b: TaskUi) = a == b
        }
    }
}