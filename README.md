# DiscPedia Backend

> 건국대 컴퓨터공학부 2026년 2학기 졸업프로젝트2 과목의 결과물임

국내 음반 컬렉터 서비스 [DiscPedia](https://github.com/DiscPedia)의 API 서버입니다. 웹([discpedia-frontend](https://github.com/DiscPedia/discpedia-frontend))과 앱([discpedia-mobile](https://github.com/DiscPedia/discpedia-mobile))이 이 서버를 함께 사용합니다.

## 기술 스택

- Java 17, Spring Boot, MySQL 8.4
- AWS EC2 · Docker Compose · Caddy(HTTPS)
- GitHub Actions(테스트 → 이미지 빌드 → GHCR → EC2 배포)

## 주요 기능

- 음반 카탈로그(예스24) · 중고 시세 수집
- 컬렉션 · 위시리스트 · 내 포트폴리오
- 리뷰 · 별점 · 좋아요 · 신고
- 알림(신보 · 예약판매 · 목표가 · 리뷰 좋아요), FCM 푸시(트랜잭션 아웃박스)
- AI 주간 추천 · 대화형 추천
- 콘서트 관람 기록(KOPIS)

자세한 설계는 [`docs/`](./docs) 폴더를 참고하세요.
