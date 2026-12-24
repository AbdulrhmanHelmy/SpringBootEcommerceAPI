package com.helmy.ecommerce.notification;

public enum NotificationType {
    ORDER_CREATED("Order placed"),
    ORDER_PROCESSING("Order processing"),
    ORDER_SHIPPED("Order shipped"),
    ORDER_DELIVERED("Order delivered"),
    ORDER_CANCELED("Order canceled"),
    ORDER_RETURNED("Order returned"),
    PAYMENT_CONFIRMED("Payment confirmed"),
    PAYMENT_REFUNDED("Payment refunded");

    private final String message;

    NotificationType(String message) {
        this.message = message;
    }

    public String message() {
        return message;
    }
}
