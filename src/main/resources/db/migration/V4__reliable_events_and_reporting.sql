CREATE TABLE notification_outbox (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    order_id BIGINT NOT NULL,
    event_type VARCHAR(40) NOT NULL,
    event_key VARCHAR(100) NOT NULL UNIQUE,
    status VARCHAR(16) NOT NULL,
    attempts INT NOT NULL,
    next_attempt_at DATETIME(6) NOT NULL,
    lease_until DATETIME(6),
    claim_token VARCHAR(36),
    failure_code VARCHAR(40),
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    FOREIGN KEY (user_id) REFERENCES user(id),
    FOREIGN KEY (order_id) REFERENCES orders(id),
    CHECK (attempts >= 0),
    CHECK (event_type IN ('ORDER_CREATED','ORDER_PROCESSING','ORDER_SHIPPED','ORDER_DELIVERED','ORDER_CANCELED','ORDER_RETURNED','PAYMENT_CONFIRMED','PAYMENT_REFUNDED')),
    CHECK (status IN ('PENDING','PROCESSING','DELIVERED','DEAD')),
    CHECK ((status='PROCESSING' AND lease_until IS NOT NULL AND claim_token IS NOT NULL)
        OR (status<>'PROCESSING' AND lease_until IS NULL AND claim_token IS NULL)),
    INDEX ix_outbox_due(status,next_attempt_at,id),
    INDEX ix_outbox_lease(status,lease_until,id)
);
CREATE TABLE customer_notification (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    outbox_id BIGINT NOT NULL UNIQUE,
    user_id BIGINT NOT NULL,
    order_id BIGINT NOT NULL,
    event_type VARCHAR(40) NOT NULL,
    read_at DATETIME(6),
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    FOREIGN KEY (outbox_id) REFERENCES notification_outbox(id),
    FOREIGN KEY (user_id) REFERENCES user(id),
    INDEX ix_notification_user_id(user_id,id),
    INDEX ix_notification_user_read(user_id,read_at)
);
CREATE TABLE audit_entry (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    actor_id BIGINT,
    action VARCHAR(64) NOT NULL,
    resource_type VARCHAR(40) NOT NULL,
    resource_id BIGINT NOT NULL,
    occurred_at DATETIME(6) NOT NULL,
    INDEX ix_audit_time(occurred_at,id),
    INDEX ix_audit_resource(resource_type,resource_id,id)
);
ALTER TABLE payment ADD settled_at DATETIME(6), ADD refunded_at DATETIME(6),
    ADD INDEX ix_payment_settled(settled_at,currency,method),
    ADD INDEX ix_payment_refunded(refunded_at,currency,method);
UPDATE payment SET settled_at=date WHERE status IN ('PAID','REFUNDED');
UPDATE payment SET refunded_at=updated_at WHERE status='REFUNDED';
CREATE INDEX ix_order_created_status ON orders(created_at,order_status);
