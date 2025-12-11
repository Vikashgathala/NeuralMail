package com.vikash.neuralmail.data.mail


data class MailAttachment(
    val fileName: String,
    val mimeType: String,
    val bytes: ByteArray
)
