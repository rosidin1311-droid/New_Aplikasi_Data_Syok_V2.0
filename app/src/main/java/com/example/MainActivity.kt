package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.MainActivity.Screen
import com.example.ui.*
import com.example.ui.theme.*
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    enum class Screen(val title: String, val icon: ImageVector) {
        InputProduksi("📝 Input Produksi", Icons.Default.Edit),
        MasterList("📋 Master List", Icons.Default.List),
        AddMaster("➕ Add Master", Icons.Default.Add),
        LaporanWIP("📊 Laporan WIP", Icons.Default.DateRange),
        DataStok("📦 Data Stok", Icons.Default.ShoppingCart)
    }

    private val viewModel: AppViewModel by viewModels()

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
                val scope = rememberCoroutineScope()
                var currentScreen by remember { mutableStateOf(Screen.InputProduksi) }
                val context = LocalContext.current

                ModalNavigationDrawer(
                    drawerState = drawerState,
                    drawerContent = {
                        ModalDrawerSheet(
                            drawerContainerColor = Color.White,
                            modifier = Modifier.width(300.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(LightPinkAccent)
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.Start
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    // Premium App Icon Thumbnail
                                    Image(
                                        painter = painterResource(id = R.drawable.stok_logo),
                                        contentDescription = "DATA STOK logo",
                                        modifier = Modifier
                                            .size(50.dp)
                                            .background(Color.White, RoundedCornerShape(8.dp))
                                            .padding(2.dp)
                                    )
                                    Column {
                                        Text(
                                            "DATA STOK 2.0",
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = IndustrialPinkDark
                                        )
                                        Text(
                                            "Production Management System",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SteelGray
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Navigation Menu items
                            Screen.values().forEach { screen ->
                                NavigationDrawerItem(
                                    icon = { Icon(screen.icon, contentDescription = screen.title) },
                                    label = { Text(screen.title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp) },
                                    selected = currentScreen == screen,
                                    colors = NavigationDrawerItemDefaults.colors(
                                        selectedContainerColor = LightPinkAccent.copy(alpha = 0.8f),
                                        unselectedContainerColor = Color.Transparent,
                                        selectedTextColor = IndustrialPinkDark,
                                        unselectedTextColor = DarkCharcoal,
                                        selectedIconColor = IndustrialPinkDark,
                                        unselectedIconColor = SteelGray
                                    ),
                                    onClick = {
                                        currentScreen = screen
                                        scope.launch { drawerState.close() }
                                    },
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
                                )
                            }

                            HorizontalDivider(color = SteelGray.copy(alpha = 0.1f), modifier = Modifier.padding(vertical = 12.dp, horizontal = 12.dp))

                            // Direct Excel Export Button inside Sidebar Popup drawer
                            Button(
                                onClick = {
                                    viewModel.exportAllToExcel(context)
                                    scope.launch { drawerState.close() }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = SteelGray),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .height(44.dp)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = "Export Excel", modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("📥 Export Excel (Multi Sheet)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                ) {
                    Scaffold(
                        topBar = {
                            CenterAlignedTopAppBar(
                                title = {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            "DATA STOK 2.0",
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White
                                        )
                                        Text(
                                            "Production Management System",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = Color.White.copy(alpha = 0.8f)
                                        )
                                    }
                                },
                                navigationIcon = {
                                    IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                        Icon(
                                            imageVector = Icons.Default.Menu,
                                            contentDescription = "Menu Sidebar Popup",
                                            tint = Color.White
                                        )
                                    }
                                },
                                actions = {
                                    IconButton(onClick = {
                                        viewModel.exportAllToExcel(context)
                                        Toast.makeText(context, "Mempersiapkan data ekspor...", Toast.LENGTH_SHORT).show()
                                    }) {
                                        Icon(
                                            imageVector = Icons.Default.Share,
                                            contentDescription = "Export Excel Action",
                                            tint = Color.White
                                        )
                                    }
                                },
                                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                                    containerColor = IndustrialPink
                                )
                            )
                        }
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                                .background(LightPinkAccent)
                        ) {
                            when (currentScreen) {
                                Screen.InputProduksi -> InputProduksiScreen(viewModel = viewModel)
                                Screen.MasterList -> MasterListScreen(viewModel = viewModel)
                                Screen.AddMaster -> AddMasterScreen(viewModel = viewModel)
                                Screen.LaporanWIP -> LaporanWIPScreen(viewModel = viewModel)
                                Screen.DataStok -> DataStokScreen(viewModel = viewModel)
                            }
                        }
                    }
                }
            }
        }
    }
}
