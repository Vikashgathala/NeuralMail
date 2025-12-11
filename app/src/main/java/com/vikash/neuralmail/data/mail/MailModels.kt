package com.vikash.neuralmail.data.mail

data class MailSummary(
    val uid: Long,
    val from: String,
    val subject: String,
    val preview: String,
    val date: String,
    val unread: Boolean
)

data class MailAttachmentDisplay(
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val bytes: ByteArray
)

data class MailDetail(
    val uid: Long,
    val from: String,
    val to: String,
    val subject: String,
    val body: String,
    val date: String,

    // HTML support (kept for your existing UI)
    val isHtml: Boolean = false,
    val plainBody: String? = null,
    val htmlBody: String? = null,

    // NEW: attachments received from server
    val attachments: List<MailAttachmentDisplay> = emptyList()
)
