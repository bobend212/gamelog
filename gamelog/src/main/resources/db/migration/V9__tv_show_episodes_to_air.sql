ALTER TABLE tv_shows
    ADD COLUMN last_episode_to_air_season INTEGER,
    ADD COLUMN last_episode_to_air_number INTEGER,
    ADD COLUMN last_episode_to_air_date   DATE,
    ADD COLUMN next_episode_to_air_season INTEGER,
    ADD COLUMN next_episode_to_air_number INTEGER,
    ADD COLUMN next_episode_to_air_date   DATE;
