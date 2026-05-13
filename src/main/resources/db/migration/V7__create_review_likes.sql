CREATE TABLE review_likes (
    user_id BIGINT NOT NULL,
    review_id BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL,
    PRIMARY KEY (user_id, review_id),
    CONSTRAINT fk_review_likes_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_review_likes_review FOREIGN KEY (review_id) REFERENCES reviews (id) ON DELETE CASCADE
);

CREATE INDEX idx_review_likes_review ON review_likes (review_id);
