package com.instantnews.newapp.data.model

data class Country(
    val name: Name,

    val code: String,
    val flags: Flags,
)

data class Name(
    val common: String
)

data class Flags(
    val png: String
)