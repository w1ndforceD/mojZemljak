package com.example.mojzemljak

import android.graphics.Color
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

        if (item.isDomestic) {
            holder.tvStatusDot.text = "✓"
            holder.tvStatusDot.setTextColor(Color.parseColor("#10B981"))
            holder.tvOwnershipLabel.text = "Domaće vlasništvo"
            holder.tvOwnershipLabel.setTextColor(Color.parseColor("#34D399"))
        } else {
            holder.tvStatusDot.text = "✕"
            holder.tvStatusDot.setTextColor(Color.parseColor("#EF4444"))
            holder.tvOwnershipLabel.text = "Strani vlasnik"
            holder.tvOwnershipLabel.setTextColor(Color.parseColor("#F87171"))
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