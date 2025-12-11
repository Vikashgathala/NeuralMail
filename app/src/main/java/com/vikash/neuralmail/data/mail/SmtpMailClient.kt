
package com.vikash.neuralmail.data.mail

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.*
import javax.activation.DataHandler
import javax.mail.*
import javax.mail.internet.*
import javax.mail.util.ByteArrayDataSource

class SmtpMailClient(private val creds: MailCredentials) {

    suspend fun sendMail(
        to: String,
        subject: String,
        body: String,
        attachments: List<MailAttachment> = emptyList()
    ) = withContext(Dispatchers.IO) {

        val props = Properties().apply {
            put("mail.smtp.host", creds.smtpHost)
            put("mail.smtp.port", creds.smtpPort.toString())
            put("mail.smtp.auth", "true")
            put("mail.smtp.starttls.enable", "true")
        }

        val session = Session.getInstance(props, object : Authenticator() {
            override fun getPasswordAuthentication(): PasswordAuthentication {
                return PasswordAuthentication(creds.username, creds.password)
            }
        })

        val message = MimeMessage(session).apply {
            setFrom(InternetAddress("${creds.username}@${creds.smtpDomain}"))
            setRecipients(Message.RecipientType.TO, InternetAddress.parse(to, false))
            this.subject = subject
        }


        val multipart = MimeMultipart()


        val textBodyPart = MimeBodyPart().apply {
            setText(body)
        }
        multipart.addBodyPart(textBodyPart)


        attachments.forEach { att ->
            val part = MimeBodyPart().apply {
                dataHandler = DataHandler(
                    ByteArrayDataSource(att.bytes, att.mimeType)
                )
                fileName = att.fileName
            }
            multipart.addBodyPart(part)
        }

        message.setContent(multipart)

        Transport.send(message)  // 📤 SEND!
    }
}
