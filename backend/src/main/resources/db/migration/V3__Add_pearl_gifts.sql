ALTER TABLE wallet_ledger_entries
    MODIFY COLUMN transaction_type ENUM(
        'ADMINISTRATIVE_CREDIT',
        'DEVELOPMENT_PROVISIONING_CREDIT',
        'INTERNAL_DEBIT',
        'CHAPTER_PURCHASE_DEBIT',
        'CHAPTER_PRICE_DECREASE_CREDIT',
        'PEARL_GIFT_DEBIT'
    ) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
    DROP CHECK ck_wallet_ledger_amount_sign,
    ADD CONSTRAINT ck_wallet_ledger_amount_sign CHECK (
        (
            transaction_type IN (
                'ADMINISTRATIVE_CREDIT',
                'DEVELOPMENT_PROVISIONING_CREDIT',
                'CHAPTER_PRICE_DECREASE_CREDIT'
            )
            AND amount > 0
        )
        OR
        (
            transaction_type IN (
                'INTERNAL_DEBIT',
                'CHAPTER_PURCHASE_DEBIT',
                'PEARL_GIFT_DEBIT'
            )
            AND amount < 0
        )
    );

CREATE TABLE pearl_gifts (
    id bigint NOT NULL AUTO_INCREMENT,
    sender_user_id bigint NOT NULL,
    recipient_author_user_id bigint NOT NULL,
    pearl_quantity bigint NOT NULL,
    seashells_spent bigint NOT NULL,
    source_type enum('AUTHOR_PROFILE', 'NOVEL', 'CHAPTER') COLLATE utf8mb4_unicode_ci NOT NULL,
    novel_id bigint DEFAULT NULL,
    chapter_id bigint DEFAULT NULL,
    wallet_ledger_entry_id bigint NOT NULL,
    idempotency_key varchar(80) COLLATE utf8mb4_unicode_ci NOT NULL,
    created_at datetime(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_pearl_gift_sender_key (sender_user_id, idempotency_key),
    UNIQUE KEY uk_pearl_gift_ledger_entry (wallet_ledger_entry_id),
    KEY ix_pearl_gift_recipient_created (recipient_author_user_id, created_at, id),
    KEY ix_pearl_gift_novel_created (novel_id, created_at, id),
    KEY ix_pearl_gift_chapter_created (chapter_id, created_at, id),
    CONSTRAINT ck_pearl_gift_positive_amount CHECK (pearl_quantity > 0 AND seashells_spent > 0),
    CONSTRAINT ck_pearl_gift_not_self CHECK (sender_user_id <> recipient_author_user_id),
    CONSTRAINT ck_pearl_gift_source CHECK (
        (source_type = 'AUTHOR_PROFILE' AND novel_id IS NULL AND chapter_id IS NULL)
        OR (source_type = 'NOVEL' AND novel_id IS NOT NULL AND chapter_id IS NULL)
        OR (source_type = 'CHAPTER' AND novel_id IS NOT NULL AND chapter_id IS NOT NULL)
    ),
    CONSTRAINT fk_pearl_gift_sender FOREIGN KEY (sender_user_id) REFERENCES users (id),
    CONSTRAINT fk_pearl_gift_author FOREIGN KEY (recipient_author_user_id) REFERENCES users (id),
    CONSTRAINT fk_pearl_gift_novel FOREIGN KEY (novel_id) REFERENCES novels (id),
    CONSTRAINT fk_pearl_gift_chapter FOREIGN KEY (chapter_id) REFERENCES chapters (id),
    CONSTRAINT fk_pearl_gift_ledger FOREIGN KEY (wallet_ledger_entry_id) REFERENCES wallet_ledger_entries (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
