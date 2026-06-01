package com.example.ui

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.MasterItem
import com.example.data.StokData
import com.example.data.WipLog
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

// --- REUSABLE DROPDOWN SELECTOR ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DropdownSelector(
    label: String,
    selectedValue: String,
    options: List<String>,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = selectedValue,
            onValueChange = {},
            readOnly = true,
            label = { Text(label, fontWeight = FontWeight.Bold) },
            trailingIcon = {
                IconButton(onClick = { expanded = !expanded }) {
                    Icon(
                        imageVector = Icons.Default.ArrowDropDown,
                        contentDescription = "Dropdown",
                        modifier = Modifier.rotate(if (expanded) 180f else 0f),
                        tint = IndustrialPink
                    )
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded },
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = SoftWhite,
                unfocusedContainerColor = SoftWhite,
                disabledContainerColor = SoftWhite,
                focusedBorderColor = IndustrialPink,
                unfocusedBorderColor = SteelGray.copy(alpha = 0.2f),
                focusedLabelColor = IndustrialPink,
                unfocusedLabelColor = SteelGray
            ),
            enabled = true
        )

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .background(Color.White)
        ) {
            if (options.isEmpty()) {
                DropdownMenuItem(
                    text = { Text("Tidak ada data", color = Color.Gray) },
                    onClick = {}
                )
            } else {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option, fontWeight = FontWeight.SemiBold, color = DarkCharcoal) },
                        onClick = {
                            onValueChange(option)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

// --- SCREEN 1: INPUT PRODUKSI (HOME) ---
@Composable
fun InputProduksiScreen(viewModel: AppViewModel) {
    val activeMasterList by viewModel.activeMasterItems.collectAsState()
    val allWipLogs by viewModel.allWipLogs.collectAsState()
    val context = LocalContext.current

    // Cascade options derivation
    val activeCustomers = remember(activeMasterList) {
        activeMasterList.map { it.customer }.distinct().sorted()
    }

    var selectedCustomer by remember { mutableStateOf("") }
    val lastCustomer by viewModel.lastCustomer.collectAsState()

    // Trigger auto-restore of last input
    LaunchedEffect(lastCustomer, activeCustomers) {
        if (selectedCustomer.isEmpty() && lastCustomer.isNotEmpty() && activeCustomers.contains(lastCustomer)) {
            selectedCustomer = lastCustomer
        }
    }

    val activeModels = remember(activeMasterList, selectedCustomer) {
        activeMasterList.filter { it.customer == selectedCustomer }.map { it.model }.distinct().sorted()
    }

    var selectedModel by remember { mutableStateOf("") }
    val lastModel by viewModel.lastModel.collectAsState()

    LaunchedEffect(lastModel, activeModels) {
        if (selectedModel.isEmpty() && lastModel.isNotEmpty() && activeModels.contains(lastModel)) {
            selectedModel = lastModel
        }
    }

    val activeItems = remember(activeMasterList, selectedCustomer, selectedModel) {
        activeMasterList.filter { it.customer == selectedCustomer && it.model == selectedModel }
            .map { it.itemName }.distinct().sorted()
    }

    var selectedItem by remember { mutableStateOf("") }
    val lastItemName by viewModel.lastItemName.collectAsState()

    LaunchedEffect(lastItemName, activeItems) {
        if (selectedItem.isEmpty() && lastItemName.isNotEmpty() && activeItems.contains(lastItemName)) {
            selectedItem = lastItemName
        }
    }

    val activeProcesses = remember(activeMasterList, selectedCustomer, selectedModel, selectedItem) {
        activeMasterList.filter {
            it.customer == selectedCustomer && it.model == selectedModel && it.itemName == selectedItem
        }.sortedBy { it.urutanProses }
    }

    var selectedProcessItem by remember { mutableStateOf<MasterItem?>(null) }
    val lastProses by viewModel.lastProses.collectAsState()

    LaunchedEffect(lastProses, activeProcesses) {
        if (selectedProcessItem == null && lastProses.isNotEmpty()) {
            val matchingProcess = activeProcesses.find { it.proses == lastProses }
            if (matchingProcess != null) {
                selectedProcessItem = matchingProcess
            }
        }
    }

    // Input States
    var qtyText by remember { mutableStateOf("") }
    var ngText by remember { mutableStateOf("") }

    // Computations
    val qty = qtyText.toIntOrNull() ?: 0
    val ng = ngText.toIntOrNull() ?: 0
    val qtyGood = (qty - ng).coerceAtLeast(0)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            // Live Status Header block reflecting the sleek theme
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(IndustrialGreen, RoundedCornerShape(5.dp))
                    )
                    Text(
                        "LIVE INPUT MODE",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = SteelGray
                    )
                }
                Box(
                    modifier = Modifier
                        .background(IndustrialPink.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        "MASTER VERIFIED",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = IndustrialPink
                    )
                }
            }
        }

        item {
            // Header Description Card
            Card(
                colors = CardDefaults.cardColors(containerColor = SoftWhite),
                border = BorderStroke(1.dp, SteelBlueLight),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "Input Produksi Harian",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = IndustrialPinkDark
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Silakan lakukan pencatatan WIP logs harian proses manufaktur di bawah ini.",
                        fontSize = 13.sp,
                        color = DarkCharcoal.copy(alpha = 0.7f)
                    )
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, SteelBlueLight),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Cascade 1
                    DropdownSelector(
                        label = "1. Pilih Customer",
                        selectedValue = selectedCustomer,
                        options = activeCustomers,
                        onValueChange = {
                            selectedCustomer = it
                            selectedModel = ""
                            selectedItem = ""
                            selectedProcessItem = null
                        }
                    )

                    // Cascade 2
                    DropdownSelector(
                        label = "2. Pilih Model",
                        selectedValue = selectedModel,
                        options = activeModels,
                        onValueChange = {
                            selectedModel = it
                            selectedItem = ""
                            selectedProcessItem = null
                        }
                    )

                    // Cascade 3
                    DropdownSelector(
                        label = "3. Pilih Item Name",
                        selectedValue = selectedItem,
                        options = activeItems,
                        onValueChange = {
                            selectedItem = it
                            selectedProcessItem = null
                        }
                    )

                    // Cascade 4: Process List
                    DropdownSelector(
                        label = "4. Pilih Proses",
                        selectedValue = selectedProcessItem?.proses ?: "",
                        options = activeProcesses.map { it.proses },
                        onValueChange = { procName ->
                            selectedProcessItem = activeProcesses.find { it.proses == procName }
                        }
                    )

                    // Process details Indicator
                    selectedProcessItem?.let { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(SteelBlueLight.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Seq No: ${item.urutanProses}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = SteelGray
                            )
                            if (item.isFinishGood) {
                                Badge(
                                    containerColor = IndustrialPink,
                                    contentColor = Color.White,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                ) {
                                    Text("FINISH GOOD", fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(4.dp))
                                }
                            } else {
                                Badge(
                                    containerColor = SteelGray,
                                    contentColor = Color.White,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                ) {
                                    Text("WIP PROCESS", fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(4.dp))
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = SteelGray.copy(alpha = 0.1f), modifier = Modifier.padding(vertical = 4.dp))

                    // Qty Inputs
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = qtyText,
                            onValueChange = { qtyText = it.filter { c -> c.isDigit() } },
                            label = { Text("Qty Input", fontWeight = FontWeight.Bold) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = SoftWhite,
                                unfocusedContainerColor = SoftWhite,
                                focusedBorderColor = IndustrialPink,
                                unfocusedBorderColor = SteelGray.copy(alpha = 0.2f),
                                focusedLabelColor = IndustrialPink,
                                unfocusedLabelColor = SteelGray
                            )
                        )

                        OutlinedTextField(
                            value = ngText,
                            onValueChange = { ngText = it.filter { c -> c.isDigit() } },
                            label = { Text("QTY NG (Defect)", fontWeight = FontWeight.Bold) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = SoftWhite,
                                unfocusedContainerColor = SoftWhite,
                                focusedBorderColor = IndustrialPink,
                                unfocusedBorderColor = SteelGray.copy(alpha = 0.2f),
                                focusedLabelColor = IndustrialPink,
                                unfocusedLabelColor = SteelGray
                            )
                        )
                    }

                    // Automatic Good Qty calculation
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(LightPinkAccent, RoundedCornerShape(16.dp))
                            .border(BorderStroke(1.dp, SteelBlueLight), RoundedCornerShape(16.dp))
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Formula: Qty Good Otomatis",
                            fontSize = 13.sp,
                            color = SteelGray,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "$qtyGood UNIT",
                            fontSize = 18.sp,
                            color = IndustrialGreen,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    if (qty < ng && qtyText.isNotEmpty() && ngText.isNotEmpty()) {
                        Text(
                            "Peringatan: Qty NG melebihi Qty Input!",
                            color = IndustrialRed,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Button(
                        onClick = {
                            val activeProc = selectedProcessItem
                            if (activeProc == null) {
                                Toast.makeText(context, "Pilih proses terlebih dahulu!", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (qtyText.isEmpty()) {
                                Toast.makeText(context, "Masukkan Qty Input!", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (qty < ng) {
                                Toast.makeText(context, "Value NG tidak boleh lebih dari Qty Input!", Toast.LENGTH_SHORT).show()
                                return@Button
                            }

                            val newLog = WipLog(
                                tanggal = System.currentTimeMillis(),
                                masterItemId = activeProc.id,
                                customer = activeProc.customer,
                                model = activeProc.model,
                                itemName = activeProc.itemName,
                                proses = activeProc.proses,
                                qty = qty,
                                ng = ng,
                                qtyGood = qtyGood
                            )

                            viewModel.addWipLog(newLog, activeProc.isFinishGood) { success, msg ->
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                if (success) {
                                    qtyText = ""
                                    ngText = ""
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = IndustrialPink),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = "Save", modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("SIMPAN PRODUKSI (AUTO SAVE)", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Recent Entries List
        item {
            Text(
                "Entri Produksi Terbaru",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = DarkCharcoal,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        val sortedRecentLogs = allWipLogs.take(5)
        if (sortedRecentLogs.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = SoftWhite),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.padding(20.dp), contentAlignment = Alignment.Center) {
                        Text("Belum ada logs hari ini.", fontSize = 13.sp, color = Color.Gray, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        } else {
            items(sortedRecentLogs) { log ->
                val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, SteelGray.copy(alpha = 0.1f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${log.customer} → ${log.model}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = DarkCharcoal
                            )
                            Text(
                                "${log.itemName} [${log.proses}]",
                                fontSize = 12.sp,
                                color = SteelGray
                            )
                            Text(
                                "Good: ${log.qtyGood} | NG: ${log.ng} | Total: ${log.qty}  •  ${sdf.format(Date(log.tanggal))}",
                                fontSize = 11.sp,
                                color = Color.Gray
                            )
                        }
                        IconButton(onClick = { viewModel.deleteWipLog(log) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Hapus Log", tint = IndustrialRed.copy(alpha = 0.8f))
                        }
                    }
                }
            }
        }
    }
}

// --- SCREEN 2: MASTER LIST ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MasterListScreen(viewModel: AppViewModel) {
    val masterList by viewModel.allMasterItems.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    var showOnlyActive by remember { mutableStateOf(true) }
    val context = LocalContext.current

    // Dialog state for Editing
    var editingItem by remember { mutableStateOf<MasterItem?>(null) }

    val filteredList = remember(masterList, searchQuery, showOnlyActive) {
        masterList.filter { item ->
            val matchSearch = item.customer.contains(searchQuery, ignoreCase = true) ||
                    item.model.contains(searchQuery, ignoreCase = true) ||
                    item.itemName.contains(searchQuery, ignoreCase = true) ||
                    item.proses.contains(searchQuery, ignoreCase = true)
            
            val matchActive = !showOnlyActive || item.isActive
            matchSearch && matchActive
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Search & Filter Box
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Cari Customer, Model, Item, Proses...", fontWeight = FontWeight.Medium) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search Selector", tint = IndustrialPink) },
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = SoftWhite,
                unfocusedContainerColor = SoftWhite,
                focusedBorderColor = IndustrialPink,
                unfocusedBorderColor = SteelGray.copy(alpha = 0.2f),
                focusedLabelColor = IndustrialPink,
                unfocusedLabelColor = SteelGray
            )
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Active filter toggle check
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = showOnlyActive,
                    onCheckedChange = { showOnlyActive = it },
                    colors = CheckboxDefaults.colors(checkedColor = IndustrialPink)
                )
                Text("Hanya tampilkan item Aktif", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = DarkCharcoal)
            }
            Text("${filteredList.size} item ditemukan", fontSize = 12.sp, color = SteelGray, fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (filteredList.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Info, contentDescription = "None", modifier = Modifier.size(48.dp), tint = SteelGray.copy(alpha = 0.5f))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Tidak ada data master item.", fontSize = 14.sp, color = SteelGray)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredList) { item ->
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (item.isActive) Color.White else SteelBlueLight.copy(alpha = 0.3f)
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (item.isActive) SteelBlueLight else SteelGray.copy(alpha = 0.1f)
                        ),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "${item.customer} [${item.model}]",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Black,
                                        color = if (item.isActive) DarkCharcoal else Color.Gray
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        item.itemName,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (item.isActive) IndustrialPink else Color.Gray
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Default.Refresh,
                                            contentDescription = "Seq",
                                            modifier = Modifier.size(14.dp),
                                            tint = SteelGray
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            "Proses: ${item.proses} (Urutan: ${item.urutanProses})",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = DarkCharcoal.copy(alpha = 0.8f)
                                        )
                                    }
                                }

                                // Badges
                                Column(horizontalAlignment = Alignment.End) {
                                    if (item.isFinishGood) {
                                        Badge(
                                            containerColor = IndustrialPink.copy(alpha = 0.12f),
                                            contentColor = IndustrialPink,
                                        ) {
                                            Text(
                                                "Finish Good",
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.sp
                                            )
                                        }
                                    } else {
                                        Badge(
                                            containerColor = SteelGray.copy(alpha = 0.12f),
                                            contentColor = SteelGray,
                                        ) {
                                            Text(
                                                "WIP Process",
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.sp
                                            )
                                        }
                                    }

                                    if (!item.isActive) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Badge(
                                            containerColor = Color.LightGray,
                                            contentColor = Color.DarkGray
                                        ) {
                                            Text(
                                                "DELETED (SOFT)",
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 9.sp
                                            )
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = SteelGray.copy(alpha = 0.08f), modifier = Modifier.padding(vertical = 10.dp))

                            // Action Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                if (item.isActive) {
                                    OutlinedButton(
                                        onClick = { editingItem = item },
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                        modifier = Modifier.height(32.dp).padding(end = 6.dp),
                                        border = BorderStroke(1.dp, SteelGray.copy(alpha = 0.3f))
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit", modifier = Modifier.size(14.dp), tint = SteelGray)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Edit", fontSize = 11.sp, color = SteelGray)
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            viewModel.duplicateMasterItem(item) { success, msg ->
                                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                        modifier = Modifier.height(32.dp).padding(end = 6.dp),
                                        border = BorderStroke(1.dp, SteelGray.copy(alpha = 0.3f))
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = "Duplicate", modifier = Modifier.size(14.dp), tint = SteelGray)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Duplicate", fontSize = 11.sp, color = SteelGray)
                                    }

                                    Button(
                                        onClick = { viewModel.softDeleteMasterItem(item.id) },
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                        modifier = Modifier.height(32.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = IndustrialRed.copy(alpha = 0.82f))
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Soft Delete", modifier = Modifier.size(14.dp), tint = Color.White)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Delete", fontSize = 11.sp, color = Color.White)
                                    }
                                } else {
                                    Button(
                                        onClick = { viewModel.restoreMasterItem(item) },
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                        modifier = Modifier.height(32.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = IndustrialGreen)
                                    ) {
                                        Icon(Icons.Default.Refresh, contentDescription = "Restore", modifier = Modifier.size(14.dp), tint = Color.White)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Pulihkan", fontSize = 11.sp, color = Color.White)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // --- QUICK EDIT DIALOG ---
    editingItem?.let { item ->
        var cust by remember { mutableStateOf(item.customer) }
        var mdl by remember { mutableStateOf(item.model) }
        var name by remember { mutableStateOf(item.itemName) }
        var prs by remember { mutableStateOf(item.proses) }
        var urutan by remember { mutableStateOf(item.urutanProses.toString()) }
        var isFG by remember { mutableStateOf(item.isFinishGood) }

        Dialog(onDismissRequest = { editingItem = null }) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                modifier = Modifier.fillMaxWidth().padding(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Edit Data Master", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = IndustrialPink)
                    Spacer(modifier = Modifier.height(4.dp))

                    OutlinedTextField(value = cust, onValueChange = { cust = it }, label = { Text("Customer") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = mdl, onValueChange = { mdl = it }, label = { Text("Model") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Item Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = prs, onValueChange = { prs = it }, label = { Text("Proses") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = urutan,
                        onValueChange = { urutan = it.filter { c -> c.isDigit() } },
                        label = { Text("Urutan Proses") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Set sbg Finish Good", fontWeight = FontWeight.Medium, fontSize = 13.sp)
                        Switch(checked = isFG, onCheckedChange = { isFG = it })
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        OutlinedButton(onClick = { editingItem = null }, modifier = Modifier.padding(end = 8.dp)) {
                            Text("Batal")
                        }
                        Button(
                            onClick = {
                                val cleanUrutan = urutan.toIntOrNull() ?: 0
                                if (cust.isBlank() || mdl.isBlank() || name.isBlank() || prs.isBlank()) {
                                    Toast.makeText(context, "Semua field harus diisi!", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                val updated = item.copy(
                                    customer = cust,
                                    model = mdl,
                                    itemName = name,
                                    proses = prs,
                                    urutanProses = cleanUrutan,
                                    isFinishGood = isFG
                                )
                                viewModel.updateMasterItem(updated) { success, msg ->
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    if (success) {
                                        editingItem = null
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = IndustrialPink)
                        ) {
                            Text("Perbarui")
                        }
                    }
                }
            }
        }
    }
}

// --- SCREEN 3: TAMBAH MASTER ---
@Composable
fun AddMasterScreen(viewModel: AppViewModel) {
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf(0) } // 0 = Single Proses, 1 = Multi Proses

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Simple elegant Tab Switch
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(SteelBlueLight.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                .padding(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (activeTab == 0) Color.White else Color.Transparent)
                    .clickable { activeTab = 0 }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Single Proses",
                    fontWeight = if (activeTab == 0) FontWeight.Bold else FontWeight.Medium,
                    color = if (activeTab == 0) IndustrialPink else SteelGray,
                    fontSize = 13.sp
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (activeTab == 1) Color.White else Color.Transparent)
                    .clickable { activeTab = 1 }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Multi Proses seq 🔀",
                    fontWeight = if (activeTab == 1) FontWeight.Bold else FontWeight.Medium,
                    color = if (activeTab == 1) IndustrialPink else SteelGray,
                    fontSize = 13.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (activeTab == 0) {
            // SINGLE PROSES FORM
            var customer by remember { mutableStateOf("") }
            var model by remember { mutableStateOf("") }
            var itemName by remember { mutableStateOf("") }
            var proses by remember { mutableStateOf("") }
            var urutanProses by remember { mutableStateOf("") }
            var isFinishGood by remember { mutableStateOf(false) }

            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    OutlinedTextField(
                        value = customer,
                        onValueChange = { customer = it },
                        label = { Text("Customer", fontWeight = FontWeight.Bold) },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = SoftWhite,
                            unfocusedContainerColor = SoftWhite,
                            focusedBorderColor = IndustrialPink,
                            unfocusedBorderColor = SteelGray.copy(alpha = 0.2f),
                            focusedLabelColor = IndustrialPink,
                            unfocusedLabelColor = SteelGray
                        )
                    )
                }
                item {
                    OutlinedTextField(
                        value = model,
                        onValueChange = { model = it },
                        label = { Text("Model", fontWeight = FontWeight.Bold) },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = SoftWhite,
                            unfocusedContainerColor = SoftWhite,
                            focusedBorderColor = IndustrialPink,
                            unfocusedBorderColor = SteelGray.copy(alpha = 0.2f),
                            focusedLabelColor = IndustrialPink,
                            unfocusedLabelColor = SteelGray
                        )
                    )
                }
                item {
                    OutlinedTextField(
                        value = itemName,
                        onValueChange = { itemName = it },
                        label = { Text("Item Name", fontWeight = FontWeight.Bold) },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = SoftWhite,
                            unfocusedContainerColor = SoftWhite,
                            focusedBorderColor = IndustrialPink,
                            unfocusedBorderColor = SteelGray.copy(alpha = 0.2f),
                            focusedLabelColor = IndustrialPink,
                            unfocusedLabelColor = SteelGray
                        )
                    )
                }
                item {
                    OutlinedTextField(
                        value = proses,
                        onValueChange = { proses = it },
                        label = { Text("Nama Proses (misal: Welding, Painting)", fontWeight = FontWeight.Bold) },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = SoftWhite,
                            unfocusedContainerColor = SoftWhite,
                            focusedBorderColor = IndustrialPink,
                            unfocusedBorderColor = SteelGray.copy(alpha = 0.2f),
                            focusedLabelColor = IndustrialPink,
                            unfocusedLabelColor = SteelGray
                        )
                    )
                }
                item {
                    OutlinedTextField(
                        value = urutanProses,
                        onValueChange = { urutanProses = it.filter { c -> c.isDigit() } },
                        label = { Text("Urutan Skuense Proses (Angka, misal: 1, 2, 3)", fontWeight = FontWeight.Bold) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = SoftWhite,
                            unfocusedContainerColor = SoftWhite,
                            focusedBorderColor = IndustrialPink,
                            unfocusedBorderColor = SteelGray.copy(alpha = 0.2f),
                            focusedLabelColor = IndustrialPink,
                            unfocusedLabelColor = SteelGray
                        )
                    )
                }
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(SoftWhite, RoundedCornerShape(16.dp))
                            .border(BorderStroke(1.dp, SteelBlueLight), RoundedCornerShape(16.dp))
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Finish Good Flag", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = DarkCharcoal)
                            Text("Aktifkan jika tahapan ini merupakan tahap akhir siap kirim.", fontSize = 11.sp, color = SteelGray)
                        }
                        Switch(
                            checked = isFinishGood,
                            onCheckedChange = { isFinishGood = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = IndustrialPink)
                        )
                    }
                }
                item {
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            val urutan = urutanProses.toIntOrNull() ?: 0
                            if (customer.isBlank() || model.isBlank() || itemName.isBlank() || proses.isBlank() || urutanProses.isBlank()) {
                                Toast.makeText(context, "Sila penuhi semua kolom!", Toast.LENGTH_SHORT).show()
                                return@Button
                            }

                            val item = MasterItem(
                                customer = customer,
                                model = model,
                                itemName = itemName,
                                proses = proses,
                                urutanProses = urutan,
                                isFinishGood = isFinishGood
                            )

                            viewModel.addMasterItem(item) { success, msg ->
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                if (success) {
                                    proses = ""
                                    urutanProses = ""
                                    isFinishGood = false
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = IndustrialPink),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("TAMBAH MASTER ITEM", fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            // MULTI PROSES FORM
            var customer by remember { mutableStateOf("") }
            var model by remember { mutableStateOf("") }
            var itemName by remember { mutableStateOf("") }

            // Dynamic process steps
            val tempProsesList = remember { mutableStateListOf<Triple<String, Int, Boolean>>() }

            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    OutlinedTextField(
                        value = customer,
                        onValueChange = { customer = it },
                        label = { Text("Customer", fontWeight = FontWeight.Bold) },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = SoftWhite,
                            unfocusedContainerColor = SoftWhite,
                            focusedBorderColor = IndustrialPink,
                            unfocusedBorderColor = SteelGray.copy(alpha = 0.2f),
                            focusedLabelColor = IndustrialPink,
                            unfocusedLabelColor = SteelGray
                        )
                    )
                }
                item {
                    OutlinedTextField(
                        value = model,
                        onValueChange = { model = it },
                        label = { Text("Model", fontWeight = FontWeight.Bold) },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = SoftWhite,
                            unfocusedContainerColor = SoftWhite,
                            focusedBorderColor = IndustrialPink,
                            unfocusedBorderColor = SteelGray.copy(alpha = 0.2f),
                            focusedLabelColor = IndustrialPink,
                            unfocusedLabelColor = SteelGray
                        )
                    )
                }
                item {
                    OutlinedTextField(
                        value = itemName,
                        onValueChange = { itemName = it },
                        label = { Text("Item Name", fontWeight = FontWeight.Bold) },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = SoftWhite,
                            unfocusedContainerColor = SoftWhite,
                            focusedBorderColor = IndustrialPink,
                            unfocusedBorderColor = SteelGray.copy(alpha = 0.2f),
                            focusedLabelColor = IndustrialPink,
                            unfocusedLabelColor = SteelGray
                        )
                    )
                }

                item {
                    HorizontalDivider(color = SteelGray.copy(alpha = 0.1f), modifier = Modifier.padding(vertical = 4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Sekuense Alur Proses", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Button(
                            onClick = {
                                val nextUrutan = (tempProsesList.map { it.second }.maxOrNull() ?: 0) + 1
                                tempProsesList.add(Triple("Proses $nextUrutan", nextUrutan, false))
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SteelGray),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Add Row", modifier = Modifier.size(16.dp))
                            Text("Proses Baru", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                if (tempProsesList.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, SteelGray.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Belum ada alur didefinisikan. Klik tambah proses baru.", color = Color.Gray, fontSize = 12.sp, textAlign = TextAlign.Center)
                        }
                    }
                } else {
                    items(count = tempProsesList.size) { index ->
                        val item = tempProsesList[index]
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            border = BorderStroke(1.dp, SteelBlueLight),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = item.first,
                                        onValueChange = { newName ->
                                            tempProsesList[index] = Triple(newName, item.second, item.third)
                                        },
                                        label = { Text("Nama Proses", fontWeight = FontWeight.Bold) },
                                        modifier = Modifier.weight(1.5f),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = SoftWhite,
                                            unfocusedContainerColor = SoftWhite,
                                            focusedBorderColor = IndustrialPink,
                                            unfocusedBorderColor = SteelGray.copy(alpha = 0.2f),
                                            focusedLabelColor = IndustrialPink,
                                            unfocusedLabelColor = SteelGray
                                        )
                                    )

                                    OutlinedTextField(
                                        value = item.second.toString(),
                                        onValueChange = { newOrd ->
                                            val orderNum = newOrd.toIntOrNull() ?: 0
                                            tempProsesList[index] = Triple(item.first, orderNum, item.third)
                                        },
                                        label = { Text("Sequence", fontWeight = FontWeight.Bold) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(0.7f),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = SoftWhite,
                                            unfocusedContainerColor = SoftWhite,
                                            focusedBorderColor = IndustrialPink,
                                            unfocusedBorderColor = SteelGray.copy(alpha = 0.2f),
                                            focusedLabelColor = IndustrialPink,
                                            unfocusedLabelColor = SteelGray
                                        )
                                    )

                                    IconButton(
                                        onClick = { tempProsesList.removeAt(index) },
                                        modifier = Modifier.padding(top = 8.dp)
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = IndustrialRed)
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Set sbg Finish Good", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = SteelGray)
                                    Switch(
                                        checked = item.third,
                                        onCheckedChange = { isChecked ->
                                            tempProsesList[index] = Triple(item.first, item.second, isChecked)
                                        },
                                        colors = SwitchDefaults.colors(checkedThumbColor = IndustrialPink)
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            if (customer.isBlank() || model.isBlank() || itemName.isBlank()) {
                                Toast.makeText(context, "Header Customer/Model/Item Name kosong!", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (tempProsesList.isEmpty()) {
                                Toast.makeText(context, "Definisikan setidaknya 1 tahapan proses!", Toast.LENGTH_SHORT).show()
                                return@Button
                            }

                            viewModel.addMultiProsesMaster(
                                customer = customer,
                                model = model,
                                itemName = itemName,
                                prosesList = tempProsesList.toList()
                            ) { success, msg ->
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                if (success) {
                                    customer = ""
                                    model = ""
                                    itemName = ""
                                    tempProsesList.clear()
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = IndustrialPink),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text("SIMPAN SEMUA ALUR PROSES", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// --- SCREEN 4: LAPORAN WIP ---
@Composable
fun LaporanWIPScreen(viewModel: AppViewModel) {
    val wipLogs by viewModel.allWipLogs.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    
    // Date Filtering Setup
    // Modes: 0 = Semua, 1 = Hari Ini, 2 = 7 Hari Terakhir
    var dateFilterState by remember { mutableStateOf(0) }

    val filteredLogs = remember(wipLogs, searchQuery, dateFilterState) {
        val todayStart = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val sevenDaysAgoStart = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -7)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        wipLogs.filter { log ->
            val matchSearch = log.customer.contains(searchQuery, ignoreCase = true) ||
                    log.model.contains(searchQuery, ignoreCase = true) ||
                    log.itemName.contains(searchQuery, ignoreCase = true) ||
                    log.proses.contains(searchQuery, ignoreCase = true)

            val matchDate = when (dateFilterState) {
                1 -> log.tanggal >= todayStart // Today only
                2 -> log.tanggal >= sevenDaysAgoStart // Last 7 days
                else -> true // All time
            }

            matchSearch && matchDate
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Search View
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Filter WIP Logs...", fontWeight = FontWeight.Medium) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Filter Header", tint = IndustrialPink) },
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = SoftWhite,
                unfocusedContainerColor = SoftWhite,
                focusedBorderColor = IndustrialPink,
                unfocusedBorderColor = SteelGray.copy(alpha = 0.2f),
                focusedLabelColor = IndustrialPink,
                unfocusedLabelColor = SteelGray
            )
        )

        // Date range select indicators
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(SteelBlueLight.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("Semua", "Hari Ini", "7 Hari Akhir").forEachIndexed { index, title ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (dateFilterState == index) Color.White else Color.Transparent)
                        .clickable { dateFilterState = index }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        title,
                        fontWeight = if (dateFilterState == index) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 11.sp,
                        color = if (dateFilterState == index) IndustrialPink else SteelGray
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Log Produksi (${filteredLogs.size})", fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }

        if (filteredLogs.isEmpty()) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text("Tidak ada logs produksi yang cocok.", color = Color.Gray, fontSize = 13.sp)
            }
        } else {
            val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredLogs) { log ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, SteelBlueLight),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        "${log.customer} → ${log.model}",
                                        fontWeight = FontWeight.Black,
                                        fontSize = 13.sp,
                                        color = DarkCharcoal
                                    )
                                    Text(
                                        log.itemName,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 12.sp,
                                        color = IndustrialPink
                                    )
                                    Text(
                                        "Proses: ${log.proses}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = SteelGray
                                    )
                                }
                                Text(
                                    sdf.format(Date(log.tanggal)),
                                    fontSize = 10.sp,
                                    color = Color.Gray
                                )
                            }

                            HorizontalDivider(color = SteelGray.copy(alpha = 0.08f), modifier = Modifier.padding(vertical = 8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                    Column {
                                        Text("QTY INPUT", fontSize = 9.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                                        Text("${log.qty}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    }
                                    Column {
                                        Text("QTY NG", fontSize = 9.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                                        Text("${log.ng}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = IndustrialRed)
                                    }
                                    Column {
                                        Text("QTY GOOD", fontSize = 9.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                                        Text("${log.qtyGood}", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = IndustrialGreen)
                                    }
                                }

                                IconButton(onClick = { viewModel.deleteWipLog(log) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete Log", tint = Color.LightGray)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- SCREEN 5: DATA STOK ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DataStokScreen(viewModel: AppViewModel) {
    val masterList by viewModel.allMasterItems.collectAsState()
    val stokList by viewModel.allStokData.collectAsState()
    val context = LocalContext.current

    // Dialog state for delivery manual
    var showDeliveryDialogFor by remember { mutableStateOf<Triple<String, String, String>?>(null) } // customer, model, item

    // Dialog state for details
    var viewDetailsFor by remember { mutableStateOf<Triple<String, String, String>?>(null) }

    // Aggregate stok by unique items (customer, model, item name)
    // We only get items configured as isFinishGood in MasterItem to populate the finished stock register automatically
    val finishGoodMasters = remember(masterList) {
        masterList.filter { it.isFinishGood && it.isActive }
    }

    val uniqueFinishGoodKeys = remember(finishGoodMasters) {
        finishGoodMasters.map { Triple(it.customer, it.model, it.itemName) }.distinct()
    }

    // Grid statistics
    val totalMasuk = remember(stokList) { stokList.sumOf { it.qtyMasuk } }
    val totalKeluar = remember(stokList) { stokList.sumOf { it.qtyKeluar } }
    val sisaOtomatis = totalMasuk - totalKeluar

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Quick summary KPI Cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = LightPinkAccent),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, IndustrialPink.copy(alpha = 0.15f)),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Total Masuk FG", fontSize = 10.sp, color = IndustrialPinkDark, fontWeight = FontWeight.Bold)
                    Text("$totalMasuk UNIT", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = IndustrialPinkDark)
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = SoftWhite),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, SteelGray.copy(alpha = 0.08f)),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Total Keluar (Deliv)", fontSize = 10.sp, color = SteelGray, fontWeight = FontWeight.Bold)
                    Text("$totalKeluar UNIT", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = DarkCharcoal)
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = IndustrialPink),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1.1f)
            ) {
                Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Sisa Stok (Otomatis)", fontSize = 10.sp, color = Color.White.copy(alpha = 0.8f), fontWeight = FontWeight.Bold)
                    Text("$sisaOtomatis UNIT", fontSize = 14.sp, fontWeight = FontWeight.Black, color = Color.White)
                }
            }
        }

        Text("Register Stok Barang Jadi (Finish Good)", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = DarkCharcoal)

        if (uniqueFinishGoodKeys.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    "Belum ada master item yang diset sebagai 'Finish Good'. Atur di menu Master List.",
                    color = Color.Gray,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(uniqueFinishGoodKeys) { key ->
                    val customer = key.first
                    val model = key.second
                    val itemName = key.third

                    // Filter stock data belonging to this specific key combination
                    val itemStokHist = stokList.filter {
                        it.customer.equals(customer, ignoreCase = true) &&
                                it.model.equals(model, ignoreCase = true) &&
                                it.itemName.equals(itemName, ignoreCase = true)
                    }

                    val accumulatedMasuk = itemStokHist.sumOf { it.qtyMasuk }
                    val accumulatedKeluar = itemStokHist.sumOf { it.qtyKeluar }
                    val stockBalance = accumulatedMasuk - accumulatedKeluar

                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, SteelBlueLight),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "$customer  [ $model ]",
                                        fontWeight = FontWeight.Black,
                                        fontSize = 13.sp,
                                        color = DarkCharcoal
                                    )
                                    Text(
                                        itemName,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 12.sp,
                                        color = IndustrialPink
                                    )
                                }

                                // Stock status indicator
                                Badge(
                                    containerColor = if (stockBalance > 0) IndustrialGreen.copy(alpha = 0.12f) else Color.LightGray.copy(alpha = 0.5f),
                                    contentColor = if (stockBalance > 0) IndustrialGreen else Color.DarkGray
                                ) {
                                    Text(
                                        "Sisa: $stockBalance Unit",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "Total Diproduksi: $accumulatedMasuk",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = SteelGray
                                )
                                Text(
                                    "Total Delivery: $accumulatedKeluar",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = SteelGray
                                )
                            }

                            HorizontalDivider(color = SteelGray.copy(alpha = 0.08f), modifier = Modifier.padding(vertical = 10.dp))

                            // Action Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                OutlinedButton(
                                    onClick = { viewDetailsFor = key },
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.height(32.dp).padding(end = 8.dp),
                                    border = BorderStroke(1.dp, SteelGray.copy(alpha = 0.25f))
                                ) {
                                    Icon(Icons.Default.Info, contentDescription = "Detail", modifier = Modifier.size(14.dp), tint = SteelGray)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Detail Proses", fontSize = 11.sp, color = SteelGray)
                                }

                                Button(
                                    onClick = { showDeliveryDialogFor = key },
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.height(32.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = IndustrialPink)
                                ) {
                                    Icon(Icons.Default.ShoppingCart, contentDescription = "Delivery", modifier = Modifier.size(14.dp), tint = Color.White)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Delivery Manual", fontSize = 11.sp, color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // --- MANUAL DELIVERY ENTRY DIALOG ---
    showDeliveryDialogFor?.let { key ->
        val customer = key.first
        val model = key.second
        val itemName = key.third

        var qtyKeluarText by remember { mutableStateOf("") }
        var notesText by remember { mutableStateOf("") }

        Dialog(onDismissRequest = { showDeliveryDialogFor = null }) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                modifier = Modifier.fillMaxWidth().padding(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Input Delivery Manual",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = IndustrialPink
                    )
                    
                    Text(
                        "Barang: $customer - $model\nItem: $itemName",
                        fontSize = 12.sp,
                        color = SteelGray
                    )

                    OutlinedTextField(
                        value = qtyKeluarText,
                        onValueChange = { qtyKeluarText = it.filter { c -> c.isDigit() } },
                        label = { Text("Qty Keluar / Kirim") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = notesText,
                        onValueChange = { notesText = it },
                        label = { Text("Keterangan Penerima / No Surat Jalan") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        OutlinedButton(
                            onClick = { showDeliveryDialogFor = null },
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            Text("Batal")
                        }
                        Button(
                            onClick = {
                                val qtyKirim = qtyKeluarText.toIntOrNull() ?: 0
                                if (qtyKirim <= 0) {
                                    Toast.makeText(context, "Kuantitas kirim harus di atas 0!", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                if (notesText.isBlank()) {
                                    Toast.makeText(context, "Surat jalan / keterangan wajib diisi!", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }

                                viewModel.addManualDelivery(
                                    customer = customer,
                                    model = model,
                                    itemName = itemName,
                                    qtyKeluar = qtyKirim,
                                    keterangan = notesText
                                ) { success, msg ->
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    if (success) {
                                        showDeliveryDialogFor = null
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = IndustrialPink)
                        ) {
                            Text("Simpan & Kurangi Stok")
                        }
                    }
                }
            }
        }
    }

    // --- DETAIL PROSES / CARD HISTORIC TRANSACTIONS DIALOG ---
    viewDetailsFor?.let { key ->
        val customer = key.first
        val model = key.second
        val itemName = key.third

        // Get both delivery / out records and completing wip_logs for detail processes
        val filteredStokLogs = stokList.filter {
            it.customer.equals(customer, ignoreCase = true) &&
                    it.model.equals(model, ignoreCase = true) &&
                    it.itemName.equals(itemName, ignoreCase = true)
        }.sortedByDescending { it.tanggal }

        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())

        Dialog(onDismissRequest = { viewDetailsFor = null }) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.75f)
                    .padding(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Kartu Kendali & Detail Proses",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = IndustrialPink
                    )

                    Text(
                        "Barang: $customer - $model\nItem: $itemName",
                        fontSize = 12.sp,
                        color = SteelGray,
                        fontWeight = FontWeight.Bold
                    )

                    HorizontalDivider(color = SteelGray.copy(alpha = 0.1f))

                    Text("Riwayat Transaksi Stok:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = DarkCharcoal)

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (filteredStokLogs.isEmpty()) {
                            item {
                                Text("Tidak ada logs data stok.", fontSize = 12.sp, color = Color.Gray, modifier = Modifier.padding(12.dp))
                            }
                        } else {
                            items(filteredStokLogs) { stTrans ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = SoftWhite),
                                    border = BorderStroke(1.dp, SteelGray.copy(alpha = 0.05f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                stTrans.keterangan,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = DarkCharcoal
                                            )
                                            Text(
                                                sdf.format(Date(stTrans.tanggal)),
                                                fontSize = 10.sp,
                                                color = Color.Gray
                                            )
                                        }

                                        if (stTrans.qtyMasuk > 0) {
                                            Badge(
                                                containerColor = IndustrialGreen.copy(alpha = 0.15f),
                                                contentColor = IndustrialGreen
                                            ) {
                                                Text(
                                                    "+${stTrans.qtyMasuk} UNIT",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp,
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                                )
                                            }
                                        } else {
                                            Badge(
                                                containerColor = IndustrialRed.copy(alpha = 0.15f),
                                                contentColor = IndustrialRed
                                            ) {
                                                Text(
                                                    "-${stTrans.qtyKeluar} UNIT",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp,
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                                )
                                            }
                                        }

                                        IconButton(onClick = { viewModel.deleteStokData(stTrans) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete", modifier = Modifier.size(16.dp), tint = Color.LightGray)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Button(
                        onClick = { viewDetailsFor = null },
                        colors = ButtonDefaults.buttonColors(containerColor = SteelGray),
                        modifier = Modifier.fillMaxWidth().height(40.dp)
                    ) {
                        Text("Tutup", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}
