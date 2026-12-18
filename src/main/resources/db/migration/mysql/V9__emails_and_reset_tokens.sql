CREATE TABLE `sent_emails` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `deleted` bit NOT NULL,
  `deleted_at` datetime(6),
  `recipient_email` varchar(255) NOT NULL,
  `recipient_username` varchar(80) NULL,
  `email_type` varchar(32) NOT NULL,
  `subject` varchar(200) NOT NULL,
  `html_body` varchar(6000) NOT NULL,
  `action_url` varchar(500) NULL,
  `action_label` varchar(80) NULL,
  `delivery_status` varchar(32) NOT NULL,
  PRIMARY KEY (`id`),
  INDEX `ix_sent_emails_recipient` (`recipient_email`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE `password_reset_tokens` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `deleted` bit NOT NULL,
  `deleted_at` datetime(6),
  `token` varchar(64) NOT NULL UNIQUE,
  `user_id` bigint NOT NULL,
  `expires_at` datetime(6) NOT NULL,
  `status` varchar(20) NOT NULL,
  `used_at` datetime(6) NULL,
  PRIMARY KEY (`id`),
  CONSTRAINT `fk_reset_tokens_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`),
  INDEX `ix_reset_tokens_user_status` (`user_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
