package br.com.grafsis.app.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.grafsis.app.R
import br.com.grafsis.app.data.GrafsisUser
import br.com.grafsis.app.data.SupabaseRepository
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(
    initialCpf: String,
    onLoginSuccess: (GrafsisUser, String) -> Unit
) {
    val context = LocalContext.current
    var cpfOrLogin by remember { mutableStateOf(initialCpf) }
    var password by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    // Modal Esqueci a Senha (Cruzamento CPF + E-mail)
    var showForgotDialog by remember { mutableStateOf(false) }
    var recCpf by remember { mutableStateOf(initialCpf) }
    var recEmail by remember { mutableStateOf("") }
    var recLoading by remember { mutableStateOf(false) }
    var recError by remember { mutableStateOf<String?>(null) }
    var recMatch by remember { mutableStateOf<SupabaseRepository.PasswordRecoveryMatch?>(null) }

    val scope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(GrafsisNavy, Color(0xFF1E3A8A))
                )
            )
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Logo GRAFSIS completa (sem cortar "sua gráfica nas nuvens")
                Image(
                    painter = painterResource(id = R.drawable.grafsis_logo),
                    contentDescription = "Logo GRAFSIS",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth(0.84f)
                        .height(128.dp)
                )

                Spacer(Modifier.height(18.dp))

                OutlinedTextField(
                    value = cpfOrLogin,
                    onValueChange = { cpfOrLogin = it; errorMsg = null },
                    label = { Text("CPF ou Login") },
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(12.dp))

                OutlinedTextField(
                    value = password,
                    onValueChange = { if (it.length <= 10) { password = it; errorMsg = null } },
                    label = { Text("Senha (4 dígitos)") },
                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // Link "Esqueci a senha" alinhado à direita
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    Text(
                        text = "Esqueci a senha",
                        color = GrafsisBlue,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clickable {
                                recCpf = cpfOrLogin
                                recEmail = ""
                                recError = null
                                recMatch = null
                                showForgotDialog = true
                            }
                            .padding(vertical = 4.dp, horizontal = 2.dp)
                    )
                }

                if (errorMsg != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = errorMsg!!,
                        color = Color(0xFFDC2626),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(Modifier.height(12.dp))

                // Botão somente com a palavra "ENTRAR"
                Button(
                    onClick = {
                        if (cpfOrLogin.isBlank() || password.isBlank()) {
                            errorMsg = "Informe CPF/login e senha."
                            return@Button
                        }
                        loading = true
                        errorMsg = null
                        scope.launch {
                            val res = SupabaseRepository.login(cpfOrLogin, password)
                            loading = false
                            res.onSuccess { user ->
                                onLoginSuccess(user, cpfOrLogin)
                            }.onFailure { err ->
                                errorMsg = err.message ?: "Falha no login."
                            }
                        }
                    },
                    enabled = !loading,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = GrafsisBlue),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    if (loading) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(22.dp)
                        )
                    } else {
                        Text(
                            text = "ENTRAR",
                            fontWeight = FontWeight.Black,
                            fontSize = 15.sp,
                            letterSpacing = 1.sp
                        )
                    }
                }

                Spacer(Modifier.height(22.dp))
                HorizontalDivider(color = Color(0xFFE2E8F0))
                Spacer(Modifier.height(12.dp))

                // Rodapé: Suporte WhatsApp (69) 99922-1336 à esquerda + Versão discreta à direita
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .clickable {
                                val url = "https://wa.me/5569999221336?text=" +
                                    Uri.encode("Olá! Preciso de suporte no App GRAFSIS.")
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            }
                            .padding(vertical = 4.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_whatsapp),
                            contentDescription = "WhatsApp Suporte",
                            modifier = Modifier.size(26.dp)
                        )
                        Column {
                            Text(
                                text = "Suporte WhatsApp",
                                color = Color(0xFF065F46),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "(69) 99922-1336",
                                color = Color(0xFF0F172A),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    Text(
                        text = "v1.008",
                        color = Color(0xFF64748B),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    // Diálogo Esqueci a Senha (Cruzamento CPF + E-mail cadastrado)
    if (showForgotDialog) {
        AlertDialog(
            onDismissRequest = { showForgotDialog = false },
            title = { Text("Recuperar Senha", fontWeight = FontWeight.Black, color = GrafsisNavy) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (recMatch == null) {
                        Text(
                            "Informe seu CPF e o e-mail cadastrado no GRAFSIS para validar e enviar sua senha:",
                            fontSize = 12.sp,
                            color = Color(0xFF475569)
                        )
                        OutlinedTextField(
                            value = recCpf,
                            onValueChange = { recCpf = it; recError = null },
                            label = { Text("CPF cadastrado") },
                            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = recEmail,
                            onValueChange = { recEmail = it; recError = null },
                            label = { Text("E-mail cadastrado") },
                            leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (recError != null) {
                            Text(recError!!, color = Color(0xFFDC2626), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        val m = recMatch!!
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFECFDF5)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Cadastro validado!", fontWeight = FontWeight.Black, color = Color(0xFF065F46))
                                Text("Operador: ${m.nome}", fontSize = 12.sp)
                                Text("E-mail: ${m.email}", fontSize = 12.sp)
                                Text(
                                    "Toque em 'Enviar para o E-mail' abaixo para encaminhar sua senha cadastrada para ${m.email}.",
                                    fontSize = 12.sp,
                                    color = Color(0xFF047857)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (recMatch == null) {
                    Button(
                        enabled = !recLoading,
                        onClick = {
                            recLoading = true
                            recError = null
                            scope.launch {
                                val res = SupabaseRepository.recoverPasswordByCpfAndEmail(recCpf, recEmail)
                                recLoading = false
                                res.onSuccess { match ->
                                    recMatch = match
                                }.onFailure { err ->
                                    recError = err.message ?: "Dados não conferem."
                                }
                            }
                        }
                    ) {
                        if (recLoading) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        else Text("Validar e Solicitar", fontWeight = FontWeight.Bold)
                    }
                } else {
                    val m = recMatch!!
                    Button(
                        colors = ButtonDefaults.buttonColors(containerColor = GrafsisEmerald),
                        onClick = {
                            val subject = Uri.encode("GRAFSIS - Recuperação de Senha")
                            val body = Uri.encode(
                                "Olá ${m.nome},\n\n" +
                                    "Conforme solicitado no App GRAFSIS após validação de CPF + E-mail:\n" +
                                    "Sua senha cadastrada é: ${m.senha}\n\n" +
                                    "Equipe GRAFSIS (grafsis.com.br)"
                            )
                            val mailIntent = Intent(
                                Intent.ACTION_SENDTO,
                                Uri.parse("mailto:${m.email}?subject=$subject&body=$body")
                            )
                            try {
                                context.startActivity(mailIntent)
                            } catch (_: Exception) {
                                val fallback = Intent(Intent.ACTION_SEND).apply {
                                    type = "message/rfc822"
                                    putExtra(Intent.EXTRA_EMAIL, arrayOf(m.email))
                                    putExtra(Intent.EXTRA_SUBJECT, "GRAFSIS - Recuperação de Senha")
                                    putExtra(Intent.EXTRA_TEXT, "Olá ${m.nome},\n\nSua senha cadastrada no GRAFSIS é: ${m.senha}")
                                }
                                context.startActivity(Intent.createChooser(fallback, "Enviar senha por E-mail"))
                            }
                            showForgotDialog = false
                        }
                    ) {
                        Text("Enviar para o E-mail", fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showForgotDialog = false }) { Text("Fechar") }
            }
        )
    }
}
