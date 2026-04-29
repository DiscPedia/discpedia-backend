ALTER TABLE aladin_music_releases
    ADD COLUMN type VARCHAR(20) NOT NULL DEFAULT 'CD';

UPDATE aladin_music_releases
SET type = CASE
    WHEN title LIKE '%LP%' THEN 'LP'
    ELSE 'CD'
END;
