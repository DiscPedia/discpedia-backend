# DiscPedia 클라이언트 API 구현 계획

## 문서 목적

이 문서는 `docs/discpedia-client-api-spec.md`의 REST API 명세를 실제 Spring Boot 백엔드에 구현하기 위한 계획과 현재 진행 상태를 추적한다. 작업자는 각 API 구현 작업이 완료될 때마다 이 문서의 진행 여부, 구현 근거, 검증 결과를 함께 갱신한다.

## 기준 문서

- 클라이언트 API 명세: `docs/discpedia-client-api-spec.md`
- UI 분석 문서: `docs/figma-ui-analysis.md`
- 작성 기준일: 2026-05-03

## 현재 구현 범위 판단

현재 저장소는 OAuth 로그인, JWT access token/refresh token, Spotify 앨범 검색, Aladin 신보 수집을 중심으로 구현되어 있다. 클라이언트 명세는 `/api/v1` base URL, `ApiResponse<T>` 공통 응답, DiscPedia 도메인 모델(아티스트, 음반, 리뷰, 컬렉션, 포트폴리오, 마켓, 알림)을 전제로 하며, 2026-05-04 Phase 0 착수 결과 인증 방식은 현재 구현과 모바일 클라이언트에 맞춰 JWT Bearer 우선으로 보정했다.

따라서 현재 구현은 클라이언트 API 명세 기준으로는 초기 인프라 일부와 외부 음반 데이터 수집 기반만 준비된 상태이며, 대부분의 사용자-facing API는 신규 구현이 필요하다.

## 진행 상태 범례

| 상태 | 의미 |
| --- | --- |
| 완료 | 명세의 endpoint, 응답 계약, 테스트가 구현됨 |
| 부분 | 유사 기능 또는 기반 코드가 있으나 명세와 경로/응답/인증/도메인 계약이 다름 |
| 미구현 | 명세 기준 구현이 없음 |
| 보류 | 외부 정책, 데이터 소스, 제품 결정이 필요해 착수 전 확인 필요 |

## Endpoint 진행 현황

| 영역 | Endpoint | 상태 | 현재 근거 | 남은 작업 |
| --- | --- | --- | --- | --- |
| 공통 | `/api/v1` base URL | 부분 | `controller/v1` 하위 샘플 컨트롤러와 `/api/v1` 보안 경로 정책 존재 | 샘플 응답을 실제 서비스/엔티티 기반 구현으로 교체 |
| 공통 | `ApiResponse<T>` | 부분 | `dto/v1/ApiResponse`, `PageResponse`, `ApiErrorResponse`와 v1 오류 envelope 적용 | 각 도메인 API 구현 시 실제 응답 DTO 계약 검증 확대 |
| Auth | `POST /auth/signup` | 보류 | Phase 1에서 OAuth + JWT만 MVP 범위로 확정, v1 API는 `501 NOT_IMPLEMENTED` 반환 | 로컬 계정이 제품 범위에 들어오면 password encoder와 별도 계정 정책 설계 |
| Auth | `POST /auth/login` | 보류 | Phase 1에서 OAuth + JWT만 MVP 범위로 확정, v1 API는 `501 NOT_IMPLEMENTED` 반환 | 로컬 계정이 제품 범위에 들어오면 JWT 발급 계약으로 구현 |
| Auth | `POST /auth/logout` | 완료 | `/api/v1/auth/logout`이 refresh token revoke, clear cookie, `200 ApiResponse(null)` 반환 | refresh cookie path를 `/`로 조정해 `/auth/refresh`와 `/api/v1/auth/logout` 모두에서 전송 |
| Auth | `GET /auth/oauth/{provider}/authorize` | 완료 | `ClientRegistrationRepository` 기반 인가 URL과 HMAC signed state 발급 | provider 추가 시 registration 설정과 테스트 확장 |
| Auth | `POST /auth/oauth/{provider}/login` | 완료 | code/state 검증 후 provider token/userinfo를 조회하고 기존 OAuth 저장/JWT 발급 흐름 재사용 | 실제 provider 연동은 운영 client 설정으로 검증 |
| Auth | `POST /auth/refresh` | 완료(명세 외) | JWT refresh token rotation 구현과 테스트 존재 | 클라이언트 명세에 포함할지 별도 결정 |
| User | `GET /me` | 완료 | JWT subject의 DB user id로 실제 사용자 프로필과 Phase 1 기본 stats 반환 | 컬렉션/리뷰 구현 시 stats 실제 계산으로 교체 |
| User | `PATCH /me` | 완료 | nickname, bio, profileImageUrl 부분 수정 API 구현 | 이미지 업로드 정책 확정 시 URL 검증 강화 |
| Home | `GET /home` | 미구현 | `/` 상태/HTML home만 존재 | 홈 피드 조회 서비스와 DTO 구현 |
| Artists | `GET /artists` | 미구현 | Artist 도메인 없음 | Artist 엔티티/검색/seed 또는 외부 연동 구현 |
| Artists | `GET /me/favorite-artists` | 미구현 | 관심 아티스트 도메인 없음 | favorite artist 관계 모델 및 조회 API 구현 |
| Artists | `PUT /me/favorite-artists` | 미구현 | 온보딩 완료 필드 없음 | 저장 API와 onboarding 완료 처리 구현 |
| Albums | `GET /albums` | 부분 | Spotify 검색 API가 `/albums?q=...`로 존재하나 명세 응답과 필터가 다름 | 내부 Album 도메인 목록 API로 재설계하거나 adapter 추가 |
| Albums | `GET /albums/{albumId}` | 미구현 | 앨범 상세 API 없음 | Album 엔티티/상세 DTO/리뷰 및 마켓 요약 결합 구현 |
| Reviews | `GET /albums/{albumId}/reviews` | 미구현 | Review 도메인 없음 | Review 엔티티, 목록 조회, 정렬 구현 |
| Reviews | `POST /albums/{albumId}/reviews` | 미구현 | Review 도메인 없음 | 작성 API, 평점 검증, 중복 정책 구현 |
| Reviews | `PATCH /reviews/{reviewId}` | 미구현 | Review 도메인 없음 | 작성자 검증과 수정 API 구현 |
| Reviews | `DELETE /reviews/{reviewId}` | 미구현 | Review 도메인 없음 | 작성자 검증과 삭제 API 구현 |
| Reviews | `GET /me/reviews` | 미구현 | Review 도메인 없음 | 내 리뷰 목록 API 구현 |
| Collections | `GET /collections/summary` | 미구현 | Collection 도메인 없음 | 컬렉션 통계/가치 계산 서비스 구현 |
| Collections | `GET /collections` | 미구현 | Collection 도메인 없음 | 컬렉션 목록, 필터, 페이지네이션 구현 |
| Collections | `POST /collections` | 미구현 | Collection 도메인 없음 | 등록 API와 구매 정보 검증 구현 |
| Collections | `GET /collections/{collectionItemId}` | 미구현 | Collection 도메인 없음 | 상세 조회와 소유자 검증 구현 |
| Collections | `PATCH /collections/{collectionItemId}` | 미구현 | Collection 도메인 없음 | 수정 API와 상태 전환 정책 구현 |
| Collections | `DELETE /collections/{collectionItemId}` | 미구현 | Collection 도메인 없음 | 삭제 API와 소유자 검증 구현 |
| Portfolio | `GET /portfolio/report` | 미구현 | Portfolio 도메인 없음 | 컬렉션 기반 월별 가치/장르 분포 산출 구현 |
| Market | `GET /market/albums` | 미구현 | 중고 거래 도메인 없음 | market listing 또는 추정 시세 모델 결정 후 구현 |
| Market | `GET /market/albums/{albumId}/summary` | 미구현 | 중고 거래 도메인 없음 | 앨범별 마켓 요약 API 구현 |
| Notifications | `GET /notifications` | 미구현 | Notification 도메인 없음 | 알림 엔티티/목록 조회 구현 |
| Notifications | `PATCH /notifications/{notificationId}/read` | 미구현 | Notification 도메인 없음 | 읽음 처리 API와 소유자 검증 구현 |

## 구현 원칙

- 명세의 신규 API는 `/api/v1` 하위에 구현한다. 기존 HTML 화면과 실험성 API는 필요한 경우 유지하되, 클라이언트 앱 계약과 혼동되지 않도록 패키지와 경로를 분리한다.
- 응답 포맷은 `ApiResponse<T>`로 통일하고, 오류 응답은 명세의 `errorCode`, `fieldErrors`, `path`를 포함하도록 전역 예외 처리에서 관리한다.
- 인증 방식은 현재 JWT access token과 refresh token rotation 구조를 유지한다. 클라이언트 명세도 JWT Bearer 기준으로 보정했으며, 자체 회원가입/로그인과 OAuth 인가 코드 로그인의 실제 token 발급 계약은 Phase 1에서 구현한다.
- DB 스키마 변경은 Flyway migration으로만 반영하고, 엔티티와 migration의 컬럼명/제약조건을 함께 검증한다.
- 테스트는 도메인 서비스 단위 테스트와 `MockMvc` 기반 컨트롤러 테스트를 함께 작성한다.

## 구현 단계

### Phase 0: API 기반 정렬

| 진행 | 작업 | 대상 파일 | 검증 |
| --- | --- | --- | --- |
| 완료 | 클라이언트 API 전용 패키지와 `/api/v1` 경로 정책 확정 | `src/main/java/com/discpedia/controller/v1`, `SecurityConfig` | `SecurityConfigTests` |
| 완료 | `ApiResponse<T>`, `PageResponse<T>`, `ApiErrorResponse` 공통 DTO 추가 | `src/main/java/com/discpedia/dto/v1` | `SecurityConfigTests`, `V1ControllerSkeletonTests` |
| 완료 | validation 오류, 인증 오류, 리소스 없음 오류 포맷 통일 | `GlobalExceptionHandler`, `V1ApiAuthenticationEntryPoint` | v1 validation/auth 오류 응답 JSON 테스트 |
| 완료 | 인증 방식을 세션/JWT 중 하나로 확정하고 명세 또는 구현 보정 | `SecurityConfig`, `docs/discpedia-client-api-spec.md` | v1 공개/보호 경로 통합 테스트 |

### Phase 1: 사용자와 인증

| 진행 | 작업 | 대상 파일 | 검증 |
| --- | --- | --- | --- |
| 완료 | OAuth 로그인 결과를 클라이언트 API 계약에 맞게 정리 | `service/auth`, `controller/v1/V1AuthController` | `OAuthLoginServiceTests`, `V1AuthControllerTests`, `V1OAuthLoginApiServiceTests` |
| 보류 | 자체 회원가입/로그인 지원 여부 결정 및 구현 | `controller/v1/V1AuthController` | `V1AuthControllerTests` |
| 완료 | 사용자 프로필 필드 확장: nickname, bio, onboardingCompleted | `UserEntity`, `V5__add_client_profile_fields_to_users.sql` | `UserRepositoryTests` |
| 완료 | `GET /api/v1/me`, `PATCH /api/v1/me` 구현 | `V1UserController`, `V1UserService` | `V1UserServiceTests`, `SecurityConfigTests` |

### Phase 2: 아티스트와 온보딩

| 진행 | 작업 | 대상 파일 | 검증 |
| --- | --- | --- | --- |
| 미구현 | Artist 엔티티와 migration 추가 | `entity/ArtistEntity.java`, `db/migration` | Repository/JPA 테스트 |
| 미구현 | User-FavoriteArtist 관계 모델 추가 | `entity/UserFavoriteArtistEntity.java` | Repository/JPA 테스트 |
| 미구현 | `GET /api/v1/artists` 검색/페이지네이션 구현 | `ArtistController`, `ArtistService` | 검색 조건 테스트 |
| 미구현 | `GET/PUT /api/v1/me/favorite-artists` 구현 | `FavoriteArtistController`, `FavoriteArtistService` | 온보딩 완료 처리 테스트 |

### Phase 3: 음반 카탈로그

| 진행 | 작업 | 대상 파일 | 검증 |
| --- | --- | --- | --- |
| 부분 | Aladin/Spotify 데이터를 내부 Album 모델로 매핑하는 정책 결정 | `service/aladin`, `service/spotify`, 신규 Album 서비스 | 매핑 단위 테스트 |
| 미구현 | Album, Genre, MediaType, AlbumStatus 모델과 migration 추가 | `entity/AlbumEntity.java`, `db/migration` | JPA validate 테스트 |
| 미구현 | `GET /api/v1/albums` 목록/검색/필터 구현 | `AlbumController`, `AlbumService` | AlbumControllerTests |
| 미구현 | `GET /api/v1/albums/{albumId}` 상세 구현 | `AlbumController`, `AlbumQueryService` | 상세 응답 테스트 |

### Phase 4: 컬렉션과 시세

| 진행 | 작업 | 대상 파일 | 검증 |
| --- | --- | --- | --- |
| 미구현 | CollectionItem 엔티티와 상태/컨디션 enum 추가 | `entity/CollectionItemEntity.java`, migration | Repository/JPA 테스트 |
| 미구현 | 컬렉션 CRUD API 구현 | `CollectionController`, `CollectionService` | 소유자 검증, validation 테스트 |
| 미구현 | `GET /api/v1/collections/summary` 구현 | `CollectionSummaryService` | 통계 계산 테스트 |
| 보류 | 현재 추정 시세 산출 방식 결정 | 신규 Market/Price 서비스 | 정책 확정 후 테스트 |

### Phase 5: 리뷰

| 진행 | 작업 | 대상 파일 | 검증 |
| --- | --- | --- | --- |
| 미구현 | Review 엔티티와 rating/content 제약 추가 | `entity/ReviewEntity.java`, migration | Repository/JPA 테스트 |
| 미구현 | 앨범 리뷰 목록/작성 API 구현 | `ReviewController`, `ReviewService` | 정렬/페이지네이션/validation 테스트 |
| 미구현 | 리뷰 수정/삭제와 작성자 권한 검증 구현 | `ReviewController`, `ReviewService` | forbidden/not found 테스트 |
| 미구현 | `GET /api/v1/me/reviews` 구현 | `MyReviewController` | 내 리뷰 목록 테스트 |

### Phase 6: 홈, 포트폴리오, 마켓, 알림

| 진행 | 작업 | 대상 파일 | 검증 |
| --- | --- | --- | --- |
| 미구현 | `GET /api/v1/home` 통합 피드 구현 | `HomeFeedController`, `HomeFeedService` | 섹션 limit 테스트 |
| 미구현 | `GET /api/v1/portfolio/report` 구현 | `PortfolioController`, `PortfolioService` | 월별 추이/장르 분포 계산 테스트 |
| 보류 | 중고 거래 데이터 모델과 외부/내부 소스 결정 | `MarketController`, `MarketService` | 정책 확정 후 테스트 |
| 미구현 | Notification 엔티티와 읽음 처리 API 구현 | `NotificationController`, `NotificationService` | unreadOnly, read 처리 테스트 |

## 우선순위

1. 공통 응답, 오류 포맷, 인증 정책 정렬
2. `GET /api/v1/me`와 관심 아티스트 온보딩 API
3. Album 내부 모델과 목록/상세 API
4. 컬렉션 등록/목록/상세 API
5. 리뷰 API
6. 홈 통합 피드
7. 포트폴리오, 마켓, 알림

## 주요 결정 필요 사항

- 인증 방식은 JWT Bearer access token과 HttpOnly cookie refresh token rotation을 유지하는 것으로 확정했다. Phase 1에서 OAuth 인가 코드 로그인 응답에 access token 발급 계약을 반영했다.
- 자체 회원가입/로그인 API는 Phase 1 MVP에서 제외하고, v1 API는 `501 NOT_IMPLEMENTED`로 보류 상태를 명확히 반환한다.
- Album의 canonical 데이터 소스를 Aladin으로 둘지, Spotify 검색 결과와 결합할지 결정이 필요하다.
- 중고 거래와 현재 추정 시세를 실제 매물 데이터로 산출할지, MVP에서는 컬렉션 구매가/알라딘 가격 기반 mock-like 계산으로 시작할지 결정이 필요하다.
- 알림 생성 트리거를 관심 아티스트 신보 import 시점으로 둘지, 수동/배치 기반으로 둘지 결정이 필요하다.

## 검증 전략

- 공통/컨트롤러: `MockMvc`로 status, `ApiResponse` envelope, validation 오류, 인증 오류를 검증한다.
- 서비스: Mockito 기반 단위 테스트로 도메인 계산, 권한 검증, 외부 API mapping을 검증한다.
- JPA: H2 MySQL 호환 모드에서 Flyway migration과 엔티티 mapping을 `ddl-auto: validate`로 검증한다.
- 보안: 공개 경로와 인증 필요 경로를 `SecurityConfigTests`로 고정한다.
- 회귀: 각 phase 완료 시 `./gradlew test`를 실행하고 결과를 이 문서의 변경 이력에 남긴다.

## 변경 이력

| 날짜 | 변경 | 진행 상태 업데이트 | 검증 |
| --- | --- | --- | --- |
| 2026-05-03 | 클라이언트 API 명세 기준 최초 구현 계획 작성 | 현재 구현 범위 분석 및 endpoint별 상태 표기 | 문서 변경만 수행, 테스트 미실행 |
| 2026-05-03 | `/api/v1` Swagger 전달용 컨트롤러/DTO 껍데기 추가 | 서비스/엔티티 없이 샘플 `ApiResponse<T>`를 반환하는 `V1*Controller`와 DTO 추가 | `./gradlew test` 통과 |
| 2026-05-04 | Phase 0 API 기반 정렬 착수 및 완료 | `/api/v1` 공개/보호 경로 정책, v1 오류 envelope, JWT Bearer 인증 명세 보정 완료 | `./gradlew test` 통과 |
| 2026-05-05 | Phase 1 OAuth + JWT 사용자 API 구현 | OAuth authorize/login, v1 logout, 사용자 프로필 필드, `GET/PATCH /api/v1/me` 완료. 자체 signup/login은 보류 API로 확정 | `./gradlew test` 통과 |
