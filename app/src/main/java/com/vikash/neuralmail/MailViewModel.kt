package com.vikash.neuralmail

import android.app.Application
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vikash.neuralmail.data.mail.ImapMailClient
import com.vikash.neuralmail.data.mail.MailAttachment
import com.vikash.neuralmail.data.mail.MailCredentials
import com.vikash.neuralmail.data.mail.MailDetail
import com.vikash.neuralmail.data.mail.MailSummary
import com.vikash.neuralmail.data.mail.SmtpMailClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class InboxState(
    val loading: Boolean = false,
    val mails: List<MailSummary> = emptyList(),
    val error: String? = null
)

data class ComposeDraft(
    val to: String = "",
    val subject: String = "",
    val body: String = ""
)

data class MailAnalysisState(
    val loading: Boolean = false,
    val label: String? = null,
    val error: String? = null
)

class MailViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        // 🔗 Change this to your server's URL (IP / domain + port)
        private const val ANALYSIS_URL = "http://140.245.22.155:8000/analyze"
    }

    private val prefs =
        application.getSharedPreferences("neural_mail_prefs", Context.MODE_PRIVATE)

    var creds: MailCredentials? = null
        private set

    private val _loginLoading = MutableStateFlow(false)
    val loginLoading: StateFlow<Boolean> = _loginLoading

    private val _loginError = MutableStateFlow<String?>(null)
    val loginError: StateFlow<String?> = _loginError

    private val _inboxState = MutableStateFlow(InboxState())
    val inboxState: StateFlow<InboxState> = _inboxState

    private val _currentMail = MutableStateFlow<MailDetail?>(null)
    val currentMail: StateFlow<MailDetail?> = _currentMail

    private val _isLoggedIn = MutableStateFlow(false)
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn

    private val _autoLoginInProgress = MutableStateFlow(false)
    val autoLoginInProgress: StateFlow<Boolean> = _autoLoginInProgress

    private val _composeDraft = MutableStateFlow(ComposeDraft())
    val composeDraft: StateFlow<ComposeDraft> = _composeDraft

    private val _analysisState = MutableStateFlow(MailAnalysisState())
    val analysisState: StateFlow<MailAnalysisState> = _analysisState

    // "INBOX" or "Sent"
    private var currentFolderName: String = "INBOX"

    private var autoLoginAttempted = false

    // ─────────────────────────────────────────────────────────────
    // 🔐 LOGIN / AUTO LOGIN
    // ─────────────────────────────────────────────────────────────

    /** Try to login with saved credentials once on app start. */
    fun tryAutoLogin() {
        if (autoLoginAttempted) return
        autoLoginAttempted = true

        val savedUser = prefs.getString("username", null)
        val savedPass = prefs.getString("password", null)

        if (savedUser.isNullOrBlank() || savedPass.isNullOrBlank()) {
            _isLoggedIn.value = false
            _autoLoginInProgress.value = false
            return
        }

        _autoLoginInProgress.value = true
        login(savedUser, savedPass, fromAuto = true)
    }

    /** Normal or auto-login */
    fun login(
        username: String,
        password: String,
        fromAuto: Boolean = false
    ) {
        // allow both "admin" and "admin@neuralmail.site"
        val cleanUser = username.substringBefore('@')
        val credsLocal = MailCredentials(
            username = cleanUser,
            password = password
        )
        creds = credsLocal
        currentFolderName = "INBOX"

        viewModelScope.launch {
            _loginLoading.value = true
            _loginError.value = null
            _inboxState.value = InboxState(loading = true)

            try {
                val client = ImapMailClient(credsLocal)
                val list = client.fetchFolder(currentFolderName)
                _inboxState.value = InboxState(mails = list, loading = false)
                _loginLoading.value = false
                _isLoggedIn.value = true

                if (!fromAuto) {
                    prefs.edit()
                        .putString("username", cleanUser)
                        .putString("password", password)
                        .apply()
                }
            } catch (e: Exception) {
                Log.e("MailViewModel", "Login failed", e)
                _loginLoading.value = false
                _inboxState.value = InboxState(loading = false, error = e.message)
                _loginError.value = e.message
                creds = null
                _isLoggedIn.value = false
            } finally {
                _autoLoginInProgress.value = false
            }
        }
    }

    // ─────────────────────────────────────────────────────────────
    // 📥 INBOX MANAGEMENT
    // ─────────────────────────────────────────────────────────────

    fun showInbox() {
        currentFolderName = "INBOX"
        refreshInbox()
    }

    fun showSent() {
        currentFolderName = "Sent"
        refreshInbox()
    }

    fun refreshInbox() {
        val c = creds ?: return
        val folder = currentFolderName
        viewModelScope.launch {
            _inboxState.value = _inboxState.value.copy(loading = true)
            try {
                val client = ImapMailClient(c)
                val list = client.fetchFolder(folder)
                _inboxState.value = InboxState(mails = list, loading = false)
            } catch (e: Exception) {
                Log.e("MailViewModel", "refreshInbox failed", e)
                _inboxState.value = _inboxState.value.copy(
                    loading = false,
                    error = e.message
                )
            }
        }
    }

    // ─────────────────────────────────────────────────────────────
    // 📧 MESSAGE LOAD + FLAGS
    // ─────────────────────────────────────────────────────────────

    fun loadMessage(uid: Long) {
        val c = creds ?: return
        val folder = currentFolderName

        // Reset current mail so UI can show loading screen
        _currentMail.value = null

        viewModelScope.launch {
            try {
                val client = ImapMailClient(c)
                val mail = client.fetchMessage(uid, folder)
                _currentMail.value = mail

                // mark as read in list
                val newList = _inboxState.value.mails.map {
                    if (it.uid == uid) it.copy(unread = false) else it
                }
                _inboxState.value = _inboxState.value.copy(mails = newList)
            } catch (e: Exception) {
                Log.e("MailViewModel", "loadMessage FAILED", e)
            }
        }
    }

    /** Delete mail (UI updates immediately + optional server sync). */
    fun deleteMail(uid: Long) {
        val c = creds ?: return
        val folder = currentFolderName

        // UI update first
        val filtered = _inboxState.value.mails.filterNot { it.uid == uid }
        _inboxState.value = _inboxState.value.copy(mails = filtered)
        if (_currentMail.value?.uid == uid) {
            _currentMail.value = null
        }

        // Try server delete in background
        viewModelScope.launch {
            try {
                ImapMailClient(c).deleteMessage(uid, folder)
            } catch (e: Exception) {
                Log.e("MailViewModel", "deleteMail server FAILED", e)
            }
        }
    }

    /** Mark mail as unread (UI + optional server sync). */
    fun markUnread(uid: Long) {
        val c = creds ?: return
        val folder = currentFolderName

        // UI update
        val updated = _inboxState.value.mails.map { mail ->
            if (mail.uid == uid) mail.copy(unread = true) else mail
        }
        _inboxState.value = _inboxState.value.copy(mails = updated)

        // Server sync
        viewModelScope.launch {
            try {
                ImapMailClient(c).markUnread(uid, folder)
            } catch (e: Exception) {
                Log.e("MailViewModel", "markUnread server FAILED", e)
            }
        }
    }

    // ─────────────────────────────────────────────────────────────
    // ✉️ COMPOSE / REPLY
    // ─────────────────────────────────────────────────────────────

    fun startNewCompose() {
        _composeDraft.value = ComposeDraft()
    }

    fun startReply() {
        val mail = _currentMail.value ?: return
        val replySubject =
            if (mail.subject.startsWith("Re:", ignoreCase = true)) mail.subject
            else "Re: ${mail.subject}"

        val quotedBody = buildString {
            appendLine()
            appendLine()
            appendLine("----- Original message -----")
            appendLine("From: ${mail.from}")
            appendLine("To: ${mail.to}")
            appendLine("Date: ${mail.date}")
            appendLine()
            append(mail.body)
        }

        _composeDraft.value = ComposeDraft(
            to = mail.from,
            subject = replySubject,
            body = quotedBody
        )
    }

    /**
     * Send email via SMTP, with optional attachments (URIs from phone storage).
     */
    fun sendMail(
        to: String,
        subject: String,
        body: String,
        attachmentUris: List<Uri>,
        onResult: (Boolean) -> Unit
    ) {
        val c = creds ?: return onResult(false)
        val app = getApplication<Application>()

        viewModelScope.launch {
            try {
                val attachments = buildAttachmentList(app, attachmentUris)

                SmtpMailClient(c).sendMail(
                    to = to,
                    subject = subject,
                    body = body,
                    attachments = attachments
                )
                refreshInbox()
                onResult(true)
            } catch (e: Exception) {
                Log.e("MailViewModel", "sendMail FAILED", e)
                onResult(false)
            }
        }
    }

    // ─────────────────────────────────────────────────────────────
    // 🤖 SPAM ANALYSIS (API CALL)
    // ─────────────────────────────────────────────────────────────

    fun analyzeMail(mail: MailDetail) {
        viewModelScope.launch {
            _analysisState.value = MailAnalysisState(loading = true, label = null, error = null)

            try {
                val label = analyzeMailRemote(mail)
                _analysisState.value = MailAnalysisState(
                    loading = false,
                    label = label,
                    error = null
                )
            } catch (e: Exception) {
                Log.e("MailViewModel", "analyzeMail FAILED", e)
                _analysisState.value = MailAnalysisState(
                    loading = false,
                    label = null,
                    error = "Failed to analyze"
                )
            }
        }
    }

    private suspend fun analyzeMailRemote(mail: MailDetail): String =
        withContext(Dispatchers.IO) {
            val url = URL(ANALYSIS_URL)
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 5000
                readTimeout = 5000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
            }

            val jsonBody = JSONObject().apply {
                put("subject", mail.subject)
                put("body", mail.body)
            }.toString()

            conn.outputStream.use { os ->
                val bytes = jsonBody.toByteArray(Charsets.UTF_8)
                os.write(bytes)
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val responseText = stream.bufferedReader().use { it.readText() }

            if (code !in 200..299) {
                throw RuntimeException("HTTP $code: $responseText")
            }

            val json = JSONObject(responseText)
            json.optString("label", "unknown")
        }

    // ─────────────────────────────────────────────────────────────
    // 🚪 LOGOUT / DELETE ALL
    // ─────────────────────────────────────────────────────────────

    fun logout() {
        prefs.edit().clear().apply()
        creds = null
        _inboxState.value = InboxState()
        _currentMail.value = null
        _loginError.value = null
        _isLoggedIn.value = false
        _autoLoginInProgress.value = false
        _analysisState.value = MailAnalysisState()
        currentFolderName = "INBOX"
        autoLoginAttempted = false
    }

    fun deleteAllLocal() {
        _inboxState.value = _inboxState.value.copy(mails = emptyList())
    }

    // ─────────────────────────────────────────────────────────────
    // 📎 ATTACHMENT HELPERS
    // ─────────────────────────────────────────────────────────────

    private suspend fun buildAttachmentList(
        app: Application,
        uris: List<Uri>
    ): List<MailAttachment> = withContext(Dispatchers.IO) {
        if (uris.isEmpty()) return@withContext emptyList()

        uris.mapNotNull { uri ->
            try {
                val resolver = app.contentResolver
                val name = queryDisplayName(resolver, uri) ?: "attachment"
                val mime = resolver.getType(uri) ?: "application/octet-stream"
                val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: return@mapNotNull null

                MailAttachment(
                    fileName = name,
                    mimeType = mime,
                    bytes = bytes
                )
            } catch (e: Exception) {
                Log.e("MailViewModel", "buildAttachmentList failed for $uri", e)
                null
            }
        }
    }

    private fun queryDisplayName(
        resolver: android.content.ContentResolver,
        uri: Uri
    ): String? {
        val cursor = resolver.query(uri, null, null, null, null) ?: return null
        cursor.use {
            val index = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (index != -1 && it.moveToFirst()) {
                return it.getString(index)
            }
        }
        return null
    }
}
