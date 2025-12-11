package com.vikash.neuralmail

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.vikash.neuralmail.data.mail.MailDetail
import com.vikash.neuralmail.data.mail.MailSummary
import com.vikash.neuralmail.ui.compose.ComposeMailScreen
import com.vikash.neuralmail.ui.inbox.InboxScreen
import com.vikash.neuralmail.ui.login.LoginScreen
import com.vikash.neuralmail.ui.message.MessageDetailScreen
import com.vikash.neuralmail.ui.message.MessageLoadingScreen
import com.vikash.neuralmail.ui.theme.NeuralMailTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NeuralMailApp()
        }
    }
}

@Composable
fun NeuralMailApp() {
    NeuralMailTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            val navController = rememberNavController()
            val vm: MailViewModel = viewModel()

            val loginLoading by vm.loginLoading.collectAsState()
            val loginError by vm.loginError.collectAsState()
            val inboxState by vm.inboxState.collectAsState()
            val currentMail by vm.currentMail.collectAsState()
            val isLoggedIn by vm.isLoggedIn.collectAsState()
            val autoLoginInProgress by vm.autoLoginInProgress.collectAsState()
            val composeDraft by vm.composeDraft.collectAsState()
            val analysisState by vm.analysisState.collectAsState()

            // 🔐 Kick off auto-login once on app start
            LaunchedEffect(Unit) {
                vm.tryAutoLogin()
            }

            // 🔁 React to login state changes and navigate
            LaunchedEffect(isLoggedIn) {
                if (isLoggedIn) {
                    navController.navigate("inbox") {
                        popUpTo("login") { inclusive = true }
                    }
                }
            }

            NavHost(
                navController = navController,
                startDestination = "login"
            ) {
                // 🟢 LOGIN SCREEN
                composable("login") {
                    LoginScreen(
                        onLogin = { username, password ->
                            vm.login(username, password)
                        },
                        errorMessage = loginError,
                        isLoading = loginLoading && !autoLoginInProgress,
                        isAutoLogin = autoLoginInProgress
                    )
                }

                // 📥 INBOX / SENT SCREEN
                composable("inbox") {
                    InboxScreen(
                        username = vm.creds?.username ?: "",
                        mails = inboxState.mails,
                        loading = inboxState.loading,
                        onRefresh = { vm.refreshInbox() },
                        onMailClick = { mail: MailSummary ->
                            navController.navigate("message/${mail.uid}")
                        },
                        onComposeClick = {
                            vm.startNewCompose()
                            navController.navigate("compose")
                        },
                        onLogout = {
                            vm.logout()
                            navController.navigate("login") {
                                popUpTo("inbox") { inclusive = true }
                            }
                        },
                        onDeleteAll = {
                            vm.deleteAllLocal()
                        },
                        onShowInbox = {
                            vm.showInbox()
                        },
                        onShowSent = {
                            vm.showSent()
                        }
                    )
                }

                // 📧 MESSAGE DETAIL SCREEN
                composable(
                    route = "message/{uid}",
                    arguments = listOf(
                        navArgument("uid") { type = NavType.LongType }
                    )
                ) { backStackEntry ->
                    val uid = backStackEntry.arguments?.getLong("uid") ?: 0L

                    LaunchedEffect(uid) {
                        vm.loadMessage(uid)
                    }

                    val mail = currentMail
                    if (mail != null) {
                        // Trigger analysis when mail changes
                        LaunchedEffect(mail.uid) {
                            vm.analyzeMail(mail)
                        }

                        MessageDetailScreen(
                            mail = mail as MailDetail,
                            analysisState = analysisState,
                            onRetryAnalysis = { vm.analyzeMail(mail) },
                            onBackClick = { navController.popBackStack() },
                            onDeleteClick = {
                                vm.deleteMail(mail.uid)
                                navController.popBackStack()
                            },
                            onMarkUnreadClick = {
                                vm.markUnread(mail.uid)
                                navController.popBackStack()
                            },
                            onReplyClick = {
                                vm.startReply()
                                navController.navigate("compose")
                            }
                        )
                    } else {
                        // ⏳ Show loading UI while the message (and attachments) are loading
                        MessageLoadingScreen(
                            onBackClick = { navController.popBackStack() }
                        )
                    }
                }

                // 📝 COMPOSE SCREEN
                composable("compose") {
                    ComposeMailScreen(
                        initialTo = composeDraft.to,
                        initialSubject = composeDraft.subject,
                        initialBody = composeDraft.body,
                        onBackClick = { navController.popBackStack() },
                        onSend = { to, subject, body, attachments, onDone ->
                            vm.sendMail(to, subject, body, attachments, onDone)
                        }
                    )
                }
            }
        }
    }
}
