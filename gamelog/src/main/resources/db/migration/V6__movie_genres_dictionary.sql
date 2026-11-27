CREATE TABLE genres
(
    id   BIGINT       NOT NULL,
    name VARCHAR(255) NOT NULL,
    CONSTRAINT genres_pkey PRIMARY KEY (id)
);

INSERT INTO genres (id, name)
VALUES (28, 'Akcja'),
       (12, 'Przygodowy'),
       (16, 'Animacja'),
       (35, 'Komedia'),
       (80, 'Kryminał'),
       (99, 'Dokumentalny'),
       (18, 'Dramat'),
       (10751, 'Familijny'),
       (14, 'Fantasy'),
       (36, 'Historyczny'),
       (27, 'Horror'),
       (10402, 'Muzyczny'),
       (9648, 'Tajemnica'),
       (10749, 'Romans'),
       (878, 'Sci-Fi'),
       (10770, 'film TV'),
       (53, 'Thriller'),
       (10752, 'Wojenny'),
       (37, 'Western');

CREATE TABLE movie_genres
(
    movie_id BIGINT NOT NULL,
    genre_id BIGINT NOT NULL,
    CONSTRAINT movie_genres_pkey PRIMARY KEY (movie_id, genre_id),
    CONSTRAINT movie_genres_movie_fkey FOREIGN KEY (movie_id) REFERENCES movies (id) ON DELETE CASCADE,
    CONSTRAINT movie_genres_genre_fkey FOREIGN KEY (genre_id) REFERENCES genres (id)
);

CREATE INDEX movie_genres_genre_id_idx ON movie_genres (genre_id);

INSERT INTO movie_genres (movie_id, genre_id)
SELECT DISTINCT mg.movie_id, COALESCE(g.id, english.genre_id)
FROM movies_genres mg
         LEFT JOIN genres g ON g.name = mg.genre_name
         LEFT JOIN (VALUES ('Action', 28),
                           ('Adventure', 12),
                           ('Animation', 16),
                           ('Comedy', 35),
                           ('Crime', 80),
                           ('Documentary', 99),
                           ('Drama', 18),
                           ('Family', 10751),
                           ('History', 36),
                           ('Music', 10402),
                           ('Mystery', 9648),
                           ('Romance', 10749),
                           ('Science Fiction', 878),
                           ('TV Movie', 10770),
                           ('War', 10752)) AS english (genre_name, genre_id) ON english.genre_name = mg.genre_name
WHERE mg.genre_name IS NOT NULL;

DROP TABLE movies_genres;
