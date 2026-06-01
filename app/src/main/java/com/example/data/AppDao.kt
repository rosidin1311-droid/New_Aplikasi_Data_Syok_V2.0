package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    // --- MasterItem Queries ---
    @Query("SELECT * FROM master_items ORDER BY customer ASC, model ASC, itemName ASC, urutanProses ASC")
    fun getAllMasterItems(): Flow<List<MasterItem>>

    @Query("SELECT * FROM master_items WHERE isActive = 1 ORDER BY customer ASC, model ASC, itemName ASC, urutanProses ASC")
    fun getActiveMasterItems(): Flow<List<MasterItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMasterItem(item: MasterItem): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMasterItems(items: List<MasterItem>)

    @Update
    suspend fun updateMasterItem(item: MasterItem)

    @Query("UPDATE master_items SET isActive = 0 WHERE id = :id")
    suspend fun softDeleteMasterItem(id: Long)

    @Query("SELECT * FROM master_items WHERE id = :id LIMIT 1")
    suspend fun getMasterItemById(id: Long): MasterItem?

    // --- WipLog Queries ---
    @Query("SELECT * FROM wip_logs ORDER BY tanggal DESC")
    fun getAllWipLogs(): Flow<List<WipLog>>

    @Query("SELECT * FROM wip_logs WHERE tanggal >= :startDate AND tanggal <= :endDate ORDER BY tanggal DESC")
    fun getWipLogsByDateRange(startDate: Long, endDate: Long): Flow<List<WipLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWipLog(log: WipLog): Long

    @Delete
    suspend fun deleteWipLog(log: WipLog)

    // --- StokData Queries ---
    @Query("SELECT * FROM stok_data ORDER BY tanggal DESC")
    fun getAllStokData(): Flow<List<StokData>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStokData(stok: StokData): Long

    @Delete
    suspend fun deleteStokData(stok: StokData)
}
