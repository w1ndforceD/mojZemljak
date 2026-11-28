package com.example.mojzemljak

data class LocalProductItem(
    val barcode: String,
    val name: String,
    val brand: String,
    val category: String,
    val isDomestic: Boolean
)