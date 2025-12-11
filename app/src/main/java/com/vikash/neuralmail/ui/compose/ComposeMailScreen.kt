package com.vikash.neuralmail.ui.compose

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import android.provider.OpenableColumns
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.ui.geometry.CornerRadius
import com.vikash.neuralmail.ui.theme.NeuralMailTheme

data class AttachedFile(
    val uri: Uri,
    val name: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComposeMailScreen(
    initialTo: String,
    initialSubject: String,
    initialBody: String,
    onBackClick: () -> Unit,
    onSend: (
        to: String,
        subject: String,
        body: String,
        attachments: List<Uri>,
        onDone: (Boolean) -> Unit
    ) -> Unit
) {
    var to by remember { mutableStateOf(initialTo) }
    var subject by remember { mutableStateOf(initialSubject) }
    var body by remember { mutableStateOf(initialBody) }
    var sending by remember { mutableStateOf(false) }

    val attachments = remember { mutableStateListOf<AttachedFile>() }
    val context = LocalContext.current

    val pickDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val resolver = context.contentResolver
            var name = "attachment"
            val cursor = resolver.query(uri, null, null, null, null)
            cursor?.use {
                val idx = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx != -1 && it.moveToFirst()) {
                    name = it.getString(idx) ?: name
                }
            }
            attachments += AttachedFile(uri, name)
        }
    }

    val canSend = to.isNotBlank() && subject.isNotBlank() && !sending

    Scaffold(
        topBar = {

            TopAppBar(
                title = {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                        Row(modifier = Modifier.background(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(50)).padding(vertical = 13.dp, horizontal = 30.dp)) {
                            Text(
                                text = "Compose",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                    }

                },
                navigationIcon = {
                    Row(modifier = Modifier.background(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(50))) {
                        IconButton(onClick = onBackClick) {
                            Icon(
                                imageVector = Icons.Default.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                    }

                },
                actions = {
                    Row(modifier = Modifier.background(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(50))) {

                    IconButton(
                        onClick = {
                            if (canSend) {
                                sending = true
                                onSend(
                                    to.trim(),
                                    subject.trim(),
                                    body,
                                    attachments.map { it.uri }
                                ) { ok ->
                                    sending = false
                                    if (ok) {
                                        onBackClick()
                                    }
                                }
                            }
                        },
                        enabled = canSend
                    ) {

                        Icon(
                            imageVector = Icons.Default.Send,
                            contentDescription = "Send"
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
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = to,
                            onValueChange = { to = it },
                            label = { Text("To") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(50)
                        )

                        OutlinedTextField(
                            value = subject,
                            onValueChange = { subject = it },
                            label = { Text("Subject") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(50)
                        )

                        OutlinedTextField(
                            value = body,
                            onValueChange = { body = it },
                            label = { Text("Message") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            visualTransformation = VisualTransformation.None,
                            shape = RoundedCornerShape(9)
                        )

                        if (attachments.isNotEmpty()) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(attachments) { file ->
                                    Card(
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                                        )
                                    ) {
                                        Text(
                                            text = file.name,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(
                                                horizontal = 12.dp,
                                                vertical = 6.dp
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = {
                                    pickDocumentLauncher.launch(arrayOf("*/*"))
                                },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AttachFile,
                                    contentDescription = "Attach"
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Attach")
                            }

                            Button(
                                onClick = {
                                    if (canSend) {
                                        sending = true
                                        onSend(
                                            to.trim(),
                                            subject.trim(),
                                            body,
                                            attachments.map { it.uri }
                                        ) { ok ->
                                            sending = false
                                            if (ok) {
                                                onBackClick()
                                            }
                                        }
                                    }
                                },
                                enabled = canSend,
                                shape = RoundedCornerShape(50)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Send,
                                    contentDescription = "Send"
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Send")
                            }
                        }

                        Text(
                            text = "Drafts kept locally until you send.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun ComposePreview() {
    NeuralMailTheme {
        ComposeMailScreen(
            initialTo = "",
            initialSubject = "",
            initialBody = "",
            onBackClick = {},
            onSend = { _, _, _, _, _ -> }
        )
    }
}
