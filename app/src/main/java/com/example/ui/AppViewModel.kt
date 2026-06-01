package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getDatabase(application)
    private val repository = AppRepository(db.appDao())

    val allMasterItems = repository.allMasterItems.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val activeMasterItems = repository.activeMasterItems.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val allWipLogs = repository.allWipLogs.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val allStokData = repository.allStokData.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    // SharedPreferences to persistent "Auto Save Input Terakhir"
    private val prefs = application.getSharedPreferences("datastok_prefs", Context.MODE_PRIVATE)

    private val _lastCustomer = MutableStateFlow(prefs.getString("last_customer", "") ?: "")
    val lastCustomer: StateFlow<String> = _lastCustomer

    private val _lastModel = MutableStateFlow(prefs.getString("last_model", "") ?: "")
    val lastModel: StateFlow<String> = _lastModel

    private val _lastItemName = MutableStateFlow(prefs.getString("last_item_name", "") ?: "")
    val lastItemName: StateFlow<String> = _lastItemName

    private val _lastProses = MutableStateFlow(prefs.getString("last_proses", "") ?: "")
    val lastProses: StateFlow<String> = _lastProses

    fun saveLastInputs(customer: String, model: String, itemName: String, proses: String) {
        _lastCustomer.value = customer
        _lastModel.value = model
        _lastItemName.value = itemName
        _lastProses.value = proses
        prefs.edit().apply {
            putString("last_customer", customer)
            putString("last_model", model)
            putString("last_item_name", itemName)
            putString("last_proses", proses)
            apply()
        }
    }

    // --- MasterItem Actions ---
    fun addMasterItem(item: MasterItem, onResult: (Boolean, String) -> Unit = { _, _ -> }) {
        viewModelScope.launch {
            try {
                repository.insertMasterItem(item)
                onResult(true, "Berhasil menambahkan master item!")
            } catch (e: Exception) {
                onResult(false, "Master item ini sudah ada! (Constraint Unique)")
            }
        }
    }

    fun addMultiProsesMaster(
        customer: String,
        model: String,
        itemName: String,
        prosesList: List<Triple<String, Int, Boolean>>,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                var hasError = false
                var errorMsg = ""
                
                for (triple in prosesList) {
                    val mItem = MasterItem(
                        customer = customer,
                        model = model,
                        itemName = itemName,
                        proses = triple.first,
                        urutanProses = triple.second,
                        isFinishGood = triple.third,
                        isActive = true
                    )
                    try {
                        repository.insertMasterItem(mItem)
                    } catch (e: Exception) {
                        hasError = true
                        errorMsg = "Gagal menyimpan proses '${triple.first}': duplikat!"
                    }
                }
                if (hasError) {
                    onResult(false, errorMsg)
                } else {
                    onResult(true, "Berhasil menambahkan item dengan multi proses!")
                }
            } catch (e: Exception) {
                onResult(false, "Error: ${e.localizedMessage}")
            }
        }
    }

    fun updateMasterItem(item: MasterItem, onResult: (Boolean, String) -> Unit = { _, _ -> }) {
        viewModelScope.launch {
            try {
                repository.updateMasterItem(item)
                onResult(true, "Berhasil memperbarui master item!")
            } catch (e: Exception) {
                onResult(false, "Gagal memperbarui: ${e.localizedMessage}")
            }
        }
    }

    fun softDeleteMasterItem(id: Long) {
        viewModelScope.launch {
            repository.softDeleteMasterItem(id)
        }
    }

    fun restoreMasterItem(item: MasterItem) {
        viewModelScope.launch {
            repository.updateMasterItem(item.copy(isActive = true))
        }
    }

    fun duplicateMasterItem(item: MasterItem, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            try {
                val duplicate = item.copy(id = 0, itemName = item.itemName + " - Copy")
                repository.insertMasterItem(duplicate)
                onResult(true, "Berhasil menduplikasi master item!")
            } catch (e: Exception) {
                onResult(false, "Duplikasi gagal, pastikan kombinasi unik: ${e.localizedMessage}")
            }
        }
    }

    // --- WipLog Actions ---
    fun addWipLog(
        log: WipLog,
        isFinishGood: Boolean,
        onResult: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            try {
                repository.insertWipLog(log, isFinishGood)
                saveLastInputs(log.customer, log.model, log.itemName, log.proses)
                onResult(true, "Produksi berhasil diinput!")
            } catch (e: Exception) {
                onResult(false, "Gagal menginput produksi: ${e.localizedMessage}")
            }
        }
    }

    fun deleteWipLog(log: WipLog) {
        viewModelScope.launch {
            repository.deleteWipLog(log)
        }
    }

    // --- StokData Actions ---
    fun addManualDelivery(
        customer: String,
        model: String,
        itemName: String,
        qtyKeluar: Int,
        keterangan: String,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val stok = StokData(
                    tanggal = System.currentTimeMillis(),
                    customer = customer,
                    model = model,
                    itemName = itemName,
                    qtyMasuk = 0,
                    qtyKeluar = qtyKeluar,
                    keterangan = "Delivery: $keterangan"
                )
                repository.insertStokData(stok)
                onResult(true, "Delivery Manual berhasil diinput!")
            } catch (e: Exception) {
                onResult(false, "Gagal input delivery: ${e.localizedMessage}")
            }
        }
    }

    fun deleteStokData(stok: StokData) {
        viewModelScope.launch {
            repository.deleteStokData(stok)
        }
    }

    fun exportAllToExcel(context: Context) {
        ExcelExporter.exportToExcel(context, allMasterItems.value, allWipLogs.value, allStokData.value)
    }
}
