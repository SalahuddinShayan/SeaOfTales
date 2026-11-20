-- Validate existing ledger rows before replacing the check.
-- An invalid row violates this temporary check and aborts the migration while
-- the original wallet ledger constraint remains in place.
DROP TEMPORARY TABLE IF EXISTS `_flyway_wallet_ledger_sign_preflight`;

CREATE TEMPORARY TABLE `_flyway_wallet_ledger_sign_preflight` (
    `valid` tinyint NOT NULL,
    CONSTRAINT `ck_flyway_wallet_ledger_sign_preflight` CHECK (`valid` = 1)
) ENGINE=InnoDB;

INSERT INTO `_flyway_wallet_ledger_sign_preflight` (`valid`)
SELECT 0
FROM wallet_ledger_entries
WHERE NOT (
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
            'CHAPTER_PURCHASE_DEBIT'
        )
        AND amount < 0
    )
)
LIMIT 1;

DROP TEMPORARY TABLE `_flyway_wallet_ledger_sign_preflight`;

ALTER TABLE wallet_ledger_entries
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
                'CHAPTER_PURCHASE_DEBIT'
            )
            AND amount < 0
        )
    );
