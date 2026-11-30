package com.example.data.repository

import android.content.Context
import com.example.data.local.AppDatabase
import com.example.data.model.SupervisorReport
import com.example.data.model.TechnicianPerformance
import com.example.data.model.WorkOrder
import com.example.util.PdfGenerator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class WorkOrderRepository(private val database: AppDatabase) {

    private val workOrderDao = database.workOrderDao()
    private val sequenceDao = database.userSequenceDao()
    private val userDao = database.userDao()

    fun getAllOrders(): Flow<List<WorkOrder>> = workOrderDao.getAllOrders()

    fun getOrdersByUser(userId: Long): Flow<List<WorkOrder>> = workOrderDao.getOrdersByUser(userId)

    fun searchOrders(query: String): Flow<List<WorkOrder>> = workOrderDao.searchOrders(query)

    suspend fun getOrderById(id: Long): WorkOrder? = workOrderDao.getOrderById(id)

    /**
     * Computes the next correlative number based on the last/highest saved order
     * in Completados or Pendientes, without skipping numbers if a new form is cancelled.
     */
    suspend fun getNextSequentialNumber(userId: Long, prefix: String): String {
        val savedOrders = workOrderDao.getAllOrdersSnapshot()
        return com.example.util.OrderWorkflowHelper.computeNextOrderNumber(savedOrders)
    }

    suspend fun saveAndGeneratePdf(context: Context, order: WorkOrder): Result<WorkOrder> {
        return try {
            val allOrders = workOrderDao.getAllOrdersSnapshot()
            val orderToSave = if (order.id == 0L) {
                val duplicate = allOrders.any { it.orderNumber == order.orderNumber }
                if (duplicate) {
                    order.copy(orderNumber = com.example.util.OrderWorkflowHelper.computeNextOrderNumber(allOrders))
                } else {
                    order
                }
            } else {
                order
            }

            // Generate high fidelity PDF
            val pdfFile = PdfGenerator.generateWorkOrderPdf(context, orderToSave)

            // Save order with generated PDF path
            val orderWithPdf = orderToSave.copy(
                pdfPath = pdfFile.absolutePath,
                updatedAt = System.currentTimeMillis()
            )

            val id = if (orderWithPdf.id == 0L) {
                workOrderDao.insertOrder(orderWithPdf)
            } else {
                workOrderDao.updateOrder(orderWithPdf)
                orderWithPdf.id
            }

            com.example.util.OrderWorkflowHelper.parseOrderNumberDigits(orderWithPdf.orderNumber)?.let { num ->
                sequenceDao.saveCounter(
                    com.example.data.model.UserSequenceCounter(
                        userId = orderWithPdf.userId,
                        seriesPrefix = "020",
                        lastAssignedNumber = num
                    )
                )
            }

            Result.success(orderWithPdf.copy(id = id))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteOrder(order: WorkOrder) {
        workOrderDao.deleteOrder(order)
    }

    /**
     * Aggregates live orders into automatic reports for supervisors.
     */
    fun getSupervisorReport(): Flow<SupervisorReport> {
        return workOrderDao.getAllOrders().map { orders ->
            val total = orders.size
            val completed = orders.count { it.status == "COMPLETADO" }
            val pending = total - completed
            val rate = if (total > 0) (completed * 100) / total else 0

            // Vehicle distribution
            val vehicleMap = mutableMapOf<String, Int>()
            for (o in orders) {
                val key = o.vehicleType.ifBlank { "No especificado" }
                vehicleMap[key] = (vehicleMap[key] ?: 0) + 1
            }

            // Service distribution
            val serviceMap = mutableMapOf<String, Int>()
            for (o in orders) {
                val types = o.serviceTypes.split(",").map { it.trim() }.filter { it.isNotBlank() }
                for (st in types) {
                    serviceMap[st] = (serviceMap[st] ?: 0) + 1
                }
            }

            // Brand distribution
            val brandMap = mutableMapOf<String, Int>()
            for (o in orders) {
                val key = o.brand.ifBlank { "Sin marca" }
                brandMap[key] = (brandMap[key] ?: 0) + 1
            }

            // City / Geolocation distribution
            val cityMap = mutableMapOf<String, Int>()
            var gpsCount = 0
            for (o in orders) {
                val cityKey = o.city.ifBlank { "No especificada" }
                cityMap[cityKey] = (cityMap[cityKey] ?: 0) + 1
                if (o.latitude != null && o.longitude != null) {
                    gpsCount++
                }
            }

            // Total parts cost calculation in Soles (S/) from JSON
            val totalPartsCost = com.example.util.OrderWorkflowHelper.calculateTotalPartsCost(orders)

            // Technician performance
            val techMap = orders.groupBy { it.technicianEmail }
            val performanceList = techMap.map { (email, list) ->
                TechnicianPerformance(
                    technicianName = list.firstOrNull()?.mechanicReceptionName?.ifBlank { email } ?: email,
                    technicianEmail = email,
                    totalOrders = list.size,
                    completedOrders = list.count { it.status == "COMPLETADO" }
                )
            }.sortedByDescending { it.totalOrders }

            SupervisorReport(
                totalOrders = total,
                completedOrders = completed,
                pendingOrders = pending,
                completionRatePercent = rate,
                vehicleTypeDistribution = vehicleMap,
                serviceTypeDistribution = serviceMap,
                brandDistribution = brandMap,
                cityDistribution = cityMap,
                totalPartsCost = totalPartsCost,
                ordersWithGpsCount = gpsCount,
                technicianPerformanceList = performanceList,
                allOrdersForExport = orders
            )
        }
    }
}
