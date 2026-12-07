CREATE TABLE projects (
                          id BIGINT AUTO_INCREMENT PRIMARY KEY,
                          workspace_id BIGINT NOT NULL,
                          name VARCHAR(100) NOT NULL,
                          archived BOOLEAN NOT NULL DEFAULT FALSE,
                          created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
                          CONSTRAINT fk_projects_workspace FOREIGN KEY (workspace_id) REFERENCES workspaces (id) ON DELETE CASCADE,
                          INDEX idx_projects_workspace (workspace_id)
);

CREATE TABLE tasks (
                       id BIGINT AUTO_INCREMENT PRIMARY KEY,
                       workspace_id BIGINT NOT NULL,
                       project_id BIGINT NOT NULL,
                       title VARCHAR(200) NOT NULL,
                       status VARCHAR(20) NOT NULL,
                       assignee_user_id BIGINT NULL,
                       due_date DATE NULL,
                       created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
                       CONSTRAINT chk_task_status CHECK (status IN ('TODO', 'IN_PROGRESS', 'DONE')),
                       CONSTRAINT fk_tasks_workspace FOREIGN KEY (workspace_id) REFERENCES workspaces (id) ON DELETE CASCADE,
                       CONSTRAINT fk_tasks_project FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE CASCADE,
                       CONSTRAINT fk_tasks_assignee FOREIGN KEY (assignee_user_id) REFERENCES users (id) ON DELETE SET NULL,
                       INDEX idx_tasks_workspace (workspace_id)
);

CREATE TABLE audit_logs (
                            id BIGINT AUTO_INCREMENT PRIMARY KEY,
                            workspace_id BIGINT NOT NULL,
                            actor_user_id BIGINT NULL,
                            action VARCHAR(50) NOT NULL,
                            record_type VARCHAR(50) NOT NULL,
                            record_id BIGINT NOT NULL,
                            created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
                            CONSTRAINT fk_audit_workspace FOREIGN KEY (workspace_id) REFERENCES workspaces (id) ON DELETE CASCADE,
                            CONSTRAINT fk_audit_actor FOREIGN KEY (actor_user_id) REFERENCES users (id) ON DELETE SET NULL,
                            INDEX idx_audit_workspace (workspace_id, created_at)
);