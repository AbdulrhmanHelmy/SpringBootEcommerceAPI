package com.helmy.ecommerce.auth;

import tools.jackson.databind.ObjectMapper;
import com.helmy.ecommerce.user.UserProfile;
import com.helmy.ecommerce.user.Role;
import com.helmy.ecommerce.payment.Payment;
import com.helmy.ecommerce.user.User;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

class SerializationTest {
    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void profileAndEntityNeverExposePassword() throws Exception {
        User user = new User(1L, "user@example.test", "hash-fixture", Role.USER);
        user.setUsername("Customer");
        String entity = mapper.writeValueAsString(user);
        String profile = mapper.writeValueAsString(UserProfile.from(user));
        assertThat(entity).doesNotContain("hash-fixture", "password");
        assertThat(profile).contains("Customer").doesNotContain("hash-fixture", "password", "authorities");
        assertThat(user.toString()).doesNotContain("hash-fixture");
    }

    @Test
    void paymentAndRequestDiagnosticsCannotExposeCredentials() throws Exception {
        User user = new User(1L, "user@example.test", "hash-fixture", Role.USER);
        Payment payment = new Payment();
        payment.setUser(user);
        assertThat(mapper.writeValueAsString(payment)).doesNotContain("password", "hash-fixture", "user@example.test");
        AuthRequests.Login request = new AuthRequests.Login("user@example.test", "password-fixture");
        assertThat(request.toString()).doesNotContain("password-fixture");
        assertThat(mapper.writeValueAsString(request)).doesNotContain("password-fixture");
        assertThat(new TokenPair("access-fixture", "refresh-fixture", 900, "Bearer").toString())
                .doesNotContain("access-fixture", "refresh-fixture");
    }
}
