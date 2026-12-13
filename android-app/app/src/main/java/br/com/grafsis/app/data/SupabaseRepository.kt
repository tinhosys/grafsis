package br.com.grafsis.app.data

import android.content.Context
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
    const val DEFAULT_URL = "https://mirhgxsiwjuondnpekru.supabase.co"
    const val DEFAULT_ANON_KEY =
        "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6Im1pcmhneHNpd2p1b25kbnBla3J1Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3OTA5ODcyNzAsImV4cCI6MjEwNjU2MzI3MH0.DaHF9NQiUyYB8GpT-8pCmEWSX321zd3AMYMWKlWOTos"

    private const val PREFS_NAME = "grafsis_mobile_store"
    private var appContext: Context? = null

    var currentUrl: String = DEFAULT_URL
        private set
    var currentKey: String = DEFAULT_ANON_KEY
        private set
    var isCloudOnline: Boolean = false
        private set
    var cloudNotice: String = "Verificando nuvem..."
        private set

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    // Mesmos usuários padrão do js/auth.js (fallback quando tabela public.usuarios não existe na nuvem)
    private data class DefaultUser(
        val id: String,
        val operador: String,
        val nome: String,
        val cpf: String,
        val login: String,
        val senha: String,
        val role: String,
        val empresaId: String = "001"
    )

    private val defaultUsers = listOf(
        DefaultUser("a0000000-0000-4000-8000-000000000001", "Admin", "Administrador do Sistema", "59156813287", "admin", "4791", "ADMIN"),
        DefaultUser("a0000000-0000-4000-8000-000000000002", "Carlos", "Carlos Proprietário", "11144477735", "proprietario", "0000", "PROPRIETARIO"),
        DefaultUser("a0000000-0000-4000-8000-000000000003", "Marcos", "Gerência Operacional", "22255588846", "gerente", "0000", "GERENTE"),
        DefaultUser("a0000000-0000-4000-8000-000000000004", "Ana", "Equipe Comercial", "33366699957", "vendas", "0000", "VENDAS"),
        DefaultUser("a0000000-0000-4000-8000-000000000005", "João", "Oficina & Produção", "44477700068", "producao", "0000", "PRODUCAO")
    )

    private val defaultProducts = listOf(
        Product("p-lona-440", "Lona Frontlight 440g (Impressão Digital)", "Lonas", "m2", 65.00, "m²"),
        Product("p-adesivo", "Adesivo Vinil Brilho/Fosco", "Adesivos", "m2", 55.00, "m²"),
        Product("p-banner", "Banner em Lona com Bastão e Corda", "Banners", "m2", 75.00, "m²"),
        Product("p-ps-2mm", "Placa PS 2mm com Adesivo", "Placas", "m2", 140.00, "m²"),
        Product("p-acm", "Fachada ACM (Metro Quadrado)", "Estruturas", "m2", 380.00, "m²"),
        Product("p-cartao", "Cartão de Visita 1000un Couchê 300g", "Gráfica", "unidade", 110.00, "un"),
        Product("p-caneca", "Caneca Porcelana Personalizada", "Brindes", "unidade", 32.00, "un")
    )

    private val defaultClients = listOf(
        Client("c-balcao", "Cliente Balcão / Avulso", "Balcão", "", "", "")
    )

    fun init(context: Context) {
        appContext = context.applicationContext
        val prefs = appContext!!.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedUrl = prefs.getString("supabase_url", "")?.trim().orEmpty()
        val savedKey = prefs.getString("supabase_key", "")?.trim().orEmpty()
        currentUrl = if (savedUrl.startsWith("https://")) savedUrl.trimEnd('/') else DEFAULT_URL
        currentKey = if (savedKey.length > 30) savedKey else DEFAULT_ANON_KEY
    }

    fun updateServerConfig(url: String, key: String) {
        val cleanUrl = url.trim().trimEnd('/').ifBlank { DEFAULT_URL }
        val cleanKey = key.trim().ifBlank { DEFAULT_ANON_KEY }
        currentUrl = cleanUrl
        currentKey = cleanKey
        appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            ?.edit()
            ?.putString("supabase_url", cleanUrl)
            ?.putString("supabase_key", cleanKey)
            ?.apply()
    }

    private fun baseRequest(path: String): Request.Builder =
        Request.Builder()
            .url("$currentUrl/rest/v1/$path")
            .addHeader("apikey", currentKey)
            .addHeader("Authorization", "Bearer $currentKey")
            .addHeader("Accept", "application/json")

    private fun saveLocalJson(key: String, value: String) {
        appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            ?.edit()?.putString(key, value)?.apply()
    }

    private fun loadLocalJson(key: String): String? =
        appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            ?.getString(key, null)

    suspend fun login(cpfOrLogin: String, password: String): Result<GrafsisUser> =
        withContext(Dispatchers.IO) {
            val input = cpfOrLogin.trim()
            val digits = input.replace(Regex("\\D"), "")
            val pass = password.trim()

            // 1. Tenta autenticar na nuvem (Supabase tabela usuarios)
            try {
                val req = baseRequest("usuarios?select=*").get().build()
                client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        isCloudOnline = true
                        cloudNotice = "100% Conectado na Nuvem"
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
                                if (!ativo) return@withContext Result.failure(Exception("Usuário desativado."))
                                if (uSenha == pass) {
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
                    } else {
                        isCloudOnline = false
                        cloudNotice = if (resp.code == 404) {
                            "Modo Local (tabelas pendentes no Supabase)"
                        } else {
                            "Modo Local (HTTP ${resp.code})"
                        }
                    }
                }
            } catch (_: Exception) {
                isCloudOnline = false
                cloudNotice = "Modo Local (sem acesso à nuvem)"
            }

            // 2. Fallback seguro para os usuários padrão oficiais do GRAFSIS (mesmo do js/auth.js)
            val localMatch = defaultUsers.firstOrNull { u ->
                (digits.isNotEmpty() && u.cpf == digits) || u.login.equals(input, ignoreCase = true)
            }
            if (localMatch != null) {
                if (localMatch.senha == pass) {
                    return@withContext Result.success(
                        GrafsisUser(
                            id = localMatch.id,
                            operador = localMatch.operador,
                            nome = localMatch.nome,
                            cpf = localMatch.cpf,
                            login = localMatch.login,
                            role = localMatch.role,
                            empresaId = localMatch.empresaId
                        )
                    )
                } else {
                    return@withContext Result.failure(Exception("Senha incorreta."))
                }
            }

            Result.failure(Exception("CPF ou login não encontrado."))
        }

    suspend fun fetchClients(): Result<List<Client>> = withContext(Dispatchers.IO) {
        try {
            val req = baseRequest("clientes?select=id,nome,apelido,cpf_cnpj,telefone_whatsapp,cidade&order=nome.asc")
                .get().build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val body = resp.body?.string() ?: "[]"
                    saveLocalJson("cache_clients", body)
                    isCloudOnline = true
                    cloudNotice = "100% Conectado na Nuvem"
                    return@withContext Result.success(parseClients(body))
                }
            }
        } catch (_: Exception) {
        }
        val cached = loadLocalJson("cache_clients")
        if (!cached.isNullOrBlank()) {
            return@withContext Result.success(parseClients(cached))
        }
        Result.success(defaultClients)
    }

    private fun parseClients(raw: String): List<Client> {
        val arr = JSONArray(raw)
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
        return if (list.isEmpty()) defaultClients else list
    }

    suspend fun fetchProducts(): Result<List<Product>> = withContext(Dispatchers.IO) {
        try {
            val req = baseRequest("produtos?select=id,nome,categoria,tipo_cobranca,preco_base,unidade_medida&order=nome.asc")
                .get().build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val body = resp.body?.string() ?: "[]"
                    saveLocalJson("cache_products", body)
                    return@withContext Result.success(parseProducts(body))
                }
            }
        } catch (_: Exception) {
        }
        val cached = loadLocalJson("cache_products")
        if (!cached.isNullOrBlank()) {
            return@withContext Result.success(parseProducts(cached))
        }
        Result.success(defaultProducts)
    }

    private fun parseProducts(raw: String): List<Product> {
        val arr = JSONArray(raw)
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
        return if (list.isEmpty()) defaultProducts else list
    }

    suspend fun fetchOrders(clientsMap: Map<String, Client> = emptyMap()): Result<List<Order>> =
        withContext(Dispatchers.IO) {
            try {
                val req = baseRequest("pedidos?select=*&order=created_at.desc&limit=150")
                    .get().build()
                client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val body = resp.body?.string() ?: "[]"
                        saveLocalJson("cache_orders", body)
                        isCloudOnline = true
                        cloudNotice = "100% Conectado na Nuvem"
                        return@withContext Result.success(parseOrders(body, clientsMap))
                    } else {
                        isCloudOnline = false
                        cloudNotice = if (resp.code == 404) "Modo Local (tabelas pendentes no Supabase)" else "Modo Local (HTTP ${resp.code})"
                    }
                }
            } catch (_: Exception) {
                isCloudOnline = false
                cloudNotice = "Modo Local (Offline)"
            }
            val cached = loadLocalJson("cache_orders")
            if (!cached.isNullOrBlank()) {
                return@withContext Result.success(parseOrders(cached, clientsMap))
            }
            Result.success(emptyList())
        }

    private fun parseOrders(raw: String, clientsMap: Map<String, Client>): List<Order> {
        val arr = JSONArray(raw)
        val list = mutableListOf<Order>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val cid = o.optString("cliente_id", "")
            val cName = clientsMap[cid]?.nome
                ?: o.optString("cliente_nome", "").ifBlank { "Cliente Balcão" }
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
        return list
    }

    private fun appendLocalOrder(payload: JSONObject) {
        val existing = try {
            JSONArray(loadLocalJson("cache_orders") ?: "[]")
        } catch (_: Exception) {
            JSONArray()
        }
        val updated = JSONArray()
        updated.put(payload)
        for (i in 0 until existing.length()) {
            updated.put(existing.get(i))
        }
        saveLocalJson("cache_orders", updated.toString())
    }

    private fun updateLocalOrderPhase(orderId: String, newPhaseId: String) {
        val existing = try {
            JSONArray(loadLocalJson("cache_orders") ?: "[]")
        } catch (_: Exception) {
            return
        }
        for (i in 0 until existing.length()) {
            val o = existing.optJSONObject(i) ?: continue
            if (o.optString("id") == orderId) {
                o.put("status_fase", newPhaseId)
                break
            }
        }
        saveLocalJson("cache_orders", existing.toString())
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
        val id = UUID.randomUUID().toString()
        val num = SimpleDateFormat("yyMMddHHmm", Locale.US).format(Date()).takeLast(6)
        val subtotal = items.sumOf { it.valorTotal }
        val valorFinal = (subtotal - discount).coerceAtLeast(0.0)
        val nowIso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date())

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
            if (clientObj != null && clientObj.id.isNotBlank() && !clientObj.id.startsWith("c-")) {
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

        val localPayload = JSONObject(payload.toString()).apply {
            put("cliente_nome", clientObj?.nome ?: "Cliente Balcão")
            put("created_at", nowIso)
        }

        // Tenta gravar na nuvem primeiro; se falhar (ex: 404 PGRST205), grava no cache local
        try {
            val req = baseRequest("pedidos")
                .addHeader("Prefer", "return=representation")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    isCloudOnline = true
                    cloudNotice = "100% Conectado na Nuvem"
                }
            }
        } catch (_: Exception) {
        }

        appendLocalOrder(localPayload)

        Result.success(
            Order(
                id = id,
                numero = num,
                clienteId = clientObj?.id ?: "",
                clienteNome = clientObj?.nome ?: "Cliente Balcão",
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
                createdAt = nowIso,
                itensCount = items.size
            )
        )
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
                client.newCall(req).execute().close()
            } catch (_: Exception) {
            }
            updateLocalOrderPhase(orderId, newPhaseId)
            Result.success(Unit)
        }
}
