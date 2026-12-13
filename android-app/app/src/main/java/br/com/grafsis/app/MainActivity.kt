package br.com.grafsis.app

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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

    var activeTab by remember { mutableIntStateOf(0) } // 0=Etapas, 1=Venda, 2=m², 3=3D
    var clients by remember { mutableStateOf<List<Client>>(emptyList()) }
    var products by remember { mutableStateOf<List<Product>>(emptyList()) }
    var orders by remember { mutableStateOf<List<Order>>(emptyList()) }
    var refreshing by remember { mutableStateOf(false) }
    var prefilledItem by remember { mutableStateOf<OrderItem?>(null) }

    fun syncAll() {
        scope.launch {
            refreshing = true
            val cRes = SupabaseRepository.fetchClients()
            val cList = cRes.getOrDefault(clients)
            clients = cList
            val pRes = SupabaseRepository.fetchProducts()
            products = pRes.getOrDefault(products)
            val oRes = SupabaseRepository.fetchOrders(cList.associateBy { it.id })
            orders = oRes.getOrDefault(orders)
            refreshing = false
        }
    }

    LaunchedEffect(user.id) {
        syncAll()
    }

    val canCreateOrders = !user.role.equals("PRODUCAO", ignoreCase = true)
    val canViewValues = !user.role.equals("PRODUCAO", ignoreCase = true)

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = GrafsisNavy,
                    titleContentColor = Color.White,
                    actionIconContentColor = Color.White
                ),
                title = {
                    Column {
                        Text("GRAFSIS Mobile", fontWeight = FontWeight.Black, fontSize = 17.sp)
                        Text(
                            "${user.operador} • ${user.role} • ${if (SupabaseRepository.isCloudOnline) "Nuvem OK" else "Modo Local"}",
                            fontSize = 11.sp,
                            color = if (SupabaseRepository.isCloudOnline) Color(0xFF86EFAC) else Color(0xFFFDE68A)
                        )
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
                    IconButton(onClick = { currentUser = null }) {
                        Icon(Icons.Default.ExitToApp, contentDescription = "Sair")
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(containerColor = Color.White) {
                NavigationBarItem(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    icon = { Icon(Icons.Default.ListAlt, contentDescription = null) },
                    label = { Text("Etapas", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                )
                if (canCreateOrders) {
                    NavigationBarItem(
                        selected = activeTab == 1,
                        onClick = { activeTab = 1 },
                        icon = { Icon(Icons.Default.AddShoppingCart, contentDescription = null) },
                        label = { Text("Venda", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                    )
                    NavigationBarItem(
                        selected = activeTab == 2,
                        onClick = { activeTab = 2 },
                        icon = { Icon(Icons.Default.Calculate, contentDescription = null) },
                        label = { Text("Calc. m²", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                    )
                    NavigationBarItem(
                        selected = activeTab == 3,
                        onClick = { activeTab = 3 },
                        icon = { Icon(Icons.Default.ViewInAr, contentDescription = null) },
                        label = { Text("3D", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                    )
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (activeTab) {
                0 -> StagesScreen(
                    orders = orders,
                    canViewValues = canViewValues,
                    isRefreshing = refreshing,
                    onRefresh = { syncAll() },
                    onPhaseUpdated = { orderId, newPhaseId ->
                        orders = orders.map { if (it.id == orderId) it.copy(statusFase = newPhaseId) else it }
                    }
                )
                1 -> SalesScreen(
                    user = user,
                    clients = clients,
                    products = products,
                    prefilledItem = prefilledItem,
                    onClearPrefilledItem = { prefilledItem = null },
                    onOrderCreated = { created ->
                        orders = listOf(created) + orders
                    }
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
            }
        }
    }
}
