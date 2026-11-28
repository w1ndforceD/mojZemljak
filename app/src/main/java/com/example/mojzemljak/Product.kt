package com.example.mojzemljak

data class Product(
    val barcode: String = "",
    val name: String = "",
    val brand: String = "",
    val category: String = "",
    val isDomestic: Boolean = false,
    val ownerCompany: String = "",
    val ownerCountry: String = "",
    val originCountry: String = "",
    val description: String = "",
    val goodSubstances: List<String> = emptyList(),
    val badSubstances: List<String> = emptyList(),
    val alternativesBarcodes: List<String> = emptyList()
)