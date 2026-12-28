-- Kimwanyi SACCO database schema for MySQL 8.
-- This file is the source of truth: Hibernate only validates against it.

CREATE DATABASE IF NOT EXISTS kimwanyi_sacco
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE kimwanyi_sacco;

-- Members and administrators. Accounts are deactivated, never deleted.
CREATE TABLE users (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    username          VARCHAR(60)  UNIQUE,          -- administrators only
    national_id       VARCHAR(30)  UNIQUE,          -- members only
    membership_number VARCHAR(20)  UNIQUE,          -- members only
    full_name         VARCHAR(120) NOT NULL,
    gender            VARCHAR(10),
    phone_number      VARCHAR(20),
    email             VARCHAR(120),
    password_hash     VARCHAR(255) NOT NULL,
    status            VARCHAR(255) NOT NULL DEFAULT 'ACTIVE',
    role              VARCHAR(20)  NOT NULL,
    created_at        DATETIME(6)  NOT NULL,
    updated_at        DATETIME(6)  NOT NULL,
    CONSTRAINT chk_user_status CHECK (status IN ('ACTIVE', 'DEACTIVATED')),
    CONSTRAINT chk_user_role CHECK (
        (role = 'ROLE_ADMIN' AND username IS NOT NULL)
        OR (role = 'ROLE_MEMBER' AND national_id IS NOT NULL AND membership_number IS NOT NULL)),
    INDEX idx_user_email (email)
) ENGINE=InnoDB;

-- One account per member. The balance is stored so that it can be read without
-- adding up the ledger; "version" stops two simultaneous updates from
-- overwriting each other.
CREATE TABLE savings_accounts (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id    BIGINT        NOT NULL UNIQUE,
    balance    DECIMAL(19,2) NOT NULL DEFAULT 0.00,
    version    BIGINT        NOT NULL DEFAULT 0,
    created_at DATETIME(6)   NOT NULL,
    updated_at DATETIME(6)   NOT NULL,
    CONSTRAINT fk_savings_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT chk_savings_balance CHECK (balance >= 0)
) ENGINE=InnoDB;

-- The savings ledger. Rows are added and never changed.
CREATE TABLE transactions (
    id                 BIGINT AUTO_INCREMENT PRIMARY KEY,
    savings_account_id BIGINT        NOT NULL,
    type               VARCHAR(20)   NOT NULL,
    amount             DECIMAL(19,2) NOT NULL,
    balance_after      DECIMAL(19,2) NOT NULL,
    description        VARCHAR(255),
    charge             DECIMAL(19,2) NOT NULL DEFAULT 0.00,
    receipt_no         VARCHAR(50),
    manager            VARCHAR(120),
    created_at         DATETIME(6)   NOT NULL,
    CONSTRAINT fk_transaction_account FOREIGN KEY (savings_account_id) REFERENCES savings_accounts (id),
    CONSTRAINT chk_transaction_type CHECK (type IN ('DEPOSIT', 'WITHDRAWAL')),
    CONSTRAINT chk_transaction_amount CHECK (amount > 0),
    INDEX idx_transaction_account_date (savings_account_id, created_at),
    INDEX idx_transaction_date (created_at)
) ENGINE=InnoDB;

CREATE TABLE loan_applications (
    id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id             BIGINT        NOT NULL,
    requested_amount    DECIMAL(19,2) NOT NULL,
    reason              VARCHAR(255),
    status              VARCHAR(20)   NOT NULL DEFAULT 'PENDING',
    applied_at          DATETIME(6)   NOT NULL,
    reviewed_at         DATETIME(6),
    reviewed_by_user_id BIGINT,
    rejection_reason    VARCHAR(255),
    CONSTRAINT fk_application_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_application_reviewer FOREIGN KEY (reviewed_by_user_id) REFERENCES users (id),
    CONSTRAINT chk_application_status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    CONSTRAINT chk_application_amount CHECK (requested_amount > 0),
    INDEX idx_application_user_status (user_id, status)
) ENGINE=InnoDB;

-- Created only when an application is approved.
CREATE TABLE loans (
    id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
    loan_application_id BIGINT        NOT NULL UNIQUE,
    user_id             BIGINT        NOT NULL,
    principal           DECIMAL(19,2) NOT NULL,
    interest_amount     DECIMAL(19,2) NOT NULL,
    total_repayable     DECIMAL(19,2) NOT NULL,
    remaining_balance   DECIMAL(19,2) NOT NULL,
    status              VARCHAR(20)   NOT NULL DEFAULT 'ACTIVE',
    approved_by_user_id BIGINT        NOT NULL,
    approved_at         DATETIME(6)   NOT NULL,
    version             BIGINT        NOT NULL DEFAULT 0,
    CONSTRAINT fk_loan_application FOREIGN KEY (loan_application_id) REFERENCES loan_applications (id),
    CONSTRAINT fk_loan_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_loan_approver FOREIGN KEY (approved_by_user_id) REFERENCES users (id),
    CONSTRAINT chk_loan_status CHECK (status IN ('ACTIVE', 'REPAID')),
    CONSTRAINT chk_loan_balance CHECK (remaining_balance >= 0),
    INDEX idx_loan_user_status (user_id, status)
) ENGINE=InnoDB;

CREATE TABLE loan_repayments (
    id      BIGINT AUTO_INCREMENT PRIMARY KEY,
    loan_id BIGINT        NOT NULL,
    amount  DECIMAL(19,2) NOT NULL,
    paid_at DATETIME(6)   NOT NULL,
    CONSTRAINT fk_repayment_loan FOREIGN KEY (loan_id) REFERENCES loans (id),
    CONSTRAINT chk_repayment_amount CHECK (amount > 0)
) ENGINE=InnoDB;

-- The audit trail. actor_type: A = administrator, M = member, U = unknown.
CREATE TABLE system_logs (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    ip_address VARCHAR(45),
    action     TEXT        NOT NULL,
    actor_name VARCHAR(120),
    status     VARCHAR(20) NOT NULL,
    actor_type VARCHAR(1),
    created_at DATETIME(6) NOT NULL,
    INDEX idx_log_date (created_at)
) ENGINE=InnoDB;
