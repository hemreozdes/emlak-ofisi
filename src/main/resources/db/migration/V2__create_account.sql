-- V2 (S1-3): identity modulunun hesap tablosu.
CREATE TABLE account (
                         id            BIGINT       GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                         employee_id   BIGINT       NOT NULL,                       -- moduller arasi: yalnizca ID (JPA iliskisi yok, R3)
                         username      VARCHAR(50)  NOT NULL,
                         password_hash VARCHAR(100) NOT NULL,                       -- "{bcrypt}$2a$..." (~68 karakter); duz sifre ASLA
                         role          VARCHAR(20)  NOT NULL,
                         active        BOOLEAN      NOT NULL DEFAULT TRUE,
                         created_at    TIMESTAMPTZ  NOT NULL,
                         updated_at    TIMESTAMPTZ  NOT NULL,
                         version       BIGINT       NOT NULL DEFAULT 0,
                         CONSTRAINT uk_account_username UNIQUE (username),
                         CONSTRAINT uk_account_employee UNIQUE (employee_id),       -- bir calisanin en fazla bir hesabi
                         CONSTRAINT fk_account_employee FOREIGN KEY (employee_id)
                             REFERENCES employee (id),                              -- bilincli istisna: FK sema seviyesinde (butunluk)
                         CONSTRAINT ck_account_role CHECK (role IN ('ADMIN', 'EMPLOYEE')),
                         CONSTRAINT ck_account_username CHECK (username ~ '^[a-z0-9._-]{3,50}$') -- uygulama kurali veritabaninda da korunur
    );