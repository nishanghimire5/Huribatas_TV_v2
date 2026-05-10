package com.huribatas.tv

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide

class ChannelAdapter(
    private val ctx: Context,
    private val onClick: (Channel) -> Unit
) : ListAdapter<Channel, ChannelAdapter.VH>(DIFF) {

    fun submit(list: List<Channel>) = submitList(list)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_channel, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val ch = getItem(position)
        holder.name.text = ch.name
        Glide.with(holder.itemView).load(ch.logo).into(holder.logo)
        holder.star.visibility = if (Prefs.isFavorite(ctx, ch.id)) View.VISIBLE else View.GONE
        holder.itemView.setOnClickListener { onClick(ch) }
    }

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val logo: ImageView = v.findViewById(R.id.logo)
        val name: TextView = v.findViewById(R.id.name)
        val star: ImageView = v.findViewById(R.id.star)
        init { v.isFocusable = true }
    }

    companion object {
        val DIFF = object : DiffUtil.ItemCallback<Channel>() {
            override fun areItemsTheSame(o: Channel, n: Channel) = o.id == n.id
            override fun areContentsTheSame(o: Channel, n: Channel) = o == n
        }
    }
}
