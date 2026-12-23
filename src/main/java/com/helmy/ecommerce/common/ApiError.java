package com.helmy.ecommerce.common;

import org.slf4j.MDC;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.http.HttpStatus;
import java.util.List;

@Schema(name = "ApiError")
public record ApiError(String code, String message, Void data, String requestId, List<Violation> violations) {
    public record Violation(String field, String code) {
    }

    public static ApiError of(int status, String message, List<Violation> violations) {
        HttpStatus httpStatus = HttpStatus.resolve(status);
        String code = httpStatus == null ? "REQUEST_FAILED" : httpStatus.name();
        return new ApiError(code, message, null, MDC.get("requestId"), List.copyOf(violations));
    }

    public static ApiError of(int status, String message) {
        return of(status, message, List.of());
    }
}
