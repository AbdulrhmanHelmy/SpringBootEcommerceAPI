package com.helmy.ecommerce.auth;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import static com.helmy.ecommerce.auth.EmailVerificationToken.Purpose.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class EmailServiceTest {
    @Test
    void verificationAndRecoveryUseFragmentLinksAndDisableMailDebugging() {
        JavaMailSenderImpl sender = spy(new JavaMailSenderImpl());
        sender.setUsername("sender@example.test");
        doNothing().when(sender).send(any(SimpleMailMessage.class));
        EmailService service = new EmailService(sender, "https://store.example.test/account");
        service.sendAccountMail(new EmailVerificationService.AccountMail("customer@example.test", "verification-fixture", VERIFY_EMAIL));
        service.sendAccountMail(new EmailVerificationService.AccountMail("customer@example.test", "reset-fixture", RESET_PASSWORD));
        ArgumentCaptor<SimpleMailMessage> messages = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(sender, times(2)).send(messages.capture());
        assertThat(messages.getAllValues().getFirst().getText()).contains("#verify=verification-fixture");
        assertThat(messages.getAllValues().getLast().getText()).contains("#reset=reset-fixture");
        assertThat(messages.getAllValues().getLast().getFrom()).isEqualTo("sender@example.test");
        assertThat(sender.getSession().getDebug()).isFalse();
    }

    @Test
    void unavailableMailProviderDoesNotExposeSensitiveFailure() {
        var sender = mock(org.springframework.mail.javamail.JavaMailSender.class);
        doThrow(new MailSendException("fixture private data")).when(sender).send(any(SimpleMailMessage.class));
        EmailService service = new EmailService(sender, "");
        assertThatCode(() -> service.sendAccountMail(new EmailVerificationService.AccountMail("customer@example.test", "fixture", RESET_PASSWORD)))
                .doesNotThrowAnyException();
        verify(sender).send(any(SimpleMailMessage.class));
    }

    @ParameterizedTest
    @ValueSource(strings = {"http://store.example.test", "https://user@store.example.test", "https://store.example.test?token=foo", "https://store.example.test#fragment", "https:/account"})
    void rejectsInvalidAccountLinks(String url) {
        assertThatThrownBy(() -> new EmailService(mock(org.springframework.mail.javamail.JavaMailSender.class), url))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
