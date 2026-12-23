package com.helmy.ecommerce.common;

public record ApiResponse<T>(String message, T data) {
}
