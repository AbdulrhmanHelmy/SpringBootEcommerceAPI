package com.helmy.ecommerce.common;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

class ApiRoutesTest {
    @ParameterizedTest
    @ValueSource(strings = {"/v1/admin/notifications", "/payment/admin/3/reconcile", "/v1/orders/admin/1/status", "/v1/product/admin", "/categories/admin", "/orders/all"})
    void administrationIsNeverPublic(String path) {
        assertThat(ApiRoutes.isAdmin(path)).isTrue();
        assertThat(ApiRoutes.isPublicCatalog("GET", path)).isFalse();
    }

    @Test
    void versionedAndLegacyAliasesHaveEquivalentClassification() {
        assertThat(ApiRoutes.aliases("/product", "/orders")).containsExactly("/v1/product", "/product", "/v1/orders", "/orders");
        assertThat(ApiRoutes.isPublicCatalog("GET", "/v1/product/search")).isTrue();
        assertThat(ApiRoutes.isPublicCatalog("POST", "/product")).isFalse();
        assertThat(ApiRoutes.isPublicAuth("POST", "/v1/auth/login")).isTrue();
        assertThat(ApiRoutes.isPublicAuth("GET", "/auth/login")).isFalse();
        assertThat(ApiRoutes.isPublicAuth("POST", "/auth/logout")).isFalse();
    }
}
