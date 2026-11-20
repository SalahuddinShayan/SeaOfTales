-- Initial MySQL schema snapshot captured from the development schema on 2026-10-30.
-- Preserves existing table definitions, indexes, constraints, engines, and collations.
-- Source database defaults: CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci.
-- Runtime AUTO_INCREMENT counters and table data are intentionally excluded.

CREATE TABLE `chapter_editions` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `chapter_id` bigint NOT NULL,
  `content` longtext COLLATE utf8mb4_unicode_ci NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `title` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `content_version` bigint DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `chapter_entitlements` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `buyer_user_id` bigint NOT NULL,
  `chapter_id` bigint NOT NULL,
  `cumulative_price_credits` bigint NOT NULL,
  `granted_at` datetime(6) NOT NULL,
  `original_price` bigint NOT NULL,
  `purchase_id` bigint NOT NULL,
  `reconciled_edition_id` bigint NOT NULL,
  `reconciled_edition_version` bigint NOT NULL,
  `reconciled_price` bigint NOT NULL,
  `reconciled_version` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL,
  `version` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_chapter_entitlement_user_chapter` (`buyer_user_id`,`chapter_id`),
  UNIQUE KEY `UK182gkvejfacps0014pkpm68a0` (`purchase_id`),
  KEY `ix_chapter_entitlement_chapter` (`chapter_id`,`buyer_user_id`),
  CONSTRAINT `ck_chapter_entitlement_reconciled_prices` CHECK (((`original_price` > 0) and (`cumulative_price_credits` >= 0) and (`reconciled_price` > 0)))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `chapter_price_adjustments` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `chapter_id` bigint NOT NULL,
  `content_hash` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `credited_amount` bigint NOT NULL,
  `currency_id` enum('PLATFORM_CREDIT') COLLATE utf8mb4_unicode_ci NOT NULL,
  `edition_id` bigint NOT NULL,
  `edition_version` bigint NOT NULL,
  `entitlement_id` bigint NOT NULL,
  `idempotency_key` varchar(120) COLLATE utf8mb4_unicode_ci NOT NULL,
  `ledger_entry_id` bigint NOT NULL,
  `new_price` bigint NOT NULL,
  `previous_edition_id` bigint NOT NULL,
  `previous_edition_version` bigint NOT NULL,
  `previous_price` bigint NOT NULL,
  `previous_version` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL,
  `purchase_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_chapter_adjustment_entitlement_version` (`entitlement_id`,`edition_version`),
  UNIQUE KEY `UKd7u1j09kw7ewbeoywipi56pqb` (`idempotency_key`),
  UNIQUE KEY `UKhv6ejxtc9uhcb0f3bf99s6aib` (`ledger_entry_id`),
  KEY `ix_chapter_adjustment_chapter` (`chapter_id`,`created_at`,`id`),
  CONSTRAINT `ck_chapter_adjustment_positive_credit` CHECK (((`credited_amount` > 0) and (`previous_price` > `new_price`)))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `chapter_price_reconciliations` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `chapter_id` bigint NOT NULL,
  `content_hash` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `edition_id` bigint NOT NULL,
  `edition_version` bigint NOT NULL,
  `last_entitlement_id` bigint NOT NULL,
  `new_price` bigint NOT NULL,
  `status` varchar(16) COLLATE utf8mb4_unicode_ci NOT NULL,
  `attempt_count` int DEFAULT NULL,
  `cycle_attempt_count` int DEFAULT NULL,
  `last_error` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `last_failure_at` datetime(6) DEFAULT NULL,
  `next_attempt_at` datetime(6) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_chapter_reconciliation_version` (`chapter_id`,`edition_version`),
  KEY `ix_chapter_reconciliation_status` (`status`,`id`),
  KEY `ix_chapter_reconciliation_status_retry` (`status`,`next_attempt_at`,`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `chapter_purchases` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `amount_charged` bigint NOT NULL,
  `buyer_user_id` bigint NOT NULL,
  `chapter_id` bigint NOT NULL,
  `chapter_number` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `chapter_title` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `content_hash` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `currency_id` enum('PLATFORM_CREDIT') COLLATE utf8mb4_unicode_ci NOT NULL,
  `edition_id` bigint NOT NULL,
  `edition_updated_at` datetime(6) NOT NULL,
  `edition_version` bigint NOT NULL,
  `idempotency_key` varchar(120) COLLATE utf8mb4_unicode_ci NOT NULL,
  `novel_id` bigint NOT NULL,
  `status` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL,
  `wallet_ledger_entry_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_chapter_purchase_buyer_key` (`buyer_user_id`,`idempotency_key`),
  UNIQUE KEY `uk_chapter_purchase_ledger` (`wallet_ledger_entry_id`),
  KEY `ix_chapter_purchase_chapter` (`chapter_id`,`buyer_user_id`),
  CONSTRAINT `ck_chapter_purchase_positive_amount` CHECK ((`amount_charged` > 0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `chapter_sources` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `chapter_id` bigint NOT NULL,
  `content` longtext COLLATE utf8mb4_unicode_ci NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `title` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `chapter_translations` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `chapter_id` bigint NOT NULL,
  `content` longtext COLLATE utf8mb4_unicode_ci NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `title` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `validation_issues` longtext COLLATE utf8mb4_unicode_ci,
  `validation_status` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_chapter_translation_chapter` (`chapter_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `chapters` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `chapter_number` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `novel_id` bigint NOT NULL,
  `state` enum('EARLY_ACCESS_AD_WALL','EARLY_ACCESS_PAYWALL','EDITED','RELEASED','UPLOADED','WAITING_EDIT','WAITING_TRANSLATION') COLLATE utf8mb4_unicode_ci NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `access_state` enum('EARLY_ACCESS_AD_WALL','EARLY_ACCESS_PAYWALL','RELEASED') COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `temporarily_unavailable` bit(1) DEFAULT NULL,
  `unavailability_reason` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `comment_reports` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `category` enum('ABUSE','HARASSMENT','OTHER','SEXUAL_CONTENT','SPAM','SPOILERS') COLLATE utf8mb4_unicode_ci NOT NULL,
  `comment_id` bigint NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `resolved_at` datetime(6) DEFAULT NULL,
  `resolver_user_id` bigint DEFAULT NULL,
  `status` enum('ACTIONED','DISMISSED','PENDING') COLLATE utf8mb4_unicode_ci NOT NULL,
  `user_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_comment_report_user_comment` (`user_id`,`comment_id`),
  KEY `ix_comment_report_status_created` (`status`,`created_at`,`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `comment_votes` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `comment_id` bigint NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `user_id` bigint NOT NULL,
  `vote_type` enum('DISLIKE','LIKE') COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_comment_vote_user_comment` (`user_id`,`comment_id`),
  KEY `ix_comment_vote_comment` (`comment_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `comments` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `author_user_id` bigint NOT NULL,
  `body` varchar(3000) COLLATE utf8mb4_unicode_ci NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `edited_at` datetime(6) DEFAULT NULL,
  `parent_comment_id` bigint DEFAULT NULL,
  `target_id` bigint NOT NULL,
  `target_type` enum('CHAPTER','NOVEL') COLLATE utf8mb4_unicode_ci NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `ix_comment_target_created` (`target_type`,`target_id`,`created_at`,`id`),
  KEY `ix_comment_target_parent_created` (`target_type`,`target_id`,`parent_comment_id`,`created_at`,`id`),
  KEY `ix_comment_parent_created` (`parent_comment_id`,`created_at`,`id`),
  KEY `ix_comment_author_created` (`author_user_id`,`created_at`,`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `contact_messages` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `email` varchar(254) COLLATE utf8mb4_unicode_ci NOT NULL,
  `message` varchar(10000) COLLATE utf8mb4_unicode_ci NOT NULL,
  `name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `status` enum('IN_PROGRESS','NEW','RESOLVED','SPAM') COLLATE utf8mb4_unicode_ci NOT NULL,
  `subject` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `email_otps` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `attempts` int NOT NULL,
  `code_hash` varchar(128) COLLATE utf8mb4_unicode_ci NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `email` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `expires_at` datetime(6) NOT NULL,
  `purpose` enum('AUTHOR_REGISTRATION','EDITOR_REGISTRATION','PASSWORD_RESET','REGISTRATION') COLLATE utf8mb4_unicode_ci NOT NULL,
  `used` bit(1) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `ix_otp_context` (`email`,`purpose`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `invitations` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `expires_at` datetime(6) NOT NULL,
  `token_hash` varchar(128) COLLATE utf8mb4_unicode_ci NOT NULL,
  `type` enum('AUTHOR','EDITOR') COLLATE utf8mb4_unicode_ci NOT NULL,
  `used` bit(1) NOT NULL,
  `used_at` datetime(6) DEFAULT NULL,
  `recipient_email` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `preferred_language` enum('ENGLISH','JAPANESE','KOREAN') COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `ix_invitation_token` (`token_hash`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `novels` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `author_username` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `cover_image` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `created_at` datetime(6) NOT NULL,
  `description` text COLLATE utf8mb4_unicode_ci,
  `source_language` enum('ENGLISH','JAPANESE','KOREAN') COLLATE utf8mb4_unicode_ci NOT NULL,
  `status` enum('COMPLETED','DROPPED','HIATUS','ONGOING','UPCOMING') COLLATE utf8mb4_unicode_ci NOT NULL,
  `title` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `pending_registrations` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `consumed` bit(1) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `email` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `expires_at` datetime(6) NOT NULL,
  `invitation_id` bigint DEFAULT NULL,
  `password_hash` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `preferred_language` enum('ENGLISH','JAPANESE','KOREAN') COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `type` enum('AUTHOR','EDITOR','READER') COLLATE utf8mb4_unicode_ci NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `username` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `profile_picture` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `ix_pending_email` (`email`),
  KEY `ix_pending_invitation` (`invitation_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `prompt_instructions` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `enabled` bit(1) NOT NULL,
  `instruction` longtext COLLATE utf8mb4_unicode_ci NOT NULL,
  `language` enum('ENGLISH','JAPANESE','KOREAN') COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `novel_id` bigint DEFAULT NULL,
  `priority` int NOT NULL,
  `scope` enum('GLOBAL','LANGUAGE','NOVEL') COLLATE utf8mb4_unicode_ci NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `reactions` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `reaction_type` enum('ANGRY','FIRE','LAUGH','LOVE','SAD','WOW') COLLATE utf8mb4_unicode_ci NOT NULL,
  `target_id` bigint NOT NULL,
  `target_type` enum('CHAPTER','NOVEL') COLLATE utf8mb4_unicode_ci NOT NULL,
  `user_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_reaction_user_target` (`user_id`,`target_type`,`target_id`),
  KEY `ix_reaction_target` (`target_type`,`target_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `reader_library` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `novel_id` bigint NOT NULL,
  `user_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_reader_library_user_novel` (`user_id`,`novel_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `terminology` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `enabled` bit(1) NOT NULL,
  `gender` enum('FEMALE','MALE','NOT_APPLICABLE','UNKNOWN') COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `language` enum('ENGLISH','JAPANESE','KOREAN') COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `notes` text COLLATE utf8mb4_unicode_ci,
  `novel_id` bigint DEFAULT NULL,
  `scope` enum('LANGUAGE','NOVEL') COLLATE utf8mb4_unicode_ci NOT NULL,
  `source_term` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `translated_term` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `type` enum('CHARACTER','OBJECT','ORGANIZATION','OTHER','PLACE','SPECIES','TECHNIQUE','TITLE') COLLATE utf8mb4_unicode_ci NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `name_style` enum('JAPANESE','KOREAN','WESTERN') COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `terminology_candidates` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `chapter_id` bigint NOT NULL,
  `chapter_number` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `gender` enum('FEMALE','MALE','NOT_APPLICABLE','UNKNOWN') COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `reviewed_at` datetime(6) DEFAULT NULL,
  `source_term` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `status` enum('APPROVED','REJECTED','UNREVIEWED') COLLATE utf8mb4_unicode_ci NOT NULL,
  `translated_term` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `type` enum('CHARACTER','OBJECT','ORGANIZATION','OTHER','PLACE','SPECIES','TECHNIQUE','TITLE') COLLATE utf8mb4_unicode_ci NOT NULL,
  `name_style` enum('JAPANESE','KOREAN','WESTERN') COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `notes` text COLLATE utf8mb4_unicode_ci,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `users` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `email` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `enabled` bit(1) NOT NULL,
  `last_login` datetime(6) DEFAULT NULL,
  `password_hash` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `profile_picture` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `role` enum('ADMIN','AUTHOR','EDITOR','READER') COLLATE utf8mb4_unicode_ci NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `username` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `preferred_language` enum('ENGLISH','JAPANESE','KOREAN') COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_users_username` (`username`),
  UNIQUE KEY `uk_users_email` (`email`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `wallet_accounts` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `balance` bigint NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `currency_id` enum('PLATFORM_CREDIT') COLLATE utf8mb4_unicode_ci NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `user_id` bigint NOT NULL,
  `version` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_wallet_user_currency` (`user_id`,`currency_id`),
  KEY `ix_wallet_user` (`user_id`),
  CONSTRAINT `ck_wallet_balance_nonnegative` CHECK ((`balance` >= 0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE `wallet_ledger_entries` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `actor_user_id` bigint DEFAULT NULL,
  `amount` bigint NOT NULL,
  `balance_after` bigint NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `currency_id` enum('PLATFORM_CREDIT') COLLATE utf8mb4_unicode_ci NOT NULL,
  `idempotency_key` varchar(120) COLLATE utf8mb4_unicode_ci NOT NULL,
  `transaction_type` enum('ADMINISTRATIVE_CREDIT','CHAPTER_PRICE_DECREASE_CREDIT','CHAPTER_PURCHASE_DEBIT','DEVELOPMENT_PROVISIONING_CREDIT','INTERNAL_DEBIT') COLLATE utf8mb4_unicode_ci NOT NULL,
  `user_id` bigint NOT NULL,
  `wallet_id` bigint NOT NULL,
  `credit_note` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `credit_reason` enum('INTERNAL_TESTING','OTHER','PROMOTIONAL_EVENT','SUPPORT_ADJUSTMENT') COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_wallet_ledger_idempotency` (`idempotency_key`),
  KEY `ix_wallet_ledger_history` (`wallet_id`,`created_at`,`id`),
  CONSTRAINT `ck_wallet_ledger_amount_sign` CHECK ((((`transaction_type` = _utf8mb4'DEVELOPMENT_PROVISIONING_CREDIT') and (`amount` > 0)) or ((`transaction_type` = _utf8mb4'INTERNAL_DEBIT') and (`amount` < 0)))),
  CONSTRAINT `ck_wallet_ledger_balance_nonnegative` CHECK ((`balance_after` >= 0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
