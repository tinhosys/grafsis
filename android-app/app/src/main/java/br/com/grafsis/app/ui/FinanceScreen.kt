package br.com.grafsis.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.grafsis.app.data.FinanceEntry
import br.com.grafsis.app.data.SupabaseRepository
import br.com.grafsis.app.data.toBrl
import kotlinx.coroutines.launch

@Composable
fun FinanceScreen(
    entries: List<FinanceEntry>,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onEntriesChanged: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var filterTipo by remember { mutableStateOf("todos") }
    var showNewDialog by remember { mutableStateOf<String?>(null) } // "receber" ou "pagar"

    val totalReceber = entries.filter { it.tipo == "receber" && it.status != "pago" }.sumOf { it.valor }
    val totalPagar = entries.filter { it.tipo == "pagar" && it.status != "pago" }.sumOf { it.valor }
    val saldo = totalReceber - totalPagar

    val filtered = remember(entries, filterTipo) {
        if (filterTipo == "todos") entries else entries.filter { it.tipo == filterTipo }
    }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Financeiro", fontWeight = FontWeight.Black, fontSize = 20.sp, color = GrafsisNavy)
                Text("Contas a Receber e a Pagar", fontSize = 12.sp, color = Color(0xFF64748B))
            }
            IconButton(onClick = onRefresh, enabled = !isRefreshing) {
                Icon(Icons.Default.Refresh, contentDescription = "Atualizar", tint = GrafsisBlue)
            }
        }

        // Resumo 3 cards
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFFECFDF5)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text("A RECEBER", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = GrafsisEmerald)
                    Text(totalReceber.toBrl(), fontSize = 13.sp, fontWeight = FontWeight.Black, color = Color(0xFF065F46))
                }
            }
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF2F2)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text("A PAGAR", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFFDC2626))
                    Text(totalPagar.toBrl(), fontSize = 13.sp, fontWeight = FontWeight.Black, color = Color(0xFF991B1B))
                }
            }
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFFEFF6FF)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text("SALDO", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = GrafsisBlue)
                    Text(saldo.toBrl(), fontSize = 13.sp, fontWeight = FontWeight.Black, color = GrafsisNavy)
                }
            }
        }

        // Botões + Receber / + Pagar
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = { showNewDialog = "receber" },
                colors = ButtonDefaults.buttonColors(containerColor = GrafsisEmerald),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("A Receber", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = { showNewDialog = "pagar" },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE11D48)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("A Pagar", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Filtros
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf("todos" to "Todos", "receber" to "A Receber", "pagar" to "A Pagar").forEach { (id, label) ->
                FilterChip(
                    selected = filterTipo == id,
                    onClick = { filterTipo = id },
                    label = { Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Nenhum lançamento financeiro registrado.", color = Color(0xFF64748B))
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(filtered, key = { it.id }) { item ->
                    val isReceber = item.tipo == "receber"
                    val isPago = item.status == "pago"
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        color = if (isReceber) Color(0xFFD1FAE5) else Color(0xFFFFE4E6),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            if (isReceber) "A RECEBER" else "A PAGAR",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Black,
                                            color = if (isReceber) Color(0xFF065F46) else Color(0xFF9F1239),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Surface(
                                        color = if (isPago) Color(0xFFF1F5F9) else Color(0xFFFEF3C7),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            if (isPago) "QUITADO" else "PENDENTE",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isPago) Color(0xFF475569) else Color(0xFF92400E),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(item.descricao, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = GrafsisNavy)
                                Text("Vencimento: ${item.dataVencimento.ifBlank { "-" }}", fontSize = 11.sp, color = Color(0xFF64748B))
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    item.valor.toBrl(),
                                    fontWeight = FontWeight.Black,
                                    fontSize = 14.sp,
                                    color = if (isReceber) GrafsisEmerald else Color(0xFFE11D48)
                                )
                                if (!isPago) {
                                    TextButton(
                                        onClick = {
                                            scope.launch {
                                                SupabaseRepository.markFinancePaid(item.id)
                                                onEntriesChanged()
                                            }
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(14.dp), tint = GrafsisEmerald)
                                        Spacer(Modifier.width(4.dp))
                                        Text("Dar Baixa", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = GrafsisEmerald)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewDialog != null) {
        var desc by remember { mutableStateOf("") }
        var valStr by remember { mutableStateOf("") }
        var venc by remember { mutableStateOf(SupabaseRepository.todayIso()) }
        val tipo = showNewDialog!!

        AlertDialog(
            onDismissRequest = { showNewDialog = null },
            title = { Text(if (tipo == "receber") "Nova Conta a Receber" else "Nova Conta a Pagar", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Descrição *") }, singleLine = true)
                    OutlinedTextField(
                        value = valStr,
                        onValueChange = { valStr = it },
                        label = { Text("Valor (R$) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    OutlinedTextField(value = venc, onValueChange = { venc = it }, label = { Text("Vencimento (AAAA-MM-DD)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val v = valStr.replace(",", ".").toDoubleOrNull() ?: 0.0
                    if (desc.isNotBlank() && v > 0) {
                        scope.launch {
                            SupabaseRepository.createFinanceEntry(
                                tipo = tipo,
                                descricao = desc.trim(),
                                valor = v,
                                dataVencimento = venc.ifBlank { SupabaseRepository.todayIso() },
                                status = "pendente"
                            )
                            showNewDialog = null
                            onEntriesChanged()
                        }
                    }
                }) { Text("Salvar") }
            },
            dismissButton = {
                TextButton(onClick = { showNewDialog = null }) { Text("Cancelar") }
            }
        )
    }
}
