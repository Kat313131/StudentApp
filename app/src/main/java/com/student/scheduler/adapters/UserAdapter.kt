package com.student.scheduler.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.student.scheduler.R
import com.student.scheduler.data.database.UserEntity
import com.student.scheduler.data.database.roleLabel

class UserAdapter(
    private val currentUserId: Long,
    private val onUserClick: (UserEntity) -> Unit
) : ListAdapter<UserEntity, UserAdapter.UserViewHolder>(DIFF) {

    class UserViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val name: TextView = itemView.findViewById(R.id.text_user_name)
        val details: TextView = itemView.findViewById(R.id.text_user_details)
        val you: TextView = itemView.findViewById(R.id.text_you)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): UserViewHolder =
        UserViewHolder(LayoutInflater.from(parent.context).inflate(R.layout.item_user, parent, false))

    override fun onBindViewHolder(holder: UserViewHolder, position: Int) {
        val user = getItem(position)
        holder.name.text = user.displayName
        holder.details.text = "@${user.login} · ${user.roleLabel()}"
        holder.you.visibility = if (user.id == currentUserId) View.VISIBLE else View.GONE
        holder.itemView.setOnClickListener { onUserClick(user) }
    }

    private companion object {
        val DIFF = object : DiffUtil.ItemCallback<UserEntity>() {
            override fun areItemsTheSame(a: UserEntity, b: UserEntity) = a.id == b.id
            override fun areContentsTheSame(a: UserEntity, b: UserEntity) = a == b
        }
    }
}
