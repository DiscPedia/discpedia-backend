CREATE TABLE artists (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(150) NOT NULL,
    display_name VARCHAR(150) NOT NULL,
    initial VARCHAR(10) NOT NULL,
    created_at TIMESTAMP NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_artists_name UNIQUE (name)
);

CREATE TABLE user_favorite_artists (
    user_id BIGINT NOT NULL,
    artist_id BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL,
    PRIMARY KEY (user_id, artist_id),
    CONSTRAINT fk_user_favorite_artists_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_user_favorite_artists_artist FOREIGN KEY (artist_id) REFERENCES artists (id)
);

CREATE TABLE collection_items (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    aladin_item_id BIGINT NOT NULL,
    album_title VARCHAR(300) NOT NULL,
    album_artist_name VARCHAR(300) NOT NULL,
    album_release_date VARCHAR(50),
    album_media_type VARCHAR(20) NOT NULL,
    album_category_path VARCHAR(500),
    album_cover_image_url VARCHAR(1000),
    album_list_price INTEGER NOT NULL DEFAULT 0,
    album_sale_price INTEGER NOT NULL DEFAULT 0,
    status VARCHAR(30) NOT NULL,
    condition_value VARCHAR(30) NOT NULL,
    purchase_price INTEGER NOT NULL DEFAULT 0,
    current_estimated_price INTEGER NOT NULL DEFAULT 0,
    purchase_date DATE,
    purchase_place VARCHAR(150),
    memo VARCHAR(1000),
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_collection_items_user FOREIGN KEY (user_id) REFERENCES users (id)
);

CREATE TABLE reviews (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    spotify_album_id VARCHAR(80) NOT NULL,
    album_title VARCHAR(300) NOT NULL,
    album_artist_name VARCHAR(300) NOT NULL,
    album_cover_image_url VARCHAR(1000),
    rating DOUBLE NOT NULL,
    content VARCHAR(2000) NOT NULL,
    like_count INTEGER NOT NULL DEFAULT 0,
    comment_count INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_reviews_user_spotify_album UNIQUE (user_id, spotify_album_id),
    CONSTRAINT fk_reviews_user FOREIGN KEY (user_id) REFERENCES users (id)
);

CREATE TABLE notifications (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    type VARCHAR(80) NOT NULL,
    title VARCHAR(200) NOT NULL,
    body VARCHAR(1000) NOT NULL,
    target_type VARCHAR(50) NOT NULL,
    target_id BIGINT NOT NULL,
    read_flag BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users (id)
);

CREATE INDEX idx_collection_items_user ON collection_items (user_id, status);
CREATE INDEX idx_collection_items_aladin_item ON collection_items (user_id, aladin_item_id);
CREATE INDEX idx_reviews_spotify_album ON reviews (spotify_album_id, created_at);
CREATE INDEX idx_notifications_user_read ON notifications (user_id, read_flag, created_at);
