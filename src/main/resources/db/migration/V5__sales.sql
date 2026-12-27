CREATE TABLE sale (
    id              INT            NOT NULL AUTO_INCREMENT,
    user_id         INT            NOT NULL,
    medicine_id     INT            NOT NULL,
    quantity        INT            NOT NULL,
    unit_price      DECIMAL(10, 2) NOT NULL,
    idempotency_key VARCHAR(64)    NOT NULL,
    created_at      DATETIME(6)    NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_sale_user_key UNIQUE (user_id, idempotency_key),
    CONSTRAINT ck_sale_quantity CHECK (quantity > 0),
    CONSTRAINT fk_sale_user FOREIGN KEY (user_id) REFERENCES `user` (id) ON DELETE CASCADE,
    CONSTRAINT fk_sale_medicine FOREIGN KEY (medicine_id) REFERENCES medicine (id) ON DELETE CASCADE
);

CREATE TABLE sale_item (
    id            INT            NOT NULL AUTO_INCREMENT,
    sale_id       INT            NOT NULL,
    batch_id      INT            NOT NULL,
    quantity      INT            NOT NULL,
    purchase_rate DECIMAL(10, 2) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT ck_sale_item_quantity CHECK (quantity > 0),
    CONSTRAINT fk_sale_item_sale FOREIGN KEY (sale_id) REFERENCES sale (id) ON DELETE CASCADE,
    CONSTRAINT fk_sale_item_batch FOREIGN KEY (batch_id) REFERENCES medicine_batch (id) ON DELETE CASCADE
);