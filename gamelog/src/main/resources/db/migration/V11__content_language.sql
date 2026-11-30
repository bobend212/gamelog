ALTER TABLE movies
    ADD COLUMN release_date_pl         DATE,
    ADD COLUMN digital_release_date    DATE,
    ADD COLUMN digital_release_date_pl DATE;

ALTER TABLE tv_shows
    ADD COLUMN original_name VARCHAR(255);

UPDATE tv_shows
SET original_name = name;

ALTER TABLE genres
    ADD COLUMN name_en VARCHAR(255);

UPDATE genres
SET name_en = english.name
FROM (VALUES (28, 'Action'),
             (12, 'Adventure'),
             (16, 'Animation'),
             (35, 'Comedy'),
             (80, 'Crime'),
             (99, 'Documentary'),
             (18, 'Drama'),
             (10751, 'Family'),
             (14, 'Fantasy'),
             (36, 'History'),
             (27, 'Horror'),
             (10402, 'Music'),
             (9648, 'Mystery'),
             (10749, 'Romance'),
             (878, 'Science Fiction'),
             (10770, 'TV Movie'),
             (53, 'Thriller'),
             (10752, 'War'),
             (37, 'Western')) AS english (id, name)
WHERE genres.id = english.id;
