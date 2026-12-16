package br.com.grafsis.app.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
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
fun Calc3DScreen(
    user: GrafsisUser,
    clients: List<Client>,
    onOrderCreated: (Order) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pricingConfig by remember { mutableStateOf(Pricing3D.defaultConfig) }
    var showCostDialog by remember { mutableStateOf(false) }

    var selectedMaterialId by remember { mutableStateOf(Pricing3D.materials.first().id) }
    var matOpen by remember { mutableStateOf(false) }

    var quality by remember { mutableStateOf(Pricing3D.qualities[1]) }
    var qualOpen by remember { mutableStateOf(false) }

    var colorOpt by remember { mutableStateOf(Pricing3D.colors.first()) }
    var colorOpen by remember { mutableStateOf(false) }

    var gramsStr by remember { mutableStateOf("") }
    var hoursStr by remember { mutableStateOf("") }
    var minsStr by remember { mutableStateOf("") }
    var qtyStr by remember { mutableStateOf("1") }
    var markupStr by remember { mutableStateOf("120") }
    var customPriceStr by remember { mutableStateOf("") }
    var descStr by remember { mutableStateOf("") }

    var selectedClient by remember { mutableStateOf<Client?>(null) }
    var clientOpen by remember { mutableStateOf(false) }
    var attachments by remember { mutableStateOf<List<OrderAttachment>>(emptyList()) }
    var saving by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf<String?>(null) }

    // Carrega custos 3D diretamente da base de dados (Supabase + cache local)
    LaunchedEffect(user.empresaId) {
        val loaded = SupabaseRepository.fetchPricing3DConfig(user.empresaId)
        pricingConfig = loaded
        markupStr = if (loaded.defaultMarkupPercent % 1.0 == 0.0) {
            loaded.defaultMarkupPercent.toInt().toString()
        } else {
            loaded.defaultMarkupPercent.toString()
        }
    }

    val material = pricingConfig.materials.firstOrNull { it.id == selectedMaterialId }
        ?: pricingConfig.materials.first()

    val res = Pricing3D.calculate(
        material = material,
        quality = quality,
        color = colorOpt,
        grams = gramsStr.replace(",", ".").toDoubleOrNull() ?: 0.0,
        hours = hoursStr.replace(",", ".").toDoubleOrNull() ?: 0.0,
        minutes = minsStr.replace(",", ".").toDoubleOrNull() ?: 0.0,
        qty = (qtyStr.toIntOrNull() ?: 1).coerceAtLeast(1),
        markupPercent = markupStr.replace(",", ".").toDoubleOrNull() ?: pricingConfig.defaultMarkupPercent,
        customFinalTotal = customPriceStr.replace(",", ".").toDoubleOrNull(),
        config = pricingConfig
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Cabeçalho com Botão "Custos" (Marcação Vermelha - Imagem 2)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Calculadora 3D",
                fontWeight = FontWeight.Black,
                fontSize = 20.sp,
                color = GrafsisViolet
            )
            OutlinedButton(
                onClick = { showCostDialog = true },
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, Color(0xFFC4B5FD)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color(0xFFF5F3FF),
                    contentColor = GrafsisViolet
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.height(36.dp)
            ) {
                Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("Custos", fontSize = 12.sp, fontWeight = FontWeight.Black)
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Material
                ExposedDropdownMenuBox(expanded = matOpen, onExpandedChange = { matOpen = it }) {
                    OutlinedTextField(
                        value = "${material.label} (${material.pricePerKg.toBrl()}/kg)",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Material") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = matOpen) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = matOpen, onDismissRequest = { matOpen = false }) {
                        pricingConfig.materials.forEach { m ->
                            DropdownMenuItem(
                                text = { Text("${m.label} (${m.pricePerKg.toBrl()}/kg)") },
                                onClick = { selectedMaterialId = m.id; matOpen = false }
                            )
                        }
                    }
                }

                // Qualidade
                ExposedDropdownMenuBox(expanded = qualOpen, onExpandedChange = { qualOpen = it }) {
                    OutlinedTextField(
                        value = quality.label,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Qualidade da Camada") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = qualOpen) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = qualOpen, onDismissRequest = { qualOpen = false }) {
                        Pricing3D.qualities.forEach { q ->
                            DropdownMenuItem(text = { Text(q.label) }, onClick = { quality = q; qualOpen = false })
                        }
                    }
                }

                // Cores
                ExposedDropdownMenuBox(expanded = colorOpen, onExpandedChange = { colorOpen = it }) {
                    OutlinedTextField(
                        value = colorOpt.label,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Cores (AMS / Purga)") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = colorOpen) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = colorOpen, onDismissRequest = { colorOpen = false }) {
                        Pricing3D.colors.forEach { c ->
                            DropdownMenuItem(text = { Text(c.label) }, onClick = { colorOpt = c; colorOpen = false })
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = gramsStr,
                        onValueChange = { gramsStr = it },
                        label = { Text("Gramas (g)") },
                        placeholder = { Text("0") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = hoursStr,
                        onValueChange = { hoursStr = it },
                        label = { Text("Horas") },
                        placeholder = { Text("0") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minsStr,
                        onValueChange = { minsStr = it },
                        label = { Text("Min") },
                        placeholder = { Text("0") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = qtyStr,
                        onValueChange = { qtyStr = it },
                        label = { Text("Qtd Peças") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = markupStr,
                        onValueChange = { markupStr = it },
                        label = { Text("Lucro (%)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = customPriceStr,
                    onValueChange = { customPriceStr = it },
                    label = { Text("Valor com Desconto (Máx 50%)") },
                    placeholder = { Text("Opcional") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = res.discountInvalid,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (res.discountInvalid) {
                    Text(
                        "Desconto de ${"%.1f".format(res.discountPct)}% excede o limite máximo de 50%!",
                        color = Color(0xFFDC2626),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedTextField(
                    value = descStr,
                    onValueChange = { descStr = it },
                    label = { Text("Descrição da Peça 3D") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Cliente opcional para gerar pedido 3D
                ExposedDropdownMenuBox(expanded = clientOpen, onExpandedChange = { clientOpen = it }) {
                    OutlinedTextField(
                        value = selectedClient?.nome ?: "Cliente (para gerar Pedido 3D)",
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = clientOpen) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = clientOpen, onDismissRequest = { clientOpen = false }) {
                        clients.take(50).forEach { c ->
                            DropdownMenuItem(text = { Text(c.nome) }, onClick = { selectedClient = c; clientOpen = false })
                        }
                    }
                }
            }
        }

        // Upload Layout (Arquivo, Google Drive, Galeria ou Câmera — Marcação Verde - Imagem 2)
        RepositoryOperationCard(
            attachments = attachments,
            authorName = user.operador.ifBlank { user.nome },
            onAddAttachment = { att -> attachments = attachments + att },
            onRemoveAttachment = { id -> attachments = attachments.filterNot { it.id == id } },
            title = "UPLOAD LAYOUT 3D",
            subtitle = "Câmera, Galeria, Arquivo ou Google Drive"
        )

        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F3FF))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("ORÇAMENTO 3D", fontSize = 11.sp, fontWeight = FontWeight.Black, color = GrafsisViolet)
                Text(
                    "Filamento: ${res.materialCost.toBrl()} • Máquina: ${res.machineCost.toBrl()}",
                    fontSize = 12.sp,
                    color = Color(0xFF475569)
                )
                Text("Custo Total (un): ${res.unitCost.toBrl()} / peça", fontSize = 12.sp)
                Text("Preço Sugerido Total: ${res.totalSale.toBrl()}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                if (res.discountPct > 0.1) {
                    Text("Desconto aplicado: ${"%.1f".format(res.discountPct)}%", fontSize = 12.sp, color = GrafsisAmber, fontWeight = FontWeight.Bold)
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text(res.finalTotal.toBrl(), fontSize = 28.sp, fontWeight = FontWeight.Black, color = GrafsisViolet)
            }
        }

        if (statusMsg != null) {
            Text(statusMsg!!, color = GrafsisEmerald, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = {
                    val msg = "🧊 *Orçamento Impressão 3D — GRAFSIS*\n" +
                        "Peça: ${descStr.ifBlank { "Impressão 3D" }}\n" +
                        "Material: ${material.id} | Qualidade: ${quality.label}\n" +
                        "Peso: ${gramsStr.ifBlank { "0" }}g | Tempo: ${hoursStr.ifBlank { "0" }}h ${minsStr.ifBlank { "0" }}m\n" +
                        "Qtd: ${qtyStr.ifBlank { "1" }}\n" +
                        "*Valor Final: ${res.finalTotal.toBrl()}*"
                    val url = "https://wa.me/?text=${URLEncoder.encode(msg, "UTF-8")}"
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                },
                enabled = !res.discountInvalid && res.finalTotal > 0,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(50.dp)
            ) {
                Text("WhatsApp", fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = {
                    if (res.finalTotal <= 0) {
                        statusMsg = "Informe gramas ou tempo para calcular."
                        return@Button
                    }
                    saving = true
                    statusMsg = null
                    val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 3) }
                    val prazo = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
                    val qty = (qtyStr.toIntOrNull() ?: 1).coerceAtLeast(1)
                    val item = OrderItem(
                        descricao = "Impressão 3D (${material.id}) - ${descStr.ifBlank { "Peça 3D" }} (${gramsStr.ifBlank { "0" }}g / ${hoursStr.ifBlank { "0" }}h${minsStr.ifBlank { "0" }}m)",
                        tipoCalculo = "unidade",
                        quantidade = qty.toDouble(),
                        precoUnitario = res.finalTotal / qty,
                        valorTotal = res.finalTotal
                    )
                    scope.launch {
                        val created = SupabaseRepository.createOrder(
                            user = user,
                            clientObj = selectedClient,
                            tipoOperacao = "venda",
                            statusFase = "aprovacao",
                            items = listOf(item),
                            anexos = attachments,
                            discount = (res.totalSale - res.finalTotal).coerceAtLeast(0.0),
                            valorEntrada = 0.0,
                            previsaoEntrega = prazo,
                            observacoes = "Pedido 3D gerado pelo App Android GRAFSIS"
                        )
                        saving = false
                        created.onSuccess { ord ->
                            statusMsg = "Pedido 3D #${ord.numero} gravado! Formulário limpo para novo registro."
                            gramsStr = ""
                            hoursStr = ""
                            minsStr = ""
                            descStr = ""
                            customPriceStr = ""
                            attachments = emptyList()
                            onOrderCreated(ord)
                        }.onFailure { err ->
                            statusMsg = err.message ?: "Erro ao gravar pedido 3D."
                        }
                    }
                },
                enabled = !saving && !res.discountInvalid && res.finalTotal > 0,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = GrafsisViolet),
                modifier = Modifier.weight(1.3f).height(50.dp)
            ) {
                if (saving) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp))
                else Text("Gerar Pedido 3D", fontWeight = FontWeight.Black)
            }
        }
        Spacer(Modifier.height(20.dp))
    }

    // Modal Parâmetros de Custo — Impressão 3D (Imagem 3)
    if (showCostDialog) {
        Pricing3DCostDialog(
            initialConfig = pricingConfig,
            onDismiss = { showCostDialog = false },
            onSave = { newCfg ->
                pricingConfig = newCfg
                markupStr = if (newCfg.defaultMarkupPercent % 1.0 == 0.0) {
                    newCfg.defaultMarkupPercent.toInt().toString()
                } else {
                    newCfg.defaultMarkupPercent.toString()
                }
                showCostDialog = false
                scope.launch {
                    SupabaseRepository.savePricing3DConfig(user.empresaId, newCfg)
                    statusMsg = "Parâmetros de custo 3D salvos na base de dados!"
                }
            }
        )
    }
}

@Composable
private fun Pricing3DCostDialog(
    initialConfig: Pricing3DConfig,
    onDismiss: () -> Unit,
    onSave: (Pricing3DConfig) -> Unit
) {
    var hourRateStr by remember { mutableStateOf(formatNum(initialConfig.machineHourRate)) }
    var wasteStr by remember { mutableStateOf(formatNum(initialConfig.wastePercent)) }
    var markupStr by remember { mutableStateOf(formatNum(initialConfig.defaultMarkupPercent)) }

    val matPrices = remember {
        mutableStateMapOf<String, String>().apply {
            initialConfig.materials.forEach { put(it.id, formatNum(it.pricePerKg)) }
        }
    }
    val matFactors = remember {
        mutableStateMapOf<String, String>().apply {
            initialConfig.materials.forEach { put(it.id, formatNum(it.factor)) }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    "Parâmetros de Custo — Impressão 3D",
                    fontWeight = FontWeight.Black,
                    fontSize = 16.sp,
                    color = GrafsisNavy
                )
                Text(
                    "Defina R$/kg por filamento, hora máquina e margem padrão.",
                    fontSize = 11.sp,
                    color = Color(0xFF64748B)
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = hourRateStr,
                        onValueChange = { hourRateStr = it },
                        label = { Text("Hora (R$/h)", fontSize = 10.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = wasteStr,
                        onValueChange = { wasteStr = it },
                        label = { Text("Perda (%)", fontSize = 10.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = markupStr,
                        onValueChange = { markupStr = it },
                        label = { Text("Margem (%)", fontSize = 10.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    "PREÇO DO FILAMENTO (R$/KG) & FATOR",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    color = GrafsisViolet
                )

                initialConfig.materials.forEach { mat ->
                    Card(
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                mat.label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = GrafsisNavy
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = matPrices[mat.id] ?: formatNum(mat.pricePerKg),
                                    onValueChange = { matPrices[mat.id] = it },
                                    label = { Text("R$ / kg", fontSize = 10.sp) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = matFactors[mat.id] ?: formatNum(mat.factor),
                                    onValueChange = { matFactors[mat.id] = it },
                                    label = { Text("Fator (x)", fontSize = 10.sp) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val updatedMats = initialConfig.materials.map { m ->
                        val p = matPrices[m.id]?.replace(",", ".")?.toDoubleOrNull()?.takeIf { it > 0 } ?: m.pricePerKg
                        val f = matFactors[m.id]?.replace(",", ".")?.toDoubleOrNull()?.takeIf { it > 0 } ?: m.factor
                        m.copy(pricePerKg = p, factor = f)
                    }
                    val updated = Pricing3DConfig(
                        machineHourRate = hourRateStr.replace(",", ".").toDoubleOrNull()?.coerceAtLeast(0.0) ?: initialConfig.machineHourRate,
                        wastePercent = wasteStr.replace(",", ".").toDoubleOrNull()?.coerceAtLeast(0.0) ?: initialConfig.wastePercent,
                        defaultMarkupPercent = markupStr.replace(",", ".").toDoubleOrNull()?.coerceAtLeast(0.0) ?: initialConfig.defaultMarkupPercent,
                        materials = updatedMats
                    )
                    onSave(updated)
                },
                colors = ButtonDefaults.buttonColors(containerColor = GrafsisViolet)
            ) {
                Text("Salvar Custos 3D", fontWeight = FontWeight.Black)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

private fun formatNum(v: Double): String =
    if (v % 1.0 == 0.0) v.toInt().toString() else v.toString()
