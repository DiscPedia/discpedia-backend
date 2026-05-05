ALTER TABLE users ADD COLUMN nickname VARCHAR(100) NOT NULL DEFAULT '';
ALTER TABLE users ADD COLUMN bio VARCHAR(500);
ALTER TABLE users ADD COLUMN profile_image_url VARCHAR(500);
ALTER TABLE users ADD COLUMN onboarding_completed BOOLEAN NOT NULL DEFAULT FALSE;

UPDATE users
SET nickname = CASE
        WHEN name IS NOT NULL AND name <> '' THEN name
        ELSE CONCAT(provider, '_', provider_id)
    END,
    profile_image_url = picture_url
WHERE nickname = '';
