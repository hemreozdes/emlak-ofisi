-- V1 (S1-2): employee modulunun tablosu. Sema yalnizca Flyway ile degisir; Hibernate yalnizca dogrular.
CREATE TABLE employee (
                          id          BIGINT       GENERATED ALWAYS AS IDENTITY PRIMARY KEY, -- veritabani uretir; uygulama id atamaz
                          first_name  VARCHAR(100) NOT NULL,
                          last_name   VARCHAR(100) NOT NULL,
                          email       VARCHAR(254) NOT NULL,                                 -- her zaman kucuk harf saklanir (uygulama normalize eder)
                          active      BOOLEAN      NOT NULL DEFAULT TRUE,                    -- silme yok, pasiflestirme var
                          created_at  TIMESTAMPTZ  NOT NULL,                                 -- UTC (Clock'tan)
                          updated_at  TIMESTAMPTZ  NOT NULL,
                          version     BIGINT       NOT NULL DEFAULT 0,                       -- iyimser kilit (@Version)
                          CONSTRAINT uk_employee_email UNIQUE (email)                        -- yaris durumunda son guvence
);