package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.WorkOrder
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkOrderDao {
    @Query("SELECT * FROM work_orders ORDER BY createdAt DESC")
    fun getAllOrders(): Flow<List<WorkOrder>>

    @Query("SELECT * FROM work_orders ORDER BY id DESC")
    suspend fun getAllOrdersSnapshot(): List<WorkOrder>

    @Query("SELECT * FROM work_orders WHERE userId = :userId ORDER BY createdAt DESC")
    fun getOrdersByUser(userId: Long): Flow<List<WorkOrder>>

    @Query("SELECT * FROM work_orders WHERE id = :id LIMIT 1")
    suspend fun getOrderById(id: Long): WorkOrder?

    @Query("SELECT * FROM work_orders WHERE orderNumber = :orderNumber LIMIT 1")
    suspend fun getOrderByNumber(orderNumber: String): WorkOrder?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrder(order: WorkOrder): Long

    @Update
    suspend fun updateOrder(order: WorkOrder)

    @Delete
    suspend fun deleteOrder(order: WorkOrder)

    @Query("""
        SELECT * FROM work_orders 
        WHERE orderNumber LIKE '%' || :query || '%' 
           OR clientName LIKE '%' || :query || '%' 
           OR plateNumber LIKE '%' || :query || '%' 
           OR chassisNumber LIKE '%' || :query || '%'
           OR brand LIKE '%' || :query || '%'
           OR model LIKE '%' || :query || '%'
        ORDER BY createdAt DESC
    """)
    fun searchOrders(query: String): Flow<List<WorkOrder>>

    @Query("SELECT COUNT(*) FROM work_orders")
    fun getTotalCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM work_orders WHERE status = 'COMPLETADO'")
    fun getCompletedCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM work_orders WHERE status != 'COMPLETADO'")
    fun getPendingCount(): Flow<Int>
}
