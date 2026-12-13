package br.com.grafsis.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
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
    var cpfOrLogin by remember { mutableStateOf(initialCpf) }
    var password by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var showServerDialog by remember { mutableStateOf(false) }
    var serverUrl by remember { mutableStateOf(SupabaseRepository.currentUrl) }
    var serverKey by remember { mutableStateOf(SupabaseRepository.currentKey) }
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
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(id = R.drawable.grafsis_logo),
                    contentDescription = "Logo GRAFSIS",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(width = 180.dp, height = 110.dp)
                        .clip(RoundedCornerShape(18.dp))
                )

                Spacer(Modifier.height(8.dp))
                Text(
                    text = "App Mobile Nativo • v1.007",
                    color = Color(0xFF64748B),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(20.dp))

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

                if (errorMsg != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = errorMsg!!,
                        color = Color(0xFFDC2626),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(Modifier.height(20.dp))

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
                            text = "ENTRAR NO GRAFSIS",
                            fontWeight = FontWeight.Black,
                            fontSize = 14.sp
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                TextButton(onClick = { showServerDialog = true }) {
                    Text(
                        text = "⚙️ Configurar Servidor Supabase",
                        color = GrafsisBlue,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    text = "Sincronizado 100% Online • grafsis.com.br",
                    color = Color(0xFF94A3B8),
                    fontSize = 11.sp
                )
            }
        }
    }

    if (showServerDialog) {
        AlertDialog(
            onDismissRequest = { showServerDialog = false },
            title = { Text("Servidor Supabase", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = serverUrl,
                        onValueChange = { serverUrl = it },
                        label = { Text("Project URL") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = serverKey,
                        onValueChange = { serverKey = it },
                        label = { Text("Anon Key") },
                        maxLines = 3
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    SupabaseRepository.updateServerConfig(serverUrl, serverKey)
                    showServerDialog = false
                }) { Text("Salvar") }
            },
            dismissButton = {
                TextButton(onClick = { showServerDialog = false }) { Text("Cancelar") }
            }
        )
    }
}
