package com.fyp.artryon

data class Cloth(
    val id: Int,
    val name: String,
    /** "top", "bottom" or "dress" - decides which body points it is pinned to. */
    val category: String,
    val imageUrl: String,
    val widthScale: Float,
    val topExtend: Float,
    val bottomExtend: Float,
)
