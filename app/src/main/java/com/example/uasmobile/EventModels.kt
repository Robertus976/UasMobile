package com.example.uasmobile

data class Event(
    val id: String?,
    val title: String,
    val date: String,
    val time: String,
    val location: String,
    val description: String?,
    val capacity: String?,
    val status: String
)

data class EventListResponse(
    val status: Int,
    val message: String,
    val data: List<com.example.uasmobile.Event>?
)

data class SingleEventResponse(
    val status: Int,
    val message: String,
    val data: com.example.uasmobile.Event?
)

data class StatsData(
    val total: String,
    val upcoming: String,
    val ongoing: String,
    val completed: String,
    val cancelled: String
)

data class StatsResponse(
    val status: Int,
    val message: String,
    val data: StatsData?
)