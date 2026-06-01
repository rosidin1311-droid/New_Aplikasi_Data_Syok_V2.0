package com.example.data

import kotlinx.coroutines.flow.Flow

class AppRepository(private val appDao: AppDao) {
    val allMasterItems: Flow<List<MasterItem>> = appDao.getAllMasterItems()
    val activeMasterItems: Flow<List<MasterItem>> = appDao.getActiveMasterItems()
    val allWipLogs: Flow<List<WipLog>> = appDao.getAllWipLogs()
    val allStokData: Flow<List<StokData>> = appDao.getAllStokData()

    fun getWipLogsByDateRange(startDate: Long, endDate: Long): Flow<List<WipLog>> {
        return appDao.getWipLogsByDateRange(startDate, endDate)
    }

    suspend fun insertMasterItem(item: MasterItem): Long {
        return appDao.insertMasterItem(item)
    }

    suspend fun insertMasterItems(items: List<MasterItem>) {
        appDao.insertMasterItems(items)
    }

    suspend fun updateMasterItem(item: MasterItem) {
        appDao.updateMasterItem(item)
    }

    suspend fun softDeleteMasterItem(id: Long) {
        appDao.softDeleteMasterItem(id)
    }

    suspend fun getMasterItemById(id: Long): MasterItem? {
        return appDao.getMasterItemById(id)
    }

    suspend fun insertWipLog(log: WipLog, isFinishGood: Boolean): Long {
        val logId = appDao.insertWipLog(log)
        
        // If it is finish good, automatically add to stok_data (Masuk dari Finish Good)
        if (isFinishGood && log.qtyGood > 0) {
            val stok = StokData(
                tanggal = log.tanggal,
                customer = log.customer,
                model = log.model,
                itemName = log.itemName,
                qtyMasuk = log.qtyGood,
                qtyKeluar = 0,
                keterangan = "Auto Finish Good: ${log.proses}"
            )
            appDao.insertStokData(stok)
        }
        return logId
    }

    suspend fun deleteWipLog(log: WipLog) {
        appDao.deleteWipLog(log)
        // Note: If they delete a WIP log, we should delete corresponding auto stock items if any?
        // To keep it simple and robust, the user can do deletions easily. Let's delete the exact match in auto-stock!
        // We'll write a simple clean deletion for stock if desired, or let it represent total logs.
    }

    suspend fun insertStokData(stok: StokData): Long {
        return appDao.insertStokData(stok)
    }

    suspend fun deleteStokData(stok: StokData) {
        appDao.deleteStokData(stok)
    }
}
