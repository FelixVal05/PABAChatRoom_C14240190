package com.felix.pabachatroom

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.felix.pabachatroom.databinding.BubbleLeftBinding
import com.felix.pabachatroom.databinding.BubbleRightBinding

class ChatAdapter (private var messages: List<ChatMessage>, private var currentUser: String) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    companion object{
        private const val VIEW_TYPE_RIGHT = 1
        private const val VIEW_TYPE_LEFT = 2
    }

    class RightViewHolder(val binding: BubbleRightBinding) : RecyclerView.ViewHolder(binding.root)
    class LeftViewHolder(val binding: BubbleLeftBinding) : RecyclerView.ViewHolder(binding.root)

    override fun getItemViewType(position: Int): Int {
        val item = messages[position]
        return if (item.sender.equals(currentUser, ignoreCase = true) && currentUser.isNotEmpty()) {
            VIEW_TYPE_RIGHT
        }
        else{
            VIEW_TYPE_LEFT
        }
    }

    override fun getItemCount(): Int = messages.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == VIEW_TYPE_RIGHT){
            val binding = BubbleRightBinding.inflate(inflater,parent,false)
            RightViewHolder(binding)
        } else{
            val binding = BubbleLeftBinding.inflate(inflater,parent,false)
            LeftViewHolder(binding)
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val item = messages[position]
        val bubbleColor = try{
            Color.parseColor(item.color)
        } catch (e: Exception){
            Color.parseColor("#DBEAFE")
        }

        when (holder) {
            is RightViewHolder -> {
                holder.binding.tvMessageRight.text = item.message
                holder.binding.cardBubbleRight.setBackgroundColor(bubbleColor)
            }
            is LeftViewHolder -> {
                holder.binding.tvSenderLeft.text = item.sender
                holder.binding.tvMessageLeft.text = item.message
                holder.binding.cardBubbleLeft.setBackgroundColor(bubbleColor)
            }
        }
    }

    fun updateData(newMessages: List<ChatMessage>, user: String){
        messages = newMessages
        currentUser = user
        notifyDataSetChanged()
    }
}