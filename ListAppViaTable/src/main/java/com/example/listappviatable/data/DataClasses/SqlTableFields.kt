package com.example.listappviatable.data.DataClasses

data class SqlTableFields (
    val name: String,
    val dataType: String,
    val maxLength: Int,
    val nullable: Boolean
)