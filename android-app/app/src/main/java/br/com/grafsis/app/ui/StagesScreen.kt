package br.com.grafsis.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.grafsis.app.data.GrafsisPhases
import br.com.grafsis.app.data.GrafsisUser
import br.com.grafsis.app.data.Order
import br.com.grafsis.app.data.SupabaseRepository
import br.com.grafsis.app.data.toBrl
import kotlinx.coroutines.launch

@Composable
fun StagesScreen(
    user: GrafsisUser,
    orders: List<Order>,
    canViewValues: Boolean,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onOrderUpdated: (Order) -> Unit,
    onOpenOrderDetail: (Order) -> Unit,
    onCreateNewOrder: () -> Unit
) {
    var selectedPhaseId by remember { mutableStateOf("ALL") }
    var search by remember { mutableStateOf("") }
    var busyOrderId by remember { mutableStateOf<String?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val filtered = remember(orders, selectedPhaseId, search) {
        orders.filter { o ->
            val matchPhase = selectedPhaseId == "ALL" || o.statusFase.equals(selectedPhaseId, ignoreCase = true)
            val q = search.trim().lowercase()
            val matchSearch = q.isEmpty() ||
                o.clienteNome.lowercase().contains(q) ||
                o.numero.lowercase().contains(q)
            matchPhase && matchSearch
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Etapas dos Pedidos", fontWeight = FontWeight.Black, fontSize = 20.sp, color = GrafsisNavy)
                Text("${filtered.size} pedido(s) exibido(s)", fontSize = 12.sp, color = Color(0xFF64748B))
            }
            IconButton(onClick = onRefresh, enabled = !isRefreshing) {
                Icon(Icons.Default.Refresh, contentDescription = "Atualizar", tint = GrafsisBlue)
            }
        }

        Spacer(Modifier.height(8.dp))

        // Cards interativos de resumo rápido (toque para filtrar na hora)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            val emAprov = orders.count { it.statusFase.equals("aprovacao", ignoreCase = true) }
            val emProd = orders.count {
                it.statusFase.equals("liberado", ignoreCase = true) ||
                    it.statusFase.equals("producao", ignoreCase = true) ||
                    it.statusFase.equals("acabamento", ignoreCase = true)
            }
            val entregues = orders.count { it.statusFase.equals("entregue", ignoreCase = true) }

            Card(
                colors = CardDefaults.cardColors(containerColor = if (selectedPhaseId == "ALL") Color(0xFFDBEAFE) else Color.White),
                shape = RoundedCornerShape(12.dp),
                elevation = CardDefaults.cardElevation(1.dp),
                modifier = Modifier.weight(1f).clickable { selectedPhaseId = "ALL" }
            ) {
                Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${orders.size}", fontWeight = FontWeight.Black, fontSize = 18.sp, color = GrafsisBlue)
                    Text("Total", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF475569), maxLines = 1)
                }
            }
            Card(
                colors = CardDefaults.cardColors(containerColor = if (selectedPhaseId == "aprovacao") Color(0xFFFCE7F3) else Color.White),
                shape = RoundedCornerShape(12.dp),
                elevation = CardDefaults.cardElevation(1.dp),
                modifier = Modifier.weight(1f).clickable { selectedPhaseId = "aprovacao" }
            ) {
                Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$emAprov", fontWeight = FontWeight.Black, fontSize = 18.sp, color = Color(0xFFDB2777))
                    Text("Aprov.", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF475569), maxLines = 1)
                }
            }
            Card(
                colors = CardDefaults.cardColors(containerColor = if (selectedPhaseId == "producao") Color(0xFFEDE9FE) else Color.White),
                shape = RoundedCornerShape(12.dp),
                elevation = CardDefaults.cardElevation(1.dp),
                modifier = Modifier.weight(1f).clickable { selectedPhaseId = "producao" }
            ) {
                Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$emProd", fontWeight = FontWeight.Black, fontSize = 18.sp, color = GrafsisViolet)
                    Text("Produção", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF475569), maxLines = 1)
                }
            }
            Card(
                colors = CardDefaults.cardColors(containerColor = if (selectedPhaseId == "entregue") Color(0xFFD1FAE5) else Color.White),
                shape = RoundedCornerShape(12.dp),
                elevation = CardDefaults.cardElevation(1.dp),
                modifier = Modifier.weight(1f).clickable { selectedPhaseId = "entregue" }
            ) {
                Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$entregues", fontWeight = FontWeight.Black, fontSize = 18.sp, color = GrafsisEmerald)
                    Text("Entreg.", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF475569), maxLines = 1)
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text("Buscar por cliente ou #código...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(10.dp))

        // Filtro horizontal das 8 fases
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = selectedPhaseId == "ALL",
                onClick = { selectedPhaseId = "ALL" },
                label = { Text("Todas (${orders.size})", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
            )
            GrafsisPhases.all.forEach { ph ->
                val count = orders.count { it.statusFase.equals(ph.id, ignoreCase = true) }
                FilterChip(
                    selected = selectedPhaseId == ph.id,
                    onClick = { selectedPhaseId = ph.id },
                    label = { Text("${ph.shortLabel} ($count)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                )
            }
        }

        if (errorMsg != null) {
            Spacer(Modifier.height(6.dp))
            Text(errorMsg!!, color = Color(0xFFDC2626), fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.height(8.dp))

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(2.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("📋", fontSize = 34.sp)
                        Text(
                            "Nenhum pedido nesta etapa",
                            fontWeight = FontWeight.Black,
                            fontSize = 16.sp,
                            color = GrafsisNavy
                        )
                        Text(
                            "Crie uma nova venda agora mesmo ou toque em atualizar para buscar pedidos da nuvem.",
                            fontSize = 12.sp,
                            color = Color(0xFF64748B)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = onRefresh,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Atualizar", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            if (user.canCreateOrders()) {
                                Button(
                                    onClick = onCreateNewOrder,
                                    colors = ButtonDefaults.buttonColors(containerColor = GrafsisBlue),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1.3f)
                                ) {
                                    Text("+ Novo Pedido", fontWeight = FontWeight.Black, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(filtered, key = { it.id }) { ord ->
                    val phase = GrafsisPhases.byId(ord.statusFase)
                    val prev = GrafsisPhases.prevPhase(ord.statusFase)
                    val next = GrafsisPhases.nextPhase(ord.statusFase)
                    val isBusy = busyOrderId == ord.id

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenOrderDetail(ord) }
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = Color(0xFFEFF6FF),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "#${ord.numero}",
                                        color = GrafsisBlue,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Surface(
                                    color = Color(phase.colorHex),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = phase.label.uppercase(),
                                        color = Color.White,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 10.sp,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Text(
                                text = ord.clienteNome,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = GrafsisNavy
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Prazo: ${ord.previsaoEntrega.ifBlank { "A combinar" }} • 📷 ${ord.anexos.size} • 💬 ${ord.historico.size}",
                                    fontSize = 11.sp,
                                    color = Color(0xFF475569)
                                )
                                if (canViewValues) {
                                    Text(
                                        text = ord.valorFinal.toBrl(),
                                        fontWeight = FontWeight.Black,
                                        fontSize = 14.sp,
                                        color = Color(0xFF0F172A)
                                    )
                                }
                            }

                            Text(
                                text = "Toque no card para Editar, Fotos, Caixa/Recibo, WhatsApp e Chat",
                                fontSize = 10.sp,
                                color = GrafsisBlue,
                                fontWeight = FontWeight.SemiBold
                            )

                            HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        if (prev != null) {
                                            busyOrderId = ord.id
                                            errorMsg = null
                                            scope.launch {
                                                val r = SupabaseRepository.updateOrderPhase(ord, prev.id, user)
                                                busyOrderId = null
                                                r.onSuccess { upd -> onOrderUpdated(upd) }
                                                    .onFailure { errorMsg = it.message }
                                            }
                                        }
                                    },
                                    enabled = prev != null && !isBusy,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(prev?.shortLabel ?: "Início", fontSize = 12.sp)
                                }

                                Button(
                                    onClick = {
                                        if (next != null) {
                                            busyOrderId = ord.id
                                            errorMsg = null
                                            scope.launch {
                                                val r = SupabaseRepository.updateOrderPhase(ord, next.id, user)
                                                busyOrderId = null
                                                r.onSuccess { upd -> onOrderUpdated(upd) }
                                                    .onFailure { errorMsg = it.message }
                                            }
                                        }
                                    },
                                    enabled = next != null && !isBusy,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = GrafsisBlue),
                                    modifier = Modifier.weight(1.3f)
                                ) {
                                    if (isBusy) {
                                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    } else {
                                        Text(
                                            text = if (next != null) "Avançar: ${next.shortLabel}" else "Concluído ✓",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (next != null) {
                                            Spacer(Modifier.width(4.dp))
                                            Icon(Icons.Default.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
