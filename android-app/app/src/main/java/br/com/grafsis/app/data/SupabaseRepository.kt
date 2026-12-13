package br.com.grafsis.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit

object SupabaseRepository {
    private const val SUPABASE_URL = "https://mirhgxsiwjuondnpekru.supabase.co"
    private const val SUPABASE_ANON_KEY =
        "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6Im1pcmhneHNpd2p1b25kbnBla3J1Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3OTA5ODcyNzAsImV4cCI6MjEwNjU2MzI3MH0.DaHF9NQiUyYB8GpT-8pCmEWSX321zd3AMYMWKlWOTos"

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    private fun baseRequest(path: String): Request.Builder =
        Request.Builder()
            .url("$SUPABASE_URL/rest/v1/$path")
            .addHeader("apikey", SUPABASE_ANON_KEY)
            .addHeader("Authorization", "Bearer $SUPABASE_ANON_KEY")
            .addHeader("Accept", "application/json")

    suspend fun login(cpfOrLogin: String, password: String): Result<GrafsisUser> =
        withContext(Dispatchers.IO) {
            try {
                val input = cpfOrLogin.trim()
                val digits = input.replace(Regex("\\D"), "")
                val req = baseRequest("usuarios?select=*").get().build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        return@withContext Result.failure(Exception("Erro de conexão (${resp.code})"))
                    }
                    val arr = JSONArray(resp.body?.string() ?: "[]")
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val uCpf = o.optString("cpf", "").replace(Regex("\\D"), "")
                        val uLogin = o.optString("login", "").trim()
                        val uSenha = o.optString("senha", o.optString("pin", ""))
                        val ativo = o.optBoolean("ativo", true)
                        val matchId = (digits.isNotEmpty() && uCpf == digits) ||
                            uLogin.equals(input, ignoreCase = true)
                        if (matchId) {
                            if (!ativo) {
                                return@withContext Result.failure(Exception("Usuário desativado."))
                            }
                            if (uSenha == password.trim()) {
                                return@withContext Result.success(
                                    GrafsisUser(
                                        id = o.optString("id"),
                                        operador = o.optString("operador", uLogin),
                                        nome = o.optString("nome", uLogin),
                                        cpf = o.optString("cpf"),
                                        login = uLogin,
                                        role = o.optString("role", "VENDAS"),
                                        empresaId = o.optString("empresa_id", "001")
                                    )
                                )
                            } else {
                                return@withContext Result.failure(Exception("Senha incorreta."))
                            }
                        }
                    }
                    Result.failure(Exception("CPF ou login não encontrado."))
                }
            } catch (e: Exception) {
                Result.failure(Exception("Sem conexão com a nuvem: ${e.localizedMessage}"))
            }
        }

    suspend fun fetchClients(): Result<List<Client>> = withContext(Dispatchers.IO) {
        try {
            val req = baseRequest("clientes?select=id,nome,apelido,cpf_cnpj,telefone_whatsapp,cidade&order=nome.asc")
                .get().build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext Result.failure(Exception("Erro ${resp.code}"))
                val arr = JSONArray(resp.body?.string() ?: "[]")
                val list = mutableListOf<Client>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    list.add(
                        Client(
                            id = o.optString("id"),
                            nome = o.optString("nome", "Sem Nome"),
                            apelido = o.optString("apelido", ""),
                            cpfCnpj = o.optString("cpf_cnpj", ""),
                            telefoneWhatsapp = o.optString("telefone_whatsapp", ""),
                            cidade = o.optString("cidade", "")
                        )
                    )
                }
                Result.success(list)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchProducts(): Result<List<Product>> = withContext(Dispatchers.IO) {
        try {
            val req = baseRequest("produtos?select=id,nome,categoria,tipo_cobranca,preco_base,unidade_medida&order=nome.asc")
                .get().build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext Result.failure(Exception("Erro ${resp.code}"))
                val arr = JSONArray(resp.body?.string() ?: "[]")
                val list = mutableListOf<Product>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    list.add(
                        Product(
                            id = o.optString("id"),
                            nome = o.optString("nome", "Produto"),
                            categoria = o.optString("categoria", ""),
                            tipoCobranca = o.optString("tipo_cobranca", "m2"),
                            precoBase = o.optDouble("preco_base", 0.0),
                            unidadeMedida = o.optString("unidade_medida", "m²")
                        )
                    )
                }
                Result.success(list)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchOrders(clientsMap: Map<String, Client> = emptyMap()): Result<List<Order>> =
        withContext(Dispatchers.IO) {
            try {
                val req = baseRequest("pedidos?select=*&order=created_at.desc&limit=150")
                    .get().build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@withContext Result.failure(Exception("Erro ${resp.code}"))
                    val arr = JSONArray(resp.body?.string() ?: "[]")
                    val list = mutableListOf<Order>()
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val cid = o.optString("cliente_id", "")
                        val cName = clientsMap[cid]?.nome
                            ?: o.optString("cliente_nome", "").ifBlank { "Cliente não vinculado" }
                        val itensArr = o.optJSONArray("itens")
                        list.add(
                            Order(
                                id = o.optString("id"),
                                numero = o.optString("numero", "").ifBlank {
                                    o.optInt("codigo_sequencial", 0).takeIf { it > 0 }?.toString() ?: "---"
                                },
                                clienteId = cid,
                                clienteNome = cName,
                                tipoOperacao = o.optString("tipo_operacao", o.optString("tipo", "venda")),
                                statusFase = o.optString("status_fase", "orcamento"),
                                valorTotal = o.optDouble("valor_total", 0.0),
                                desconto = o.optDouble("desconto", 0.0),
                                valorFinal = o.optDouble("valor_final", o.optDouble("valor_total", 0.0)),
                                valorEntrada = o.optDouble("valor_entrada", 0.0),
                                valorRecebido = o.optDouble("valor_recebido", 0.0),
                                previsaoEntrega = o.optString("previsao_entrega", ""),
                                observacoes = o.optString("observacoes", ""),
                                vendedor = o.optString("vendedor", ""),
                                empresaId = o.optString("empresa_id", "001"),
                                createdAt = o.optString("created_at", ""),
                                itensCount = itensArr?.length() ?: 0
                            )
                        )
                    }
                    Result.success(list)
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun createOrder(
        user: GrafsisUser,
        clientObj: Client?,
        tipoOperacao: String,
        statusFase: String,
        items: List<OrderItem>,
        discount: Double,
        valorEntrada: Double,
        previsaoEntrega: String,
        observacoes: String
    ): Result<Order> = withContext(Dispatchers.IO) {
        try {
            val id = UUID.randomUUID().toString()
            val num = SimpleDateFormat("yyMMddHHmm", Locale.US).format(Date()).takeLast(6)
            val subtotal = items.sumOf { it.valorTotal }
            val valorFinal = (subtotal - discount).coerceAtLeast(0.0)

            val itensJson = JSONArray()
            items.forEachIndexed { idx, it ->
                itensJson.put(
                    JSONObject().apply {
                        put("item_id", "${num}${String.format("%02d", idx + 1)}")
                        put("descricao", it.descricao)
                        put("descricao_item", it.descricao)
                        put("tipo_calculo", it.tipoCalculo)
                        put("largura_x", it.larguraX)
                        put("comprimento_y", it.comprimentoY)
                        put("area_m2", it.areaM2)
                        put("quantidade", it.quantidade)
                        put("preco_unitario", it.precoUnitario)
                        put("valor_total", it.valorTotal)
                        put("liberado_os", true)
                    }
                )
            }

            val payload = JSONObject().apply {
                put("id", id)
                put("numero", num)
                if (clientObj != null && clientObj.id.isNotBlank()) {
                    put("cliente_id", clientObj.id)
                }
                put("tipo", tipoOperacao)
                put("tipo_operacao", tipoOperacao)
                put("status_fase", statusFase)
                put("valor_total", subtotal)
                put("desconto", discount)
                put("valor_final", valorFinal)
                put("valor_entrada", valorEntrada)
                put("valor_recebido", valorEntrada)
                put("status_pagamento", if (valorEntrada >= valorFinal && valorFinal > 0) "pago" else "pendente")
                if (previsaoEntrega.isNotBlank()) put("previsao_entrega", previsaoEntrega)
                put("observacoes", observacoes)
                put("vendedor", user.operador.ifBlank { user.nome })
                put("empresa_id", user.empresaId.ifBlank { "001" })
                put("itens", itensJson)
            }

            val req = baseRequest("pedidos")
                .addHeader("Prefer", "return=representation")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val err = resp.body?.string() ?: "HTTP ${resp.code}"
                    return@withContext Result.failure(Exception("Falha ao gravar pedido: $err"))
                }
                Result.success(
                    Order(
                        id = id,
                        numero = num,
                        clienteId = clientObj?.id ?: "",
                        clienteNome = clientObj?.nome ?: "Cliente Avulso",
                        tipoOperacao = tipoOperacao,
                        statusFase = statusFase,
                        valorTotal = subtotal,
                        desconto = discount,
                        valorFinal = valorFinal,
                        valorEntrada = valorEntrada,
                        valorRecebido = valorEntrada,
                        previsaoEntrega = previsaoEntrega,
                        observacoes = observacoes,
                        vendedor = user.operador,
                        empresaId = user.empresaId,
                        createdAt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date()),
                        itensCount = items.size
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateOrderPhase(orderId: String, newPhaseId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val payload = JSONObject().apply {
                    put("status_fase", newPhaseId)
                    put("updated_at", SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date()))
                }
                val req = baseRequest("pedidos?id=eq.$orderId")
                    .patch(payload.toString().toRequestBody(jsonMediaType))
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        return@withContext Result.failure(Exception("Erro ao atualizar etapa (${resp.code})"))
                    }
                    Result.success(Unit)
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
}
