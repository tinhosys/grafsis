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
import kotlin.random.Random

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
    var activeEmpresaId: String = "001"
        private set
    var activeEmpresaCnpj: String = ""
        private set

    fun setActiveTenant(empresaId: String, empresaCnpj: String = "") {
        activeEmpresaId = empresaId.trim().ifBlank { "001" }
        val cleanCnpj = empresaCnpj.replace(Regex("\\D"), "")
        if (cleanCnpj.isNotBlank()) {
            activeEmpresaCnpj = cleanCnpj
        } else if (activeEmpresaId != "001") {
            activeEmpresaCnpj = ""
        }
    }

    private fun cacheKey(base: String): String = "${base}_$activeEmpresaId"

    private fun matchesActiveTenant(o: JSONObject): Boolean {
        var recEmpId = o.optString("empresa_id", "").ifBlank { "" }
        var recCnpj = o.optString("empresa_cnpj", "").replace(Regex("\\D"), "")
        if (recEmpId.isBlank() && recCnpj.isBlank()) {
            val obs = o.optString("observacoes", "").trim()
            if (obs.startsWith("{")) {
                try {
                    val meta = JSONObject(obs)
                    recEmpId = meta.optString("empresa_id", "")
                    recCnpj = meta.optString("empresa_cnpj", "").replace(Regex("\\D"), "")
                } catch (_: Exception) {}
            }
        }
        if (recEmpId.isBlank() && recCnpj.isBlank()) {
            val desc = o.optString("descricao", "").trim()
            if (desc.startsWith("[EMP:")) {
                val m = Regex("^\\[EMP:([^|\\]]+)\\|?([^\\]]*)\\]").find(desc)
                if (m != null) {
                    recEmpId = m.groupValues[1].trim()
                    recCnpj = m.groupValues[2].replace(Regex("\\D"), "")
                }
            }
        }
        if (recEmpId.isBlank()) recEmpId = "001"
        if (activeEmpresaCnpj.isNotBlank() && recCnpj.isNotBlank()) {
            return recCnpj == activeEmpresaCnpj
        }
        return recEmpId == activeEmpresaId
    }

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private data class DefaultUser(
        val id: String,
        val operador: String,
        val nome: String,
        val cpf: String,
        val login: String,
        val senha: String,
        val email: String,
        val role: String,
        val empresaId: String = "001"
    )

    private val defaultUsers = listOf(
        DefaultUser("a0000000-0000-4000-8000-000000000001", "Admin", "Administrador do Sistema", "59156813287", "admin", "4791", "admin@grafsis.com", "ADMIN"),
        DefaultUser("a0000000-0000-4000-8000-000000000002", "Carlos", "Carlos Proprietário", "11144477735", "proprietario", "0000", "proprietario@topdigital.com.br", "PROPRIETARIO"),
        DefaultUser("a0000000-0000-4000-8000-000000000003", "Marcos", "Gerência Operacional", "22255588846", "gerente", "0000", "gerencia@topdigital.com.br", "GERENTE"),
        DefaultUser("a0000000-0000-4000-8000-000000000004", "Ana", "Equipe Comercial", "33366699957", "vendas", "0000", "vendas@topdigital.com.br", "VENDAS"),
        DefaultUser("a0000000-0000-4000-8000-000000000005", "João", "Oficina & Produção", "44477700068", "producao", "0000", "producao@topdigital.com.br", "PRODUCAO")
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

    fun nowBr(): String = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale("pt", "BR")).format(Date())
    fun nowIso(): String = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date())
    fun todayIso(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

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

    private const val SYS_USERS_ID = "00000000-0000-4000-8000-000000000091"
    private const val SYS_TENANTS_ID = "00000000-0000-4000-8000-000000000092"
    private const val SYS_3D_ID = "00000000-0000-4000-8000-000000000093"

    private fun isSystemMetaRecord(o: JSONObject): Boolean {
        val id = o.optString("id", "")
        if (id == SYS_USERS_ID || id == SYS_TENANTS_ID || id == SYS_3D_ID) return true
        if (o.optString("status", "") == "__grafsis_system__") return true
        if (o.optString("nome", "").startsWith("__GRAFSIS_SYS_")) return true
        return false
    }

    private fun fetchCloudMetaRaw(metaId: String): String? {
        return try {
            val req = baseRequest("clientes?id=eq.$metaId&select=id,observacoes").get().build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    isCloudOnline = true
                    cloudNotice = "100% Conectado na Nuvem"
                    val arr = JSONArray(resp.body?.string() ?: "[]")
                    if (arr.length() > 0) arr.getJSONObject(0).optString("observacoes", "").takeIf { it.isNotBlank() }
                    else null
                } else null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun saveCloudMetaRaw(metaId: String, label: String, jsonStr: String) {
        try {
            val row = JSONObject().apply {
                put("id", metaId)
                put("nome", label)
                put("telefone_whatsapp", "0000000000")
                put("status", "__grafsis_system__")
                put("observacoes", jsonStr)
                put("updated_at", nowIso())
            }
            val req = baseRequest("clientes?on_conflict=id")
                .addHeader("Prefer", "resolution=merge-duplicates,return=minimal")
                .post(row.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().close()
        } catch (_: Exception) {}
    }

    private fun fetchCloudUsersArray(): JSONArray? {
        // 1. Tenta tabela nativa usuarios
        try {
            val req = baseRequest("usuarios?select=*").get().build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    isCloudOnline = true
                    cloudNotice = "100% Conectado na Nuvem"
                    return JSONArray(resp.body?.string() ?: "[]")
                }
            }
        } catch (_: Exception) {}
        // 2. Fallback automático: espelho de sistema na nuvem Supabase (clientes/__GRAFSIS_SYS_USERS__)
        val raw = fetchCloudMetaRaw(SYS_USERS_ID)
        if (!raw.isNullOrBlank()) {
            return try {
                JSONArray(raw)
            } catch (_: Exception) {
                null
            }
        }
        return null
    }

    private fun fetchCloudTenantsArray(): JSONArray? {
        // 1. Tenta tabela nativa empresas_tenants
        try {
            val req = baseRequest("empresas_tenants?select=*").get().build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    isCloudOnline = true
                    cloudNotice = "100% Conectado na Nuvem"
                    return JSONArray(resp.body?.string() ?: "[]")
                }
            }
        } catch (_: Exception) {}
        // 2. Fallback automático: espelho de sistema na nuvem Supabase (clientes/__GRAFSIS_SYS_TENANTS__)
        val raw = fetchCloudMetaRaw(SYS_TENANTS_ID)
        if (!raw.isNullOrBlank()) {
            return try {
                JSONArray(raw)
            } catch (_: Exception) {
                null
            }
        }
        return null
    }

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

            try {
                val arr = fetchCloudUsersArray()
                if (arr != null) {
                    var matchedObj: JSONObject? = null
                    val matchedCompanies = mutableSetOf<String>()
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val uCpf = o.optString("cpf", "").replace(Regex("\\D"), "")
                        val uLogin = o.optString("login", "").trim()
                        val matchId = (digits.isNotEmpty() && uCpf == digits) ||
                            uLogin.equals(input, ignoreCase = true)
                        if (matchId) {
                            val emp = o.optString("empresa_id", "001").ifBlank { "001" }
                            if (uCpf.length == 11) matchedCompanies.add(emp)
                            if (matchedObj == null) matchedObj = o
                        }
                    }
                    if (matchedObj != null) {
                        val o = matchedObj
                        val uLogin = o.optString("login", "").trim()
                        val uSenha = o.optString("senha", o.optString("pin", ""))
                        val ativo = o.optBoolean("ativo", true)
                        val role = o.optString("role", "VENDAS")
                        val empId = o.optString("empresa_id", "001").ifBlank { "001" }
                        if (matchedCompanies.size > 1 && !role.equals("ADMIN", ignoreCase = true)) {
                            return@withContext Result.failure(
                                Exception("Acesso bloqueado: este CPF está vinculado a mais de uma empresa. Cada CPF só pode estar ligado a UMA empresa.")
                            )
                        }
                        if (!ativo) return@withContext Result.failure(Exception("Usuário desativado."))
                        if (uSenha != pass) return@withContext Result.failure(Exception("Senha incorreta."))

                        // Verifica se a empresa vinculada ao CPF está ativa na base de dados e obtém o CNPJ
                        var resolvedCnpj = o.optString("empresa_cnpj", "").replace(Regex("\\D"), "")
                        val tenantsArr = fetchCloudTenantsArray()
                        if (tenantsArr != null) {
                            for (tIdx in 0 until tenantsArr.length()) {
                                val empObj = tenantsArr.getJSONObject(tIdx)
                                if (empObj.optString("id") == empId) {
                                    if (!role.equals("ADMIN", ignoreCase = true) && !empObj.optBoolean("ativo", true)) {
                                        return@withContext Result.failure(
                                            Exception("Acesso negado: a empresa vinculada a este CPF está bloqueada.")
                                        )
                                    }
                                    val cnpjFromDb = empObj.optString("cnpj", "").replace(Regex("\\D"), "")
                                    if (cnpjFromDb.isNotBlank()) resolvedCnpj = cnpjFromDb
                                    break
                                }
                            }
                        }

                        setActiveTenant(empId, resolvedCnpj)
                        return@withContext Result.success(
                            GrafsisUser(
                                id = o.optString("id"),
                                operador = o.optString("operador", uLogin),
                                nome = o.optString("nome", uLogin),
                                cpf = o.optString("cpf"),
                                login = uLogin,
                                role = role,
                                empresaId = empId,
                                empresaCnpj = resolvedCnpj
                            )
                        )
                    }
                } else {
                    isCloudOnline = false
                    cloudNotice = "Modo Local"
                }
            } catch (_: Exception) {
                isCloudOnline = false
                cloudNotice = "Modo Local"
            }

            val localMatch = defaultUsers.firstOrNull { u ->
                (digits.isNotEmpty() && u.cpf == digits) || u.login.equals(input, ignoreCase = true)
            }
            if (localMatch != null) {
                val expectedPass = getCustomLocalPassword(localMatch.id) ?: localMatch.senha
                if (expectedPass == pass) {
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

    data class PasswordRecoveryMatch(
        val nome: String,
        val email: String,
        val senha: String
    )

    suspend fun recoverPasswordByCpfAndEmail(cpfInput: String, emailInput: String): Result<PasswordRecoveryMatch> =
        withContext(Dispatchers.IO) {
            val digits = cpfInput.replace(Regex("\\D"), "")
            val cleanEmail = emailInput.trim().lowercase()
            if (digits.length < 11 || !cleanEmail.contains("@")) {
                return@withContext Result.failure(Exception("Informe um CPF válido e o e-mail cadastrado."))
            }

            // 1. Tenta cruzar CPF + E-mail na nuvem (tabela usuarios + espelho de sistema Supabase)
            try {
                val arr = fetchCloudUsersArray()
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val uCpf = o.optString("cpf", "").replace(Regex("\\D"), "")
                        val uEmail = o.optString("email", "").trim().lowercase()
                        if (uCpf == digits && uEmail == cleanEmail) {
                            val senha = o.optString("senha", o.optString("pin", ""))
                            val nome = o.optString("nome", o.optString("operador", "Usuário"))
                            return@withContext Result.success(PasswordRecoveryMatch(nome, uEmail, senha))
                        }
                    }
                }
            } catch (_: Exception) {}

            // 2. Fallback nos usuários padrão cadastrados
            val localMatch = defaultUsers.firstOrNull { u ->
                u.cpf == digits && u.email.equals(cleanEmail, ignoreCase = true)
            }
            if (localMatch != null) {
                return@withContext Result.success(
                    PasswordRecoveryMatch(localMatch.nome, localMatch.email, localMatch.senha)
                )
            }

            Result.failure(Exception("CPF e e-mail não conferem com nenhum cadastro ativo."))
        }

    suspend fun changePassword(user: GrafsisUser, currentPass: String, newPass: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            val cleanNew = newPass.trim()
            if (cleanNew.length != 4 || !cleanNew.all { it.isDigit() }) {
                return@withContext Result.failure(Exception("A nova senha deve ter exatamente 4 dígitos numéricos."))
            }
            // Valida senha atual (local customizada ou padrão/nuvem)
            val savedCustom = appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                ?.getString("custom_pass_${user.id}", null)
            if (savedCustom != null && savedCustom != currentPass.trim()) {
                return@withContext Result.failure(Exception("Senha atual incorreta."))
            }

            // Tenta atualizar no Supabase
            try {
                val payload = JSONObject().apply {
                    put("senha", cleanNew)
                    put("pin", cleanNew)
                }
                val req = baseRequest("usuarios?id=eq.${user.id}")
                    .patch(payload.toString().toRequestBody(jsonMediaType))
                    .build()
                client.newCall(req).execute().close()
            } catch (_: Exception) {}

            // Salva localmente para garantir funcionamento imediato mesmo em Modo Local
            appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                ?.edit()
                ?.putString("custom_pass_${user.id}", cleanNew)
                ?.apply()

            Result.success(Unit)
        }

    fun getCustomLocalPassword(userId: String): String? =
        appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            ?.getString("custom_pass_$userId", null)

    suspend fun fetchClients(): Result<List<Client>> = withContext(Dispatchers.IO) {
        val empId = activeEmpresaId
        try {
            val req = baseRequest("clientes?empresa_id=eq.$empId&select=id,nome,apelido,cpf_cnpj,telefone_whatsapp,cidade,observacoes,status,empresa_id,empresa_cnpj&order=nome.asc").get().build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val body = resp.body?.string() ?: "[]"
                    saveLocalJson(cacheKey("cache_clients"), body)
                    isCloudOnline = true
                    cloudNotice = "100% Conectado na Nuvem"
                    return@withContext Result.success(parseClients(body, empId))
                } else {
                    val legacyReq = baseRequest("clientes?select=id,nome,apelido,cpf_cnpj,telefone_whatsapp,cidade,observacoes,status&order=nome.asc").get().build()
                    client.newCall(legacyReq).execute().use { lResp ->
                        if (lResp.isSuccessful) {
                            val body = lResp.body?.string() ?: "[]"
                            saveLocalJson(cacheKey("cache_clients"), body)
                            isCloudOnline = true
                            cloudNotice = "100% Conectado na Nuvem"
                            return@withContext Result.success(parseClients(body, empId))
                        }
                    }
                }
            }
        } catch (_: Exception) {}
        val cached = loadLocalJson(cacheKey("cache_clients"))
        if (!cached.isNullOrBlank()) return@withContext Result.success(parseClients(cached, empId))
        Result.success(if (empId == "001") defaultClients else emptyList())
    }

    suspend fun fetchActiveCompanyName(empresaId: String): String = withContext(Dispatchers.IO) {
        val emp = empresaId.ifBlank { "001" }
        try {
            val arr = fetchCloudTenantsArray()
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    if (o.optString("id") == emp) {
                        val cnpjDigits = o.optString("cnpj", "").replace(Regex("\\D"), "")
                        setActiveTenant(emp, cnpjDigits)
                        val name = o.optString("nome_fantasia").ifBlank { o.optString("razao_social") }
                        if (name.isNotBlank()) return@withContext name.uppercase()
                    }
                }
            }
        } catch (_: Exception) {}
        if (emp == "001") "TOP DIGITAL" else "EMPRESA #$emp"
    }

    // ==================== PARÂMETROS DE CUSTO 3D (NUVEM + LOCAL) ====================
    suspend fun fetchPricing3DConfig(empresaId: String): Pricing3DConfig = withContext(Dispatchers.IO) {
        val emp = empresaId.ifBlank { "001" }
        try {
            val req = baseRequest("empresas_tenants?id=eq.$emp&select=id,config_3d").get().build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val arr = JSONArray(resp.body?.string() ?: "[]")
                    if (arr.length() > 0) {
                        val cfgObj = arr.getJSONObject(0).optJSONObject("config_3d")
                        if (cfgObj != null) {
                            saveLocalJson("pricing_3d_config_$emp", cfgObj.toString())
                            return@withContext Pricing3D.configFromJson(cfgObj)
                        }
                    }
                }
            }
        } catch (_: Exception) {}
        // Fallback no espelho de sistema na nuvem Supabase
        try {
            val rawMap = fetchCloudMetaRaw(SYS_3D_ID)
            if (!rawMap.isNullOrBlank()) {
                val mapObj = JSONObject(rawMap)
                val cfgObj = mapObj.optJSONObject(emp)
                if (cfgObj != null) {
                    saveLocalJson("pricing_3d_config_$emp", cfgObj.toString())
                    return@withContext Pricing3D.configFromJson(cfgObj)
                }
            }
        } catch (_: Exception) {}
        val cached = loadLocalJson("pricing_3d_config_$emp")
        if (!cached.isNullOrBlank()) {
            try {
                return@withContext Pricing3D.configFromJson(JSONObject(cached))
            } catch (_: Exception) {}
        }
        Pricing3D.defaultConfig
    }

    suspend fun savePricing3DConfig(empresaId: String, config: Pricing3DConfig): Result<Pricing3DConfig> =
        withContext(Dispatchers.IO) {
            val emp = empresaId.ifBlank { "001" }
            val cfgJson = Pricing3D.configToJson(config)
            saveLocalJson("pricing_3d_config_$emp", cfgJson.toString())
            try {
                val payload = JSONObject().apply {
                    put("config_3d", cfgJson)
                }
                val req = baseRequest("empresas_tenants?id=eq.$emp")
                    .patch(payload.toString().toRequestBody(jsonMediaType))
                    .build()
                client.newCall(req).execute().close()
            } catch (_: Exception) {}
            try {
                val rawMap = fetchCloudMetaRaw(SYS_3D_ID)
                val mapObj = if (!rawMap.isNullOrBlank()) JSONObject(rawMap) else JSONObject()
                mapObj.put(emp, cfgJson)
                saveCloudMetaRaw(SYS_3D_ID, "__GRAFSIS_SYS_3D_COSTS__", mapObj.toString())
            } catch (_: Exception) {}
            Result.success(config)
        }

    suspend fun createClient(
        nome: String,
        telefoneWhatsapp: String,
        cpfCnpj: String = "",
        cidade: String = ""
    ): Result<Client> = withContext(Dispatchers.IO) {
        val id = UUID.randomUUID().toString()
        val cli = Client(
            id = id,
            nome = nome.trim(),
            cpfCnpj = cpfCnpj.trim(),
            telefoneWhatsapp = telefoneWhatsapp.trim(),
            cidade = cidade.trim()
        )
        val obsMeta = JSONObject().apply {
            put("empresa_id", activeEmpresaId)
            if (activeEmpresaCnpj.isNotBlank()) put("empresa_cnpj", activeEmpresaCnpj)
            put("obs", "")
        }.toString()
        val payload = JSONObject().apply {
            put("id", id)
            put("empresa_id", activeEmpresaId)
            if (activeEmpresaCnpj.isNotBlank()) put("empresa_cnpj", activeEmpresaCnpj)
            put("nome", cli.nome)
            put("telefone_whatsapp", cli.telefoneWhatsapp.ifBlank { "(00) 00000-0000" })
            if (cli.cpfCnpj.isNotBlank()) put("cpf_cnpj", cli.cpfCnpj)
            if (cli.cidade.isNotBlank()) put("cidade", cli.cidade)
            put("observacoes", obsMeta)
        }
        try {
            val req = baseRequest("clientes?on_conflict=id")
                .addHeader("Prefer", "resolution=merge-duplicates,return=representation")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            val ok = client.newCall(req).execute().use { it.isSuccessful }
            if (!ok) {
                val legacyPayload = JSONObject().apply {
                    put("id", id)
                    put("nome", cli.nome)
                    put("telefone_whatsapp", cli.telefoneWhatsapp.ifBlank { "(00) 00000-0000" })
                    if (cli.cpfCnpj.isNotBlank()) put("cpf_cnpj", cli.cpfCnpj)
                    if (cli.cidade.isNotBlank()) put("cidade", cli.cidade)
                    put("observacoes", obsMeta)
                }
                val fallbackReq = baseRequest("clientes?on_conflict=id")
                    .addHeader("Prefer", "resolution=merge-duplicates,return=representation")
                    .post(legacyPayload.toString().toRequestBody(jsonMediaType))
                    .build()
                client.newCall(fallbackReq).execute().use { r ->
                    if (r.isSuccessful) {
                        isCloudOnline = true
                        cloudNotice = "100% Conectado na Nuvem"
                    }
                }
            }
        } catch (_: Exception) {}

        val existing = try { JSONArray(loadLocalJson(cacheKey("cache_clients")) ?: "[]") } catch (_: Exception) { JSONArray() }
        val updated = JSONArray().apply { put(payload) }
        for (i in 0 until existing.length()) updated.put(existing.get(i))
        saveLocalJson(cacheKey("cache_clients"), updated.toString())
        Result.success(cli)
    }

    suspend fun createProduct(
        nome: String,
        tipoCobranca: String,
        precoBase: Double,
        categoria: String = "Geral"
    ): Result<Product> = withContext(Dispatchers.IO) {
        val id = UUID.randomUUID().toString()
        val unidade = when (tipoCobranca) {
            "m2" -> "m²"
            "linear" -> "m"
            else -> "un"
        }
        val prod = Product(
            id = id,
            nome = nome.trim(),
            categoria = categoria.trim().ifBlank { "Geral" },
            tipoCobranca = tipoCobranca,
            precoBase = precoBase,
            unidadeMedida = unidade
        )
        val empTag = "[EMP:$activeEmpresaId|$activeEmpresaCnpj] "
        val payload = JSONObject().apply {
            put("id", id)
            put("empresa_id", activeEmpresaId)
            if (activeEmpresaCnpj.isNotBlank()) put("empresa_cnpj", activeEmpresaCnpj)
            put("nome", prod.nome)
            put("categoria", prod.categoria)
            put("tipo_cobranca", prod.tipoCobranca)
            put("preco_base", prod.precoBase)
            put("unidade_medida", prod.unidadeMedida)
            put("descricao", empTag)
        }
        try {
            val req = baseRequest("produtos?on_conflict=id")
                .addHeader("Prefer", "resolution=merge-duplicates,return=representation")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            val ok = client.newCall(req).execute().use { it.isSuccessful }
            if (!ok) {
                val legacyPayload = JSONObject().apply {
                    put("id", id)
                    put("nome", prod.nome)
                    put("categoria", prod.categoria)
                    put("tipo_cobranca", prod.tipoCobranca)
                    put("preco_base", prod.precoBase)
                    put("unidade_medida", prod.unidadeMedida)
                    put("descricao", empTag)
                }
                val fallbackReq = baseRequest("produtos?on_conflict=id")
                    .addHeader("Prefer", "resolution=merge-duplicates,return=representation")
                    .post(legacyPayload.toString().toRequestBody(jsonMediaType))
                    .build()
                client.newCall(fallbackReq).execute().use { r ->
                    if (r.isSuccessful) {
                        isCloudOnline = true
                        cloudNotice = "100% Conectado na Nuvem"
                    }
                }
            }
        } catch (_: Exception) {}

        val existing = try { JSONArray(loadLocalJson(cacheKey("cache_products")) ?: "[]") } catch (_: Exception) { JSONArray() }
        val updated = JSONArray().apply { put(payload) }
        for (i in 0 until existing.length()) updated.put(existing.get(i))
        saveLocalJson(cacheKey("cache_products"), updated.toString())
        Result.success(prod)
    }

    private fun parseClients(raw: String, empId: String = activeEmpresaId): List<Client> {
        val arr = JSONArray(raw)
        val list = mutableListOf<Client>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            if (isSystemMetaRecord(o)) continue
            if (!matchesActiveTenant(o)) continue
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
        return if (list.isEmpty() && empId == "001") defaultClients else list
    }

    suspend fun fetchProducts(): Result<List<Product>> = withContext(Dispatchers.IO) {
        val empId = activeEmpresaId
        try {
            val req = baseRequest("produtos?empresa_id=eq.$empId&select=id,nome,categoria,tipo_cobranca,preco_base,unidade_medida,descricao,empresa_id,empresa_cnpj&order=nome.asc").get().build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val body = resp.body?.string() ?: "[]"
                    saveLocalJson(cacheKey("cache_products"), body)
                    return@withContext Result.success(parseProducts(body, empId))
                } else {
                    val legacyReq = baseRequest("produtos?select=id,nome,categoria,tipo_cobranca,preco_base,unidade_medida,descricao&order=nome.asc").get().build()
                    client.newCall(legacyReq).execute().use { lResp ->
                        if (lResp.isSuccessful) {
                            val body = lResp.body?.string() ?: "[]"
                            saveLocalJson(cacheKey("cache_products"), body)
                            return@withContext Result.success(parseProducts(body, empId))
                        }
                    }
                }
            }
        } catch (_: Exception) {}
        val cached = loadLocalJson(cacheKey("cache_products"))
        if (!cached.isNullOrBlank()) return@withContext Result.success(parseProducts(cached, empId))
        Result.success(if (empId == "001") defaultProducts else emptyList())
    }

    private fun parseProducts(raw: String, empId: String = activeEmpresaId): List<Product> {
        val arr = JSONArray(raw)
        val list = mutableListOf<Product>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            if (!matchesActiveTenant(o)) continue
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
        return if (list.isEmpty() && empId == "001") defaultProducts else list
    }

    suspend fun fetchOrders(clientsMap: Map<String, Client> = emptyMap()): Result<List<Order>> =
        withContext(Dispatchers.IO) {
            val empId = activeEmpresaId
            try {
                val req = baseRequest("pedidos?empresa_id=eq.$empId&select=*&order=created_at.desc&limit=150").get().build()
                client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val body = resp.body?.string() ?: "[]"
                        saveLocalJson(cacheKey("cache_orders"), body)
                        isCloudOnline = true
                        cloudNotice = "100% Conectado na Nuvem"
                        return@withContext Result.success(parseOrders(body, clientsMap))
                    } else {
                        // Fallback para tabela pedidos sem coluna empresa_id (filtra via JSON em observacoes)
                        val legacyReq = baseRequest("pedidos?select=*&order=created_at.desc&limit=150").get().build()
                        client.newCall(legacyReq).execute().use { lResp ->
                            if (lResp.isSuccessful) {
                                val body = lResp.body?.string() ?: "[]"
                                saveLocalJson(cacheKey("cache_orders"), body)
                                isCloudOnline = true
                                cloudNotice = "100% Conectado na Nuvem"
                                return@withContext Result.success(parseOrders(body, clientsMap))
                            }
                        }
                    }
                }
            } catch (_: Exception) {
                isCloudOnline = false
                cloudNotice = "Modo Local"
            }
            val cached = loadLocalJson(cacheKey("cache_orders"))
            if (!cached.isNullOrBlank()) return@withContext Result.success(parseOrders(cached, clientsMap))
            Result.success(emptyList())
        }

    private fun parseOrders(raw: String, clientsMap: Map<String, Client>): List<Order> {
        val arr = JSONArray(raw)
        val list = mutableListOf<Order>()
        for (i in 0 until arr.length()) {
            val rawObj = arr.getJSONObject(i)
            if (!matchesActiveTenant(rawObj)) continue
            // Desempacota metadados JSON salvos em observacoes (compatibilidade total Web <-> App)
            val o = JSONObject(rawObj.toString())
            val obsRaw = o.optString("observacoes", "").trim()
            if (obsRaw.startsWith("{")) {
                try {
                    val meta = JSONObject(obsRaw)
                    if (meta.has("numero") && o.optString("numero").isBlank()) o.put("numero", meta.optString("numero"))
                    if (meta.has("vendedor") && o.optString("vendedor").isBlank()) o.put("vendedor", meta.optString("vendedor"))
                    if (meta.has("empresa_id")) o.put("empresa_id", meta.optString("empresa_id"))
                    if (meta.has("valor_entrada")) o.put("valor_entrada", meta.optDouble("valor_entrada", 0.0))
                    if (meta.has("valor_recebido")) o.put("valor_recebido", meta.optDouble("valor_recebido", 0.0))
                    if (meta.has("itens") && o.optJSONArray("itens") == null) o.put("itens", meta.optJSONArray("itens"))
                    if (meta.has("historico") && o.optJSONArray("historico") == null) o.put("historico", meta.optJSONArray("historico"))
                    if (meta.has("anexos_repo") && o.optJSONArray("anexos_repo") == null) o.put("anexos_repo", meta.optJSONArray("anexos_repo"))
                    else if (meta.has("repositorio_arquivos") && o.optJSONArray("anexos_repo") == null) o.put("anexos_repo", meta.optJSONArray("repositorio_arquivos"))
                    if (meta.has("obs")) o.put("observacoes", meta.optString("obs", ""))
                } catch (_: Exception) {}
            }
            val cid = o.optString("cliente_id", "")
            val cliObj = clientsMap[cid]
            val cName = cliObj?.nome ?: o.optString("cliente_nome", "").ifBlank { "Cliente Balcão" }
            val cPhone = cliObj?.telefoneWhatsapp ?: o.optString("cliente_telefone", "")

            val itensList = mutableListOf<OrderItem>()
            val itensArr = o.optJSONArray("itens")
            if (itensArr != null) {
                for (j in 0 until itensArr.length()) {
                    val it = itensArr.optJSONObject(j) ?: continue
                    itensList.add(
                        OrderItem(
                            descricao = it.optString("descricao", it.optString("descricao_item", "Item")),
                            tipoCalculo = it.optString("tipo_calculo", "m2"),
                            larguraX = it.optDouble("largura_x", 1.0),
                            comprimentoY = it.optDouble("comprimento_y", 1.0),
                            areaM2 = it.optDouble("area_m2", 1.0),
                            quantidade = it.optDouble("quantidade", 1.0),
                            precoUnitario = it.optDouble("preco_unitario", 0.0),
                            valorTotal = it.optDouble("valor_total", 0.0)
                        )
                    )
                }
            }

            val anexosList = mutableListOf<OrderAttachment>()
            val anexosArr = o.optJSONArray("anexos_repo")
            if (anexosArr != null) {
                for (j in 0 until anexosArr.length()) {
                    val a = anexosArr.optJSONObject(j) ?: continue
                    anexosList.add(
                        OrderAttachment(
                            id = a.optString("id", UUID.randomUUID().toString()),
                            tipo = a.optString("tipo", "foto"),
                            titulo = a.optString("titulo", "Anexo"),
                            dataOrUrl = a.optString("dataOrUrl", ""),
                            autor = a.optString("autor", ""),
                            createdAt = a.optString("createdAt", "")
                        )
                    )
                }
            }
            val fotoArte = o.optString("foto_arte_url", "")
            if (anexosList.isEmpty() && fotoArte.isNotBlank()) {
                anexosList.add(
                    OrderAttachment(
                        id = "arte-${o.optString("id")}",
                        tipo = if (fotoArte.startsWith("http")) "drive" else "foto",
                        titulo = if (fotoArte.startsWith("http")) "Link Layout / Drive" else "Layout Anexado",
                        dataOrUrl = fotoArte,
                        autor = o.optString("vendedor", ""),
                        createdAt = o.optString("created_at", "")
                    )
                )
            }

            val histList = mutableListOf<OrderChatEvent>()
            val histArr = o.optJSONArray("historico")
            if (histArr != null) {
                for (j in 0 until histArr.length()) {
                    val h = histArr.optJSONObject(j) ?: continue
                    histList.add(
                        OrderChatEvent(
                            id = h.optString("id", "$i-$j"),
                            tipo = h.optString("tipo", "fase"),
                            autor = h.optString("autor", h.optString("usuario", "Sistema")),
                            perfil = h.optString("perfil", ""),
                            mensagem = h.optString("mensagem", h.optString("acao", "")),
                            dataHora = h.optString("dataHora", h.optString("data", ""))
                        )
                    )
                }
            }

            list.add(
                Order(
                    id = o.optString("id"),
                    numero = o.optString("numero", "").ifBlank {
                        o.optInt("codigo_sequencial", 0).takeIf { it > 0 }?.toString() ?: "---"
                    },
                    clienteId = cid,
                    clienteNome = cName,
                    clienteTelefone = cPhone,
                    tipoOperacao = o.optString("tipo_operacao", o.optString("tipo", "venda")),
                    statusFase = o.optString("status_fase", "orcamento"),
                    valorTotal = o.optDouble("valor_total", 0.0),
                    desconto = o.optDouble("desconto", 0.0),
                    valorFinal = o.optDouble("valor_final", o.optDouble("valor_total", 0.0)),
                    valorEntrada = o.optDouble("valor_entrada", 0.0),
                    valorRecebido = o.optDouble("valor_recebido", o.optDouble("valor_entrada", 0.0)),
                    formaPagamento = o.optString("forma_pagamento", "Pix"),
                    statusPagamento = o.optString("status_pagamento", "pendente"),
                    previsaoEntrega = o.optString("previsao_entrega", ""),
                    observacoes = o.optString("observacoes", ""),
                    vendedor = o.optString("vendedor", ""),
                    empresaId = o.optString("empresa_id", "001"),
                    createdAt = o.optString("created_at", ""),
                    itens = itensList,
                    anexos = anexosList,
                    historico = histList,
                    pinAutorizacao = o.optString("pin_autorizacao", "4829"),
                    ultimoReciboCodigo = o.optString("ultimo_recibo_codigo", "")
                )
            )
        }
        return list
    }

    private fun orderToJson(order: Order, includeLocalFields: Boolean): JSONObject {
        val itensJson = JSONArray()
        order.itens.forEachIndexed { idx, it ->
            itensJson.put(
                JSONObject().apply {
                    put("item_id", "${order.numero}${String.format("%02d", idx + 1)}")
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

        val histJson = JSONArray()
        order.historico.forEach { ev ->
            histJson.put(
                JSONObject().apply {
                    put("id", ev.id)
                    put("tipo", ev.tipo)
                    put("autor", ev.autor)
                    put("perfil", ev.perfil)
                    put("mensagem", ev.mensagem)
                    put("dataHora", ev.dataHora)
                }
            )
        }

        val anexosJson = JSONArray()
        order.anexos.forEach { a ->
            anexosJson.put(
                JSONObject().apply {
                    put("id", a.id)
                    put("tipo", a.tipo)
                    put("titulo", a.titulo)
                    put("dataOrUrl", a.dataOrUrl)
                    put("autor", a.autor)
                    put("createdAt", a.createdAt)
                }
            )
        }

        return JSONObject().apply {
            put("id", order.id)
            put("numero", order.numero)
            if (order.clienteId.isNotBlank() && !order.clienteId.startsWith("c-")) {
                put("cliente_id", order.clienteId)
            }
            put("tipo", order.tipoOperacao)
            put("tipo_operacao", order.tipoOperacao)
            put("status_fase", order.statusFase)
            put("valor_total", order.valorTotal)
            put("desconto", order.desconto)
            put("valor_final", order.valorFinal)
            put("valor_entrada", order.valorEntrada)
            put("valor_recebido", order.valorRecebido)
            put("forma_pagamento", order.formaPagamento)
            put("status_pagamento", order.statusPagamento)
            if (order.previsaoEntrega.isNotBlank()) put("previsao_entrega", order.previsaoEntrega)
            put("observacoes", order.observacoes)
            put("vendedor", order.vendedor)
            put("empresa_id", order.empresaId.ifBlank { activeEmpresaId })
            if (activeEmpresaCnpj.isNotBlank()) put("empresa_cnpj", activeEmpresaCnpj)
            put("itens", itensJson)
            put("historico", histJson)
            val primaryArt = order.anexos.firstOrNull()?.dataOrUrl.orEmpty()
            if (primaryArt.isNotBlank()) {
                put("foto_arte_url", primaryArt)
            }
            put("updated_at", nowIso())
            if (includeLocalFields) {
                put("cliente_nome", order.clienteNome)
                put("cliente_telefone", order.clienteTelefone)
                put("created_at", order.createdAt)
                put("anexos_repo", anexosJson)
                put("pin_autorizacao", order.pinAutorizacao)
                put("ultimo_recibo_codigo", order.ultimoReciboCodigo)
            }
        }
    }

    private fun orderToLegacyCloudJson(order: Order): JSONObject {
        val full = orderToJson(order, includeLocalFields = true)
        val meta = JSONObject().apply {
            put("numero", order.numero)
            put("empresa_id", order.empresaId.ifBlank { activeEmpresaId })
            if (activeEmpresaCnpj.isNotBlank()) put("empresa_cnpj", activeEmpresaCnpj)
            put("vendedor", order.vendedor)
            put("tipo_operacao", order.tipoOperacao)
            put("valor_entrada", order.valorEntrada)
            put("valor_recebido", order.valorRecebido)
            put("itens", full.optJSONArray("itens") ?: JSONArray())
            put("historico", full.optJSONArray("historico") ?: JSONArray())
            put("anexos_repo", full.optJSONArray("anexos_repo") ?: JSONArray())
            put("repositorio_arquivos", full.optJSONArray("anexos_repo") ?: JSONArray())
            put("obs", order.observacoes)
        }
        return JSONObject().apply {
            put("id", order.id)
            if (order.clienteId.isNotBlank() && !order.clienteId.startsWith("c-")) {
                put("cliente_id", order.clienteId)
            }
            put("tipo", order.tipoOperacao)
            put("status_fase", order.statusFase)
            put("valor_total", order.valorTotal)
            put("desconto", order.desconto)
            put("valor_final", order.valorFinal)
            put("forma_pagamento", order.formaPagamento)
            put("status_pagamento", order.statusPagamento)
            if (order.previsaoEntrega.isNotBlank()) put("previsao_entrega", order.previsaoEntrega)
            put("observacoes", meta.toString())
            val primaryArt = order.anexos.firstOrNull()?.dataOrUrl.orEmpty()
            if (primaryArt.isNotBlank()) put("foto_arte_url", primaryArt)
            put("created_at", order.createdAt.ifBlank { nowIso() })
            put("updated_at", nowIso())
        }
    }

    private fun pushOrderToCloud(order: Order) {
        try {
            val req = baseRequest("pedidos?on_conflict=id")
                .addHeader("Prefer", "resolution=merge-duplicates,return=representation")
                .post(orderToJson(order, includeLocalFields = false).toString().toRequestBody(jsonMediaType))
                .build()
            val ok = client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    isCloudOnline = true
                    cloudNotice = "100% Conectado na Nuvem"
                    true
                } else false
            }
            if (!ok) {
                val fallbackReq = baseRequest("pedidos?on_conflict=id")
                    .addHeader("Prefer", "resolution=merge-duplicates,return=representation")
                    .post(orderToLegacyCloudJson(order).toString().toRequestBody(jsonMediaType))
                    .build()
                client.newCall(fallbackReq).execute().use { r ->
                    if (r.isSuccessful) {
                        isCloudOnline = true
                        cloudNotice = "100% Conectado na Nuvem"
                    }
                }
            }
        } catch (_: Exception) {}
    }

    private fun upsertLocalOrder(order: Order) {
        val existing = try {
            JSONArray(loadLocalJson(cacheKey("cache_orders")) ?: "[]")
        } catch (_: Exception) {
            JSONArray()
        }
        val updated = JSONArray()
        updated.put(orderToJson(order, includeLocalFields = true))
        for (i in 0 until existing.length()) {
            val o = existing.optJSONObject(i) ?: continue
            if (o.optString("id") != order.id) {
                updated.put(o)
            }
        }
        saveLocalJson(cacheKey("cache_orders"), updated.toString())
    }

    suspend fun createOrder(
        user: GrafsisUser,
        clientObj: Client?,
        tipoOperacao: String,
        statusFase: String,
        items: List<OrderItem>,
        anexos: List<OrderAttachment>,
        discount: Double,
        valorEntrada: Double,
        previsaoEntrega: String,
        observacoes: String
    ): Result<Order> = withContext(Dispatchers.IO) {
        val id = UUID.randomUUID().toString()
        val num = SimpleDateFormat("yyMMddHHmm", Locale.US).format(Date()).takeLast(6)
        val subtotal = items.sumOf { it.valorTotal }
        val valorFinal = (subtotal - discount).coerceAtLeast(0.0)
        val pin = Random.nextInt(1000, 9999).toString()
        val initialEvent = OrderChatEvent(
            id = UUID.randomUUID().toString(),
            tipo = "fase",
            autor = user.operador.ifBlank { user.nome },
            perfil = user.role,
            mensagem = "Pedido #$num criado via App Mobile (${GrafsisPhases.byId(statusFase).label}).",
            dataHora = nowBr()
        )

        val order = Order(
            id = id,
            numero = num,
            clienteId = clientObj?.id ?: "",
            clienteNome = clientObj?.nome ?: "Cliente Balcão",
            clienteTelefone = clientObj?.telefoneWhatsapp ?: "",
            tipoOperacao = tipoOperacao,
            statusFase = statusFase,
            valorTotal = subtotal,
            desconto = discount,
            valorFinal = valorFinal,
            valorEntrada = valorEntrada,
            valorRecebido = valorEntrada,
            statusPagamento = if (valorEntrada >= valorFinal && valorFinal > 0) "pago" else "pendente",
            previsaoEntrega = previsaoEntrega,
            observacoes = observacoes,
            vendedor = user.operador.ifBlank { user.nome },
            empresaId = user.empresaId.ifBlank { "001" },
            createdAt = nowIso(),
            itens = items,
            anexos = anexos,
            historico = listOf(initialEvent),
            pinAutorizacao = pin
        )

        pushOrderToCloud(order)

        upsertLocalOrder(order)

        if (valorFinal > 0) {
            createFinanceEntry(
                tipo = "receber",
                descricao = "Pedido #${order.numero} - ${order.clienteNome}",
                valor = valorFinal,
                dataVencimento = previsaoEntrega.ifBlank { todayIso() },
                status = if (valorEntrada >= valorFinal) "pago" else "pendente",
                formaPagamento = order.formaPagamento,
                pedidoId = order.id
            )
        }

        Result.success(order)
    }

    suspend fun saveUpdatedOrder(order: Order): Result<Order> = withContext(Dispatchers.IO) {
        pushOrderToCloud(order)
        upsertLocalOrder(order)
        Result.success(order)
    }

    suspend fun updateOrderPhase(order: Order, newPhaseId: String, user: GrafsisUser): Result<Order> {
        val oldLabel = GrafsisPhases.byId(order.statusFase).label
        val newLabel = GrafsisPhases.byId(newPhaseId).label
        val ev = OrderChatEvent(
            id = UUID.randomUUID().toString(),
            tipo = "fase",
            autor = user.operador.ifBlank { user.nome },
            perfil = user.role,
            mensagem = "Movido de $oldLabel → $newLabel",
            dataHora = nowBr()
        )
        val updated = order.copy(
            statusFase = newPhaseId,
            historico = order.historico + ev
        )
        return saveUpdatedOrder(updated)
    }

    suspend fun addChatMessage(order: Order, user: GrafsisUser, message: String): Result<Order> {
        val ev = OrderChatEvent(
            id = UUID.randomUUID().toString(),
            tipo = "chat",
            autor = user.operador.ifBlank { user.nome },
            perfil = user.role,
            mensagem = message.trim(),
            dataHora = nowBr()
        )
        return saveUpdatedOrder(order.copy(historico = order.historico + ev))
    }

    suspend fun registerPayment(
        order: Order,
        amountReceivedNow: Double,
        formaPagamento: String,
        user: GrafsisUser
    ): Result<Pair<Order, String>> {
        val novoRecebido = (order.valorRecebido + amountReceivedNow).coerceAtMost(order.valorFinal)
        val statusPg = if (novoRecebido >= order.valorFinal - 0.01 && order.valorFinal > 0) "pago" else "pendente"
        val reciboCod = "REC-${order.numero}-${Random.nextInt(1000, 9999)}"
        val ev = OrderChatEvent(
            id = UUID.randomUUID().toString(),
            tipo = "pagamento",
            autor = user.operador.ifBlank { user.nome },
            perfil = user.role,
            mensagem = "Recebido ${amountReceivedNow.toBrl()} via $formaPagamento • Recibo $reciboCod",
            dataHora = nowBr()
        )
        val updated = order.copy(
            valorRecebido = novoRecebido,
            formaPagamento = formaPagamento,
            statusPagamento = statusPg,
            ultimoReciboCodigo = reciboCod,
            historico = order.historico + ev
        )
        saveUpdatedOrder(updated)
        createFinanceEntry(
            tipo = "receber",
            descricao = "Recebimento Pedido #${order.numero} (${formaPagamento}) - ${order.clienteNome}",
            valor = amountReceivedNow,
            dataVencimento = todayIso(),
            status = "pago",
            formaPagamento = formaPagamento,
            pedidoId = order.id
        )
        return Result.success(updated to reciboCod)
    }

    // ==================== FINANCEIRO (ISOLADO POR CNPJ / EMPRESA) ====================
    suspend fun fetchFinance(): Result<List<FinanceEntry>> = withContext(Dispatchers.IO) {
        val empId = activeEmpresaId
        try {
            val req = baseRequest("financeiro_lancamentos?empresa_id=eq.$empId&select=*&order=data_vencimento.desc&limit=150").get().build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val body = resp.body?.string() ?: "[]"
                    saveLocalJson(cacheKey("cache_finance"), body)
                    return@withContext Result.success(parseFinance(body))
                } else {
                    val legacyReq = baseRequest("financeiro_lancamentos?select=*&order=data_vencimento.desc&limit=150").get().build()
                    client.newCall(legacyReq).execute().use { lResp ->
                        if (lResp.isSuccessful) {
                            val body = lResp.body?.string() ?: "[]"
                            saveLocalJson(cacheKey("cache_finance"), body)
                            return@withContext Result.success(parseFinance(body))
                        }
                    }
                }
            }
        } catch (_: Exception) {}
        val cached = loadLocalJson(cacheKey("cache_finance"))
        if (!cached.isNullOrBlank()) return@withContext Result.success(parseFinance(cached))
        Result.success(emptyList())
    }

    private fun parseFinance(raw: String): List<FinanceEntry> {
        val arr = JSONArray(raw)
        val list = mutableListOf<FinanceEntry>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            if (!matchesActiveTenant(o)) continue
            var paidVal = o.optDouble("valor_pago", Double.NaN)
            if (paidVal.isNaN()) {
                val obsRaw = o.optString("observacoes", "").trim()
                if (obsRaw.startsWith("{")) {
                    try {
                        val meta = JSONObject(obsRaw)
                        if (meta.has("valor_pago")) paidVal = meta.optDouble("valor_pago", 0.0)
                    } catch (_: Exception) {}
                }
            }
            if (paidVal.isNaN()) {
                paidVal = if (o.optString("status") == "pago") o.optDouble("valor", 0.0) else 0.0
            }
            list.add(
                FinanceEntry(
                    id = o.optString("id"),
                    tipo = o.optString("tipo", "receber"),
                    descricao = o.optString("descricao", "Lançamento"),
                    valor = o.optDouble("valor", 0.0),
                    valorPago = paidVal,
                    dataVencimento = o.optString("data_vencimento", ""),
                    status = o.optString("status", "pendente"),
                    formaPagamento = o.optString("forma_pagamento", ""),
                    pedidoId = o.optString("pedido_id", "")
                )
            )
        }
        return list
    }

    suspend fun createFinanceEntry(
        tipo: String,
        descricao: String,
        valor: Double,
        dataVencimento: String,
        status: String = "pendente",
        formaPagamento: String = "",
        pedidoId: String = ""
    ): Result<FinanceEntry> = withContext(Dispatchers.IO) {
        val id = UUID.randomUUID().toString()
        val entry = FinanceEntry(
            id = id,
            tipo = tipo,
            descricao = descricao,
            valor = valor,
            dataVencimento = dataVencimento,
            status = status,
            formaPagamento = formaPagamento,
            pedidoId = pedidoId
        )
        val finObs = JSONObject().apply {
            put("empresa_id", activeEmpresaId)
            if (activeEmpresaCnpj.isNotBlank()) put("empresa_cnpj", activeEmpresaCnpj)
            put("valor_pago", if (status == "pago") valor else 0.0)
            put("obs", "")
        }.toString()
        val payload = JSONObject().apply {
            put("id", id)
            put("empresa_id", activeEmpresaId)
            if (activeEmpresaCnpj.isNotBlank()) put("empresa_cnpj", activeEmpresaCnpj)
            put("tipo", tipo)
            put("descricao", descricao)
            put("valor", valor)
            put("data_vencimento", dataVencimento)
            put("status", status)
            if (formaPagamento.isNotBlank()) put("forma_pagamento", formaPagamento)
            if (pedidoId.isNotBlank()) put("pedido_id", pedidoId)
            put("observacoes", finObs)
        }
        try {
            val req = baseRequest("financeiro_lancamentos?on_conflict=id")
                .addHeader("Prefer", "resolution=merge-duplicates,return=representation")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            val ok = client.newCall(req).execute().use { it.isSuccessful }
            if (!ok) {
                val legacyPayload = JSONObject().apply {
                    put("id", id)
                    put("tipo", tipo)
                    put("descricao", descricao)
                    put("valor", valor)
                    put("data_vencimento", dataVencimento)
                    put("status", status)
                    if (formaPagamento.isNotBlank()) put("forma_pagamento", formaPagamento)
                    if (pedidoId.isNotBlank()) put("pedido_id", pedidoId)
                    put("observacoes", finObs)
                }
                val fallbackReq = baseRequest("financeiro_lancamentos?on_conflict=id")
                    .addHeader("Prefer", "resolution=merge-duplicates,return=representation")
                    .post(legacyPayload.toString().toRequestBody(jsonMediaType))
                    .build()
                client.newCall(fallbackReq).execute().close()
            }
        } catch (_: Exception) {}

        val existing = try { JSONArray(loadLocalJson(cacheKey("cache_finance")) ?: "[]") } catch (_: Exception) { JSONArray() }
        val updated = JSONArray().apply { put(payload) }
        for (i in 0 until existing.length()) updated.put(existing.get(i))
        saveLocalJson(cacheKey("cache_finance"), updated.toString())

        Result.success(entry)
    }

    suspend fun markFinancePaid(entryId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val payload = JSONObject().apply {
                put("status", "pago")
                put("data_pagamento", todayIso())
            }
            val req = baseRequest("financeiro_lancamentos?id=eq.$entryId")
                .patch(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().close()
        } catch (_: Exception) {}

        val existing = try { JSONArray(loadLocalJson(cacheKey("cache_finance")) ?: "[]") } catch (_: Exception) { JSONArray() }
        for (i in 0 until existing.length()) {
            val o = existing.optJSONObject(i) ?: continue
            if (o.optString("id") == entryId) {
                o.put("status", "pago")
                break
            }
        }
        saveLocalJson(cacheKey("cache_finance"), existing.toString())
        Result.success(Unit)
    }

    suspend fun registerPartialFinancePayment(entryId: String, amountNow: Double): Result<Unit> =
        withContext(Dispatchers.IO) {
            val existing = try { JSONArray(loadLocalJson(cacheKey("cache_finance")) ?: "[]") } catch (_: Exception) { JSONArray() }
            var newStatus = "parcial"
            var newPaid = amountNow
            for (i in 0 until existing.length()) {
                val o = existing.optJSONObject(i) ?: continue
                if (o.optString("id") == entryId) {
                    val total = o.optDouble("valor", 0.0)
                    val prevPaid = o.optDouble("valor_pago", 0.0)
                    newPaid = (prevPaid + amountNow).coerceAtMost(total)
                    newStatus = if (newPaid >= total - 0.01) "pago" else "parcial"
                    o.put("valor_pago", newPaid)
                    o.put("status", newStatus)
                    break
                }
            }
            try {
                val payload = JSONObject().apply {
                    put("status", newStatus)
                    if (newStatus == "pago") put("data_pagamento", todayIso())
                }
                val req = baseRequest("financeiro_lancamentos?id=eq.$entryId")
                    .patch(payload.toString().toRequestBody(jsonMediaType))
                    .build()
                client.newCall(req).execute().close()
            } catch (_: Exception) {}
            saveLocalJson(cacheKey("cache_finance"), existing.toString())
            Result.success(Unit)
        }
}
