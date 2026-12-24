package com.helmy.ecommerce.configuration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockHttpServletRequest;
import static org.assertj.core.api.Assertions.*;

class CorsConfigTest {
    @Test
    void explicitOriginsIncludeCheckoutIdempotencyHeaderWithoutCredentials() {
        var source = new CorsConfig().corsConfigurationSource(" https://store.example.test, http://localhost:3000 ");
        var config = source.getCorsConfiguration(new MockHttpServletRequest("OPTIONS", "/v1/orders/checkout"));
        assertThat(config).isNotNull();
        assertThat(config.getAllowedOrigins()).containsExactly("https://store.example.test", "http://localhost:3000");
        assertThat(config.getAllowedHeaders()).contains("Idempotency-Key");
        assertThat(config.getAllowCredentials()).isFalse();
        assertThat(config.checkOrigin("https://other.example.test")).isNull();
        assertThat(config.checkOrigin("https://store.example.test")).isEqualTo("https://store.example.test");
    }

    @ParameterizedTest
    @ValueSource(strings = {"*", "https://*.example.test", "https://user@example.test", "https://example.test/path", "https://example.test?x=1", "https://example.test#fragment", "ftp://example.test", "localhost"})
    void refusesUnsafeOrMalformedOrigins(String origin) {
        assertThatThrownBy(() -> new CorsConfig().corsConfigurationSource(origin)).isInstanceOf(IllegalArgumentException.class);
    }
}
