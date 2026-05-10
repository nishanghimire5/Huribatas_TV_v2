package com.huribatas.tv

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide

class PlayerListAdapter(
    private val ctx: Context,
    private val onClick: (Int) -> Unit
) : RecyclerView.Adapter<PlayerListAdapter.VH>() {

    private var items: List<Channel> = emptyList()
    private var currentIndex = 0

    fun submit(list: List<Channel>, current: Int) {
        items = list
        currentIndex = current
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_player_list, parent, false)
        return VH(v)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val ch = items[position]
        holder.number.text = "${position + 1}"
        holder.name.text = ch.name
        holder.category.text = ch.category
        Glide.with(holder.itemView).load(ch.logo).into(holder.logo)
        holder.star.visibility = if (Prefs.isFavorite(ctx, ch.id)) View.VISIBLE else View.GONE
        holder.itemView.isSelected = (position == currentIndex)
        holder.itemView.setOnClickListener { onClick(position) }
    }

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val number: TextView = v.findViewById(R.id.plNumber)
        val logo: ImageView = v.findViewById(R.id.plLogo)
        val name: TextView = v.findViewById(R.id.plName)
        val category: TextView = v.findViewById(R.id.plCategory)
        val star: ImageView = v.findViewById(R.id.plStar)
        init { v.isFocusable = true }
    }
}
