CREATE TABLE invitations (
                             id BIGINT AUTO_INCREMENT PRIMARY KEY,
                             workspace_id BIGINT NOT NULL,
                             invited_by_user_id BIGINT NOT NULL,
                             email VARCHAR(255) NOT NULL,
                             role VARCHAR(20) NOT NULL,
                             token_hash VARCHAR(64) NOT NULL,
                             expires_at DATETIME(6) NOT NULL,
                             accepted_at DATETIME(6) NULL,
                             created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
                             CONSTRAINT uk_invitations_token_hash UNIQUE (token_hash),
                             CONSTRAINT ck_invitations_role CHECK (role IN ('ADMIN', 'MEMBER')),
                             CONSTRAINT fk_invitations_workspace FOREIGN KEY (workspace_id) REFERENCES workspaces (id) ON DELETE CASCADE,
                             CONSTRAINT fk_invitations_invited_by FOREIGN KEY (invited_by_user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;