package com.vikash.neuralmail.ui.message

import android.content.Intent
import android.net.Uri
import android.webkit.WebSettings
import android.webkit.WebView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Markunread
import androidx.compose.material.icons.filled.Reply
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import com.vikash.neuralmail.MailAnalysisState
import com.vikash.neuralmail.data.mail.MailAttachmentDisplay
import com.vikash.neuralmail.data.mail.MailDetail
import com.vikash.neuralmail.ui.theme.NeuralMailTheme
import java.io.File
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessageDetailScreen(
    mail: MailDetail,
    analysisState: MailAnalysisState,
    onRetryAnalysis: () -> Unit,
    onBackClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onMarkUnreadClick: () -> Unit,
    onReplyClick: () -> Unit
) {
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = mail.subject.takeIf { it.isNotBlank() } ?: "(No subject)",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    Row(
                        modifier = Modifier.background(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(50)
                        )
                    ) {
                        IconButton(onClick = onBackClick) {
                            Icon(
                                imageVector = Icons.Default.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                    }

                },
                actions = {
                    Row(
                        modifier = Modifier.background(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(50)
                        )
                    ) {
                        IconButton(onClick = onDeleteClick) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete"
                            )
                        }
                        IconButton(onClick = onMarkUnreadClick) {
                            Icon(
                                imageVector = Icons.Default.Markunread,
                                contentDescription = "Mark as unread"
                            )
                        }
                        IconButton(onClick = onReplyClick) {
                            Icon(
                                imageVector = Icons.Default.Reply,
                                contentDescription = "Reply"
                            )
                        }

                    }

                },
                colors = TopAppBarDefaults.topAppBarColors()
            )
        }
    ) { innerPadding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Card(
                    modifier = Modifier.fillMaxSize(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp)
                            .verticalScroll(rememberScrollState())

                    ) {

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .background(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(30)
                                )
                                .padding(horizontal = 10.dp, vertical = 15.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                val initials = mail.from
                                    .split(" ")
                                    .filter { it.isNotBlank() }
                                    .take(2)
                                    .joinToString("") { it.first().uppercaseChar().toString() }

                                Text(
                                    text = initials,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = mail.from,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "To ${mail.to}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Text(
                                text = mail.date,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = mail.subject.takeIf { it.isNotBlank() } ?: "(No subject)",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // 🔎 Spam / status pill
                        AnalysisStatusPill(
                            state = analysisState,
                            onRetry = onRetryAnalysis
                        )

                        // ─────────────────────────────────────────────
                        // HTML / PLAIN TOGGLE
                        // ─────────────────────────────────────────────
                        var showPlain by remember { mutableStateOf(false) }

                        if (mail.isHtml) {
                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(50)
                                    )
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val selectedStyle = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.SemiBold
                                )
                                val normalStyle = MaterialTheme.typography.bodyMedium

                                TextButton(
                                    onClick = { showPlain = false },
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.textButtonColors(
                                        containerColor = if (!showPlain)
                                            MaterialTheme.colorScheme.primaryContainer
                                        else
                                            MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = if (!showPlain)
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        else
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                ) {
                                    Text(
                                        text = "Formatted",
                                        style = if (!showPlain) selectedStyle else normalStyle
                                    )
                                }

                                TextButton(
                                    onClick = { showPlain = true },
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.textButtonColors(
                                        containerColor = if (showPlain)
                                            MaterialTheme.colorScheme.primaryContainer
                                        else
                                            MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = if (showPlain)
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        else
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                ) {
                                    Text(
                                        text = "Plain text",
                                        style = if (showPlain) selectedStyle else normalStyle
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // BODY RENDERING
                        if (mail.isHtml && !showPlain) {
                            AndroidView(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                factory = { ctx ->
                                    WebView(ctx).apply {
                                        settings.javaScriptEnabled = false
                                        settings.cacheMode = WebSettings.LOAD_DEFAULT
                                    }
                                },
                                update = { webView ->
                                    val html = mail.htmlBody ?: mail.body
                                    webView.loadDataWithBaseURL(
                                        null,
                                        html,
                                        "text/html",
                                        "utf-8",
                                        null
                                    )
                                }
                            )
                        } else {
                            val plain = mail.plainBody ?: mail.body
                            Text(
                                text = plain,
                                style = MaterialTheme.typography.bodyMedium,
                                lineHeight = MaterialTheme.typography.bodyMedium.lineHeight
                            )
                        }

                        // ─────────────────────────────────────────────
                        // ATTACHMENTS
                        // ─────────────────────────────────────────────
                        if (mail.attachments.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(16.dp))

                            Text(
                                text = "Attachments",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(mail.attachments) { att ->
                                    AttachmentChip(
                                        attachment = att,
                                        onClick = {
                                            openAttachmentWithApp(context, att)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessageLoadingScreen(
    onBackClick: () -> Unit
) {
    var progress by remember { mutableFloatStateOf(0f) }

    // Fake progress animation: quickly to ~70%, then slowly to ~95%.
    LaunchedEffect(Unit) {
        while (progress < 0.95f) {
            kotlinx.coroutines.delay(80)
            progress += if (progress < 0.7f) 0.04f else 0.01f
            if (progress > 0.95f) progress = 0.95f
        }
    }

    val percent = (progress * 100).roundToInt()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Loading message…",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    Row(
                        modifier = Modifier.background(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(50)
                        )
                    ) {
                        IconButton(onClick = onBackClick) {
                            Icon(
                                imageVector = Icons.Default.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                    }

                },
                colors = TopAppBarDefaults.topAppBarColors()
            )
        }
    ) { innerPadding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Loading mail content…",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )

                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp),
                        )

                        Text(
                            text = "$percent%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "This may take a moment depending on the size of the message.\n" +
                                    "Mails with large attachments can take longer to load.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AttachmentChip(
    attachment: MailAttachmentDisplay,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(50),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        modifier = Modifier
            .height(40.dp)
            .clickable { onClick() },
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = attachment.fileName,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = humanReadableSize(attachment.sizeBytes),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun humanReadableSize(bytes: Long): String {
    if (bytes <= 0) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    val digitGroups = (Math.log10(bytes.toDouble()) / Math.log10(1024.0)).toInt()
    return String.format("%.1f %s", bytes / Math.pow(1024.0, digitGroups.toDouble()), units[digitGroups])
}

private fun openAttachmentWithApp(
    context: android.content.Context,
    attachment: MailAttachmentDisplay
) {
    try {
        val cacheDir = File(context.cacheDir, "attachments")
        if (!cacheDir.exists()) cacheDir.mkdirs()

        val safeName = attachment.fileName.ifBlank { "attachment" }
        val file = File(cacheDir, "${System.currentTimeMillis()}_$safeName")

        file.outputStream().use { os ->
            os.write(attachment.bytes)
        }

        val uri: Uri = FileProvider.getUriForFile(
            context,
            "com.vikash.neuralmail.fileprovider",
            file
        )

        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, attachment.mimeType.ifBlank { "*/*" })
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        context.startActivity(
            Intent.createChooser(intent, "Open with")
        )
    } catch (_: Exception) {
        // Optional: log or show toast
    }
}

@Composable
private fun AnalysisStatusPill(
    state: MailAnalysisState,
    onRetry: () -> Unit
) {
    val (containerColor, textColor, labelText) = when {
        state.loading -> Triple(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            "Processing…"
        )

        state.label != null -> {
            val normalized = state.label.lowercase()
            when {
                "spam" in normalized || "scam" in normalized || "phish" in normalized -> Triple(
                    MaterialTheme.colorScheme.errorContainer,
                    MaterialTheme.colorScheme.onErrorContainer,
                    state.label.replaceFirstChar { it.uppercase() }
                )

                else -> Triple(
                    MaterialTheme.colorScheme.primaryContainer,
                    MaterialTheme.colorScheme.onPrimaryContainer,
                    state.label.replaceFirstChar { it.uppercase() }
                )
            }
        }

        state.error != null -> Triple(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            "Tap to retry"
        )

        else -> Triple(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            "Analyzing…"
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = containerColor,
                shape = RoundedCornerShape(50)
            )
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .let {
                if (state.error != null) {
                    it.clickable { onRetry() }
                } else it
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (state.loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = textColor
            )
        }

        Text(
            text = labelText,
            style = MaterialTheme.typography.bodySmall,
            color = textColor,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun MessageDetailPreview() {
    NeuralMailTheme {
        MessageDetailScreen(
            mail = MailDetail(
                uid = 1L,
                from = "admin@neuralmail.site",
                to = "vikash@neuralmail.site",
                subject = "Neural Mail – Design Update",
                body = "Hey Vikash,\n\nThis is how your message card looks now.",
                date = "23 Nov 2025, 18:45",
                isHtml = false,
                plainBody = null,
                htmlBody = null,
                attachments = listOf(
                    MailAttachmentDisplay(
                        fileName = "report.pdf",
                        mimeType = "application/pdf",
                        sizeBytes = 123456,
                        bytes = ByteArray(0)
                    )
                )
            ),
            analysisState = MailAnalysisState(
                loading = false,
                label = "ham",
                error = null
            ),
            onRetryAnalysis = {},
            onBackClick = {},
            onDeleteClick = {},
            onMarkUnreadClick = {},
            onReplyClick = {}
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun MessageLoadingPreview() {
    NeuralMailTheme {
        MessageLoadingScreen(
            onBackClick = {}
        )
    }
}
