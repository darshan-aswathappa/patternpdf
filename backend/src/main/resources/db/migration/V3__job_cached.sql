-- Phase 2: jobs answered from the result cache are marked, so the UI and logs can show it.

ALTER TABLE job ADD COLUMN cached BOOLEAN NOT NULL DEFAULT FALSE;
