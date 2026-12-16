package br.com.grafsis.app.ui

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.grafsis.app.data.OrderAttachment
import br.com.grafsis.app.data.SupabaseRepository
import java.util.UUID

@Composable
fun RepositoryOperationCard(
    attachments: List<OrderAttachment>,
    authorName: String,
    onAddAttachment: (OrderAttachment) -> Unit,
    onRemoveAttachment: (String) -> Unit,
    title: String = "REPOSITÓRIO DA OPERAÇÃO",
    subtitle: String = "Arquivo, Google Drive, Galeria ou Câmera"
) {
    val context = LocalContext.current
    var showDriveDialog by remember { mutableStateOf(false) }
    var driveTitle by remember { mutableStateOf("Pasta de Arte / Drive") }
    var driveUrl by remember { mutableStateOf("") }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            val b64 = ImageHelper.bitmapToBase64(bitmap)
            onAddAttachment(
                OrderAttachment(
                    id = UUID.randomUUID().toString(),
                    tipo = "foto",
                    titulo = "Foto Câmera ${attachments.size + 1}",
                    dataOrUrl = b64,
                    autor = authorName,
                    createdAt = SupabaseRepository.nowBr()
                )
            )
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val b64 = ImageHelper.uriToBase64(context, uri)
            if (b64 != null) {
                onAddAttachment(
                    OrderAttachment(
                        id = UUID.randomUUID().toString(),
                        tipo = "foto",
                        titulo = "Galeria ${attachments.size + 1}",
                        dataOrUrl = b64,
                        autor = authorName,
                        createdAt = SupabaseRepository.nowBr()
                    )
                )
            }
        }
    }

    val fileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val fileName = run {
                var name = "Arquivo ${attachments.size + 1}"
                try {
                    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                        val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (cursor.moveToFirst() && nameIndex >= 0) {
                            name = cursor.getString(nameIndex) ?: name
                        }
                    }
                } catch (_: Exception) {}
                name
            }
            val mime = context.contentResolver.getType(uri).orEmpty()
            if (mime.startsWith("image/")) {
                val b64 = ImageHelper.uriToBase64(context, uri)
                if (b64 != null) {
                    onAddAttachment(
                        OrderAttachment(
                            id = UUID.randomUUID().toString(),
                            tipo = "foto",
                            titulo = fileName,
                            dataOrUrl = b64,
                            autor = authorName,
                            createdAt = SupabaseRepository.nowBr()
                        )
                    )
                }
            } else {
                onAddAttachment(
                    OrderAttachment(
                        id = UUID.randomUUID().toString(),
                        tipo = "arquivo",
                        titulo = fileName,
                        dataOrUrl = uri.toString(),
                        autor = authorName,
                        createdAt = SupabaseRepository.nowBr()
                    )
                )
            }
        }
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFECFDF5)),
        border = BorderStroke(1.dp, Color(0xFFA7F3D0)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(color = GrafsisEmerald, shape = RoundedCornerShape(10.dp)) {
                        Icon(
                            Icons.Default.Folder,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.padding(8.dp).size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            title,
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp,
                            color = Color(0xFF064E3B)
                        )
                        Text(
                            subtitle,
                            fontSize = 11.sp,
                            color = Color(0xFF047857)
                        )
                    }
                }
                Surface(color = Color(0xFFD1FAE5), shape = RoundedCornerShape(99.dp)) {
                    Text(
                        "${attachments.size} ARQ.",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF065F46),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Linha 1: Câmera + Galeria
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { cameraLauncher.launch(null) },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = GrafsisEmerald),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Câmera", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
                OutlinedButton(
                    onClick = { galleryLauncher.launch("image/*") },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp), tint = GrafsisEmerald)
                    Spacer(Modifier.width(4.dp))
                    Text("Galeria", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF065F46), maxLines = 1)
                }
            }

            // Linha 2: Arquivo + Google Drive
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { fileLauncher.launch("*/*") },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp), tint = GrafsisViolet)
                    Spacer(Modifier.width(4.dp))
                    Text("Arquivo", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = GrafsisViolet, maxLines = 1)
                }
                OutlinedButton(
                    onClick = { showDriveDialog = true },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(16.dp), tint = GrafsisBlue)
                    Spacer(Modifier.width(4.dp))
                    Text("Google Drive", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = GrafsisBlue, maxLines = 1)
                }
            }

            if (attachments.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    attachments.forEach { att ->
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            modifier = Modifier.width(124.dp)
                        ) {
                            Column(modifier = Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (att.tipo == "foto") {
                                    val img = remember(att.dataOrUrl) { ImageHelper.base64ToImageBitmap(att.dataOrUrl) }
                                    if (img != null) {
                                        Image(
                                            bitmap = img,
                                            contentDescription = att.titulo,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(74.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                        )
                                    }
                                } else {
                                    val isDrive = att.tipo == "drive" || att.dataOrUrl.startsWith("http")
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(74.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isDrive) Color(0xFFEFF6FF) else Color(0xFFF5F3FF))
                                            .clickable {
                                                if (att.dataOrUrl.startsWith("http")) {
                                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(att.dataOrUrl)))
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Icon(
                                                if (isDrive) Icons.Default.Link else Icons.Default.AttachFile,
                                                contentDescription = null,
                                                tint = if (isDrive) GrafsisBlue else GrafsisViolet
                                            )
                                            Text(
                                                if (isDrive) "Abrir Drive" else "Arquivo",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isDrive) GrafsisBlue else GrafsisViolet
                                            )
                                        }
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        att.titulo,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = { onRemoveAttachment(att.id) },
                                        modifier = Modifier.size(22.dp)
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Remover", tint = Color(0xFFDC2626), modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDriveDialog) {
        AlertDialog(
            onDismissRequest = { showDriveDialog = false },
            title = { Text("Vincular Link do Google Drive", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = driveTitle,
                        onValueChange = { driveTitle = it },
                        label = { Text("Título / Descrição") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = driveUrl,
                        onValueChange = { driveUrl = it },
                        label = { Text("URL compartilhada (https://...)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val u = driveUrl.trim()
                    if (u.startsWith("http://") || u.startsWith("https://")) {
                        onAddAttachment(
                            OrderAttachment(
                                id = UUID.randomUUID().toString(),
                                tipo = "drive",
                                titulo = driveTitle.ifBlank { "Google Drive" },
                                dataOrUrl = u,
                                autor = authorName,
                                createdAt = SupabaseRepository.nowBr()
                            )
                        )
                        driveUrl = ""
                        showDriveDialog = false
                    }
                }) { Text("Anexar Link") }
            },
            dismissButton = {
                TextButton(onClick = { showDriveDialog = false }) { Text("Cancelar") }
            }
        )
    }
}
