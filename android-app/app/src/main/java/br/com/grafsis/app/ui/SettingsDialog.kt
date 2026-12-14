package br.com.grafsis.app.ui

import android.content.Intent
import android.net.Uri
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.grafsis.app.data.GrafsisUser
import br.com.grafsis.app.data.SupabaseRepository
import kotlinx.coroutines.launch

@Composable
fun SettingsModal(
    user: GrafsisUser,
    keepConnected: Boolean,
    biometricAvailable: Boolean,
    onToggleKeepConnected: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var currentPass by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }
    var confirmPass by remember { mutableStateOf("") }
    var passMsg by remember { mutableStateOf<String?>(null) }
    var passError by remember { mutableStateOf(false) }
    var savingPass by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Settings, contentDescription = null, tint = GrafsisBlue)
                Text("Configurações do App", fontWeight = FontWeight.Black, color = GrafsisNavy, fontSize = 17.sp)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. Informações da Conta e do App
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("PERFIL & INFORMAÇÕES DO APP", fontSize = 10.sp, fontWeight = FontWeight.Black, color = GrafsisBlue)
                        Text("Operador: ${user.nome}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = GrafsisNavy)
                        Text("Perfil: ${user.role} • CPF: ${user.cpf}", fontSize = 11.sp, color = Color(0xFF475569))
                        Text("Versão do App: GRAFSIS v1.011", fontSize = 11.sp, color = Color(0xFF475569))
                        Text(
                            "Conexão: ${if (SupabaseRepository.isCloudOnline) "100% Online (Nuvem Supabase)" else "Modo Local (Sincronização automática)"}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (SupabaseRepository.isCloudOnline) GrafsisEmerald else GrafsisAmber
                        )
                    }
                }

                // 2. Preferências de Acesso (Manter conectado + Biometria)
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("ACESSO & SEGURANÇA", fontSize = 10.sp, fontWeight = FontWeight.Black, color = GrafsisBlue)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Manter conectado", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = GrafsisNavy)
                                Text("Entra direto sem digitar senha toda vez", fontSize = 10.sp, color = Color(0xFF64748B))
                            }
                            Switch(checked = keepConnected, onCheckedChange = onToggleKeepConnected)
                        }
                        Text(
                            text = if (biometricAvailable) "✓ Biometria / Digital disponível neste aparelho"
                            else "Biometria não configurada neste aparelho",
                            fontSize = 11.sp,
                            color = if (biometricAvailable) GrafsisEmerald else Color(0xFF64748B),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // 3. Troca de Senha (4 dígitos)
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("TROCAR SENHA (4 DÍGITOS)", fontSize = 10.sp, fontWeight = FontWeight.Black, color = GrafsisBlue)
                        OutlinedTextField(
                            value = currentPass,
                            onValueChange = { if (it.length <= 10) currentPass = it },
                            label = { Text("Senha atual") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = newPass,
                            onValueChange = { if (it.length <= 4) newPass = it },
                            label = { Text("Nova senha (4 dígitos)") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = confirmPass,
                            onValueChange = { if (it.length <= 4) confirmPass = it },
                            label = { Text("Confirmar nova senha") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (passMsg != null) {
                            Text(
                                passMsg!!,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (passError) Color(0xFFDC2626) else GrafsisEmerald
                            )
                        }
                        Button(
                            enabled = !savingPass,
                            onClick = {
                                if (newPass != confirmPass) {
                                    passError = true
                                    passMsg = "A confirmação da nova senha não confere."
                                    return@Button
                                }
                                savingPass = true
                                passMsg = null
                                scope.launch {
                                    val res = SupabaseRepository.changePassword(user, currentPass, newPass)
                                    savingPass = false
                                    res.onSuccess {
                                        passError = false
                                        passMsg = "Senha alterada com sucesso!"
                                        currentPass = ""
                                        newPass = ""
                                        confirmPass = ""
                                    }.onFailure { err ->
                                        passError = true
                                        passMsg = err.message ?: "Não foi possível alterar."
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = GrafsisBlue),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Salvar Nova Senha", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }

                // 4. Links úteis (Manual PDF, Site e Suporte)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("http://grafsis.com.br/docs/Manual_Usuario_GRAFSIS_v1.005.pdf"))
                            )
                        },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("📘 Manual PDF", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/5569999221336")))
                        },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("💬 Suporte", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF15803D), maxLines = 1)
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, colors = ButtonDefaults.buttonColors(containerColor = GrafsisNavy)) {
                Text("Fechar", fontWeight = FontWeight.Bold)
            }
        }
    )
}
