package com.helmy.ecommerce.reporting;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record CommerceReport(LocalDate from, LocalDate to, List<OrderCount> orders,
                             List<DailyPayment> payments, List<ProductSales> topProducts) {
    public record OrderCount(String status, long count) {}
    public record DailyPayment(LocalDate date, String currency, String method,
                               BigDecimal settled, BigDecimal refunded, BigDecimal net) {}
    public record ProductSales(Long productId, String currency, long units, BigDecimal grossLineValue) {}
}
