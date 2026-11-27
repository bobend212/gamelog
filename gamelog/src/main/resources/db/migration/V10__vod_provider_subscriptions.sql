ALTER TABLE vod_providers
    ADD COLUMN subscribed BOOLEAN NOT NULL DEFAULT false;
