ALTER TABLE `user`
    MODIFY user_email VARCHAR(255) NOT NULL,
    ADD CONSTRAINT uk_user_user_id UNIQUE (user_id),
    ADD CONSTRAINT uk_user_email UNIQUE (user_email);