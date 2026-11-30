UPDATE games SET status = 'WISHLIST' WHERE status = 'BACKLOG';

ALTER TABLE games DROP CONSTRAINT games_status_check;

ALTER TABLE games
    ADD CONSTRAINT games_status_check CHECK (status IN ('WISHLIST', 'PLAYING', 'COMPLETED', 'DROPPED', 'ONLINE'));
