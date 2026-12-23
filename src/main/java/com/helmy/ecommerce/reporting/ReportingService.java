package com.helmy.ecommerce.reporting;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

@Service
public class ReportingService {
    private final JdbcTemplate jdbc;

    public ReportingService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public CommerceReport report(LocalDate from, LocalDate to, int limit) {
        if (from == null || to == null || !from.isBefore(to) || ChronoUnit.DAYS.between(from, to) > 366
                || limit < 1 || limit > 50) {
            throw new IllegalArgumentException("Invalid report interval or product limit");
        }
        var start = from.atStartOfDay();
        var end = to.atStartOfDay();
        var orders = jdbc.query("""
                SELECT order_status, COUNT(*) AS total
                FROM orders WHERE created_at>=? AND created_at<?
                GROUP BY order_status ORDER BY order_status
                """, (row, index) -> new CommerceReport.OrderCount(row.getString("order_status"), row.getLong("total")), start, end);

        var payments = jdbc.query("""
                SELECT event_date,currency,method,SUM(settled) AS settled,SUM(refunded) AS refunded
                FROM (
                    SELECT DATE(settled_at) AS event_date, currency, COALESCE(method,'UNKNOWN') AS method,
                           amount AS settled, CAST(0 AS DECIMAL(19,2)) AS refunded
                    FROM payment WHERE settled_at>=? AND settled_at<?
                    UNION ALL
                    SELECT DATE(refunded_at),currency,COALESCE(method,'UNKNOWN'),CAST(0 AS DECIMAL(19,2)),amount
                    FROM payment WHERE refunded_at>=? AND refunded_at<?
                ) events
                GROUP BY event_date,currency,method ORDER BY event_date,currency,method
                """, (row, index) -> {
            var settled = row.getBigDecimal("settled");
            var refunded = row.getBigDecimal("refunded");
            return new CommerceReport.DailyPayment(row.getDate("event_date").toLocalDate(), row.getString("currency"),
                    row.getString("method"), settled, refunded, settled.subtract(refunded));
        }, start, end, start, end);

        var products = jdbc.query("""
                SELECT i.product_id,i.product_currency,SUM(i.quantity) AS units,SUM(i.price*i.quantity) AS gross
                FROM order_item i JOIN orders o ON o.id=i.order_id JOIN payment p ON p.order_id=o.id
                WHERE o.created_at>=? AND o.created_at<? AND p.status='PAID'
                    AND o.order_status NOT IN ('CANCELED','RETURNED')
                GROUP BY i.product_id,i.product_currency
                ORDER BY units DESC,i.product_id,i.product_currency LIMIT ?
                """, (row, index) -> new CommerceReport.ProductSales(row.getLong("product_id"),
                row.getString("product_currency"), row.getLong("units"), row.getBigDecimal("gross")), start, end, limit);
        return new CommerceReport(from, to, orders, payments, products);
    }
}
