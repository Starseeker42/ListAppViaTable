package com.example.listappviatable.data.DataClasses

data class SqlListFields(
    val id: Int,
    val listenID: Int,
    val spalte: String,
    val titel: String,
    val datentyp: String,
    val spaltennummer: Int,
    val orientierung: String,
    val breite: Int,
)