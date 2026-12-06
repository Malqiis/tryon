package com.fyp.artryon

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.fyp.artryon.databinding.ItemClothBinding
import com.fyp.artryon.databinding.ItemThumbBinding

private object ClothDiff : DiffUtil.ItemCallback<Cloth>() {
    override fun areItemsTheSame(a: Cloth, b: Cloth) = a.id == b.id
    override fun areContentsTheSame(a: Cloth, b: Cloth) = a == b
}

/** Big cards for the catalog screen. */
class ClothAdapter(private val onClick: (Cloth) -> Unit) :
    ListAdapter<Cloth, ClothAdapter.VH>(ClothDiff) {

    class VH(val b: ItemClothBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemClothBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val c = getItem(position)
        holder.b.name.text = c.name
        holder.b.category.text = c.category.replaceFirstChar { it.uppercase() }
        holder.b.image.load(c.imageUrl)
        holder.b.root.setOnClickListener { onClick(c) }
    }
}

/** Small thumbnails for the strip on the try-on screen. */
class ThumbAdapter(private val onClick: (Cloth) -> Unit) :
    ListAdapter<Cloth, ThumbAdapter.VH>(ClothDiff) {

    class VH(val b: ItemThumbBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemThumbBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val c = getItem(position)
        holder.b.image.load(c.imageUrl)
        holder.b.root.setOnClickListener { onClick(c) }
    }
}
