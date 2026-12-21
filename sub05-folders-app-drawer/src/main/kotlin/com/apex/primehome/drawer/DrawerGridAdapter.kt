package com.apex.primehome.drawer

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView

/**
 * Diff-backed [RecyclerView.Adapter] for the app drawer grid.
 */
class DrawerGridAdapter(
    private val onAppClick: (DrawerAppEntry) -> Unit,
    private val onAppLongClick: (DrawerAppEntry) -> Boolean = { false }
) : ListAdapter<DrawerAppEntry, DrawerGridAdapter.ViewHolder>(DIFF_CALLBACK) {

    var showLabels: Boolean = true
        set(value) {
            field = value
            notifyDataSetChanged()
        }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_drawer_app, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position), showLabels, onAppClick, onAppLongClick)
    }

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val icon: ImageView = itemView.findViewById(R.id.drawer_app_icon)
        private val label: TextView = itemView.findViewById(R.id.drawer_app_label)

        fun bind(
            entry: DrawerAppEntry,
            showLabels: Boolean,
            onClick: (DrawerAppEntry) -> Unit,
            onLongClick: (DrawerAppEntry) -> Boolean
        ) {
            label.text = entry.label
            label.visibility = if (showLabels) View.VISIBLE else View.GONE
            icon.contentDescription = entry.label
            itemView.setOnClickListener { onClick(entry) }
            itemView.setOnLongClickListener { onLongClick(entry) }
        }
    }

    private companion object {
        val DIFF_CALLBACK = object : DiffUtil.ItemCallback<DrawerAppEntry>() {
            override fun areItemsTheSame(oldItem: DrawerAppEntry, newItem: DrawerAppEntry): Boolean =
                oldItem.componentKey == newItem.componentKey

            override fun areContentsTheSame(oldItem: DrawerAppEntry, newItem: DrawerAppEntry): Boolean =
                oldItem == newItem
        }
    }
}
