package br.com.grafsis.app.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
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
    initialKeepConnected: Boolean,
    canUseBiometric: Boolean,
    onBiometricClick: () -> Unit,
    onLoginSuccess: (GrafsisUser, String, Boolean) -> Unit
) {
    val context = LocalContext.current
    var cpfOrLogin by remember { mutableStateOf(initialCpf) }
    var password by remember { mutableStateOf("") }
    var keepConnected by remember { mutableStateOf(initialKeepConnected) }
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
                    colors = listOf(Color(0xFF0A1D37), Color(0xFF163566))
                )
            )
            .padding(horizontal = 22.dp, vertical = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Logo GRAFSIS PNG oficial (Imagem 3) grande e inteira na tela inicial
                    Image(
                        painter = painterResource(id = R.drawable.grafsis_logo_login),
                        contentDescription = "Logo GRAFSIS",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth(0.92f)
                            .height(176.dp)
                    )

                    Spacer(Modifier.height(14.dp))

                    OutlinedTextField(
                        value = cpfOrLogin,
                        onValueChange = { cpfOrLogin = it; errorMsg = null },
                        label = { Text("CPF ou Login") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = GrafsisNavy) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(10.dp))

                    OutlinedTextField(
                        value = password,
                        onValueChange = { if (it.length <= 10) { password = it; errorMsg = null } },
                        label = { Text("Senha (4 dígitos)") },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = GrafsisNavy) },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(6.dp))

                    // Switch "manter conectado" à esquerda + Botão "Esqueci a senha" inteiro à direita
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { keepConnected = !keepConnected }
                        ) {
                            Switch(
                                checked = keepConnected,
                                onCheckedChange = { keepConnected = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = Color(0xFF16A34A),
                                    uncheckedThumbColor = Color.White,
                                    uncheckedTrackColor = Color(0xFFCBD5E1)
                                ),
                                modifier = Modifier.scale(0.72f)
                            )
                            Text(
                                text = "manter conectado",
                                color = Color(0xFF334155),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1
                            )
                        }

                        Button(
                            onClick = {
                                recCpf = cpfOrLogin
                                recEmail = ""
                                recError = null
                                recMatch = null
                                showForgotDialog = true
                            },
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF0284C7),
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.defaultMinSize(minWidth = 1.dp, minHeight = 32.dp)
                        ) {
                            Text(
                                text = "Esqueci a senha",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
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

                    // Botão ENTRAR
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
                                    onLoginSuccess(user, cpfOrLogin, keepConnected)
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

                    // Botão de acesso rápido por Digital / Biometria do aparelho
                    if (canUseBiometric) {
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onBiometricClick,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Icon(
                                Icons.Default.Fingerprint,
                                contentDescription = null,
                                tint = GrafsisBlue,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Entrar com a Digital",
                                color = GrafsisNavy,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }

                    Spacer(Modifier.height(18.dp))
                    HorizontalDivider(color = Color(0xFFE2E8F0))
                    Spacer(Modifier.height(12.dp))

                    // Rodapé interno: www.grafsis.com.br (esquerda) + ícone WhatsApp + "suporte" sem número (direita)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "www.grafsis.com.br",
                            color = GrafsisBlue,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("http://www.grafsis.com.br/")))
                                }
                                .padding(vertical = 4.dp)
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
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
                                contentDescription = "Suporte WhatsApp",
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "suporte",
                                color = Color(0xFF15803D),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Versão discreta abaixo do card (no fundo escuro, alinhada à direita como na imagem)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, end = 6.dp),
                horizontalArrangement = Arrangement.End
            ) {
                Text(
                    text = "versão 1.016",
                    color = Color(0xFFCBD5E1),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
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
                                    "Equipe GRAFSIS (www.grafsis.com.br)"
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
