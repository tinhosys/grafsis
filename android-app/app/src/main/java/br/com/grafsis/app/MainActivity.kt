package br.com.grafsis.app

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.grafsis.app.data.*
import br.com.grafsis.app.ui.*
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SupabaseRepository.init(this)
        val prefs = getSharedPreferences("grafsis_mobile_prefs", Context.MODE_PRIVATE)
        val savedCpf = prefs.getString("last_cpf", "") ?: ""

        setContent {
            GrafsisTheme {
                GrafsisMobileApp(
                    initialCpf = savedCpf,
                    onSaveCpf = { cpf -> prefs.edit().putString("last_cpf", cpf).apply() }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GrafsisMobileApp(
    initialCpf: String,
    onSaveCpf: (String) -> Unit
) {
    var currentUser by remember { mutableStateOf<GrafsisUser?>(null) }

    if (currentUser == null) {
        LoginScreen(
            initialCpf = initialCpf,
            onLoginSuccess = { user, cpf ->
                onSaveCpf(cpf)
                currentUser = user
            }
        )
        return
    }

    val user = currentUser!!
    val scope = rememberCoroutineScope()

    var activeTab by remember { mutableIntStateOf(0) } // 0=Etapas, 1=Venda, 2=m², 3=3D, 4=Financeiro
    var clients by remember { mutableStateOf<List<Client>>(emptyList()) }
    var products by remember { mutableStateOf<List<Product>>(emptyList()) }
    var orders by remember { mutableStateOf<List<Order>>(emptyList()) }
    var financeEntries by remember { mutableStateOf<List<FinanceEntry>>(emptyList()) }
    var selectedOrderForDetail by remember { mutableStateOf<Order?>(null) }
    var refreshing by remember { mutableStateOf(false) }
    var prefilledItem by remember { mutableStateOf<OrderItem?>(null) }

    fun syncAll() {
        scope.launch {
            refreshing = true
            val cList = SupabaseRepository.fetchClients().getOrDefault(clients)
            clients = cList
            products = SupabaseRepository.fetchProducts().getOrDefault(products)
            orders = SupabaseRepository.fetchOrders(cList.associateBy { it.id }).getOrDefault(orders)
            if (user.canAccessFinance()) {
                financeEntries = SupabaseRepository.fetchFinance().getOrDefault(financeEntries)
            }
            refreshing = false
        }
    }

    LaunchedEffect(user.id) {
        syncAll()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = GrafsisNavy,
                    titleContentColor = Color.White,
                    actionIconContentColor = Color.White
                ),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Image(
                            painter = painterResource(id = R.drawable.grafsis_logo),
                            contentDescription = "GRAFSIS",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(width = 46.dp, height = 34.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Column {
                            Text("GRAFSIS v1.008", fontWeight = FontWeight.Black, fontSize = 15.sp)
                            Text(
                                "${user.operador} • ${user.role} • ${if (SupabaseRepository.isCloudOnline) "Nuvem OK" else "Modo Local"}",
                                fontSize = 10.sp,
                                color = if (SupabaseRepository.isCloudOnline) Color(0xFF86EFAC) else Color(0xFFFDE68A)
                            )
                        }
                    }
                },
                actions = {
                    if (refreshing) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp).padding(end = 4.dp)
                        )
                    }
                    IconButton(onClick = { selectedOrderForDetail = null; currentUser = null }) {
                        Icon(Icons.Default.ExitToApp, contentDescription = "Sair")
                    }
                }
            )
        },
        bottomBar = {
            if (selectedOrderForDetail == null) {
                NavigationBar(containerColor = Color.White) {
                    NavigationBarItem(
                        selected = activeTab == 0,
                        onClick = { activeTab = 0 },
                        icon = { Icon(Icons.Default.ListAlt, contentDescription = null) },
                        label = { Text("Etapas", fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
                    )
                    if (user.canCreateOrders()) {
                        NavigationBarItem(
                            selected = activeTab == 1,
                            onClick = { activeTab = 1 },
                            icon = { Icon(Icons.Default.AddShoppingCart, contentDescription = null) },
                            label = { Text("Venda", fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
                        )
                        NavigationBarItem(
                            selected = activeTab == 2,
                            onClick = { activeTab = 2 },
                            icon = { Icon(Icons.Default.Calculate, contentDescription = null) },
                            label = { Text("m²", fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
                        )
                        NavigationBarItem(
                            selected = activeTab == 3,
                            onClick = { activeTab = 3 },
                            icon = { Icon(Icons.Default.ViewInAr, contentDescription = null) },
                            label = { Text("3D", fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
                        )
                    }
                    if (user.canAccessFinance()) {
                        NavigationBarItem(
                            selected = activeTab == 4,
                            onClick = {
                                activeTab = 4
                                scope.launch { financeEntries = SupabaseRepository.fetchFinance().getOrDefault(financeEntries) }
                            },
                            icon = { Icon(Icons.Default.AccountBalanceWallet, contentDescription = null) },
                            label = { Text("Finan.", fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (selectedOrderForDetail != null) {
                OrderDetailScreen(
                    order = selectedOrderForDetail!!,
                    user = user,
                    onBack = { selectedOrderForDetail = null },
                    onOrderUpdated = { upd ->
                        selectedOrderForDetail = upd
                        orders = orders.map { if (it.id == upd.id) upd else it }
                        if (user.canAccessFinance()) {
                            scope.launch { financeEntries = SupabaseRepository.fetchFinance().getOrDefault(financeEntries) }
                        }
                    }
                )
            } else {
                when (activeTab) {
                    0 -> StagesScreen(
                        user = user,
                        orders = orders,
                        canViewValues = user.canViewValues(),
                        isRefreshing = refreshing,
                        onRefresh = { syncAll() },
                        onOrderUpdated = { upd ->
                            orders = orders.map { if (it.id == upd.id) upd else it }
                        },
                        onOpenOrderDetail = { ord -> selectedOrderForDetail = ord }
                    )
                    1 -> SalesScreen(
                        user = user,
                        clients = clients,
                        products = products,
                        prefilledItem = prefilledItem,
                        onClearPrefilledItem = { prefilledItem = null },
                        onOrderCreated = { created ->
                            orders = listOf(created) + orders
                            if (user.canAccessFinance()) {
                                scope.launch { financeEntries = SupabaseRepository.fetchFinance().getOrDefault(financeEntries) }
                            }
                        },
                        onOpenOrderDetail = { ord -> selectedOrderForDetail = ord }
                    )
                    2 -> CalcM2Screen(
                        products = products,
                        onSendToSale = { item ->
                            prefilledItem = item
                            activeTab = 1
                        }
                    )
                    3 -> Calc3DScreen(
                        user = user,
                        clients = clients,
                        onOrderCreated = { created ->
                            orders = listOf(created) + orders
                        }
                    )
                    4 -> if (user.canAccessFinance()) {
                        FinanceScreen(
                            entries = financeEntries,
                            isRefreshing = refreshing,
                            onRefresh = { syncAll() },
                            onEntriesChanged = {
                                scope.launch { financeEntries = SupabaseRepository.fetchFinance().getOrDefault(financeEntries) }
                            }
                        )
                    }
                }
            }
        }
    }
}
