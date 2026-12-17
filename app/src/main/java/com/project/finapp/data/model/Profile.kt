package com.project.finapp.data.model

data class Profile(val name: String = "", val gender: String = "")

val GENDER_OPTIONS = listOf("Female", "Male", "Non-binary", "Prefer not to say")