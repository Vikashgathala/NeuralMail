package com.vikash.neuralmail.ui.inbox

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.vikash.neuralmail.data.mail.MailSummary
import com.vikash.neuralmail.ui.theme.NeuralMailTheme

@OptIn(ExperimentalMaterial3Api::class, ExperimentalAnimationApi::class)
@Composable
fun InboxScreen(
    username: String,
    mails: List<MailSummary>,
    loading: Boolean,
    onRefresh: () -> Unit,
    onMailClick: (MailSummary) -> Unit,
    onComposeClick: () -> Unit,
    onLogout: () -> Unit,
    onDeleteAll: () -> Unit,
    onShowInbox: () -> Unit,
    onShowSent: () -> Unit
) {
    var selectedFilter by remember { mutableStateOf("all") }
    var menuOpen by remember { mutableStateOf(false) }


    val displayedMails = remember(mails, selectedFilter) {
        when (selectedFilter) {
            "focused" -> mails.filter { it.unread }
            "updates" -> mails.filter {
                it.subject.contains("update", ignoreCase = true) ||
                        it.from.contains("no-reply", ignoreCase = true)
            }
            else -> mails
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.Start) {
                        Text(
                            text = "Neural Mail",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (username.isNotBlank()) {
                            Text(
                                text = "$username@neuralmail.site",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                            )
                        }
                    }
                },
                navigationIcon = {

                },
                actions = {
                    Row(
                        modifier = Modifier.background(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(50)
                        )
                    ) {
                        IconButton(onClick = onRefresh) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refresh"
                            )
                        }
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Menu"
                            )
                        }
                    }

                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors()
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onComposeClick,
                shape = CircleShape
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Compose"
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            PullToRefreshBox(
                isRefreshing = loading,
                onRefresh = onRefresh,
                modifier = Modifier.fillMaxSize()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp)
                ) {
                    Spacer(modifier = Modifier.height(8.dp))


                    Row(
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(50)
                            )
                    ) {
                        FilterChipPill(
                            text = "Focused",
                            selected = selectedFilter == "focused",
                            onClick = { selectedFilter = "focused" }
                        )
                        FilterChipPill(
                            text = "All mail",
                            selected = selectedFilter == "all",
                            onClick = { selectedFilter = "all" }
                        )
                        FilterChipPill(
                            text = "Updates",
                            selected = selectedFilter == "updates",
                            onClick = { selectedFilter == "updates" }
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (displayedMails.isEmpty() && !loading) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No messages.\nPull down to refresh or tap + to compose.",
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(15.dp)
                        ) {
                            items(displayedMails) { mail ->
                                InboxMailCard(
                                    mail = mail,
                                    onClick = { onMailClick(mail) }
                                )
                            }
                        }
                    }
                }
            }


            if (menuOpen) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.85f))
                        .clickable(
                            indication = null,
                            interactionSource = remember { MutableInteractionSource() }
                        ) { menuOpen = false },
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedVisibility(
                        visible = true,
                        enter = fadeIn() + scaleIn(initialScale = 0.9f) +
                                slideInVertically(initialOffsetY = { -it / 6 }),
                        exit = fadeOut() + scaleOut(targetScale = 0.9f) +
                                slideOutVertically(targetOffsetY = { -it / 6 })
                    ) {
                        Card(
                            modifier = Modifier
                                .padding(top = 72.dp, end = 16.dp)
                                .fillMaxWidth(0.7f),
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                val displayName = username.ifBlank { "User" }
                                val initials = displayName
                                    .split(" ", "@", ".")
                                    .filter { it.isNotBlank() }
                                    .take(2)
                                    .joinToString("") { it.first().uppercaseChar().toString() }

                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = initials,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Text(
                                    text = if (username.isNotBlank()) username else "Not logged in",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Spacer(modifier = Modifier.height(16.dp))


                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(1.dp)
                                        .background(
                                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
                                        )
                                )

                                Spacer(modifier = Modifier.height(4.dp))

                                Row(modifier = Modifier.background(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f), shape = RoundedCornerShape(50))) {
                                    MenuItem(
                                        text = "Inbox",
                                        onClick = {
                                            menuOpen = false
                                            onShowInbox()
                                        }
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))

                                Row(modifier = Modifier.background(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f), shape = RoundedCornerShape(50))) {
                                    MenuItem(
                                        text = "Sent mail",
                                        onClick = {
                                            menuOpen = false
                                            onShowSent()
                                        }
                                    )
                                }


                                Spacer(
                                    modifier = Modifier
                                        .padding(vertical = 4.dp)
                                        .height(1.dp)
                                        .fillMaxWidth()
                                        .background(
                                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                                        )
                                )
                                Row(modifier = Modifier.background(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f), shape = RoundedCornerShape(50))) {
                                    MenuItem(
                                        text = "Delete all (local)",
                                        textColor = MaterialTheme.colorScheme.error,
                                        onClick = {
                                            menuOpen = false
                                            onDeleteAll()
                                        }
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))


                                Row(modifier = Modifier.background(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f), shape = RoundedCornerShape(50))) {
                                    MenuItem(
                                        text = "Logout",
                                        textColor = MaterialTheme.colorScheme.error,
                                        onClick = {
                                            menuOpen = false
                                            onLogout()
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

@Composable
private fun FilterChipPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    AssistChip(
        onClick = onClick,
        label = {
            Text(
                text = text,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            )
        },
        shape = RoundedCornerShape(50),
        border = BorderStroke(color = Color.Transparent, width = 0.dp),
        colors = AssistChipDefaults.assistChipColors(
            containerColor = if (selected)
                MaterialTheme.colorScheme.primaryContainer
            else
                MaterialTheme.colorScheme.surfaceVariant,
            labelColor = if (selected)
                MaterialTheme.colorScheme.onPrimaryContainer
            else
                MaterialTheme.colorScheme.onSurfaceVariant
        )
    )
}

@Composable
private fun MenuItem(
    text: String,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    TextButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        shape = RoundedCornerShape(50.dp)
    ) {
        Text(
            text = text,
            color = textColor,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Start
        )
    }
}

@Composable
private fun InboxMailCard(
    mail: MailSummary,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(50.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (mail.unread)
                MaterialTheme.colorScheme.surfaceVariant
            else
                MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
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
                    fontWeight = if (mail.unread) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = mail.subject,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (mail.unread) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = mail.preview,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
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
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun InboxScreenPreview() {
    val dummy = listOf(
        MailSummary(
            uid = 1L,
            from = "Neural Core",
            subject = "Welcome to Neural Mail",
            preview = "Your experimental mailbox has been created.",
            date = "23 Nov",
            unread = true
        ),
        MailSummary(
            uid = 2L,
            from = "Sakshi",
            subject = "Mail system viva",
            preview = "We need to finalise the diagrams & screenshots.",
            date = "22 Nov",
            unread = false
        )
    )
    NeuralMailTheme {
        InboxScreen(
            username = "admin@neuralmail.site",
            mails = dummy,
            loading = false,
            onRefresh = {},
            onMailClick = {},
            onComposeClick = {},
            onLogout = {},
            onDeleteAll = {},
            onShowInbox = {},
            onShowSent = {}
        )
    }
}
