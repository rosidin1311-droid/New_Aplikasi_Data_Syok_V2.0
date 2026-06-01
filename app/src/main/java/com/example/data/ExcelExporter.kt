package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ExcelExporter {

    fun exportToExcel(
        context: Context,
        masterList: List<MasterItem>,
        wipLogs: List<WipLog>,
        stokData: List<StokData>
    ) {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        
        // Group stock transactions by customer, model, item name to show the aggregated sisa
        val stockGroups = stokData.groupBy { Triple(it.customer, it.model, it.itemName) }
        val stockSummaries = stockGroups.map { (key, list) ->
            val totalMasuk = list.sumOf { it.qtyMasuk }
            val totalKeluar = list.sumOf { it.qtyKeluar }
            val sisa = totalMasuk - totalKeluar
            Triple(key, list, sisa)
        }

        val xmlString = buildString {
            append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
            append("<?mso-application progid=\"Excel.Sheet\"?>\n")
            append("<Workbook xmlns=\"urn:schemas-microsoft-com:office:spreadsheet\"\n")
            append("          xmlns:o=\"urn:schemas-microsoft-com:office:office\"\n")
            append("          xmlns:x=\"urn:schemas-microsoft-com:office:excel\"\n")
            append("          xmlns:ss=\"urn:schemas-microsoft-com:office:spreadsheet\"\n")
            append("          xmlns:html=\"http://www.w3.org/TR/REC-html40\">\n")
            
            // Styles
            append("  <Styles>\n")
            append("    <Style ss:ID=\"Default\" ss:Name=\"Normal\">\n")
            append("      <Alignment ss:Vertical=\"Bottom\"/>\n")
            append("      <Borders/>\n")
            append("      <Font ss:FontName=\"Calibri\" x:CharSet=\"1\" x:Family=\"Swiss\" ss:Size=\"11\" ss:Color=\"#000000\"/>\n")
            append("      <Interior/>\n")
            append("      <NumberFormat/>\n")
            append("      <Protection/>\n")
            append("    </Style>\n")
            append("    <Style ss:ID=\"HeaderStyle\">\n")
            append("      <Font ss:FontName=\"Calibri\" ss:Bold=\"1\" ss:Color=\"#FFFFFF\" ss:Size=\"11\"/>\n")
            append("      <Interior ss:Color=\"#D05E76\" ss:Pattern=\"Solid\"/>\n") // Industrial Pink Hex value without # character for ss:Color! Ah wait, in SpreadsheetML hex color is specified in format #RRGGBB
            append("    </Style>\n")
            append("  </Styles>\n")

            // --- Sheet 1: Master Item ---
            append("  <Worksheet ss:Name=\"Master Item\">\n")
            append("    <Table>\n")
            // Header
            append("      <Row ss:StyleID=\"HeaderStyle\">\n")
            listOf("Customer", "Model", "Item Name", "Proses", "Urutan", "Is Finish Good", "Status").forEach { h ->
                append("        <Cell><Data ss:Type=\"String\">$h</Data></Cell>\n")
            }
            append("      </Row>\n")
            // Data Rows
            masterList.forEach { m ->
                append("      <Row>\n")
                append("        <Cell><Data ss:Type=\"String\">${escapeXml(m.customer)}</Data></Cell>\n")
                append("        <Cell><Data ss:Type=\"String\">${escapeXml(m.model)}</Data></Cell>\n")
                append("        <Cell><Data ss:Type=\"String\">${escapeXml(m.itemName)}</Data></Cell>\n")
                append("        <Cell><Data ss:Type=\"String\">${escapeXml(m.proses)}</Data></Cell>\n")
                append("        <Cell><Data ss:Type=\"Number\">${m.urutanProses}</Data></Cell>\n")
                append("        <Cell><Data ss:Type=\"String\">${if (m.isFinishGood) "Y" else "N"}</Data></Cell>\n")
                append("        <Cell><Data ss:Type=\"String\">${if (m.isActive) "Aktif" else "Terhapus"}</Data></Cell>\n")
                append("      </Row>\n")
            }
            append("    </Table>\n")
            append("  </Worksheet>\n")

            // --- Sheet 2: WIP Logs ---
            append("  <Worksheet ss:Name=\"WIP Logs\">\n")
            append("    <Table>\n")
            // Header
            append("      <Row ss:StyleID=\"HeaderStyle\">\n")
            listOf("Tanggal", "Customer", "Model", "Item Name", "Proses", "Qty", "NG", "Qty Good").forEach { h ->
                append("        <Cell><Data ss:Type=\"String\">$h</Data></Cell>\n")
            }
            append("      </Row>\n")
            // Data Rows
            wipLogs.forEach { log ->
                append("      <Row>\n")
                append("        <Cell><Data ss:Type=\"String\">${sdf.format(Date(log.tanggal))}</Data></Cell>\n")
                append("        <Cell><Data ss:Type=\"String\">${escapeXml(log.customer)}</Data></Cell>\n")
                append("        <Cell><Data ss:Type=\"String\">${escapeXml(log.model)}</Data></Cell>\n")
                append("        <Cell><Data ss:Type=\"String\">${escapeXml(log.itemName)}</Data></Cell>\n")
                append("        <Cell><Data ss:Type=\"String\">${escapeXml(log.proses)}</Data></Cell>\n")
                append("        <Cell><Data ss:Type=\"Number\">${log.qty}</Data></Cell>\n")
                append("        <Cell><Data ss:Type=\"Number\">${log.ng}</Data></Cell>\n")
                append("        <Cell><Data ss:Type=\"Number\">${log.qtyGood}</Data></Cell>\n")
                append("      </Row>\n")
            }
            append("    </Table>\n")
            append("  </Worksheet>\n")

            // --- Sheet 3: Data Stok ---
            append("  <Worksheet ss:Name=\"Data Stok\">\n")
            append("    <Table>\n")
            // Header
            append("      <Row ss:StyleID=\"HeaderStyle\">\n")
            listOf("Customer", "Model", "Item Name", "Total Masuk (FG Completed)", "Total Keluar (Delivery)", "Sisa Stok (Otomatis)").forEach { h ->
                append("        <Cell><Data ss:Type=\"String\">$h</Data></Cell>\n")
            }
            append("      </Row>\n")
            // Data Rows
            stockSummaries.forEach { (triple, _, sisa) ->
                val totalMasuk = stokData.filter { it.customer == triple.first && it.model == triple.second && it.itemName == triple.third }.sumOf { it.qtyMasuk }
                val totalKeluar = stokData.filter { it.customer == triple.first && it.model == triple.second && it.itemName == triple.third }.sumOf { it.qtyKeluar }
                append("      <Row>\n")
                append("        <Cell><Data ss:Type=\"String\">${escapeXml(triple.first)}</Data></Cell>\n")
                append("        <Cell><Data ss:Type=\"String\">${escapeXml(triple.second)}</Data></Cell>\n")
                append("        <Cell><Data ss:Type=\"String\">${escapeXml(triple.third)}</Data></Cell>\n")
                append("        <Cell><Data ss:Type=\"Number\">$totalMasuk</Data></Cell>\n")
                append("        <Cell><Data ss:Type=\"Number\">$totalKeluar</Data></Cell>\n")
                append("        <Cell><Data ss:Type=\"Number\">$sisa</Data></Cell>\n")
                append("      </Row>\n")
            }
            append("    </Table>\n")
            append("  </Worksheet>\n")

            append("</Workbook>\n")
        }

        try {
            val fileName = "DATA_STOK_2_0_EXPORT.xml"
            val file = File(context.cacheDir, fileName)
            file.writeText(xmlString)

            val uri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/vnd.ms-excel"
                putExtra(Intent.EXTRA_SUBJECT, "DATA STOK 2.0 Export")
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            
            val chooser = Intent.createChooser(intent, "Bagikan Laporan Excel")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun escapeXml(s: String): String {
        return s.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
    }
}
