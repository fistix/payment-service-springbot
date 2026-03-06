CREATE TABLE payment_intent (
    id VARCHAR(36) NOT NULL,
    amount BIGINT NOT NULL,
    currency VARCHAR(10) NOT NULL,
    customer_id VARCHAR(255) NOT NULL,
    description VARCHAR(1024) NULL,
    status VARCHAR(32) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    INDEX idx_payment_intent_customer_id (customer_id)
) ENGINE=InnoDB;

CREATE TABLE payment_transaction (
    id VARCHAR(36) NOT NULL,
    payment_intent_id VARCHAR(36) NOT NULL,
    provider VARCHAR(64) NOT NULL DEFAULT 'SIMULATED',
    provider_ref VARCHAR(64) NOT NULL,
    status VARCHAR(32) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_payment_transaction_intent
        FOREIGN KEY (payment_intent_id) REFERENCES payment_intent(id),
    INDEX idx_payment_transaction_intent_id (payment_intent_id)
) ENGINE=InnoDB;

CREATE TABLE idempotency_key (
    idempotency_key VARCHAR(128) NOT NULL,
    payment_intent_id VARCHAR(36) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (idempotency_key),
    CONSTRAINT fk_idempotency_key_intent
        FOREIGN KEY (payment_intent_id) REFERENCES payment_intent(id)
) ENGINE=InnoDB;
