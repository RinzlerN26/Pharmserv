CREATE TABLE medicine (
    id              INT          NOT NULL AUTO_INCREMENT,
    name            VARCHAR(255) NOT NULL,
    company_name    VARCHAR(255) NOT NULL,
    low_stock_limit INT          NOT NULL DEFAULT 10,
    user_id         INT          NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_medicine_user_name_company UNIQUE (user_id, name, company_name),
    CONSTRAINT ck_medicine_low_stock_limit CHECK (low_stock_limit >= 0),
    CONSTRAINT fk_medicine_user FOREIGN KEY (user_id) REFERENCES `user` (id) ON DELETE CASCADE
);

CREATE TABLE medicine_batch (
    id            INT            NOT NULL AUTO_INCREMENT,
    medicine_id   INT            NOT NULL,
    batch_number  VARCHAR(50)    NOT NULL,
    dealer_name   VARCHAR(255)   NOT NULL,
    purchase_rate DECIMAL(10, 2) NOT NULL,
    expiry_date   DATE,
    quantity      INT            NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    CONSTRAINT uk_batch_medicine_number UNIQUE (medicine_id, batch_number),
    CONSTRAINT ck_batch_quantity CHECK (quantity >= 0),
    CONSTRAINT fk_batch_medicine FOREIGN KEY (medicine_id) REFERENCES medicine (id) ON DELETE CASCADE
);

CREATE TABLE stock_movement (
    id              BIGINT      NOT NULL AUTO_INCREMENT,
    batch_id        INT         NOT NULL,
    type            ENUM ('ADJUSTMENT', 'OPENING', 'PURCHASE', 'SALE') NOT NULL,
    quantity_change INT         NOT NULL,
    quantity_after  INT         NOT NULL,
    reason          VARCHAR(255),
    created_at      DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_movement_batch FOREIGN KEY (batch_id) REFERENCES medicine_batch (id) ON DELETE CASCADE
);

-- Entries with the same name and company become one medicine.
INSERT INTO medicine (name, company_name, user_id)
SELECT MIN(entry.clean_name), MIN(entry.clean_company), entry.user_id
FROM (
    SELECT id,
           user_id,
           COALESCE(NULLIF(TRIM(medicine_name), ''), 'Unknown medicine') AS clean_name,
           COALESCE(NULLIF(TRIM(company_name), ''), 'Unknown company')   AS clean_company
    FROM pharma
) entry
GROUP BY entry.user_id, entry.clean_name, entry.clean_company
ORDER BY MIN(entry.id);

INSERT INTO medicine_batch (medicine_id, batch_number, dealer_name, purchase_rate, expiry_date, quantity)
SELECT m.id,
       CONCAT('OLD-', p.id),
       COALESCE(NULLIF(TRIM(p.dealer_name), ''), 'Unknown dealer'),
       p.purchase_rate,
       p.expiry_date,
       0
FROM pharma p
JOIN medicine m
    ON m.user_id = p.user_id
    AND m.name = COALESCE(NULLIF(TRIM(p.medicine_name), ''), 'Unknown medicine')
    AND m.company_name = COALESCE(NULLIF(TRIM(p.company_name), ''), 'Unknown company')
ORDER BY p.id;

INSERT INTO stock_movement (batch_id, type, quantity_change, quantity_after, reason, created_at)
SELECT id, 'OPENING', 0, 0, 'Moved from old entries', UTC_TIMESTAMP(6)
FROM medicine_batch
ORDER BY id;