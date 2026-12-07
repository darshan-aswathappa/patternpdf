-- Phase 2: pipelines report which step is running, so polling clients and history can show it.

ALTER TABLE job ADD COLUMN current_step INTEGER CHECK (current_step >= 1);
ALTER TABLE job ADD COLUMN total_steps  INTEGER CHECK (total_steps >= 1);
ALTER TABLE job ADD COLUMN step_type    VARCHAR(64);
