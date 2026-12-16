package br.com.grafsis.app

import android.content.Context
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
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
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import br.com.grafsis.app.data.*
import br.com.grafsis.app.ui.*
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : FragmentActivity() {

    private fun isBiometricSupported(): Boolean {
        val bm = BiometricManager.from(this)
        val res = bm.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK
        )
        return res == BiometricManager.BIOMETRIC_SUCCESS
    }

    private fun promptBiometric(onSuccess: () -> Unit) {
        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onSuccess()
                }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Acesso GRAFSIS")
            .setSubtitle("Use sua digital para entrar rapidamente")
            .setNegativeButtonText("Usar senha")
            .build()
        prompt.authenticate(info)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SupabaseRepository.init(this)
        val prefs = getSharedPreferences("grafsis_mobile_prefs", Context.MODE_PRIVATE)
        val savedCpf = prefs.getString("last_cpf", "") ?: ""
        val keepConn = prefs.getBoolean("keep_connected", true)
        val savedUserJson = prefs.getString("saved_user_json", null)
        val biometricOk = isBiometricSupported()

        fun parseSavedUser(): GrafsisUser? {
            if (savedUserJson.isNullOrBlank()) return null
            return try {
                val o = JSONObject(savedUserJson)
                GrafsisUser(
                    id = o.optString("id"),
                    operador = o.optString("operador"),
                    nome = o.optString("nome"),
                    cpf = o.optString("cpf"),
                    login = o.optString("login"),
                    role = o.optString("role", "VENDAS"),
                    empresaId = o.optString("empresaId", "001"),
                    empresaCnpj = o.optString("empresaCnpj", "")
                )
            } catch (_: Exception) {
                null
            }
        }

        fun saveUserSession(user: GrafsisUser?, keep: Boolean, cpf: String) {
            val ed = prefs.edit().putString("last_cpf", cpf).putBoolean("keep_connected", keep)
            if (user != null) {
                val o = JSONObject().apply {
                    put("id", user.id)
                    put("operador", user.operador)
                    put("nome", user.nome)
                    put("cpf", user.cpf)
                    put("login", user.login)
                    put("role", user.role)
                    put("empresaId", user.empresaId)
                    put("empresaCnpj", user.empresaCnpj)
                }
                ed.putString("saved_user_json", o.toString())
            } else if (!keep) {
                ed.remove("saved_user_json")
            }
            ed.apply()
        }

        val rememberedUser = parseSavedUser()

        setContent {
            GrafsisTheme {
                var currentUser by remember {
                    mutableStateOf(if (keepConn && rememberedUser != null) rememberedUser else null)
                }
                var keepConnectedState by remember { mutableStateOf(keepConn) }

                if (currentUser == null) {
                    LoginScreen(
                        initialCpf = savedCpf,
                        initialKeepConnected = keepConnectedState,
                        canUseBiometric = biometricOk && rememberedUser != null,
                        onBiometricClick = {
                            if (rememberedUser != null) {
                                promptBiometric {
                                    currentUser = rememberedUser
                                }
                            }
                        },
                        onLoginSuccess = { user, cpf, keep ->
                            keepConnectedState = keep
                            saveUserSession(user, keep, cpf)
                            currentUser = user
                        }
                    )
                } else {
                    GrafsisMobileApp(
                        user = currentUser!!,
                        keepConnected = keepConnectedState,
                        biometricAvailable = biometricOk,
                        onToggleKeepConnected = { enabled ->
                            keepConnectedState = enabled
                            saveUserSession(currentUser, enabled, currentUser!!.cpf)
                        },
                        onLogout = {
                            prefs.edit().putBoolean("keep_connected", false).apply()
                            keepConnectedState = false
                            currentUser = null
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GrafsisMobileApp(
    user: GrafsisUser,
    keepConnected: Boolean,
    biometricAvailable: Boolean,
    onToggleKeepConnected: (Boolean) -> Unit,
    onLogout: () -> Unit
) {
    val scope = rememberCoroutineScope()

    var activeTab by remember { mutableIntStateOf(0) } // 0=Etapas, 1=Venda, 2=m², 3=3D, 4=Financeiro
    var companyName by remember { mutableStateOf("TOP DIGITAL") }
    var clients by remember { mutableStateOf<List<Client>>(emptyList()) }
    var products by remember { mutableStateOf<List<Product>>(emptyList()) }
    var orders by remember { mutableStateOf<List<Order>>(emptyList()) }
    var financeEntries by remember { mutableStateOf<List<FinanceEntry>>(emptyList()) }
    var selectedOrderForDetail by remember { mutableStateOf<Order?>(null) }
    var showSettingsModal by remember { mutableStateOf(false) }
    var refreshing by remember { mutableStateOf(false) }
    var prefilledItem by remember { mutableStateOf<OrderItem?>(null) }

    val todayFormatted = remember {
        SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR")).format(Date())
    }

    fun syncAll() {
        scope.launch {
            refreshing = true
            SupabaseRepository.setActiveTenant(user.empresaId, user.empresaCnpj)
            companyName = SupabaseRepository.fetchActiveCompanyName(user.empresaId)
            val cList = SupabaseRepository.fetchClients().getOrDefault(emptyList())
            clients = cList
            products = SupabaseRepository.fetchProducts().getOrDefault(emptyList())
            orders = SupabaseRepository.fetchOrders(cList.associateBy { it.id }).getOrDefault(emptyList())
            if (user.canAccessFinance()) {
                financeEntries = SupabaseRepository.fetchFinance().getOrDefault(emptyList())
            } else {
                financeEntries = emptyList()
            }
            refreshing = false
        }
    }

    LaunchedEffect(user.id, user.empresaId) {
        // Zera listas em memória ao trocar de usuário/CNPJ para nunca exibir dados de outra gráfica
        clients = emptyList()
        products = emptyList()
        orders = emptyList()
        financeEntries = emptyList()
        SupabaseRepository.setActiveTenant(user.empresaId, user.empresaCnpj)
        syncAll()
    }

    Scaffold(
        topBar = {
            // Cabeçalho Customizado Harmonizado (sempre visível em todas as telas, sem cortar texto)
            Surface(
                color = GrafsisNavy,
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.grafsis_logo_login),
                                contentDescription = "GRAFSIS",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.padding(3.dp).fillMaxSize()
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = "CLIENTE: $companyName",
                                fontWeight = FontWeight.Black,
                                fontSize = 12.sp,
                                color = Color.White,
                                maxLines = 1
                            )
                            Text(
                                text = "USUÁRIO: ${user.operador.uppercase()} - ${user.role.uppercase()}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = Color(0xFF93C5FD),
                                maxLines = 1
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(if (SupabaseRepository.isCloudOnline) Color(0xFF4ADE80) else Color(0xFFFBBF24))
                                )
                                Text(
                                    text = "DATA: $todayFormatted",
                                    fontSize = 11.sp,
                                    color = Color(0xFFE2E8F0),
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (refreshing) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp).padding(end = 4.dp)
                            )
                        }
                        IconButton(onClick = { showSettingsModal = true }) {
                            Surface(
                                color = Color(0x26FFFFFF),
                                shape = CircleShape,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Default.Settings,
                                        contentDescription = "Configurações",
                                        tint = Color(0xFFFBBF24),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                        IconButton(onClick = { selectedOrderForDetail = null; onLogout() }) {
                            Icon(Icons.Default.ExitToApp, contentDescription = "Sair", tint = Color.White)
                        }
                    }
                }
            }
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
                        onOpenOrderDetail = { ord -> selectedOrderForDetail = ord },
                        onCreateNewOrder = { activeTab = 1 }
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
                        onOpenOrderDetail = { ord -> selectedOrderForDetail = ord },
                        onClientCreated = { cli -> clients = listOf(cli) + clients },
                        onProductCreated = { prod -> products = listOf(prod) + products }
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

    if (showSettingsModal) {
        SettingsModal(
            user = user,
            keepConnected = keepConnected,
            biometricAvailable = biometricAvailable,
            onToggleKeepConnected = onToggleKeepConnected,
            onDismiss = { showSettingsModal = false }
        )
    }
}
