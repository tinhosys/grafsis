package br.com.grafsis.app.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.grafsis.app.data.*
import kotlinx.coroutines.launch
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SalesScreen(
    user: GrafsisUser,
    clients: List<Client>,
    products: List<Product>,
    prefilledItem: OrderItem?,
    onClearPrefilledItem: () -> Unit,
    onOrderCreated: (Order) -> Unit,
    onOpenOrderDetail: (Order) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedClient by remember { mutableStateOf<Client?>(null) }
    var clientMenuOpen by remember { mutableStateOf(false) }
    var tipoOp by remember { mutableStateOf("venda") }

    val items = remember { mutableStateListOf<OrderItem>() }
    val attachments = remember { mutableStateListOf<OrderAttachment>() }
    LaunchedEffect(prefilledItem) {
        if (prefilledItem != null) {
            items.add(prefilledItem)
            onClearPrefilledItem()
        }
    }

    // Novo item manual rápido
    var selectedProduct by remember { mutableStateOf<Product?>(null) }
    var productMenuOpen by remember { mutableStateOf(false) }
    var itemDesc by remember { mutableStateOf("") }
    var itemLargura by remember { mutableStateOf("1.0") }
    var itemAltura by remember { mutableStateOf("1.0") }
    var itemQty by remember { mutableStateOf("1") }
    var itemPrice by remember { mutableStateOf("") }

    var descontoStr by remember { mutableStateOf("0") }
    var entradaStr by remember { mutableStateOf("0") }
    var obs by remember { mutableStateOf("") }

    val defaultDate = remember {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, 3)
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }
    var previsao by remember { mutableStateOf(defaultDate) }

    var saving by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var lastSavedOrder by remember { mutableStateOf<Order?>(null) }

    val subtotal = items.sumOf { it.valorTotal }
    val desconto = descontoStr.replace(",", ".").toDoubleOrNull() ?: 0.0
    val valorFinal = (subtotal - desconto).coerceAtLeast(0.0)
    val entrada = entradaStr.replace(",", ".").toDoubleOrNull() ?: 0.0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Nova Venda / Pedido",
            fontWeight = FontWeight.Black,
            fontSize = 20.sp,
            color = GrafsisNavy
        )

        // Tipo de Operação (1 linha sem quebra de texto)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            listOf("orcamento" to "Orçamento", "prevenda" to "Pré-Venda", "venda" to "Venda").forEach { (id, label) ->
                FilterChip(
                    selected = tipoOp == id,
                    onClick = { tipoOp = id },
                    label = {
                        Text(
                            label,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Cliente
        ExposedDropdownMenuBox(
            expanded = clientMenuOpen,
            onExpandedChange = { clientMenuOpen = it }
        ) {
            OutlinedTextField(
                value = selectedClient?.nome ?: "Selecione um cliente...",
                onValueChange = {},
                readOnly = true,
                label = { Text("Cliente *") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = clientMenuOpen) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .menuAnchor()
                    .fillMaxWidth()
            )
            ExposedDropdownMenu(
                expanded = clientMenuOpen,
                onDismissRequest = { clientMenuOpen = false }
            ) {
                clients.take(60).forEach { cli ->
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(cli.nome, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                if (cli.telefoneWhatsapp.isNotBlank()) {
                                    Text(cli.telefoneWhatsapp, fontSize = 11.sp, color = Color.Gray)
                                }
                            }
                        },
                        onClick = {
                            selectedClient = cli
                            clientMenuOpen = false
                        }
                    )
                }
            }
        }

        // Card Adicionar Item
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Adicionar Item", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = GrafsisNavy)

                ExposedDropdownMenuBox(
                    expanded = productMenuOpen,
                    onExpandedChange = { productMenuOpen = it }
                ) {
                    OutlinedTextField(
                        value = selectedProduct?.nome ?: "Escolher do Catálogo (opcional)",
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = productMenuOpen) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = productMenuOpen,
                        onDismissRequest = { productMenuOpen = false }
                    ) {
                        products.take(50).forEach { prod ->
                            DropdownMenuItem(
                                text = {
                                    Text("${prod.nome} — ${prod.precoBase.toBrl()}/${prod.unidadeMedida}", fontSize = 13.sp)
                                },
                                onClick = {
                                    selectedProduct = prod
                                    itemDesc = prod.nome
                                    itemPrice = prod.precoBase.toString()
                                    productMenuOpen = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = itemDesc,
                    onValueChange = { itemDesc = it },
                    label = { Text("Descrição do Item") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = itemLargura,
                        onValueChange = { itemLargura = it },
                        label = { Text("Larg (m)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = itemAltura,
                        onValueChange = { itemAltura = it },
                        label = { Text("Alt (m)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = itemQty,
                        onValueChange = { itemQty = it },
                        label = { Text("Qtd") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(0.8f)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = itemPrice,
                        onValueChange = { itemPrice = it },
                        label = { Text("Preço Unit. (R$)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val desc = itemDesc.trim().ifBlank { "Serviço Gráfico" }
                            val w = itemLargura.replace(",", ".").toDoubleOrNull() ?: 1.0
                            val h = itemAltura.replace(",", ".").toDoubleOrNull() ?: 1.0
                            val q = (itemQty.replace(",", ".").toDoubleOrNull() ?: 1.0).coerceAtLeast(1.0)
                            val p = itemPrice.replace(",", ".").toDoubleOrNull() ?: 0.0
                            val tipoCalc = selectedProduct?.tipoCobranca ?: "m2"
                            val area = if (tipoCalc == "m2") (w * h) else 1.0
                            val total = if (tipoCalc == "m2") (area * q * p) else (q * p)
                            items.add(
                                OrderItem(
                                    descricao = desc,
                                    tipoCalculo = tipoCalc,
                                    larguraX = w,
                                    comprimentoY = h,
                                    areaM2 = area,
                                    quantidade = q,
                                    precoUnitario = p,
                                    valorTotal = total
                                )
                            )
                            itemDesc = ""
                            itemPrice = ""
                            selectedProduct = null
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = GrafsisEmerald),
                        modifier = Modifier.height(52.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Incluir", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Lista de Itens do Pedido
        if (items.isNotEmpty()) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Itens no Pedido (${items.size})", fontWeight = FontWeight.Bold, color = GrafsisNavy)
                    items.forEachIndexed { idx, it ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(it.descricao, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                Text(
                                    "Qtd: ${it.quantidade} • ${it.tipoCalculo.uppercase()} • ${it.valorTotal.toBrl()}",
                                    fontSize = 11.sp,
                                    color = Color(0xFF475569)
                                )
                            }
                            IconButton(onClick = { items.removeAt(idx) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Remover", tint = Color(0xFFDC2626))
                            }
                        }
                        if (idx < items.lastIndex) HorizontalDivider()
                    }
                }
            }
        }

        // Financeiro e Prazo
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = descontoStr,
                        onValueChange = { descontoStr = it },
                        label = { Text("Desconto (R$)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = entradaStr,
                        onValueChange = { entradaStr = it },
                        label = { Text("Entrada (R$)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = previsao,
                    onValueChange = { previsao = it },
                    label = { Text("Previsão Entrega (AAAA-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = obs,
                    onValueChange = { obs = it },
                    label = { Text("Observações Técnicas") },
                    modifier = Modifier.fillMaxWidth()
                )
                HorizontalDivider()
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("TOTAL FINAL", fontWeight = FontWeight.Black, color = GrafsisNavy)
                    Text(valorFinal.toBrl(), fontWeight = FontWeight.Black, fontSize = 18.sp, color = GrafsisBlue)
                }
                Text(
                    "Saldo restante: ${(valorFinal - entrada).coerceAtLeast(0.0).toBrl()}",
                    fontSize = 12.sp,
                    color = Color(0xFF64748B)
                )
            }
        }

        // Repositório da Operação (Fotos da Câmera, Galeria e Google Drive para apoio à produção)
        RepositoryOperationCard(
            attachments = attachments,
            authorName = user.operador.ifBlank { user.nome },
            onAddAttachment = { att -> attachments.add(att) },
            onRemoveAttachment = { id -> attachments.removeAll { it.id == id } }
        )

        if (feedback != null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFFECFDF5)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(feedback!!, color = Color(0xFF065F46), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    if (lastSavedOrder != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    val ord = lastSavedOrder!!
                                    val phone = ord.clienteTelefone.replace(Regex("\\D"), "")
                                    val msg = "Olá *${ord.clienteNome}*! Seu pedido *#${ord.numero}* no GRAFSIS foi registrado.\n" +
                                        "Valor Total: ${ord.valorFinal.toBrl()}\n" +
                                        "🔑 PIN: *${ord.pinAutorizacao}*\n" +
                                        "🔗 Acompanhe/Aprove: http://grafsis.com.br/#aprovacao?id=${ord.id}&modo=completo"
                                    val encoded = URLEncoder.encode(msg, "UTF-8")
                                    val url = if (phone.length >= 10) "https://wa.me/55$phone?text=$encoded"
                                    else "https://wa.me/?text=$encoded"
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Gerar Link / Zap", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            Button(
                                onClick = { onOpenOrderDetail(lastSavedOrder!!) },
                                colors = ButtonDefaults.buttonColors(containerColor = GrafsisBlue),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Caixa / Recibo / Chat", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        Button(
            onClick = {
                if (items.isEmpty()) {
                    feedback = "Adicione pelo menos 1 item antes de registrar."
                    return@Button
                }
                saving = true
                feedback = null
                val faseInicial = when (tipoOp) {
                    "orcamento" -> "orcamento"
                    "prevenda" -> "prevenda"
                    else -> "aprovacao"
                }
                scope.launch {
                    val res = SupabaseRepository.createOrder(
                        user = user,
                        clientObj = selectedClient,
                        tipoOperacao = tipoOp,
                        statusFase = faseInicial,
                        items = items.toList(),
                        anexos = attachments.toList(),
                        discount = desconto,
                        valorEntrada = entrada,
                        previsaoEntrega = previsao,
                        observacoes = obs
                    )
                    saving = false
                    res.onSuccess { created ->
                        lastSavedOrder = created
                        feedback = "Pedido #${created.numero} gravado com sucesso! (${created.anexos.size} foto/anexo)"
                        items.clear()
                        attachments.clear()
                        descontoStr = "0"
                        entradaStr = "0"
                        obs = ""
                        onOrderCreated(created)
                    }.onFailure { err ->
                        feedback = err.message ?: "Erro ao gravar pedido."
                    }
                }
            },
            enabled = !saving,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = GrafsisBlue),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            if (saving) {
                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(22.dp))
            } else {
                Text("REGISTRAR PEDIDO NA NUVEM", fontWeight = FontWeight.Black)
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}
