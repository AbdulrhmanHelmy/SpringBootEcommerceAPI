package com.helmy.ecommerce.auth;

import com.helmy.ecommerce.auth.EmailVerificationService.AccountMail;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.HtmlUtils;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;

@Service
public class EmailService {
    private static final Logger LOGGER = LoggerFactory.getLogger(EmailService.class);
    private final JavaMailSender smtp;
    private final RestClient brevo;
    private final String accountUrl;
    private final String senderEmail;
    private final String senderName;

    public EmailService(ObjectProvider<JavaMailSender> senders,
                        @Value("${ecommerce.security.account-url:}") String accountUrl,
                        @Value("${ecommerce.mail.provider:smtp}") String provider,
                        @Value("${brevo.api-key:}") String key,
                        @Value("${brevo.sender-email:}") String senderEmail,
                        @Value("${brevo.sender-name:NileCircuit}") String senderName) {
        this.accountUrl = accountUrl.replaceFirst("/+$", "");
        this.senderEmail = senderEmail;
        this.senderName = senderName;
        if (!accountUrl.isBlank()) {
            URI uri = URI.create(accountUrl);
            if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null || uri.getFragment() != null
                    || uri.getUserInfo() != null || uri.getQuery() != null
                    || !uri.getPath().matches("/?(ar|en)?/?")) {
                throw new IllegalArgumentException("Invalid account URL");
            }
        }
        if ("brevo".equalsIgnoreCase(provider)) {
            if (key.isBlank() || senderEmail.isBlank() || accountUrl.isBlank()) {
                throw new IllegalArgumentException("Missing Brevo credentials, sender or account URL");
            }
            smtp = null;
            var client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
            var factory = new JdkClientHttpRequestFactory(client);
            factory.setReadTimeout(Duration.ofSeconds(10));
            brevo = RestClient.builder().requestFactory(factory).defaultHeader("api-key", key).build();
        } else if ("smtp".equalsIgnoreCase(provider)) {
            brevo = null;
            smtp = senders.getObject();
            if (smtp instanceof JavaMailSenderImpl sender) {
                sender.getJavaMailProperties().setProperty("mail.debug", "false");
                sender.getJavaMailProperties().setProperty("mail.debug.auth", "false");
                sender.getSession().setDebug(false);
            }
        } else {
            throw new IllegalArgumentException("Invalid mail provider");
        }
    }

    @Async("accountMailExecutor")
    @TransactionalEventListener
    public void sendAccountMail(AccountMail mail) {
        boolean verification = mail.purpose() == EmailVerificationToken.Purpose.VERIFY_EMAIL;
        String action = verification ? "Verify your account" : "Reset your password";
        String text = "NileCircuit — " + action + ". This code expires in 15 minutes.\n\n" + mail.token();
        if (accountUrl.isBlank()) {
            sendSmtp(mail.email(), action, text);
            return;
        }
        String base = accountUrl.matches(".*/(ar|en)") ? accountUrl : accountUrl + "/ar";
        String link = base + (verification ? "/verify-email#verify=" : "/reset-password#reset=") + mail.token();
        text += "\n\n" + link + "\n\nIf you didn't request this, ignore this email.";
        if (brevo == null) {
            sendSmtp(mail.email(), action, text);
            return;
        }
        String html = """
                <!doctype html>
                <html lang="en"><head><meta name="viewport" content="width=device-width, initial-scale=1"></head>
                <body style="margin:0;background:#eff4f6;font:16px/1.6 Arial,sans-serif;color:#10243a">
                <main style="max-width:520px;margin:auto;padding:6%%;background:white">
                <strong style="color:#007669;font-size:22px">NileCircuit</strong>
                <h1 style="font-size:24px">%s</h1>
                <p>Use the button below within 15 minutes of your request.</p>
                <a style="display:inline-block;background:#00695c;color:white;padding:12px 20px;border-radius:8px;text-decoration:none"
                   href="%s">%s</a>
                <p>Or enter this code manually:</p><code style="overflow-wrap:anywhere">%s</code>
                <p>If you didn't request this, ignore this email.</p></main></body></html>
                """.formatted(action, HtmlUtils.htmlEscape(link), action, HtmlUtils.htmlEscape(mail.token()));
        try {
            brevo.post().uri("https://api.brevo.com/v3/smtp/email").contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("sender", Map.of("email", senderEmail, "name", senderName),
                            "to", List.of(Map.of("email", mail.email())), "subject", "NileCircuit | " + action,
                            "textContent", text, "htmlContent", html))
                    .exchange((request, response) -> {
                        if (!response.getStatusCode().is2xxSuccessful()) {
                            String reason = switch (response.getStatusCode().value()) {
                                case 401, 403 -> "authentication failure";
                                case 429 -> "rate limited";
                                default -> "provider rejection";
                            };
                            LOGGER.warn("Brevo delivery failed: {}", reason);
                        }
                        return null;
                    });
        } catch (ResourceAccessException exception) {
            LOGGER.warn("Brevo delivery failed: network failure");
        } catch (RestClientException exception) {
            LOGGER.warn("Brevo delivery failed: client failure");
        }
    }

    private void sendSmtp(String email, String action, String text) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(email);
        if (smtp instanceof JavaMailSenderImpl sender && sender.getUsername() != null
                && !sender.getUsername().isBlank()) {
            message.setFrom(sender.getUsername());
        }
        message.setSubject(action);
        message.setText(text);
        try {
            smtp.send(message);
        } catch (MailException exception) {
            LOGGER.warn("SMTP delivery failed");
        }
    }
}
