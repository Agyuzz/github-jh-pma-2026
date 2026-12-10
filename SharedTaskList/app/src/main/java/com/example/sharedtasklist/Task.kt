package com.example.sharedtasklist

data class Task(
    val title: String = "",
    val completed: Boolean = false,
    val deadline: Long = 0L
)

