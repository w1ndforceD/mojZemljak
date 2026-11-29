package com.example.mojzemljak

import androidx.core.content.ContextCompat
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class ProductAdapter(
    private var items: List<LocalProductItem>,
    private val onItemClick: (LocalProductItem) -> Unit
) : RecyclerView.Adapter<ProductAdapter.ProductViewHolder>() {

    class ProductViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvStatusDot: TextView = view.findViewById(R.id.tvItemStatusDot)
        val tvName: TextView = view.findViewById(R.id.tvItemName)
        val tvBrandCategory: TextView = view.findViewById(R.id.tvItemBrandCategory)
        val tvOwnershipLabel: TextView = view.findViewById(R.id.tvItemOwnershipLabel)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProductViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_product, parent, false)
        return ProductViewHolder(view)
    }

    override fun onBindViewHolder(holder: ProductViewHolder, position: Int) {
        val item = items[position]
        holder.tvName.text = item.name
        holder.tvBrandCategory.text = "${item.brand} • ${item.category}"

        val context = holder.itemView.context
        if (item.isDomestic) {
            holder.tvStatusDot.text = "✓"
            holder.tvStatusDot.setTextColor(ContextCompat.getColor(context, R.color.mz_green))
            holder.tvStatusDot.setBackgroundResource(R.drawable.bg_icon_badge)
            holder.tvOwnershipLabel.text = "Domaće vlasništvo"
            holder.tvOwnershipLabel.setTextColor(ContextCompat.getColor(context, R.color.mz_green_light))
            holder.tvOwnershipLabel.setBackgroundResource(R.drawable.bg_pill_green)
        } else {
            holder.tvStatusDot.text = "✕"
            holder.tvStatusDot.setTextColor(ContextCompat.getColor(context, R.color.mz_red))
            holder.tvStatusDot.setBackgroundResource(R.drawable.bg_icon_badge_red)
            holder.tvOwnershipLabel.text = "Strani vlasnik"
            holder.tvOwnershipLabel.setTextColor(ContextCompat.getColor(context, R.color.mz_red_light))
            holder.tvOwnershipLabel.setBackgroundResource(R.drawable.bg_pill_red)
        }

        holder.itemView.setOnClickListener {
            onItemClick(item)
        }
    }

    override fun getItemCount(): Int = items.size

    fun updateData(newItems: List<LocalProductItem>) {
        items = newItems
        notifyDataSetChanged()
    }
}