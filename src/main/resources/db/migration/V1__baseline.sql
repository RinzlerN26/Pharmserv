CREATE TABLE `user` (
    id         INT          NOT NULL,
    user_name  VARCHAR(255),
    user_email VARCHAR(255),
    user_id    VARCHAR(20)  NOT NULL,
    user_pass  VARCHAR(255),
    role       ENUM ('ADMIN', 'USER') NOT NULL,
    PRIMARY KEY (id)
);

CREATE TABLE user_seq (
    next_val BIGINT
);

INSERT INTO user_seq (next_val) VALUES (1);

CREATE TABLE pharma (
    id            INT NOT NULL AUTO_INCREMENT,
    medicine_name VARCHAR(255),
    company_name  VARCHAR(255),
    purchase_rate INT,
    dealer_name   VARCHAR(255),
    expiry_date   DATE,
    user_id       INT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_pharma_user FOREIGN KEY (user_id) REFERENCES `user` (id) ON DELETE CASCADE
);