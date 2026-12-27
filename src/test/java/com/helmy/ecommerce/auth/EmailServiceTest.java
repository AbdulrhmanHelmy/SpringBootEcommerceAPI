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
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;

class EmailServiceTest {
    private EmailService smtp(org.springframework.mail.javamail.JavaMailSender sender, String url) {
        var senders = mock(org.springframework.beans.factory.ObjectProvider.class);
        when(senders.getObject()).thenReturn(sender);
        return new EmailService(senders, url, "smtp", "", "", "");
    }

    @ParameterizedTest
    @ValueSource(ints = {201, 400, 401, 429, 500})
    void brevoUsesBothFormatsWithoutSmtp(int status) {
        var builder = org.springframework.web.client.RestClient.builder();
        var server = org.springframework.test.web.client.MockRestServiceServer.bindTo(builder).build();
        var service = new EmailService(null, "https://store.example.test/en", "brevo", "fixture", "from@example.test", "NileCircuit");
        org.springframework.test.util.ReflectionTestUtils.setField(service, "brevo", builder.defaultHeader("api-key", "fixture").build());
        for (var purpose : java.util.List.of(VERIFY_EMAIL, RESET_PASSWORD)) {
            String path = purpose == VERIFY_EMAIL ? "/en/verify-email#verify=" : "/en/reset-password#reset=";
            server.expect(requestTo("https://api.brevo.com/v3/smtp/email"))
                    .andExpect(method(org.springframework.http.HttpMethod.POST))
                    .andExpect(header("api-key", "fixture"))
                    .andExpect(jsonPath("$.sender.email").value("from@example.test"))
                    .andExpect(jsonPath("$.to[0].email").value("customer@example.test"))
                    .andExpect(jsonPath("$.htmlContent").value(org.hamcrest.Matchers.containsString(path + "fixture")))
                    .andExpect(jsonPath("$.textContent").value(org.hamcrest.Matchers.containsString(path + "fixture")))
                    .andExpect(jsonPath("$.htmlContent").value(org.hamcrest.Matchers.containsString("15 minutes")))
                    .andRespond(org.springframework.test.web.client.response.MockRestResponseCreators
                            .withRawStatus(status).body("private response"));
            service.sendAccountMail(new EmailVerificationService.AccountMail("customer@example.test", "fixture", purpose));
            server.verify();
            server.reset();
        }
    }

    @Test
    void verificationAndRecoveryUseFragmentLinksAndDisableMailDebugging() {
        JavaMailSenderImpl sender = spy(new JavaMailSenderImpl());
        sender.setUsername("sender@example.test");
        doNothing().when(sender).send(any(SimpleMailMessage.class));
        EmailService service = smtp(sender, "https://store.example.test");
        service.sendAccountMail(new EmailVerificationService.AccountMail("customer@example.test", "verification-fixture", VERIFY_EMAIL));
        service.sendAccountMail(new EmailVerificationService.AccountMail("customer@example.test", "reset-fixture", RESET_PASSWORD));
        ArgumentCaptor<SimpleMailMessage> messages = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(sender, times(2)).send(messages.capture());
        assertThat(messages.getAllValues().getFirst().getText()).contains("/ar/verify-email#verify=verification-fixture");
        assertThat(messages.getAllValues().getLast().getText()).contains("/ar/reset-password#reset=reset-fixture");
        assertThat(messages.getAllValues().getLast().getFrom()).isEqualTo("sender@example.test");
        assertThat(sender.getSession().getDebug()).isFalse();
    }

    @Test
    void unavailableMailProviderDoesNotExposeSensitiveFailure() {
        var sender = mock(org.springframework.mail.javamail.JavaMailSender.class);
        doThrow(new MailSendException("fixture private data")).when(sender).send(any(SimpleMailMessage.class));
        EmailService service = smtp(sender, "");
        assertThatCode(() -> service.sendAccountMail(new EmailVerificationService.AccountMail("customer@example.test", "fixture", RESET_PASSWORD)))
                .doesNotThrowAnyException();
        verify(sender).send(any(SimpleMailMessage.class));
    }

    @ParameterizedTest
    @ValueSource(strings = {"http://store.example.test", "https://user@store.example.test", "https://store.example.test?token=foo", "https://store.example.test#fragment", "https:"})
    void rejectsInvalidAccountLinks(String url) {
        assertThatThrownBy(() -> smtp(mock(org.springframework.mail.javamail.JavaMailSender.class), url))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
