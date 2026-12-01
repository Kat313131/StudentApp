package com.student.scheduler.ui.users

import android.app.AlertDialog
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.student.scheduler.R
import com.student.scheduler.StudentApplication
import com.student.scheduler.adapters.UserAdapter
import com.student.scheduler.data.database.UserEntity
import com.student.scheduler.data.database.UserRole
import com.student.scheduler.data.database.isAdmin
import com.student.scheduler.viewmodel.UsersViewModel

/** «Пользователи» — только для администратора: смена роли и удаление учётных записей. */
class UsersFragment : Fragment(R.layout.fragment_users) {

    private val viewModel: UsersViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Защита на случай, если экран открыт не из настроек (например, после восстановления состояния).
        if (!(requireActivity().application as StudentApplication).session.isAdmin) {
            findNavController().popBackStack()
            return
        }

        val recycler = view.findViewById<RecyclerView>(R.id.recycler_users)
        recycler.layoutManager = LinearLayoutManager(requireContext())
        val adapter = UserAdapter(viewModel.currentUserId) { user -> showActions(user) }
        recycler.adapter = adapter

        viewModel.users.observe(viewLifecycleOwner) { adapter.submitList(it) }
    }

    private fun showActions(user: UserEntity) {
        if (user.id == viewModel.currentUserId) {
            toast("Свою учётную запись менять нельзя")
            return
        }
        val roleAction = if (user.isAdmin()) "Сделать обычным пользователем" else "Сделать администратором"
        AlertDialog.Builder(requireContext())
            .setTitle(user.displayName)
            .setItems(arrayOf(roleAction, "Удалить пользователя")) { _, which ->
                when (which) {
                    0 -> {
                        val newRole = if (user.isAdmin()) UserRole.USER else UserRole.ADMIN
                        viewModel.setRole(user.id, newRole) { error -> error?.let { toast(it) } }
                    }
                    1 -> confirmDelete(user)
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun confirmDelete(user: UserEntity) {
        AlertDialog.Builder(requireContext())
            .setTitle("Удалить пользователя?")
            .setMessage("«${user.displayName}» и все его задания будут удалены без возможности восстановления.")
            .setPositiveButton("Удалить") { _, _ ->
                viewModel.deleteUser(user.id) { error -> error?.let { toast(it) } }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun toast(text: String) = Toast.makeText(requireContext(), text, Toast.LENGTH_SHORT).show()
}
