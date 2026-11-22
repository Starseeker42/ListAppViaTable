package com.example.listappviatable.data.DataClasses

data class SqlList(
    val id: Int,
    val liste: String,
    val schema: String,
    val tabelle: String,
    val besitzer: String,
    val sichtbarkeit: String //Public oder Private
)