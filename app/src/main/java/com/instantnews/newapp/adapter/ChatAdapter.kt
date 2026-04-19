package com.instantnews.newapp.adapter



import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.instantnews.newapp.data.model.ChatMessage
import com.instantnews.newapp.databinding.ItemChatUserBinding
import com.instantnews.newapp.databinding.ItemChatAiBinding

class ChatAdapter : ListAdapter<ChatMessage, RecyclerView.ViewHolder>(DIFF) {

    companion object {
        const val TYPE_USER = 0
        const val TYPE_AI   = 1
        val DIFF = object : DiffUtil.ItemCallback<ChatMessage>() {
            override fun areItemsTheSame(a: ChatMessage, b: ChatMessage) = a.timestamp == b.timestamp
            override fun areContentsTheSame(a: ChatMessage, b: ChatMessage) = a == b
        }
    }

    override fun getItemViewType(position: Int) =
        if (getItem(position).role == "user") TYPE_USER else TYPE_AI

    inner class UserVH(val b: ItemChatUserBinding)  : RecyclerView.ViewHolder(b.root)
    inner class AiVH(val b: ItemChatAiBinding)       : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return if (viewType == TYPE_USER)
            UserVH(ItemChatUserBinding.inflate(LayoutInflater.from(parent.context), parent, false))
        else
            AiVH(ItemChatAiBinding.inflate(LayoutInflater.from(parent.context), parent, false))
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val msg = getItem(position)
        when (holder) {
            is UserVH -> holder.b.tvMessage.text = msg.content
            is AiVH   -> holder.b.tvMessage.text = msg.content
        }
    }
}