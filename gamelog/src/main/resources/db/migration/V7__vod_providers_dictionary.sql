CREATE TABLE vod_providers
(
    id        BIGINT       NOT NULL,
    name      VARCHAR(255) NOT NULL,
    logo_path VARCHAR(255),
    CONSTRAINT vod_providers_pkey PRIMARY KEY (id)
);

INSERT INTO vod_providers (id, name, logo_path)
VALUES (8, 'Netflix', '/rK1KljqmbvO9HQa1PBFLILWah72.png'),
       (337, 'Disney Plus', '/5eZ872CghnHFLB1j8grszbrx0dx.png'),
       (1899, 'HBO Max', '/skypuy7SXuugIQeYg0IglmzoKaS.png'),
       (119, 'Amazon Prime Video', '/gMZdpavHmxFNnLpMHwVxfqeux2g.png'),
       (1773, 'SkyShowtime', '/ube1pVpP3FklRkeyQjlDkkC3tL2.png'),
       (350, 'Apple TV', '/v9SnyvYt0U3KGgBH3Sbh3z4yODe.png'),
       (2363, 'Polsat Box Go', '/en9BC8BR1Sm0lNdKhHkw5hWqvSH.png'),
       (2214, 'CDA Premium', '/19i0ihHvFzvK0GF5qQ6Wc4UnkOf.png'),
       (2101, 'CANAL+', '/sCJWqnuSssjoIvfiaERv2u5YPa6.png'),
       (2557, 'Cinobo', '/uLRNGzfMYnWAsEPbfi6plFW8ehc.png'),
       (505, 'Player', '/8mtdz2Y3NW5NfiSZiBFhngFSy3S.png'),
       (2658, 'TVP', '/ecD9N4OCkxZBuGNlYkQRix34Ing.png'),
       (2243, 'Apple TV Amazon Channel', '/giKLP7saeUA0WykEPRyZUcOVv92.png'),
       (2801, 'Sky Showtime Amazon Channel', '/mMqTPUzGxa6vyi36qcwDH6LKslT.png'),
       (588, 'MGM Amazon Channel', '/yAWdNyJunfCeyIR14tSE9fEFF3i.png'),
       (2358, 'Lionsgate+ Amazon Channel', '/1356slxu4QrHOMrEVDKHJXRo5sW.png'),
       (681, 'Film Total Amazon Channel', '/hpP4OGK0pqdD1Z0TVkevbKR2eIZ.png'),
       (11, 'MUBI', '/k7iSlvgWzZuO4zU5PcBjhABMuia.png'),
       (201, 'MUBI Amazon Channel', '/w1hl8HszsPf5aAGT0mVY0O6LYP4.png'),
       (1736, 'Shadowz Amazon Channel', '/ds5Gvv5tN46cuRCkb8zPXZ5UABD.png'),
       (701, 'FILMBOX+ Stream', '/AdXuRQPnQxT2Bl2K3BYKUhIyUrH.png'),
       (2669, 'Pilot WP', '/1VxmGpd4KF1m74zYo4CXQEqk3Q2.png');

CREATE TABLE movie_vod_providers
(
    movie_id    BIGINT NOT NULL,
    provider_id BIGINT NOT NULL,
    CONSTRAINT movie_vod_providers_pkey PRIMARY KEY (movie_id, provider_id),
    CONSTRAINT movie_vod_providers_movie_fkey FOREIGN KEY (movie_id) REFERENCES movies (id) ON DELETE CASCADE,
    CONSTRAINT movie_vod_providers_provider_fkey FOREIGN KEY (provider_id) REFERENCES vod_providers (id)
);

CREATE INDEX movie_vod_providers_provider_id_idx ON movie_vod_providers (provider_id);

INSERT INTO movie_vod_providers (movie_id, provider_id)
SELECT DISTINCT old.movie_id, vp.id
FROM movies_vod_providers old
         LEFT JOIN vod_providers vp ON vp.name = split_part(old.provider_name, ';', 2)
WHERE old.provider_name IS NOT NULL;

DROP TABLE movies_vod_providers;

ALTER TABLE tv_show_vod_providers RENAME TO tv_show_vod_providers_old;

CREATE TABLE tv_show_vod_providers
(
    tv_show_id  BIGINT NOT NULL,
    provider_id BIGINT NOT NULL,
    CONSTRAINT tv_show_vod_providers_pkey PRIMARY KEY (tv_show_id, provider_id),
    CONSTRAINT tv_show_vod_providers_tv_show_fkey FOREIGN KEY (tv_show_id) REFERENCES tv_shows (id) ON DELETE CASCADE,
    CONSTRAINT tv_show_vod_providers_provider_fkey FOREIGN KEY (provider_id) REFERENCES vod_providers (id)
);

CREATE INDEX tv_show_vod_providers_provider_id_idx ON tv_show_vod_providers (provider_id);

INSERT INTO tv_show_vod_providers (tv_show_id, provider_id)
SELECT DISTINCT old.tv_show_id, vp.id
FROM tv_show_vod_providers_old old
         LEFT JOIN vod_providers vp ON vp.name = split_part(old.provider, ';', 2)
WHERE old.provider IS NOT NULL;

DROP TABLE tv_show_vod_providers_old;
