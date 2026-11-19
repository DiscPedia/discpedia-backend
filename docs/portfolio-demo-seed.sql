-- MySQL 8.4용 내 포트폴리오 테스트 데이터
-- 상품 정보: 2026-10-13 01:04 KST 운영 알라딘 검색/중고 목록 응답에서 확인.
-- 구매 정보와 과거 보유/가치 기록은 테스트용 모의 데이터이며 실제 거래/과거 시세가 아님.
-- 기존 컬렉션 또는 포트폴리오 기록이 있는 계정에는 삽입하지 않음.
-- market_price_snapshots는 읽기만 하며 공용 시세를 만들거나 덮어쓰지 않음.

SET NAMES utf8mb4;
SET time_zone = '+00:00';

-- 반드시 본인의 GET /api/v1/me 응답 data.userId(숫자)로 바꾸세요.
SET @target_user_id = NULL;
SET @demo_marker = 'DISCPEDIA_PORTFOLIO_DEMO_20261013';
SET @demo_now = UTC_TIMESTAMP(6);
SET @demo_today = DATE(DATE_ADD(@demo_now, INTERVAL 9 HOUR));
SET @demo_month = CAST(DATE_FORMAT(@demo_today, '%Y-%m-01') AS DATE);

DROP TEMPORARY TABLE IF EXISTS tmp_portfolio_demo_albums;
DROP TEMPORARY TABLE IF EXISTS tmp_portfolio_demo_values;

CREATE TEMPORARY TABLE tmp_portfolio_demo_albums (
	ordinal INT PRIMARY KEY,
	aladin_item_id BIGINT NOT NULL,
	album_title VARCHAR(300) NOT NULL,
	album_artist_name VARCHAR(300) NOT NULL,
	album_release_date VARCHAR(50),
	album_media_type VARCHAR(20) NOT NULL,
	album_category_path VARCHAR(500),
	album_genre VARCHAR(30) NOT NULL,
	album_cover_image_url VARCHAR(1000),
	album_list_price INT NOT NULL,
	album_sale_price INT NOT NULL,
	status VARCHAR(30) NOT NULL,
	purchase_price INT NOT NULL,
	purchase_date DATE
) CHARACTER SET utf8mb4;

INSERT INTO tmp_portfolio_demo_albums VALUES
	(1, 180019951, '검정치마 - 3집 Part.2 THIRSTY',
	 '검정치마 (The Black Skirts)', '2019-02-12', 'CD', '음반>가요>록', 'INDIE_ROCK',
	 'https://image.aladin.co.kr/product/18001/99/cover200/c432830688_1.jpg',
	 18000, 15000, 'OWNED', 12000, DATE_SUB(@demo_month, INTERVAL 3 MONTH)),
	(2, 301181906, '검정치마 - 3집 Part.3 TEEN TROUBLES - 속지(20P)+손글씨 가사집 (디자인 by 조휴일)',
	 '검정치마 (The Black Skirts)', '2022-09-22', 'CD', '음반>가요>록', 'INDIE_ROCK',
	 'https://image.aladin.co.kr/product/30118/19/cover200/c312937968_1.jpg',
	 26700, 22300, 'OWNED', 20000, DATE_SUB(@demo_month, INTERVAL 2 MONTH)),
	(3, 404219263, 'LP) 베토벤 바이올린 소나타 ‘봄‘, 첼로 소나타 3번 LP - ',
	 '푸르니에 (Pierre Fournier), 베토벤 (Ludwig Van Beethoven) (작곡가)',
	 NULL, 'LP', '중고샵>음반>LP>클래식', 'CLASSIC',
	 'https://image.aladin.co.kr/product/40421/92/coversum/scm19848840551.jpg',
	 60000, 15000, 'OWNED', 12000, DATE_ADD(DATE_SUB(@demo_month, INTERVAL 1 MONTH), INTERVAL 19 DAY)),
	(4, 404219216, '초반 LP) 월튼 벨사자르의 향연 (EMI Angel Series) ',
	 '프레빈 (Andre Previn), 월튼 (William Walton) (작곡가)',
	 NULL, 'LP', '중고샵>음반>LP>클래식', 'CLASSIC',
	 'https://image.aladin.co.kr/product/40421/92/coversum/scm19848840550.jpg',
	 99000, 40100, 'OWNED', 35000, @demo_today),
	(5, 315171728, '검정치마 - 1집 201 [Special Edition] (재발매)',
	 '검정치마 (The Black Skirts)', '2023-04-18', 'CD', '음반>가요>인디음악', 'INDIE_ROCK',
	 'https://image.aladin.co.kr/product/31517/17/cover200/c712937814_1.jpg',
	 21400, 17800, 'WISHLIST', 0, NULL);

START TRANSACTION;

-- 앱의 컬렉션 변경과 같은 사용자 행을 잠금.
SELECT id AS target_user_id FROM users WHERE id = @target_user_id FOR UPDATE;

SET @demo_allowed = (
	EXISTS (SELECT 1 FROM users WHERE id = @target_user_id)
	AND NOT EXISTS (SELECT 1 FROM collection_items WHERE user_id = @target_user_id)
	AND NOT EXISTS (SELECT 1 FROM portfolio_snapshots WHERE user_id = @target_user_id)
);

INSERT INTO collection_items (
	user_id, aladin_item_id, album_title, album_artist_name, album_release_date,
	album_media_type, album_category_path, album_genre, album_cover_image_url,
	album_list_price, album_sale_price, status, condition_value,
	purchase_price, current_estimated_price, purchase_date, purchase_place,
	memo, created_at, updated_at
)
SELECT
	@target_user_id, aladin_item_id, album_title, album_artist_name, album_release_date,
	album_media_type, album_category_path, album_genre, album_cover_image_url,
	album_list_price, album_sale_price, status, 'USED',
	purchase_price,
	GREATEST(purchase_price, IF(album_sale_price > 0, album_sale_price, album_list_price)),
	purchase_date, '[테스트] 알라딘 상품 기반 모의 구매',
	CONCAT(@demo_marker, '/', ordinal), @demo_now, @demo_now
FROM tmp_portfolio_demo_albums
WHERE @demo_allowed = 1;

-- 모의 과거 기록. 전월 중간값 37,300원보다 전월 마지막 52,300원을 선택해야 함.
INSERT INTO portfolio_snapshots (
	user_id, snapshot_date, total_value, owned_count, fallback_count, recorded_at
)
SELECT
	@target_user_id, demo.snapshot_date, demo.total_value,
	demo.owned_count, demo.owned_count, TIMESTAMP(demo.snapshot_date, '14:30:00')
FROM (
	SELECT LAST_DAY(DATE_SUB(@demo_month, INTERVAL 3 MONTH)) AS snapshot_date,
		15000 AS total_value, 1 AS owned_count
	UNION ALL SELECT LAST_DAY(DATE_SUB(@demo_month, INTERVAL 2 MONTH)), 37300, 2
	UNION ALL SELECT DATE_ADD(DATE_SUB(@demo_month, INTERVAL 1 MONTH), INTERVAL 9 DAY), 37300, 2
	UNION ALL SELECT LAST_DAY(DATE_SUB(@demo_month, INTERVAL 1 MONTH)), 52300, 3
) AS demo
WHERE @demo_allowed = 1;

-- 현재 평가 금액은 앱과 동일하게 해당 날짜까지의 최신 non-null 저장 시세 우선.
CREATE TEMPORARY TABLE tmp_portfolio_demo_values AS
SELECT
	c.id, c.album_genre,
	COALESCE((
		SELECT p.representative_price FROM market_price_snapshots p
		WHERE p.aladin_item_id = c.aladin_item_id AND p.snapshot_date <= @demo_today
			AND p.representative_price IS NOT NULL
		ORDER BY p.snapshot_date DESC LIMIT 1
	), c.current_estimated_price) AS effective_price,
	NOT EXISTS (
		SELECT 1 FROM market_price_snapshots p
		WHERE p.aladin_item_id = c.aladin_item_id AND p.snapshot_date <= @demo_today
			AND p.representative_price IS NOT NULL
	) AS uses_fallback
FROM collection_items c
WHERE c.user_id = @target_user_id AND c.status = 'OWNED';

INSERT INTO portfolio_snapshots (
	user_id, snapshot_date, total_value, owned_count, fallback_count, recorded_at
)
SELECT
	@target_user_id, @demo_today, COALESCE(SUM(effective_price), 0),
	COUNT(*), COALESCE(SUM(uses_fallback), 0), @demo_now
FROM tmp_portfolio_demo_values
HAVING @demo_allowed = 1;

COMMIT;

SELECT IF(@demo_allowed = 1, 'INSERTED', 'SKIPPED: 사용자 ID 미지정/없음 또는 기존 데이터 있음') AS seed_result;

-- 저장 시세가 없다면 92,400원 / 보유 4개 / fallback 4개 / 전월 대비 +40,100원, +76.67%.
SELECT
	COALESCE(SUM(effective_price), 0) AS expected_total_value,
	COUNT(*) AS expected_owned_count,
	COALESCE(SUM(uses_fallback), 0) AS expected_fallback_count,
	COALESCE(SUM(effective_price), 0) - 52300 AS expected_change_amount,
	ROUND((COALESCE(SUM(effective_price), 0) - 52300) / 52300 * 100, 2) AS expected_change_rate
FROM tmp_portfolio_demo_values
HAVING @demo_allowed = 1;

SELECT
	album_genre AS genre, COUNT(*) AS count,
	ROUND(COUNT(*) / (
		SELECT COUNT(*) FROM collection_items WHERE user_id = @target_user_id AND status = 'OWNED'
	) * 100, 2) AS percentage
FROM tmp_portfolio_demo_values
WHERE @demo_allowed = 1
GROUP BY album_genre
ORDER BY album_genre;

-- 저장된 월별 마지막 기록: 15,000 → 37,300 → 52,300 → 현재 총액.
SELECT month, snapshot_date, total_value, owned_count, fallback_count
FROM (
	SELECT
		DATE_FORMAT(snapshot_date, '%Y-%m') AS month,
		snapshot_date, total_value, owned_count, fallback_count,
		ROW_NUMBER() OVER (
			PARTITION BY YEAR(snapshot_date), MONTH(snapshot_date) ORDER BY snapshot_date DESC
		) AS month_rank
	FROM portfolio_snapshots
	WHERE user_id = @target_user_id AND snapshot_date <= @demo_today
) AS monthly
WHERE month_rank = 1 AND @demo_allowed = 1
ORDER BY month;

DROP TEMPORARY TABLE tmp_portfolio_demo_values;
DROP TEMPORARY TABLE tmp_portfolio_demo_albums;
