package com.example.data.model

data class TechnicianPerformance(
    val technicianName: String,
    val technicianEmail: String,
    val totalOrders: Int,
    val completedOrders: Int
)

data class SupervisorReport(
    val totalOrders: Int = 0,
    val completedOrders: Int = 0,
    val pendingOrders: Int = 0,
    val completionRatePercent: Int = 0,
    val vehicleTypeDistribution: Map<String, Int> = emptyMap(),
    val serviceTypeDistribution: Map<String, Int> = emptyMap(),
    val brandDistribution: Map<String, Int> = emptyMap(),
    val cityDistribution: Map<String, Int> = emptyMap(),
    val totalPartsCost: Double = 0.0,
    val ordersWithGpsCount: Int = 0,
    val technicianPerformanceList: List<TechnicianPerformance> = emptyList(),
    val allOrdersForExport: List<WorkOrder> = emptyList()
)
