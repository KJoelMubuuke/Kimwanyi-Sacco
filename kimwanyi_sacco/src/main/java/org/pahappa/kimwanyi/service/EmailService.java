package org.pahappa.kimwanyi.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.mail.*;
import javax.mail.internet.*;
import java.util.Properties;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class EmailService {

    private static final Logger logger = LoggerFactory.getLogger(EmailService.class);
    
    // Background thread pool to prevent email sending from blocking the UI thread
    private static final ExecutorService executor = Executors.newFixedThreadPool(2);

    // Hardcoded for development, ideally move to a properties file or ENV vars
    private static final String SMTP_HOST = "smtp.gmail.com";
    private static final String SMTP_PORT = "587";
    private static final String SMTP_USERNAME = System.getenv("SMTP_USER") != null ? System.getenv("SMTP_USER") : "your_email@gmail.com";
    private static final String SMTP_PASSWORD = System.getenv("SMTP_PASSWORD") != null ? System.getenv("SMTP_PASSWORD") : "your_app_password";

    public static void sendEmail(String toAddress, String subject, String body) {
        executor.submit(() -> {
            try {
                logger.info("Preparing to send email to {}", toAddress);
                
                Properties props = new Properties();
                props.put("mail.smtp.auth", "true");
                props.put("mail.smtp.starttls.enable", "true");
                props.put("mail.smtp.host", SMTP_HOST);
                props.put("mail.smtp.port", SMTP_PORT);

                Session session = Session.getInstance(props, new Authenticator() {
                    protected PasswordAuthentication getPasswordAuthentication() {
                        return new PasswordAuthentication(SMTP_USERNAME, SMTP_PASSWORD);
                    }
                });

                Message message = new MimeMessage(session);
                message.setFrom(new InternetAddress(SMTP_USERNAME, "Kimwanyi SACCO"));
                message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(toAddress));
                message.setSubject(subject);
                message.setContent(body, "text/html; charset=utf-8");

                Transport.send(message);
                
                logger.info("Email successfully sent to {}", toAddress);
            } catch (Exception e) {
                logger.error("Failed to send email to {}", toAddress, e);
            }
        });
    }
}
