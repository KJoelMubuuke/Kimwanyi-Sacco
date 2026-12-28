package org.pahappa.kimwanyi.infrastructure.mail;

import org.pahappa.kimwanyi.application.Mailer;
import org.pahappa.kimwanyi.infrastructure.Environment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.mail.Authenticator;
import javax.mail.Message;
import javax.mail.PasswordAuthentication;
import javax.mail.Session;
import javax.mail.Transport;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeMessage;
import java.util.Properties;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Sends email in the background so that pages do not wait for the mail server. */
public class SmtpMailer implements Mailer, AutoCloseable {

    private static final Logger LOG = LoggerFactory.getLogger(SmtpMailer.class);

    private final ExecutorService executor = Executors.newFixedThreadPool(2);
    private final String username = Environment.get("SMTP_USER", null);
    private final String password = Environment.get("SMTP_PASSWORD", null);

    @Override
    public void send(String to, String subject, String html) {
        if (username == null || password == null) {
            LOG.warn("Email not sent because SMTP_USER and SMTP_PASSWORD are not set. Subject: {}", subject);
            return;
        }
        executor.submit(() -> {
            try {
                MimeMessage message = new MimeMessage(session());
                message.setFrom(new InternetAddress(username, "Kimwanyi SACCO"));
                message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(to));
                message.setSubject(subject, "UTF-8");
                message.setContent(html, "text/html; charset=utf-8");
                Transport.send(message);
            } catch (Exception e) {
                LOG.error("Could not send email. Subject: {}", subject, e);
            }
        });
    }

    private Session session() {
        Properties properties = new Properties();
        properties.put("mail.smtp.auth", "true");
        properties.put("mail.smtp.starttls.enable", "true");
        properties.put("mail.smtp.starttls.required", "true");
        properties.put("mail.smtp.host", Environment.get("SMTP_HOST", "smtp.gmail.com"));
        properties.put("mail.smtp.port", Environment.get("SMTP_PORT", "587"));
        return Session.getInstance(properties, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(username, password);
            }
        });
    }

    @Override
    public void close() {
        executor.shutdown();
    }
}
