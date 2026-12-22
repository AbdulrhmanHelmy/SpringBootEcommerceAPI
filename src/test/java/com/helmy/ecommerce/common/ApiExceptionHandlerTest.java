package com.helmy.ecommerce.common;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import static org.assertj.core.api.Assertions.assertThat;

class ApiExceptionHandlerTest {
    @Test
    void unexpectedFailuresReturnNeutralInternalServerError() {
        var response = new ApiExceptionHandler().unexpected(new IllegalStateException("private diagnostic fixture"));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().code()).isEqualTo("INTERNAL_SERVER_ERROR");
        assertThat(response.getBody().message()).isEqualTo("Request failed").doesNotContain("private diagnostic fixture");
        assertThat(response.getBody().data()).isNull();
    }
}
