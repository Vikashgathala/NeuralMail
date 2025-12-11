// MailCredentials.kt
package com.vikash.neuralmail.data.mail

data class MailCredentials(
    val host: String = "neuralmail.site",
    val username: String,
    val password: String,
    val imapPort: Int = 993,
    val smtpPort: Int = 587,
    val imapHost: String = "imap.neuralmail.site",
    val smtpHost: String = "mail.neuralmail.site",
    val smtpDomain: String = "neuralmail.site"
)
