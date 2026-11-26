ALTER TABLE games
    ADD CONSTRAINT games_igdb_id_key UNIQUE (igdb_id);

ALTER TABLE movies
    ADD CONSTRAINT movies_tmdb_id_key UNIQUE (tmdb_id);

ALTER TABLE tv_shows
    ADD CONSTRAINT tv_shows_tmdb_id_key UNIQUE (tmdb_id);
