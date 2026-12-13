package br.com.grafsis.app.data

import java.text.NumberFormat
import java.util.Locale

data class GrafsisUser(
    val id: String,
    val operador: String,
    val nome: String,
    val cpf: String,
    val login: String,
    val role: String,
    val empresaId: String
)

data class Client(
    val id: String,
    val nome: String,
    val apelido: String = "",
    val cpfCnpj: String = "",
    val telefoneWhatsapp: String = "",
    val cidade: String = ""
)

data class Product(
    val id: String,
    val nome: String,
    val categoria: String = "",
    val tipoCobranca: String = "m2",
    val precoBase: Double = 0.0,
    val unidadeMedida: String = "m²"
)

data class OrderItem(
    val descricao: String,
    val tipoCalculo: String = "m2",
    val larguraX: Double = 1.0,
    val comprimentoY: Double = 1.0,
    val areaM2: Double = 1.0,
    val quantidade: Double = 1.0,
    val precoUnitario: Double = 0.0,
    val valorTotal: Double = 0.0
)

data class Order(
    val id: String,
    val numero: String,
    val clienteId: String,
    val clienteNome: String,
    val tipoOperacao: String,
    val statusFase: String,
    val valorTotal: Double,
    val desconto: Double,
    val valorFinal: Double,
    val valorEntrada: Double,
    val valorRecebido: Double,
    val previsaoEntrega: String,
    val observacoes: String,
    val vendedor: String,
    val empresaId: String,
    val createdAt: String,
    val itensCount: Int = 0
)

data class OrderPhase(
    val id: String,
    val orderNumber: Int,
    val label: String,
    val shortLabel: String,
    val colorHex: Long
)

object GrafsisPhases {
    val all = listOf(
        OrderPhase("orcamento", 1, "1. Orçamento", "Orç.", 0xFFF59E0B),
        OrderPhase("prevenda", 2, "2. Pré-Venda", "Pré-V.", 0xFF10B981),
        OrderPhase("aprovacao", 3, "3. Aprovação", "Aprov.", 0xFFEC4899),
        OrderPhase("liberado", 4, "4. Liberado O.S.", "Lib. O.S.", 0xFF2563EB),
        OrderPhase("producao", 5, "5. Produção", "Prod.", 0xFF7C3AED),
        OrderPhase("acabamento", 6, "6. Acabamento", "Acab.", 0xFF0891B2),
        OrderPhase("embalagem", 7, "7. Expedição", "Exped.", 0xFFEA580C),
        OrderPhase("entregue", 8, "8. Entrega", "Entreg.", 0xFF16A34A)
    )

    fun byId(id: String): OrderPhase =
        all.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: all.first()

    fun nextPhase(currentId: String): OrderPhase? {
        val idx = all.indexOfFirst { it.id.equals(currentId, ignoreCase = true) }
        return if (idx in 0 until all.lastIndex) all[idx + 1] else null
    }

    fun prevPhase(currentId: String): OrderPhase? {
        val idx = all.indexOfFirst { it.id.equals(currentId, ignoreCase = true) }
        return if (idx > 0) all[idx - 1] else null
    }
}

fun Double.toBrl(): String {
    val nf = NumberFormat.getCurrencyInstance(Locale("pt", "BR"))
    return nf.format(this)
}
