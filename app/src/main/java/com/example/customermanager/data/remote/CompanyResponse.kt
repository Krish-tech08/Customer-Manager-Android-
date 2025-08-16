package com.example.customermanager.data.remote

data class CompanyResponse(
    val business_name: String,
    val industry: String,
    val type: String,
    val ein: String,
    val duns_number: String,
    val logo: String,
    val latitude: Double,
    val longitude: Double
)