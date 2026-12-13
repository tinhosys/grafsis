package br.com.grafsis.app.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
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
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderDetailScreen(
    order: Order,
    user: GrafsisUser,
    onBack: () -> Unit,
    onOrderUpdated: (Order) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var currentOrder by remember(order.id, order.historico.size, order.anexos.size, order.valorRecebido, order.statusFase) {
        mutableStateOf(order)
    }
    var subTab by remember { mutableIntStateOf(0) } // 0=Pedido/Editar, 1=Repositório, 2=Caixa/Recibo/Zap, 3=Produção & Chat
    var feedback by remember { mutableStateOf<String?>(null) }

    // Campos edição
    var obsEdit by remember(order.id) { mutableStateOf(order.observacoes) }
    var prazoEdit by remember(order.id) { mutableStateOf(order.previsaoEntrega) }
    var descEdit by remember(order.id) { mutableStateOf(order.desconto.toString()) }

    // Campos recebimento
    var valorReceberAgora by remember(order.id, order.valorRecebido) {
        mutableStateOf(if (order.saldoRestante > 0) "%.2f".format(order.saldoRestante).replace(",", ".") else "")
    }
    var formaPagto by remember(order.id) { mutableStateOf(order.formaPagamento.ifBlank { "Pix" }) }

    // Campo chat
    var chatInput by remember { mutableStateOf("") }

    fun sendWhatsApp(phoneRaw: String, text: String) {
        val phone = phoneRaw.replace(Regex("\\D"), "")
        val encoded = URLEncoder.encode(text, "UTF-8")
        val url = if (phone.length >= 10) "https://wa.me/55$phone?text=$encoded"
        else "https://wa.me/?text=$encoded"
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Barra do Pedido
        Surface(color = Color(0xFFEFF6FF), modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp).fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Voltar", tint = GrafsisNavy)
                    }
                    Column {
                        Text(
                            "Pedido #${currentOrder.numero} • ${currentOrder.clienteNome}",
                            fontWeight = FontWeight.Black,
                            fontSize = 14.sp,
                            color = GrafsisNavy,
                            maxLines = 1
                        )
                        Text(
                            GrafsisPhases.byId(currentOrder.statusFase).label,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(GrafsisPhases.byId(currentOrder.statusFase).colorHex)
                        )
                    }
                }
                if (user.canViewValues()) {
                    Text(
                        currentOrder.valorFinal.toBrl(),
                        fontWeight = FontWeight.Black,
                        fontSize = 14.sp,
                        color = GrafsisBlue
                    )
                }
            }
        }

        // Sub-abas
        TabRow(selectedTabIndex = subTab, containerColor = Color.White) {
            Tab(selected = subTab == 0, onClick = { subTab = 0 }, text = { Text("Editar", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1) })
            Tab(selected = subTab == 1, onClick = { subTab = 1 }, text = { Text("Fotos (${currentOrder.anexos.size})", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1) })
            if (user.canViewValues()) {
                Tab(selected = subTab == 2, onClick = { subTab = 2 }, text = { Text("Caixa/Zap", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1) })
            }
            Tab(selected = subTab == 3, onClick = { subTab = 3 }, text = { Text("Chat (${currentOrder.historico.size})", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1) })
        }

        if (feedback != null) {
            Surface(color = Color(0xFFECFDF5), modifier = Modifier.fillMaxWidth()) {
                Text(
                    feedback!!,
                    color = Color(0xFF065F46),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (subTab) {
                // ==================== 0. EDITAR & ITENS ====================
                0 -> {
                    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Itens do Pedido (${currentOrder.itens.size})", fontWeight = FontWeight.Bold, color = GrafsisNavy)
                            if (currentOrder.itens.isEmpty()) {
                                Text("Sem detalhamento de itens.", fontSize = 12.sp, color = Color.Gray)
                            } else {
                                currentOrder.itens.forEach { it ->
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(it.descricao, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                            Text("Qtd: ${it.quantidade} • ${it.tipoCalculo.uppercase()}", fontSize = 11.sp, color = Color.Gray)
                                        }
                                        if (user.canViewValues()) {
                                            Text(it.valorTotal.toBrl(), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        }
                                    }
                                    HorizontalDivider()
                                }
                            }
                        }
                    }

                    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Editar Informações do Pedido", fontWeight = FontWeight.Bold, color = GrafsisNavy)
                            OutlinedTextField(
                                value = prazoEdit,
                                onValueChange = { prazoEdit = it },
                                label = { Text("Previsão de Entrega (AAAA-MM-DD)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (user.canViewValues()) {
                                OutlinedTextField(
                                    value = descEdit,
                                    onValueChange = { descEdit = it },
                                    label = { Text("Desconto (R$)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            OutlinedTextField(
                                value = obsEdit,
                                onValueChange = { obsEdit = it },
                                label = { Text("Observações Técnicas / Produção") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    val newDesc = descEdit.replace(",", ".").toDoubleOrNull() ?: currentOrder.desconto
                                    val newFinal = (currentOrder.valorTotal - newDesc).coerceAtLeast(0.0)
                                    val ev = OrderChatEvent(
                                        id = UUID.randomUUID().toString(),
                                        tipo = "edicao",
                                        autor = user.operador.ifBlank { user.nome },
                                        perfil = user.role,
                                        mensagem = "Pedido editado via App (Prazo: $prazoEdit).",
                                        dataHora = SupabaseRepository.nowBr()
                                    )
                                    val upd = currentOrder.copy(
                                        previsaoEntrega = prazoEdit,
                                        observacoes = obsEdit,
                                        desconto = newDesc,
                                        valorFinal = newFinal,
                                        historico = currentOrder.historico + ev
                                    )
                                    scope.launch {
                                        SupabaseRepository.saveUpdatedOrder(upd)
                                        currentOrder = upd
                                        onOrderUpdated(upd)
                                        feedback = "Alterações salvas e registradas no histórico!"
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = GrafsisBlue),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Salvar Alterações", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // ==================== 1. REPOSITÓRIO DE FOTOS / DRIVE ====================
                1 -> {
                    RepositoryOperationCard(
                        attachments = currentOrder.anexos,
                        authorName = user.operador.ifBlank { user.nome },
                        onAddAttachment = { att ->
                            val ev = OrderChatEvent(
                                id = UUID.randomUUID().toString(),
                                tipo = "anexo",
                                autor = user.operador.ifBlank { user.nome },
                                perfil = user.role,
                                mensagem = "Anexou ao Repositório: ${att.titulo} (${att.tipo.uppercase()})",
                                dataHora = SupabaseRepository.nowBr()
                            )
                            val upd = currentOrder.copy(
                                anexos = currentOrder.anexos + att,
                                historico = currentOrder.historico + ev
                            )
                            scope.launch {
                                SupabaseRepository.saveUpdatedOrder(upd)
                                currentOrder = upd
                                onOrderUpdated(upd)
                                feedback = "Arquivo anexado ao Repositório da Produção!"
                            }
                        },
                        onRemoveAttachment = { attId ->
                            val upd = currentOrder.copy(anexos = currentOrder.anexos.filterNot { it.id == attId })
                            scope.launch {
                                SupabaseRepository.saveUpdatedOrder(upd)
                                currentOrder = upd
                                onOrderUpdated(upd)
                            }
                        }
                    )
                }

                // ==================== 2. CAIXA, RECIBO & WHATSAPP ====================
                2 -> {
                    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Recebimento / Caixa", fontWeight = FontWeight.Black, color = GrafsisNavy)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Total do Pedido:", fontSize = 13.sp)
                                Text(currentOrder.valorFinal.toBrl(), fontWeight = FontWeight.Bold)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Já Recebido:", fontSize = 13.sp)
                                Text(currentOrder.valorRecebido.toBrl(), fontWeight = FontWeight.Bold, color = GrafsisEmerald)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Saldo Restante:", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    currentOrder.saldoRestante.toBrl(),
                                    fontWeight = FontWeight.Black,
                                    color = if (currentOrder.saldoRestante > 0.01) Color(0xFFDC2626) else GrafsisEmerald
                                )
                            }
                            HorizontalDivider()
                            OutlinedTextField(
                                value = valorReceberAgora,
                                onValueChange = { valorReceberAgora = it },
                                label = { Text("Valor Recebido Agora (R$)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                listOf("Pix", "Cartão", "Dinheiro").forEach { fm ->
                                    FilterChip(
                                        selected = formaPagto == fm,
                                        onClick = { formaPagto = fm },
                                        label = { Text(fm, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            Button(
                                onClick = {
                                    val v = valorReceberAgora.replace(",", ".").toDoubleOrNull() ?: 0.0
                                    if (v <= 0) {
                                        feedback = "Informe um valor maior que zero."
                                        return@Button
                                    }
                                    scope.launch {
                                        val res = SupabaseRepository.registerPayment(currentOrder, v, formaPagto, user)
                                        res.onSuccess { (upd, cod) ->
                                            currentOrder = upd
                                            onOrderUpdated(upd)
                                            feedback = "Pagamento de ${v.toBrl()} registrado! Recibo: $cod"
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = GrafsisEmerald),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Registrar Pagamento & Gerar Recibo", fontWeight = FontWeight.Black)
                            }
                        }
                    }

                    // Recibo Digital + Links WhatsApp
                    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Enviar para o Cliente (WhatsApp)", fontWeight = FontWeight.Black, color = GrafsisNavy)

                            Button(
                                onClick = {
                                    val msg = "Olá *${currentOrder.clienteNome}*!\n" +
                                        "Segue o *Link Completo* do seu Pedido *#${currentOrder.numero}* no GRAFSIS:\n" +
                                        "Valor Total: ${currentOrder.valorFinal.toBrl()} | Saldo: ${currentOrder.saldoRestante.toBrl()}\n" +
                                        "🔑 PIN de Aprovação: *${currentOrder.pinAutorizacao}*\n" +
                                        "🔗 http://grafsis.com.br/#aprovacao?id=${currentOrder.id}&modo=completo"
                                    sendWhatsApp(currentOrder.clienteTelefone, msg)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = GrafsisBlue),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("🔗 Enviar Link Completo (Com Valores)", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }

                            OutlinedButton(
                                onClick = {
                                    val msg = "Olá *${currentOrder.clienteNome}*!\n" +
                                        "Segue o *Link Técnico (Sem Valores)* para conferência da arte/medidas do Pedido *#${currentOrder.numero}*:\n" +
                                        "🔑 PIN de Aprovação: *${currentOrder.pinAutorizacao}*\n" +
                                        "🔗 http://grafsis.com.br/#aprovacao?id=${currentOrder.id}&modo=tecnico"
                                    sendWhatsApp(currentOrder.clienteTelefone, msg)
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("📐 Enviar Link Técnico (Sem Valores)", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }

                            Button(
                                onClick = {
                                    val recCode = currentOrder.ultimoReciboCodigo.ifBlank { "REC-${currentOrder.numero}-OK" }
                                    val msg = "🧾 *RECIBO DE PAGAMENTO — GRAFSIS*\n" +
                                        "Código de Validação: *$recCode*\n" +
                                        "Pedido: *#${currentOrder.numero}*\n" +
                                        "Cliente: ${currentOrder.clienteNome}\n" +
                                        "Total do Pedido: ${currentOrder.valorFinal.toBrl()}\n" +
                                        "Total Recebido: *${currentOrder.valorRecebido.toBrl()}* (${currentOrder.formaPagamento})\n" +
                                        "Saldo Restante: ${currentOrder.saldoRestante.toBrl()}\n" +
                                        "Data/Hora: ${SupabaseRepository.nowBr()}\n" +
                                        "Emitido por: ${user.operador}"
                                    sendWhatsApp(currentOrder.clienteTelefone, msg)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("🧾 Enviar Recibo de Pagamento no WhatsApp", fontWeight = FontWeight.Black, fontSize = 12.sp)
                            }
                        }
                    }
                }

                // ==================== 3. PRODUÇÃO & CHAT REGISTRADO ====================
                3 -> {
                    val prev = GrafsisPhases.prevPhase(currentOrder.statusFase)
                    val next = GrafsisPhases.nextPhase(currentOrder.statusFase)
                    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Movimentação de Etapa", fontWeight = FontWeight.Black, color = GrafsisNavy)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = {
                                        if (prev != null) scope.launch {
                                            SupabaseRepository.updateOrderPhase(currentOrder, prev.id, user).onSuccess { upd ->
                                                currentOrder = upd; onOrderUpdated(upd)
                                            }
                                        }
                                    },
                                    enabled = prev != null,
                                    modifier = Modifier.weight(1f)
                                ) { Text("← ${prev?.shortLabel ?: "Início"}", fontSize = 12.sp) }

                                Button(
                                    onClick = {
                                        if (next != null) scope.launch {
                                            SupabaseRepository.updateOrderPhase(currentOrder, next.id, user).onSuccess { upd ->
                                                currentOrder = upd; onOrderUpdated(upd)
                                            }
                                        }
                                    },
                                    enabled = next != null,
                                    colors = ButtonDefaults.buttonColors(containerColor = GrafsisBlue),
                                    modifier = Modifier.weight(1.3f)
                                ) { Text(if (next != null) "Avançar: ${next.shortLabel} →" else "Entregue ✓", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                            }
                        }
                    }

                    // Chat com a Equipe de Produção + Log de Passos
                    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("💬 Chat da Produção & Registro de Passos", fontWeight = FontWeight.Black, color = GrafsisNavy)
                            if (currentOrder.historico.isEmpty()) {
                                Text("Nenhuma movimentação ou mensagem ainda.", fontSize = 12.sp, color = Color.Gray)
                            } else {
                                currentOrder.historico.forEach { ev ->
                                    val isChat = ev.tipo == "chat"
                                    val bg = when (ev.tipo) {
                                        "chat" -> Color(0xFFEFF6FF)
                                        "pagamento" -> Color(0xFFECFDF5)
                                        "anexo" -> Color(0xFFF5F3FF)
                                        else -> Color(0xFFF8FAFC)
                                    }
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(bg, RoundedCornerShape(10.dp))
                                            .padding(10.dp)
                                    ) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(
                                                "${if (isChat) "💬" else "📌"} ${ev.autor} (${ev.perfil.ifBlank { "OP" }})",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Black,
                                                color = GrafsisNavy
                                            )
                                            Text(ev.dataHora, fontSize = 10.sp, color = Color(0xFF64748B))
                                        }
                                        Spacer(Modifier.height(3.dp))
                                        Text(ev.mensagem, fontSize = 12.sp, color = Color(0xFF1E293B))
                                    }
                                }
                            }

                            HorizontalDivider()
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = chatInput,
                                    onValueChange = { chatInput = it },
                                    placeholder = { Text("Mensagem para a produção...") },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                Button(
                                    onClick = {
                                        val msg = chatInput.trim()
                                        if (msg.isNotEmpty()) {
                                            chatInput = ""
                                            scope.launch {
                                                SupabaseRepository.addChatMessage(currentOrder, user, msg).onSuccess { upd ->
                                                    currentOrder = upd
                                                    onOrderUpdated(upd)
                                                }
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = GrafsisBlue),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.height(52.dp)
                                ) {
                                    Icon(Icons.Default.Send, contentDescription = "Enviar")
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}
