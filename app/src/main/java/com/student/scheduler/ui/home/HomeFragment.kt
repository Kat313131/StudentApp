package com.student.scheduler.ui.home

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.student.scheduler.R
import com.student.scheduler.StudentApplication
import com.student.scheduler.adapters.LessonAdapter
import com.student.scheduler.adapters.TaskAdapter
import com.student.scheduler.adapters.WeekDayAdapter
import com.student.scheduler.viewmodel.HomeViewModel

/** "Сегодня" — today's (or the picked day's) lessons plus upcoming tasks, all from Room. */
class HomeFragment : Fragment(R.layout.fragment_home) {

    private val viewModel: HomeViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val recyclerWeekDays = view.findViewById<RecyclerView>(R.id.recycler_week_days)
        val recyclerLessons = view.findViewById<RecyclerView>(R.id.recycler_lessons)
        val recyclerTasks = view.findViewById<RecyclerView>(R.id.recycler_tasks)
        val textNoLessons = view.findViewById<TextView>(R.id.text_no_lessons)
        val textNoTasks = view.findViewById<TextView>(R.id.text_no_tasks)
        val textLessonsHeader = view.findViewById<TextView>(R.id.text_lessons_header)

        // Имя, указанное при регистрации.
        val session = (requireActivity().application as StudentApplication).session
        view.findViewById<TextView>(R.id.text_greeting).text = "Привет, ${session.displayName}! 👋"

        recyclerLessons.layoutManager = LinearLayoutManager(requireContext())
        recyclerTasks.layoutManager = LinearLayoutManager(requireContext())

        viewModel.lessonsHeader.observe(viewLifecycleOwner) { header ->
            textLessonsHeader.text = header
        }

        viewModel.weekDays.observe(viewLifecycleOwner) { days ->
            recyclerWeekDays.adapter = WeekDayAdapter(days) { position ->
                viewModel.selectDay(position)
            }
        }

        viewModel.todayLessons.observe(viewLifecycleOwner) { lessons ->
            recyclerLessons.adapter = LessonAdapter(lessons)
            val hasLessons = lessons.isNotEmpty()
            recyclerLessons.visibility = if (hasLessons) View.VISIBLE else View.GONE
            textNoLessons.visibility = if (hasLessons) View.GONE else View.VISIBLE
        }

        val taskAdapter = TaskAdapter(
            onCheckedChange = { taskId, isChecked ->
                viewModel.onTaskCheckedChanged(taskId, isChecked)
            }
        )
        recyclerTasks.adapter = taskAdapter

        viewModel.todayTasks.observe(viewLifecycleOwner) { tasks ->
            taskAdapter.submitList(tasks)
            val hasTasks = tasks.isNotEmpty()
            recyclerTasks.visibility = if (hasTasks) View.VISIBLE else View.GONE
            textNoTasks.visibility = if (hasTasks) View.GONE else View.VISIBLE
        }
    }
}
