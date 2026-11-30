DELETE FROM seasons WHERE tv_show_id IS NULL;

DELETE FROM seasons s
    USING tv_shows t
WHERE t.id = s.tv_show_id
  AND t.tracking_type = 'WISHLIST'
  AND s.watched_count = 0
  AND s.rating IS NULL;

ALTER TABLE seasons DROP CONSTRAINT fkh1pirq6juf6a9jpsxjtfbam6x;

ALTER TABLE seasons ALTER COLUMN tv_show_id SET NOT NULL;

ALTER TABLE seasons
    ADD CONSTRAINT seasons_tv_show_fkey FOREIGN KEY (tv_show_id) REFERENCES tv_shows (id) ON DELETE CASCADE;

ALTER TABLE seasons
    ADD CONSTRAINT seasons_tv_show_season_number_key UNIQUE (tv_show_id, season_number);

ALTER TABLE seasons
    ADD CONSTRAINT seasons_watched_count_check CHECK (watched_count BETWEEN 0 AND episode_count);

ALTER TABLE seasons
    ADD CONSTRAINT seasons_rating_check CHECK (rating BETWEEN 0 AND 10);

ALTER TABLE seasons DROP COLUMN updated_at;
