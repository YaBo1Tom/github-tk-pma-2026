package com.example.a010_asharedtasklist

data class Task(
    val title: String = "",
    val completed: Boolean = false,
    val priority: Int = 2  // 1 = nízká, 2 = střední, 3 = vysoká
)
