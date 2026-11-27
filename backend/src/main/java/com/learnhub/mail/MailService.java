package com.learnhub.mail;

import com.learnhub.config.AppProperties;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

/**
 * Sends account e-mails in the background, so a slow or missing mail server never slows a request down.
 * Without a configured mail host (MAIL_HOST), the e-mail is written to the log instead: the links still
 * work in development.
 */
@Service
public class MailService {

    private static final Logger log = LoggerFactory.getLogger(MailService.class);

    private final ObjectProvider<JavaMailSender> sender;
    private final String host;
    private final String from;

    public MailService(ObjectProvider<JavaMailSender> sender, @Value("${spring.mail.host:}") String host, AppProperties properties) {
        this.sender = sender;
        this.host = host;
        this.from = properties.mail().from();
    }

    public void send(Email email) {
        Thread.ofVirtual().name("mail").start(() -> deliver(email));
    }

    void deliver(Email email) {
        JavaMailSender mailer = host == null || host.isBlank() ? null : sender.getIfAvailable();
        if (mailer == null) {
            log.info("E-mail not sent (no MAIL_HOST) to {}: {}\n{}", email.to(), email.subject(), email.text());
            return;
        }
        try {
            MimeMessage message = mailer.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(from);
            helper.setTo(email.to());
            helper.setSubject(email.subject());
            helper.setText(email.text(), email.html());
            mailer.send(message);
            log.info("E-mail sent to {}: {}", email.to(), email.subject());
        } catch (MessagingException | MailException e) {
            log.warn("E-mail to {} not sent: {}", email.to(), e.getMessage());
        }
    }
}
