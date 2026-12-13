package br.com.grafsis.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.grafsis.app.data.OrderItem
import br.com.grafsis.app.data.Product
import br.com.grafsis.app.data.toBrl

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalcM2Screen(
    products: List<Product>,
    onSendToSale: (OrderItem) -> Unit
) {
    var selectedProduct by remember { mutableStateOf<Product?>(null) }
    var menuOpen by remember { mutableStateOf(false) }
    var larguraStr by remember { mutableStateOf("2.00") }
    var alturaStr by remember { mutableStateOf("1.00") }
    var qtyStr by remember { mutableStateOf("1") }
    var precoStr by remember { mutableStateOf("65.00") }
    var descontoPctStr by remember { mutableStateOf("0") }

    val largura = larguraStr.replace(",", ".").toDoubleOrNull() ?: 0.0
    val altura = alturaStr.replace(",", ".").toDoubleOrNull() ?: 0.0
    val qty = (qtyStr.replace(",", ".").toDoubleOrNull() ?: 1.0).coerceAtLeast(1.0)
    val preco = precoStr.replace(",", ".").toDoubleOrNull() ?: 0.0
    val descPct = (descontoPctStr.replace(",", ".").toDoubleOrNull() ?: 0.0).coerceIn(0.0, 90.0)

    val areaUnit = largura * altura
    val areaTotal = areaUnit * qty
    val bruto = areaTotal * preco
    val total = bruto * (1.0 - descPct / 100.0)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Calculadora de m²", fontWeight = FontWeight.Black, fontSize = 20.sp, color = GrafsisNavy)

        ExposedDropdownMenuBox(expanded = menuOpen, onExpandedChange = { menuOpen = it }) {
            OutlinedTextField(
                value = selectedProduct?.nome ?: "Produto do Catálogo (opcional)",
                onValueChange = {},
                readOnly = true,
                label = { Text("Produto Base") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = menuOpen) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .menuAnchor()
                    .fillMaxWidth()
            )
            ExposedDropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                products.filter { it.tipoCobranca == "m2" || it.precoBase > 0 }.take(50).forEach { prod ->
                    DropdownMenuItem(
                        text = { Text("${prod.nome} — ${prod.precoBase.toBrl()}/${prod.unidadeMedida}") },
                        onClick = {
                            selectedProduct = prod
                            precoStr = prod.precoBase.toString()
                            menuOpen = false
                        }
                    )
                }
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = larguraStr,
                        onValueChange = { larguraStr = it },
                        label = { Text("Largura X (m)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = alturaStr,
                        onValueChange = { alturaStr = it },
                        label = { Text("Altura Y (m)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = qtyStr,
                        onValueChange = { qtyStr = it },
                        label = { Text("Quantidade") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = precoStr,
                        onValueChange = { precoStr = it },
                        label = { Text("Preço/m² (R$)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = descontoPctStr,
                    onValueChange = { descontoPctStr = it },
                    label = { Text("Desconto (%)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFECFDF5))
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("RESULTADO DO CÁLCULO", fontSize = 11.sp, fontWeight = FontWeight.Black, color = GrafsisEmerald)
                Text("Área Unitária: ${"%.3f".format(areaUnit)} m²", fontSize = 13.sp)
                Text("Área Total: ${"%.3f".format(areaTotal)} m²", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text(total.toBrl(), fontSize = 28.sp, fontWeight = FontWeight.Black, color = Color(0xFF065F46))
            }
        }

        Button(
            onClick = {
                val desc = selectedProduct?.nome ?: "Impressão m² (${largura}x${altura}m)"
                onSendToSale(
                    OrderItem(
                        descricao = "$desc (${largura}m x ${altura}m)",
                        tipoCalculo = "m2",
                        larguraX = largura,
                        comprimentoY = altura,
                        areaM2 = areaUnit,
                        quantidade = qty,
                        precoUnitario = preco,
                        valorTotal = total
                    )
                )
            },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = GrafsisEmerald),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text("LANÇAR ESTE CÁLCULO NA VENDA →", fontWeight = FontWeight.Black)
        }
    }
}
