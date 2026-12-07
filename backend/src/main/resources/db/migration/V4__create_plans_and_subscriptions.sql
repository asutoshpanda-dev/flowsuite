CREATE TABLE plans (
                       id BIGINT AUTO_INCREMENT PRIMARY KEY,
                       name VARCHAR(50) NOT NULL UNIQUE,
                       max_members INT NOT NULL,
                       max_projects INT NOT NULL
);

INSERT INTO plans (name, max_members, max_projects) VALUES
                                                        ('FREE', 3, 2),
                                                        ('PRO', 10, 10),
                                                        ('BUSINESS', 50, 100);

CREATE TABLE subscriptions (
                               id BIGINT AUTO_INCREMENT PRIMARY KEY,
                               workspace_id BIGINT NOT NULL UNIQUE,
                               plan_id BIGINT NOT NULL,
                               status VARCHAR(20) NOT NULL,
                               created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
                               CONSTRAINT chk_subscription_status CHECK (status IN ('ACTIVE', 'CANCELLED')),
                               CONSTRAINT fk_subscriptions_workspace FOREIGN KEY (workspace_id) REFERENCES workspaces (id) ON DELETE CASCADE,
                               CONSTRAINT fk_subscriptions_plan FOREIGN KEY (plan_id) REFERENCES plans (id)
);

-- Give every existing workspace a Free subscription
INSERT INTO subscriptions (workspace_id, plan_id, status)
SELECT w.id, p.id, 'ACTIVE'
FROM workspaces w
         CROSS JOIN plans p
WHERE p.name = 'FREE';