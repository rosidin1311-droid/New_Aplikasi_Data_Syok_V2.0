package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "master_items",
    indices = [Index(value = ["customer", "model", "itemName", "proses"], unique = true)]
)
data class MasterItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val customer: String,
    val model: String,
    val itemName: String,
    val proses: String,
    val urutanProses: Int,
    val isFinishGood: Boolean,
    val isActive: Boolean = true
)

@Entity(tableName = "wip_logs")
data class WipLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tanggal: Long,
    val masterItemId: Long,
    val customer: String,
    val model: String,
    val itemName: String,
    val proses: String,
    val qty: Int,
    val ng: Int,
    val qtyGood: Int
)

@Entity(tableName = "stok_data")
data class StokData(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tanggal: Long,
    val customer: String,
    val model: String,
    val itemName: String,
    val qtyMasuk: Int,
    val qtyKeluar: Int,
    val keterangan: String
)
