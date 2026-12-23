package com.helmy.ecommerce.common;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

public final class ApiRoutes {
    public static final List<String> PUBLIC_AUTH = List.of("/auth/login", "/auth/register", "/auth/verify",
            "/auth/refresh", "/auth/verification/resend", "/auth/password/forgot", "/auth/password/reset");

    private ApiRoutes() {
    }

    public static String canonical(String path) {
        return path.startsWith("/v1/") ? path.substring(3) : path;
    }

    public static String[] aliases(String... paths) {
        return Arrays.stream(paths).flatMap(path -> Stream.of("/v1" + path, path)).toArray(String[]::new);
    }

    public static boolean isPublicAuth(String method, String path) {
        return "POST".equals(method) && PUBLIC_AUTH.contains(canonical(path));
    }

    public static boolean isAdmin(String path) {
        String route = canonical(path);
        return route.startsWith("/admin/") || route.equals("/orders/all") || route.startsWith("/orders/admin/") || route.startsWith("/payment/admin/")
                || route.equals("/product/admin") || route.startsWith("/product/admin/")
                || route.equals("/categories/admin") || route.startsWith("/categories/admin/");
    }

    public static boolean isPublicCatalog(String method, String path) {
        String route = canonical(path);
        return "GET".equals(method) && !isAdmin(path)
                && (route.equals("/product") || route.startsWith("/product/")
                || route.equals("/categories") || route.startsWith("/categories/"));
    }
}
