package com.vikash.neuralmail.data.mail

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.Properties
import javax.mail.Flags
import javax.mail.Folder
import javax.mail.Message
import javax.mail.Multipart
import javax.mail.Part
import javax.mail.Session
import javax.mail.Store
import javax.mail.UIDFolder
import javax.mail.internet.InternetAddress
import com.sun.mail.imap.IMAPFolder
import com.sun.mail.imap.IMAPStore

class ImapMailClient(private val creds: MailCredentials) {

    private suspend fun openFolder(name: String, readWrite: Boolean): Pair<IMAPStore, IMAPFolder> =
        withContext(Dispatchers.IO) {
            val props = Properties().apply {
                put("mail.store.protocol", "imaps")
                put("mail.imaps.host", creds.host)
                put("mail.imaps.port", creds.imapPort.toString())
                put("mail.imaps.ssl.enable", "true")
                put("mail.imaps.ssl.trust", "*")
            }

            val session = Session.getInstance(props, null)
            val store = session.getStore("imaps") as IMAPStore
            store.connect(creds.host, creds.username, creds.password)

            val folder = store.getFolder(name) as IMAPFolder
            val mode = if (readWrite) Folder.READ_WRITE else Folder.READ_ONLY
            folder.open(mode)

            store to folder
        }

    /** Generic: INBOX, Sent, etc. */
    suspend fun fetchFolder(folderName: String): List<MailSummary> = withContext(Dispatchers.IO) {
        val (store, folder) = openFolder(folderName, readWrite = false)

        val messages: Array<Message> = folder.messages

        // Take last 50 and REVERSE so newest are first
        val last = messages
            .takeLast(50)
            .asReversed()

        val sdf = SimpleDateFormat("dd MMM HH:mm", Locale.getDefault())

        val list = last.map { msg ->
            val uid = folder.getUID(msg)
            val fromAddr = (msg.from?.firstOrNull() as? InternetAddress)
                ?.toUnicodeString() ?: "(Unknown)"
            val subject = msg.subject ?: "(No subject)"
            val preview = extractPreview(msg)
            val date = msg.sentDate?.let { sdf.format(it) } ?: ""
            val unread = !msg.isSet(Flags.Flag.SEEN)

            MailSummary(
                uid = uid,
                from = fromAddr,
                subject = subject,
                preview = preview,
                date = date,
                unread = unread
            )
        }

        folder.close(false)
        store.close()
        list
    }

    suspend fun fetchMessage(uid: Long, folderName: String): MailDetail =
        withContext(Dispatchers.IO) {
            val (store, folder) = openFolder(folderName, readWrite = true)

            val msg = folder.getMessageByUID(uid)
                ?: throw IllegalArgumentException("Message not found")

            // Mark as read
            msg.setFlag(Flags.Flag.SEEN, true)

            val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())

            val fromAddr = (msg.from?.firstOrNull() as? InternetAddress)
                ?.toUnicodeString() ?: "(Unknown)"
            val toAddr = (msg.getRecipients(Message.RecipientType.TO)
                ?.firstOrNull() as? InternetAddress)
                ?.toUnicodeString() ?: "(Unknown)"

            val parsed = parseMessageContent(msg)

            val detail = MailDetail(
                uid = folder.getUID(msg),
                from = fromAddr,
                to = toAddr,
                subject = msg.subject ?: "(No subject)",
                body = parsed.plainBody ?: parsed.htmlBody ?: "",
                date = msg.sentDate?.let { sdf.format(it) } ?: "",
                isHtml = parsed.isHtml,
                plainBody = parsed.plainBody,
                htmlBody = parsed.htmlBody,
                attachments = parsed.attachments
            )

            folder.close(false)
            store.close()
            detail
        }

    private fun extractPreview(msg: Message): String {
        val content = msg.content
        return when (content) {
            is String -> content.lineSequence().firstOrNull() ?: ""
            is Multipart -> {
                val textPart = (0 until content.count)
                    .map { content.getBodyPart(it) }
                    .firstOrNull { it.contentType.startsWith("text/plain") }
                textPart?.content?.toString()?.lineSequence()?.firstOrNull() ?: ""
            }
            else -> ""
        }
    }

    suspend fun deleteMessage(uid: Long, folderName: String) = withContext(Dispatchers.IO) {
        val props = Properties().apply {
            put("mail.store.protocol", "imaps")
            put("mail.imaps.host", creds.imapHost)
            put("mail.imaps.port", creds.imapPort.toString())
            put("mail.imaps.ssl.enable", "true")
        }

        val session: Session = Session.getInstance(props, null)
        val store: Store = session.getStore("imaps")

        store.connect(creds.imapHost, creds.username, creds.password)

        val folder = store.getFolder(folderName)
        folder.open(Folder.READ_WRITE)

        val uidFolder = folder as UIDFolder
        val message = uidFolder.getMessageByUID(uid)

        if (message != null) {
            message.setFlag(Flags.Flag.DELETED, true)
        }

        folder.close(true)
        store.close()
    }

    suspend fun markUnread(uid: Long, folderName: String) = withContext(Dispatchers.IO) {
        val props = Properties().apply {
            put("mail.store.protocol", "imaps")
            put("mail.imaps.host", creds.imapHost)
            put("mail.imaps.port", creds.imapPort.toString())
            put("mail.imaps.ssl.enable", "true")
        }

        val session: Session = Session.getInstance(props, null)
        val store: Store = session.getStore("imaps")

        store.connect(creds.imapHost, creds.username, creds.password)

        val folder = store.getFolder(folderName)
        folder.open(Folder.READ_WRITE)

        val uidFolder = folder as UIDFolder
        val message = uidFolder.getMessageByUID(uid)

        if (message != null) {
            message.setFlag(Flags.Flag.SEEN, false)
        }

        folder.close(false)
        store.close()
    }

    // ─────────────────────────────────────────────────────────────
    //  HTML + ATTACHMENT PARSING
    // ─────────────────────────────────────────────────────────────

    private data class ParsedContent(
        val isHtml: Boolean,
        val plainBody: String?,
        val htmlBody: String?,
        val attachments: List<MailAttachmentDisplay>
    )

    private fun parseMessageContent(msg: Message): ParsedContent {
        val plainParts = mutableListOf<String>()
        val htmlParts = mutableListOf<String>()
        val attachments = mutableListOf<MailAttachmentDisplay>()

        fun handlePart(part: Part) {
            val disposition = part.disposition
            val contentType = (part.contentType ?: "application/octet-stream").lowercase()

            try {
                when (val content = part.content) {
                    is String -> {
                        when {
                            contentType.startsWith("text/plain") -> {
                                plainParts += content
                            }
                            contentType.startsWith("text/html") -> {
                                htmlParts += content
                            }
                            else -> {
                                if (disposition != null &&
                                    (disposition.equals(Part.ATTACHMENT, true) ||
                                            disposition.equals(Part.INLINE, true))
                                ) {
                                    val bytes = content.toByteArray(Charsets.UTF_8)
                                    val fileName = part.fileName ?: "attachment"
                                    attachments += MailAttachmentDisplay(
                                        fileName = fileName,
                                        mimeType = contentType.substringBefore(";").trim(),
                                        sizeBytes = bytes.size.toLong(),
                                        bytes = bytes
                                    )
                                }
                            }
                        }
                    }
                    is Multipart -> {
                        for (i in 0 until content.count) {
                            handlePart(content.getBodyPart(i) as Part)
                        }
                    }
                    else -> {
                        // treat non-text parts as attachments if disposition suggests
                        if (disposition != null &&
                            (disposition.equals(Part.ATTACHMENT, true) ||
                                    disposition.equals(Part.INLINE, true)) ||
                            !contentType.startsWith("text/")
                        ) {
                            val inputStream = part.inputStream
                            val bytes = inputStream.readBytes()
                            val fileName = part.fileName ?: "attachment"
                            attachments += MailAttachmentDisplay(
                                fileName = fileName,
                                mimeType = contentType.substringBefore(";").trim(),
                                sizeBytes = bytes.size.toLong(),
                                bytes = bytes
                            )
                        }
                    }
                }
            } catch (_: Exception) {
                // ignore part errors
            }
        }

        handlePart(msg as Part)

        val plainBody = if (plainParts.isNotEmpty()) plainParts.joinToString("\n") else null
        val htmlBody = if (htmlParts.isNotEmpty()) htmlParts.joinToString("<br>") else null
        val isHtml = htmlBody != null && (plainBody == null || htmlBody.length >= plainBody.length)

        return ParsedContent(
            isHtml = isHtml,
            plainBody = plainBody,
            htmlBody = htmlBody,
            attachments = attachments
        )
    }
}
