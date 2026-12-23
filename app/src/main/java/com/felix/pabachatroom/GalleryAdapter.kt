package com.felix.pabachatroom

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.felix.pabachatroom.databinding.ItemGalleryBinding

class GalleryAdapter(
    private var images: List<GalleryItem>
) : RecyclerView.Adapter<GalleryAdapter.GalleryViewHolder>() {

    class GalleryViewHolder(val binding: ItemGalleryBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GalleryViewHolder {
        val binding = ItemGalleryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return GalleryViewHolder(binding)
    }

    override fun onBindViewHolder(holder: GalleryViewHolder, position: Int) {
        val item = images[position]
        holder.binding.tvSenderGallery.text = item.sender
        Glide.with(holder.itemView.context)
            .load(item.url)
            .into(holder.binding.imgGallery)
    }

    override fun getItemCount(): Int = images.size

    fun updateData(newImages: List<GalleryItem>) {
        images = newImages
        notifyDataSetChanged()
    }
}