package com.helmy.ecommerce.auth;

import com.helmy.ecommerce.auth.EmailVerificationToken.Purpose;
import com.helmy.ecommerce.auth.EmailVerificationService.AccountMail;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.stereotype.Service;
import org.springframework.scheduling.annotation.Async;
import org.springframework.transaction.event.TransactionalEventListener;

import java.net.URI;

@Service
public class EmailService {
    private static final Logger LOGGER = LoggerFactory.getLogger(EmailService.class);
    private final JavaMailSender mailSender;
    private final String accountUrl;

    public EmailService(JavaMailSender mailSender, @Value("${ecommerce.security.account-url:}") String accountUrl) {
        if (!accountUrl.isBlank()) {
            URI uri = URI.create(accountUrl);
            if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null || uri.getFragment() != null
                    || uri.getUserInfo() != null || uri.getQuery() != null) {
                throw new IllegalArgumentException("Account URL must be an HTTPS URL without query or fragment");
            }
        }
        this.mailSender = mailSender;
        this.accountUrl = accountUrl;
        if (mailSender instanceof JavaMailSenderImpl sender) {
            sender.getJavaMailProperties().setProperty("mail.debug", "false");
            sender.getJavaMailProperties().setProperty("mail.debug.auth", "false");
            sender.getSession().setDebug(false);
        }
    }

    @Async("accountMailExecutor")
    @TransactionalEventListener
    public void sendAccountMail(AccountMail mail) {
        boolean verification = mail.purpose() == Purpose.VERIFY_EMAIL;
        String action = verification ? "verify" : "reset";
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(mail.email());
        if (mailSender instanceof JavaMailSenderImpl sender && sender.getUsername() != null
                && !sender.getUsername().isBlank()) {
            message.setFrom(sender.getUsername());
        }
        message.setSubject(verification ? "Verify your account" : "Reset your password");
        String text = "Your account token expires in 15 minutes.\n\n" + mail.token();
        if (!accountUrl.isBlank()) {
            text += "\n\n" + accountUrl + "#" + action + "=" + mail.token();
        }
        message.setText(text);
        try {
            mailSender.send(message);
        } catch (MailException exception) {
            LOGGER.warn("Account email delivery failed; a new token can be requested");
        }
    }
}
