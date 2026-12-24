package com.helmy.ecommerce.auth;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import com.helmy.ecommerce.user.Role;
import com.helmy.ecommerce.order.Order;
import com.helmy.ecommerce.user.User;
import com.helmy.ecommerce.order.OrderRepository;
import com.helmy.ecommerce.user.UserRepository;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import com.helmy.ecommerce.DatabaseMigrationTestConfiguration;
import org.springframework.context.annotation.Import;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(OutputCaptureExtension.class)
@SpringBootTest(properties = "spring.config.location=classpath:/application-test.properties")
@ActiveProfiles("test")
@Import(DatabaseMigrationTestConfiguration.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@EnabledIfEnvironmentVariable(named = "ECOMMERCE_TEST_MYSQL_URL",
        matches = "jdbc:mysql://127\\.0\\.0\\.1:[0-9]+/ecommerce_phase1_test")
class AuthenticationIntegrationTest {
    @DynamicPropertySource
    static void database(DynamicPropertyRegistry properties) {
        properties.add("spring.datasource.url", () -> System.getenv("ECOMMERCE_TEST_MYSQL_URL"));
        properties.add("spring.datasource.username", () -> System.getenv("ECOMMERCE_TEST_MYSQL_USERNAME"));
        properties.add("spring.datasource.password", () -> System.getenv("ECOMMERCE_TEST_MYSQL_PASSWORD"));
        properties.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
        properties.add("spring.flyway.enabled", () -> "true");
        properties.add("spring.flyway.clean-disabled", () -> "false");
        properties.add("spring.jpa.properties.hibernate.boot.allow_jdbc_metadata_access", () -> "true");
    }

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired UserRepository users;
    @Autowired AccountService userService;
    @Autowired EmailVerificationService verificationService;
    @Autowired SessionRepository sessionRepository;
    @Autowired EmailVerificationTokenRepository verificationTokens;
    @Autowired OrderRepository orders;
    @Autowired SessionService sessions;
    @Autowired PasswordEncoder encoder;
    @Autowired JwtService jwt;
    @MockitoBean JavaMailSender mailSender;

    @Test
    void registrationVerificationRotationLogoutAndRecovery(CapturedOutput output) throws Exception {
        String email = "customer-" + UUID.randomUUID() + "@example.test";
        String password = "fixture password 123";
        String replacement = "fixture replacement 456";
        Map<String, String> credentials = Map.of("email", email, "password", password);

        postJson("/auth/register", Map.of("email", email, "password", password, "username", "Customer"))
                .andExpect(status().isAccepted());
        User registered = users.findByEmailIgnoreCase(email).orElseThrow();
        assertThat(registered.getIsVerified()).isFalse();
        assertThat(registered.getPassword()).isNotEqualTo(password);
        assertThat(encoder.matches(password, registered.getPassword())).isTrue();
        postJson("/auth/login", credentials).andExpect(status().isUnauthorized());

        String verification = mailedToken();
        assertThat(verificationTokens.findAll()).anySatisfy(token ->
                assertThat(token.getTokenHash()).isEqualTo(TokenGenerator.digest(verification)));
        postJson("/auth/verify", Map.of("token", verification)).andExpect(status().isOk());
        postJson("/auth/verify", Map.of("token", verification)).andExpect(status().isBadRequest());
        assertThat(users.findById(registered.getId()).orElseThrow().getIsVerified()).isTrue();

        JsonNode pair = responseData(postJson("/auth/login", credentials)
                .andExpect(status().isOk()).andExpect(header().string("Cache-Control", "no-store")));
        String access = pair.get("accessToken").asString();
        String refresh = pair.get("refreshToken").asString();
        assertThat(sessionRepository.findAll()).anySatisfy(session ->
                assertThat(session.getRefreshTokenHash()).isEqualTo(TokenGenerator.digest(refresh)));
        mvc.perform(get("/user").header("Authorization", "Bearer " + access))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.username").value("Customer"))
                .andExpect(jsonPath("$.data.password").doesNotExist())
                .andExpect(header().doesNotExist("Set-Cookie"));

        JsonNode rotated = responseData(postJson("/auth/refresh", Map.of("token", refresh))
                .andExpect(status().isOk()));
        String newAccess = rotated.get("accessToken").asString();
        String newRefresh = rotated.get("refreshToken").asString();
        assertThat(newRefresh).isNotEqualTo(refresh);
        mvc.perform(get("/user").header("Authorization", "Bearer " + access)).andExpect(status().isUnauthorized());
        postJson("/auth/refresh", Map.of("token", refresh)).andExpect(status().isUnauthorized());
        mvc.perform(get("/user").header("Authorization", "Bearer " + newAccess)).andExpect(status().isUnauthorized());

        JsonNode loggedIn = responseData(postJson("/auth/login", credentials).andExpect(status().isOk()));
        mvc.perform(post("/auth/logout").header("Authorization", "Bearer " + loggedIn.get("accessToken").asString()))
                .andExpect(status().isNoContent());
        postJson("/auth/refresh", Map.of("token", loggedIn.get("refreshToken").asString()))
                .andExpect(status().isUnauthorized());

        JsonNode active = responseData(postJson("/auth/login", credentials).andExpect(status().isOk()));
        clearInvocations(mailSender);
        postJson("/auth/password/forgot", Map.of("email", email)).andExpect(status().isAccepted());
        String resetToken = mailedToken();
        postJson("/auth/verify", Map.of("token", resetToken)).andExpect(status().isBadRequest());
        postJson("/auth/password/reset", Map.of("token", resetToken, "password", replacement))
                .andExpect(status().isOk());
        postJson("/auth/password/reset", Map.of("token", resetToken, "password", password))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/user").header("Authorization", "Bearer " + active.get("accessToken").asString()))
                .andExpect(status().isUnauthorized());
        postJson("/auth/login", credentials).andExpect(status().isUnauthorized());
        postJson("/auth/login", Map.of("email", email, "password", replacement)).andExpect(status().isOk());
        assertThat(output.getAll()).doesNotContain(password, replacement, verification, resetToken, access, refresh);
    }

    @Test
    void authorizationCorsValidationAndMalformedToken() throws Exception {
        User owner = createVerifiedUser(Role.USER);
        User other = createVerifiedUser(Role.USER);
        User admin = createVerifiedUser(Role.ADMIN);
        Order order = new Order();
        order.setUser(owner);
        order.setTotalAmount(java.math.BigDecimal.valueOf(20));
        Long orderId = orders.saveAndFlush(order).getId();
        String ownerAccess = access(owner);
        String otherAccess = access(other);
        String adminAccess = access(admin);

        mvc.perform(get("/user")).andExpect(status().isUnauthorized());
        mvc.perform(get("/user").secure(true).header("Authorization", "Bearer " + ownerAccess))
                .andExpect(status().isOk())
                .andExpect(header().exists("Strict-Transport-Security"))
                .andExpect(header().string("Referrer-Policy", "no-referrer"));
        mvc.perform(get("/user").header("Authorization", "Bearer malformed"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.message").value("Invalid authentication credentials"));
        postJson("/auth/login", Map.of("email", "bad", "password", "")).andExpect(status().isBadRequest());
        mvc.perform(get("/orders/" + orderId).header("Authorization", "Bearer " + ownerAccess))
                .andExpect(status().isOk());
        mvc.perform(get("/orders/" + orderId).header("Authorization", "Bearer " + otherAccess))
                .andExpect(status().isForbidden());
        mvc.perform(put("/orders/" + orderId + "/cancel").header("Authorization", "Bearer " + otherAccess))
                .andExpect(status().isForbidden());
        mvc.perform(post("/payment/test").param("orderId", orderId.toString())
                        .header("Authorization", "Bearer " + otherAccess))
                .andExpect(status().isForbidden());
        mvc.perform(get("/orders/" + orderId).header("Authorization", "Bearer " + adminAccess))
                .andExpect(status().isOk());
        mvc.perform(get("/orders/all").header("Authorization", "Bearer " + ownerAccess))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/admin/verification/tokens/expired").header("Authorization", "Bearer " + ownerAccess))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/admin/verification/tokens/expired").header("Authorization", "Bearer " + adminAccess))
                .andExpect(status().isNoContent());
        mvc.perform(options("/auth/login").header("Origin", "https://store.example.test")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isOk()).andExpect(header().string("Access-Control-Allow-Origin", "https://store.example.test"));
        mvc.perform(options("/auth/login").header("Origin", "https://untrusted.example.test")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isForbidden());

        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.security[0].bearerAuth").isArray())
                .andExpect(jsonPath("$.paths['/auth/login'].post.security").isEmpty())
                .andExpect(jsonPath("$.paths['/auth/logout'].post['x-roles'][0]").value("USER"));

        owner.setIsActive(false);
        users.saveAndFlush(owner);
        mvc.perform(get("/user").header("Authorization", "Bearer " + ownerAccess)).andExpect(status().isUnauthorized());
    }

    @Test
    void simultaneousRefreshRejectsReplayAndRevokesSuccessor() throws Exception {
        User user = createVerifiedUser(Role.USER);
        TokenPair first = sessions.create(user.getId(), user.getPassword());
        CountDownLatch start = new CountDownLatch(1);
        Callable<TokenPair> rotate = () -> {
            start.await();
            try {
                return sessions.refresh(first.refreshToken());
            } catch (BadCredentialsException exception) {
                return null;
            }
        };
        try (var executor = Executors.newFixedThreadPool(2)) {
            var left = executor.submit(rotate);
            var right = executor.submit(rotate);
            start.countDown();
            TokenPair leftResult = left.get(20, TimeUnit.SECONDS);
            TokenPair rightResult = right.get(20, TimeUnit.SECONDS);
            assertThat((leftResult == null) ^ (rightResult == null)).isTrue();
            TokenPair successor = leftResult != null ? leftResult : rightResult;
            assertThatThrownBy(() -> sessions.refresh(successor.refreshToken()))
                    .isInstanceOf(BadCredentialsException.class);
            Long sessionId = Long.valueOf(jwt.parse(successor.accessToken()).getJWTID());
            assertThatThrownBy(() -> sessions.authenticate(user.getId(), sessionId))
                    .isInstanceOf(BadCredentialsException.class);
        }
    }

    @Test
    void accountRateLimitIsEnforcedByLoginEndpoint() throws Exception {
        String email = "unknown-" + UUID.randomUUID() + "@example.test";
        for (int attempt = 0; attempt < 8; attempt++) {
            mvc.perform(post("/auth/login").with(request -> {
                        request.setRemoteAddr("192.0.2.42");
                        return request;
                    }).contentType("application/json")
                    .content(mapper.writeValueAsString(Map.of("email", email, "password", "invalid-fixture"))))
                    .andExpect(status().isUnauthorized());
        }
        mvc.perform(post("/auth/login").with(request -> {
                    request.setRemoteAddr("192.0.2.43");
                    return request;
                }).contentType("application/json")
                .content(mapper.writeValueAsString(Map.of("email", email, "password", "invalid-fixture"))))
                .andExpect(status().isTooManyRequests()).andExpect(header().string("Retry-After", "60"));
    }

    @Test
    void concurrentRegistrationIsNeutralAndExpiredChallengeCannotBeRedeemed() throws Exception {
        String email = "duplicate-" + UUID.randomUUID() + "@example.test";
        var registration = new AuthRequests.Registration(email, "fixture password 123", "Customer");
        CountDownLatch start = new CountDownLatch(1);
        Callable<Void> create = () -> {
            start.await();
            userService.register(registration);
            return null;
        };
        try (var executor = Executors.newFixedThreadPool(2)) {
            var left = executor.submit(create);
            var right = executor.submit(create);
            start.countDown();
            left.get(20, TimeUnit.SECONDS);
            right.get(20, TimeUnit.SECONDS);
        }
        User user = users.findByEmailIgnoreCase(email).orElseThrow();
        assertThat(users.findAll().stream().filter(account -> email.equals(account.getEmail())).count()).isEqualTo(1);
        String token = mailedToken();
        var challenge = verificationTokens.findAll().stream()
                .filter(candidate -> TokenGenerator.digest(token).equals(candidate.getTokenHash())).findFirst().orElseThrow();
        challenge.setExpiryDate(LocalDateTime.now(ZoneOffset.UTC).minusMinutes(1));
        verificationTokens.saveAndFlush(challenge);
        postJson("/auth/verify", Map.of("token", token)).andExpect(status().isBadRequest());
        assertThat(users.findById(user.getId()).orElseThrow().getIsVerified()).isFalse();
    }

    @Test
    void expiredSessionCannotAuthenticateOrRefreshAndCanBeCleaned() {
        User user = createVerifiedUser(Role.USER);
        TokenPair pair = sessions.create(user.getId(), user.getPassword());
        Long sessionId = Long.valueOf(jwt.parse(pair.accessToken()).getJWTID());
        var session = sessionRepository.findById(sessionId).orElseThrow();
        session.setStartTime(LocalDateTime.now(ZoneOffset.UTC).minusMinutes(10));
        session.setEndTime(LocalDateTime.now(ZoneOffset.UTC).minusSeconds(1));
        sessionRepository.saveAndFlush(session);
        assertThatThrownBy(() -> sessions.authenticate(user.getId(), sessionId))
                .isInstanceOf(BadCredentialsException.class);
        assertThatThrownBy(() -> sessions.refresh(pair.refreshToken())).isInstanceOf(BadCredentialsException.class);
        sessions.deleteExpiredSessions();
        assertThat(sessionRepository.findById(sessionId)).isEmpty();
    }

    @Test
    void concurrentVerificationConsumesChallengeOnlyOnce() throws Exception {
        String email = "verification-" + UUID.randomUUID() + "@example.test";
        userService.register(new AuthRequests.Registration(email, "fixture password 123", "Customer"));
        String token = mailedToken();
        CountDownLatch start = new CountDownLatch(1);
        Callable<Boolean> redeem = () -> {
            start.await();
            try {
                verificationService.verifyToken(token);
                return true;
            } catch (IllegalArgumentException exception) {
                return false;
            }
        };
        try (var executor = Executors.newFixedThreadPool(2)) {
            var left = executor.submit(redeem);
            var right = executor.submit(redeem);
            start.countDown();
            assertThat(left.get(20, TimeUnit.SECONDS) ^ right.get(20, TimeUnit.SECONDS)).isTrue();
        }
        assertThat(users.findByEmailIgnoreCase(email).orElseThrow().getIsVerified()).isTrue();
    }

    private User createVerifiedUser(Role role) {
        User user = new User();
        user.setEmail(UUID.randomUUID() + "@example.test");
        user.setUsername("Test user");
        user.setPassword(encoder.encode("fixture password 123"));
        user.setRole(role);
        user.setIsVerified(true);
        return users.saveAndFlush(user);
    }

    private String access(User user) {
        return sessions.create(user.getId(), user.getPassword()).accessToken();
    }

    private String mailedToken() {
        ArgumentCaptor<SimpleMailMessage> message = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender, timeout(5000)).send(message.capture());
        return message.getValue().getText().split("\\n\\n")[1];
    }

    private ResultActions postJson(String path, Map<String, String> body) throws Exception {
        return mvc.perform(post(path).contentType("application/json").content(mapper.writeValueAsString(body)));
    }

    private JsonNode responseData(ResultActions result) throws Exception {
        return mapper.readTree(result.andReturn().getResponse().getContentAsString()).get("data");
    }
}
