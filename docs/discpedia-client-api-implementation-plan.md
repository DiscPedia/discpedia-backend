# DiscPedia 클라이언트 API 구현 계획

## 문서 목적

이 문서는 `docs/discpedia-client-api-spec.md`의 REST API 명세를 실제 Spring Boot 백엔드에 구현하기 위한 계획과 현재 진행 상태를 추적한다. 작업자는 각 API 구현 작업이 완료될 때마다 이 문서의 진행 여부, 구현 근거, 검증 결과를 함께 갱신한다.

## 기준 문서

- 클라이언트 API 명세: `docs/discpedia-client-api-spec.md`
- P2 추가·변경 API 명세: `docs/discpedia-p2-api-spec.md`
- 현행 공급처 및 설정: [예스24 음반 카탈로그 연동](yes24-catalog.md)
- UI 분석 문서: `docs/figma-ui-analysis.md`
- 작성 기준일: 2026-05-03

## 현재 구현 범위 판단

현재 `/api/v1`은 OAuth 로그인, JWT Bearer 인증, 관심 아티스트, 예스24 음반 검색·상세·신보, 리뷰, 컬렉션, 포트폴리오, 신보·예약판매 인앱 알림을 제공한다. 응답은 `ApiResponse<T>`를 사용한다. 계정은 최초 OAuth 로그인 시 생성된다. 리뷰와 컬렉션은 검색·상세에서 사용하는 DiscPedia 음반 ID를 공유한다.

## 공연 관람 기록 구현 현황

[공연 기록 정책 및 데이터 소스 검토](concert-records-policy.md)에 수동 입력, 아티스트 직접 입력, 회차 구분, 관람 예정/완료, 본인만 조회, 중복 금지, 필수 필드와 후속 범위를 정리했다. 2026-11-30에는 미래 날짜의 `ATTENDED` 거부, 완료 상태에서만 후기·셋리스트 변경, 완료 상태 되돌리기 시 작성 내용 보존, 중복 비교 정규화, PATCH 생략·`null` 구분, 셋리스트 기본값과 반복 연주 허용을 확정했다. 포스터는 선택 HTTP(S) URL이며 사용자 파일 업로드는 후속 범위다. KOPIS 목록·상세 단건 실호출은 확인했고 수록률·이용 조건 검증은 남았다. 직접 입력은 연동 여부와 관계없이 제공한다.

관람 기록 저장 모델과 등록·목록·상세·수정·삭제 5개 API를 구현했다. 후기 작성·수정·삭제 2개 API도 구현했다. 셋리스트 전체 교체 API도 구현해 콘서트 API 8개가 모두 동작한다. 실제 API 연결 전에는 프런트엔드 Mock·화면의 관람 상태·후기·셋리스트 검증과 파일 선택 포스터 입력을 계약에 맞게 조정한다.

## 예스24 카탈로그 전환 (2026-11-19)

- 기본 공급을 `CATALOG_PROVIDER=yes24`로 전환했다. 앱은 `YES24_API_KEY`를 읽고 `X-Api-Key`로 예스24 공식 주소에만 보낸다. 기존 알라딘 어댑터와 테스트는 `CATALOG_PROVIDER=aladin` 모드에 남아 있다.
- `GET /api/v1/catalog`, `/catalog/{albumId}`, `/catalog/new-releases`를 기본 경로로 제공하고 기존 `/api/v1/aladin` 경로도 연결한다. 예스24 신보는 실시간 조회하며 필터용 최근 200건은 5분간 메모리에 캐싱한다.
- 기존 알라딘 ID와 DB 열을 보존한다. 예스24 상품 ID에 별도 범위를 부여해 같은 숫자의 알라딘 상품과 리뷰·컬렉션 데이터가 섞이지 않도록 한다. 기존 음반은 저장된 신보·컬렉션·리뷰 메타데이터로 조회한다. [출시 DB 유지 결정](#출시-db-유지-결정)
- 예스24 모드의 중고 목록은 판매 중인 중고 음반 베스트셀러를 제공한다. 신규 시세 수집은 중단하며 기존 시세·컬렉션 추정가를 사용해 포트폴리오 총액과 일별 이력을 계속 계산한다. 이후 중고 데이터 공급처를 연동하면 매물과 시세 수집을 재개할 수 있다.
- 예스24 상품 상세에서 예약판매 상태를 확인했다. 예약판매 알림은 관심 아티스트·위시리스트 음반의 상태 감지 방식으로 구현했다. [P2 알림 정책](discpedia-p2-api-spec.md#31-알림-생성-기준)
- 전체 Gradle 테스트 198개를 H2에서 검증했다. 예스24 검색·상세·신보, 리뷰·컬렉션 쓰기, 기존 알라딘 리뷰 조회, 중고 서비스 오류를 확인했다. 더미 보유·위시리스트·시세 이력을 추가한 테스트는 저장 시세 32,000원과 예스24 기반 추정가 37,600원을 합산한 69,600원, 전월 대비 39.2%, 장르 분포와 당일 이력 저장을 확인한다.

## 진행 상태 범례

| 상태 | 의미 |
| --- | --- |
| 완료 | 명세의 endpoint, 응답 계약, 테스트가 구현됨 |
| 부분 | 유사 기능 또는 기반 코드가 있으나 명세와 경로/응답/인증/도메인 계약이 다름 |
| 미구현 | 명세 기준 구현이 없음 |
| 보류 | 외부 정책, 데이터 소스, 제품 결정이 필요해 착수 전 확인 필요 |
| 미지원 | 제품 계약상 제공하지 않음 |

## Endpoint 진행 현황

| 영역 | Endpoint | 상태 | 현재 근거 | 남은 작업 |
| --- | --- | --- | --- | --- |
| 공통 | `/api/v1` base URL | 완료 | `controller/v1` 하위 컨트롤러가 실제 서비스/엔티티 기반 응답 반환, `/api/v1` 보안 경로 정책 존재 | 운영 데이터 seed/import 정책은 별도 작업 |
| 공통 | `ApiResponse<T>` | 완료 | `dto/v1/ApiResponse`, `PageResponse`, `ApiErrorResponse`와 v1 오류 envelope 적용, 통합 테스트로 응답 계약 검증 | 도메인 확장 시 DTO 테스트 추가 |
| Auth | `POST /auth/signup` | 미지원 | 자체 ID/password 회원가입 API를 제공하지 않으며, OAuth 최초 로그인 성공 시 사용자를 자동 생성 | 로컬 계정이 제품 범위에 들어오면 별도 계정 정책과 password encoder 설계 |
| Auth | `POST /auth/login` | 미지원 | 자체 ID/password 로그인 API를 제공하지 않으며, 로그인은 OAuth authorize/login 흐름으로 수행 | 로컬 계정이 제품 범위에 들어오면 JWT 발급 계약으로 재설계 |
| Auth | `POST /auth/refresh` | 완료 | `/api/v1/auth/refresh`가 refresh token rotation, 새 access token 반환, 새 refresh cookie 설정, v1 오류 envelope 반환 | refresh token family 전체 폐기 정책이 필요하면 별도 보안 정책으로 확장 |
| Auth | `POST /auth/logout` | 완료 | `/api/v1/auth/logout`이 refresh token revoke, clear cookie, `200 ApiResponse(null)` 반환 | refresh cookie path는 `/`로 유지해 v1 auth API에서 공통 전송 |
| Auth | `GET /auth/oauth/{provider}/authorize` | 완료 | `ClientRegistrationRepository` 기반 인가 URL과 HMAC signed state 발급 | provider 추가 시 registration 설정과 테스트 확장 |
| Auth | `POST /auth/oauth/{provider}/login` | 완료 | code/state 검증 후 provider token/userinfo를 조회하고 기존 OAuth 저장/JWT 발급 흐름 재사용 | 실제 provider 연동은 운영 client 설정으로 검증 |
| User | `GET /me` | 완료 | JWT subject의 DB user id로 실제 사용자 프로필과 컬렉션/위시리스트/리뷰 stats 반환 | 통계 항목 확장 시 계산 로직 보강 |
| User | `DELETE /me` | 완료 | `AccountDeletionService`가 사용자 행 잠금 후 자식 테이블부터 사용자 소유 데이터를 bulk 삭제하고 사용자 행을 삭제(단일 트랜잭션). refresh token 전부 삭제와 refresh cookie 삭제, `200 ApiResponse(null)` 반환, 재호출 시 동일 성공 | 카카오/구글 연결 끊기(unlink) 호출, 레거시 `notifications` 테이블이 운영 DB에 남아 행이 있으면 FK로 실패할 수 있어 운영 MySQL 확인 필요 |
| New Releases | `GET /catalog/new-releases` | 완료 | 예스24 등록일순 신상품 조회와 최신 200건 범위의 매체·장르 필터 | 관심 아티스트 신보 인앱 알림 연동 완료 |
| Artists | `GET /artists` | 완료 | 내부 `artists` 테이블 기반 아티스트 검색 구현, 검색어 없을 때 이름순 기본 목록 반환 | 관심 아티스트 추천 고도화는 별도 작업 |
| Artists | `GET /me/favorite-artists` | 완료 | `UserFavoriteArtistEntity` 관계 모델과 조회 API 구현 | 관심 아티스트 추천 고도화는 별도 작업 |
| Artists | `PUT /me/favorite-artists` | 완료 | 관심 아티스트 저장과 `onboardingCompleted` 처리 구현 | 최대 선택 수 정책 필요 시 validation 추가 |
| Albums | `GET /catalog` | 완료 | 예스24 음반 검색 및 DiscPedia ID 매핑 | — |
| Albums | `GET /catalog/{albumId}` | 완료 | 예스24 음반 조회 또는 기존 저장 메타데이터에 리뷰 요약 결합 | 마지막 저장 중고 요약과 관측일 제공 |
| Reviews | `GET /albums/{albumId}/reviews` | 완료 | 기존 `aladin_item_id` 열에 저장한 DiscPedia 음반 ID 기반 목록 조회, `LATEST/RATING_DESC/RATING_ASC` 정렬, `likeCount`/`likedByMe` 응답 구현. 조회자가 신고한 리뷰와 신고 3건 이상 블라인드 리뷰 제외(음반 상세 `reviewSummary`도 같은 기준) | 댓글 실제 도메인은 별도 작업 |
| Reviews | `POST /albums/{albumId}/reviews` | 완료 | 음반 존재·평점·콘텐츠 검증, 사용자-음반 중복 방지 | 신고·블라인드는 `POST /reviews/{reviewId}/reports`로 구현 |
| Reviews | `PATCH /reviews/{reviewId}` | 완료 | 작성자 검증과 수정 API 구현 | 감사 로그 필요 시 별도 작업 |
| Reviews | `DELETE /reviews/{reviewId}` | 완료 | 작성자 검증과 삭제 API 구현. 좋아요·신고를 함께 삭제 | soft delete 정책 필요 시 별도 작업 |
| Reviews | `PUT /reviews/{reviewId}/like` | 완료 | `review_likes` 관계 테이블과 `reviews.like_count` 캐시 기반 멱등 좋아요 API 구현 | 리뷰별·사용자별 최초 좋아요 알림과 FCM 연동 완료 |
| Reviews | `DELETE /reviews/{reviewId}/like` | 완료 | 사용자별 좋아요 관계를 비활성화하고 count 감소를 멱등 처리 | 좋아요 목록 조회는 별도 작업 |
| Reviews | `POST /reviews/{reviewId}/reports` | 완료 | `review_reports` 테이블(리뷰·신고자 유니크), 사유 5종·상세 500자, 같은 사용자 재신고 멱등, 내 리뷰 신고 400. 신고자에게 즉시 숨김, 서로 다른 사용자 3명 이상(`ReviewReportEntity.HIDE_THRESHOLD`) 신고 시 공개 목록 블라인드. 회원 탈퇴·리뷰 삭제 시 신고 삭제 | 운영자 신고 검토·블라인드 해제 도구, 신고 알림은 별도 작업 |
| Reviews | `GET /me/reviews` | 완료 | 내 리뷰 목록 API 구현. 블라인드된 내 리뷰도 `hidden=true`로 표시 | 필터/검색 확장은 별도 작업 |
| Collections | `GET /collections/summary` | 완료 | OWNED만 최신 유효 저장 시세로 평가하고 시세가 없으면 기존 추정가 사용. 합계 int64 | 목록·상세의 직전 유효 시세 대비 변화 제공 |
| Portfolio | `GET /portfolio/report` | 완료 | 총 가치·전월 대비 변화·월별 이력·보유 개수 기준 장르 분포, JWT 본인 조회 | 클라이언트 화면 연결, 개별 음반 시세 차트는 P2 |
| Collections | `GET /collections` | 완료 | DiscPedia 음반 ID 기반 컬렉션 목록, 필터, 페이지네이션 | 정렬 필드 whitelist 확장은 별도 작업 |
| Collections | `POST /collections` | 완료 | 음반 상품 스냅샷 등록과 구매 정보 검증 | 중복 등록 정책은 제품 결정 시 보강 |
| Collections | `DELETE /albums/{albumId}/wishlist` | 완료 | `V1WishlistController`가 DiscPedia 음반 ID 기준 `WISHLIST` 컬렉션 항목만 멱등 삭제 | 위시리스트 저장 전용 API가 필요하면 별도 작업 |
| Collections | `GET /collections/{collectionItemId}` | 완료 | 상품 스냅샷 상세 조회와 소유자 검증 | 이미지/부가 메타 확장은 별도 작업 |
| Collections | `PATCH /collections/{collectionItemId}` | 완료 | 수정 API와 소유자 검증 구현 | 등록된 음반 ID 변경은 제한 |
| Collections | `DELETE /collections/{collectionItemId}` | 완료 | 삭제 API와 소유자 검증 구현 | soft delete 정책 필요 시 별도 작업 |
| Market | `GET /catalog/used` | 완료 | 예스24 중고 베스트셀러 상위 최대 200건에 판매 상태·매체·장르 필터와 페이지 적용 | 판매처 전체 매물 탐색 범위 확장은 별도 작업 |
| Market | 상세 조회·신규 시세 수집 | 구현 완료, 기본 수집 비활성화 | 음반 상세의 저장 요약과 예스24 일별 수집기 | 자동 수집 활성화와 다일 검증 |

## AI 음반 추천 구현 상태

| 영역 | API | 상태 | 남은 작업 |
| --- | --- | --- | --- |
| 주간 추천 | `GET /ai/recommendations/current`, `POST /ai/recommendations/refresh` | 구현 완료 | 실제 모델 설정과 호출 검증, 운영 배치 활성화 |
| 피드백 | `PUT /ai/recommendations/feedback/{albumId}` | 구현 완료 | 추천 화면 연동과 기존 위시리스트 입력 규칙 확인 |
| 대화형 추천 | `POST /ai/chat` | 구현 완료 | 후속 질문 버튼 클라이언트 연동 |
| 대화방과 압축 | `GET/POST /ai/conversations`, `GET/POST /ai/conversations/{id}/messages` | 구현 완료 | 대화방 목록과 메시지 클라이언트 연동 |

[AI 음반 추천 구현 계획과 환경 변수](discpedia-ai-recommendation-implementation-plan.md) · [클라이언트 API 계약](discpedia-client-api-spec.md#ai-음반-추천-api)

## P2 API 구현 상태

알림 설정·보관함·FCM 기기 관리 8개와 시세 고도화 API 6개를 구현했다. 공연 관람 기록 CRUD·후기·셋리스트 API 8개를 모두 구현했다.

| 영역 | 경로 범위 | 공개 상태 | 구현 근거 | 남은 작업 |
| --- | --- | --- | --- | --- |
| NTF | `/me/notification-settings`, `/notifications` 하위 6개 API | 완료 | `V1NotificationService`, `Yes24NotificationCollector`, `NotificationQueue`, `NotificationScheduler`. 한국시간 03:00 수집·09:00 인앱 발행 | 클라이언트 화면 연결 |
| NTF | `/me/push-devices` 등록·해제 2개 API, FCM 발송 | 서버 구현, 로컬 FCM 인증, Android·iOS 앱 등록 완료 | `PushDeviceService`, `PushOutbox`, `FcmPushDispatcher`가 토큰 관리, 발송 예약·재시도, 만료 토큰 해제를 처리 | 운영 서버 인증 연결, 모바일 SDK와 iOS APNs 연결, 실기기 수신 검증 |
| NTF | 중고 시세 알림 | 구현 완료, 실제 수집 설정 필요 | 저장 관측값 기준 조건 평가, 인앱 발행 및 FCM 대기열 | 실제 수집 설정과 발행 검증 |
| MKT | 시세 이력, 내 시세 알림 조건 CRUD, 급등/급락 목록 6개 API | 완료, 실제 일별 수집은 선택 설정 | `V1P2MarketController`, `Yes24MarketPriceCollector`, 기존 스냅샷 기반 차트·급등락·평가 | 수집 활성화 환경에서 다일 실제 관측 검증. [구현 계획](#중고-마켓-및-시세-구현-계획) |
| CON | `/concert-records` 하위 기록 CRUD·후기·셋리스트 8개 API | 관람 기록 CRUD·후기·셋리스트 완료 | `V1ConcertRecordService`, `V1ConcertReviewService`, `V1ConcertSetlistService`, `V1ConcertRecordController`, 저장 모델·Repository, MockMvc 통합 테스트 | 프런트엔드 Mock 교체 및 API 연결. KOPIS 목록·검색·상세 API 구현. 사용자 포스터 업로드와 캐시는 후속 |
| CMN-09 | PWA 홈 화면 추가 | 구현 전 | REST API 추가 대상 없음 | 클라이언트 manifest·service worker·설치 UX |

랭킹·메달·프로필 전시(RNK)는 이번 범위에서 제외한다. 사용자별 포트폴리오 총액 이력은 저장 시세와 컬렉션의 기존 추정가로 계속 계산한다.

## 내 포트폴리오 구현 상태 (2026-10-12)

예스24 전환 이전 구현 기록이다. 현행 설정과 평가 정책은 [내 포트폴리오](portfolio.md)에 정리한다.

- 확정 정책: 각 날짜에 실제 보유한 `OWNED` 구성의 총 가치, 장르별 분포는 현재 보유 개수 기준. 동일 음반 여러 건은 각각 계산.
- 구현 근거: `market_price_snapshots`(음반/일 unique), `portfolio_snapshots`(사용자/일 unique), 사용자 행 잠금으로 컬렉션 변경과 당일 총액을 함께 반영. 과거 총액은 삭제 후 유지.
- 새 API: `GET /api/v1/portfolio/report?months=6`(1~24개월), 총액·보유 수·fallback 수·전월 대비 변화·월별 마지막 관측값·장르 분포. 기록 이전 월은 생성하지 않음.
- 운영: 기존 `ALADIN_TTB_KEY` 재사용, 한국 시간 23:30 정기 수집. `PORTFOLIO_SCHEDULING_ENABLED`, `PORTFOLIO_SNAPSHOT_CRON`을 `.env.example`에 추가.
- 남은 작업: 클라이언트 화면 연결, 실제 알라딘 운영 연동 확인. 개별 음반 시세 차트·시세 알림·급등락과 PWA는 이번 범위 밖.
- 검증: 전체 Gradle 테스트와 임시 JaCoCo 설정으로 커버리지 측정 완료. 세부 결과는 변경 이력과 `docs/portfolio.md` 참고.

## 운영 검증 및 알라딘 연동 보완 (2026-10-13)

- 운영 검증: 인증된 빈 컬렉션 계정에서 포트폴리오 `months=1/7/24`가 `200`을 반환했고 총액·보유 수·fallback 수는 0, 변화·비교일은 null, 이력·장르 분포는 빈 배열이었다. 컬렉션 요약의 총액도 일치했다. 운영 데이터 생성·수정·삭제는 수행하지 않았다.
- 발견한 문제: 검색과 중고 목록의 `UnknownContentTypeException`을 보고 처음에는 text/html JSON 변환기를 추가했다. 재배포 후에도 검색 `req-c0d193`, 중고 목록 `req-663066`이 `500`을 반환했고 새 로그에서 실제 본문이 `<`로 시작하는 HTML임을 확인했다. 공개 HTTP 검색 주소는 `301` HTML과 HTTPS Location을 반환했다. 기존 HTTP 기본 설정이 이 리다이렉트 페이지를 읽는 경로가 원인으로 판단된다.
- 구현 근거: 모든 알라딘 기본 endpoint·YAML·환경 변수 예시를 HTTPS로 변경했다. 두 전용 RestClient는 기본 포트의 공식 `/ttb/api/` HTTP 주소만 HTTPS로 전환해 기존 운영 `.env`도 호환한다. 인코딩된 query를 보존하고 사용자 지정 host·port·path는 유지한다. 이전 text/html JSON 변환기는 제거했다. 검색·상세·신보·중고 조회 및 포트폴리오 시세 수집에 공통 적용된다.
- 검증: 기존 HTTP 기본 주소/설정으로 HTTPS 요청 회귀 테스트가 실패함을 먼저 확인한 뒤 수정했다. 변경한 HTTP 클라이언트 관련 테스트 16개 포함 전체 192개 통과, bootJar 성공. 임시 JaCoCo 전체 라인 84.36%, 브랜치 63.39%, AladinClientConfig 라인 100%·브랜치 90%. 임시 Java probe로 수정한 실제 RestClient에 HTTP 검색 주소를 넘겨 알라딘의 `200 application/json`을 수신·파싱했다. 키 없이 호출한 응답의 errorCode=1 확인이며 유효 키의 상품 데이터 검증은 아니다. 코드·보안 diff 검토와 `git diff --check` 완료.
- 재배포 후 운영 검증: 2026-10-13 01:04 KST에 인증된 Swagger 요청으로 `GET /api/v1/aladin?q=검정치마&limit=5&offset=0`이 `200`, 총 32건 중 실제 음반 5건을 반환했다(`req-82a1b2`). `GET /api/v1/aladin/used?page=0&size=5`는 `200`, 총 14,068건 중 실제 중고 음반 5건을 반환했다(`req-dafedc`). 음반 ID·제목·가수·가격 필드와 중고 페이지 정보(totalPages=2814, hasNext=true)를 확인했다. 두 경로의 기존 500 오류 해결을 확인했다. 운영 데이터 쓰기는 수행하지 않았다.
- 남은 작업: 실제 상품 상세 조회와 일별 시세 수집의 운영 검증. 보유 데이터의 총액·월별 조회·장르 분포는 아래 더미 데이터 검증으로 확인했다. Swagger가 범위 밖 months 입력을 전송 전에 막아 운영 `0/25` 서버 응답은 미검증. 운영에서 발견한 미인증/잘못된 JWT의 401 응답 형식 차이는 별도 보완 필요.
- 포트폴리오 운영 검증 준비 및 완료: 인증 계정의 컬렉션이 0건이어서 실제 알라딘 상품 5개(OWNED 4개/WISHLIST 1개)와 모의 과거 기록을 넣는 `docs/portfolio-demo-seed.sql`을 제공했다. 로컬 MySQL 9.3에서 SQL을 검증한 뒤 사용자가 운영에 입력했다. 2026-10-13 12:25 KST에 갱신된 인증으로 사용자 1의 `/me`, `/collections`, `/collections/summary`, `/portfolio/report?months=6`을 조회해 모두 200을 확인했다. 보유 4개의 평가 금액 합산(40,100+15,000+22,300+15,000=92,400)과 요약·리포트가 일치했고, 위시리스트 17,800원은 제외됐다. 월별 7월 15,000 → 8월 37,300 → 9월 52,300 → 10월 92,400, 비교일 9월 30일, 변화액 +40,100/변화율 +76.67%, INDIE_ROCK 2개·50%/CLASSIC 2개·50%를 확인했다. fallbackCount=4로 전부 기존 추정가이며 정기 수집/컬렉션 변경 쓰기 경로의 검증은 아니다. 포트폴리오 요청 ID `req-392feb`, 컬렉션 `req-fb36f6`, 요약 `req-8ea294`. agent는 운영 데이터를 변경하지 않았다.

## 구현 원칙

- 명세의 신규 API는 `/api/v1` 하위에 구현한다. 기존 HTML 화면과 실험성 API는 필요한 경우 유지하되, 클라이언트 앱 계약과 혼동되지 않도록 패키지와 경로를 분리한다.
- 응답 포맷은 `ApiResponse<T>`로 통일하고, 오류 응답은 명세의 `errorCode`, `fieldErrors`, `path`를 포함하도록 전역 예외 처리에서 관리한다.
- 인증 방식은 현재 JWT access token과 refresh token rotation 구조를 유지한다. 클라이언트 명세도 JWT Bearer 기준으로 보정했으며, 자체 회원가입/로그인은 지원하지 않고 OAuth 인가 코드 로그인 성공 시 기존 사용자를 조회하거나 새 사용자를 자동 생성한다.
- 프로젝트 초기 단계에서는 Flyway를 사용하지 않고 Hibernate `ddl-auto`로 DB 스키마를 관리하며, 엔티티의 컬럼명/제약조건을 테스트로 검증한다.
- 테스트는 도메인 서비스 단위 테스트와 `MockMvc` 기반 컨트롤러 테스트를 함께 작성한다.

## 구현 단계

아래 표는 최초 MVP 구현 이력이다. 현재 공급처와 상태는 위의 예스24 전환 및 Endpoint 진행 현황을 따른다.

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
| 완료 | 자체 회원가입/로그인 미지원 계약 반영 | `controller/v1/V1AuthController`, `SecurityConfig` | `SecurityConfigTests`, `V1AuthControllerTests` |
| 완료 | 사용자 프로필 필드 확장: nickname, bio, onboardingCompleted | `UserEntity` | `UserRepositoryTests` |
| 완료 | `GET /api/v1/me` 구현 | `V1UserController`, `V1UserService` | `V1UserServiceTests`, `SecurityConfigTests` |

### Phase 2: 아티스트와 온보딩

| 진행 | 작업 | 대상 파일 | 검증 |
| --- | --- | --- | --- |
| 완료 | Artist 엔티티 추가 | `entity/ArtistEntity.java` | `V1ClientApiIntegrationTests`, JPA 테스트 |
| 완료 | User-FavoriteArtist 관계 모델 추가 | `entity/UserFavoriteArtistEntity.java` | `V1ClientApiIntegrationTests`, JPA 테스트 |
| 완료 | `GET /api/v1/artists` 내부 아티스트 검색 구현 | `V1ArtistController`, `V1ArtistService` | `V1ArtistControllerTests`, `V1ClientApiIntegrationTests` |
| 완료 | `GET/PUT /api/v1/me/favorite-artists` 구현 | `V1UserController`, `V1ArtistService` | `V1ClientApiIntegrationTests` |

### Phase 3: 음반 카탈로그

| 진행 | 작업 | 대상 파일 | 검증 |
| --- | --- | --- | --- |
| 완료 | 앨범 검색 데이터 소스 정책 결정 | 앨범 검색은 알라딘 `ItemSearch` 결과를 사용하고 DB에 저장하지 않음 | 정책 문서화, `V1AladinControllerTests` |
| 완료 | 내부 Album 모델 제거 및 알라딘 itemId 기준 전환 | `V1AladinController`, `V1AlbumService`, `ReviewEntity` | `V1ClientApiIntegrationTests`, JPA 테스트 |
| 완료 | `GET /api/v1/aladin` 알라딘 음반 검색 구현 | `V1AladinController`, `AladinAlbumClient`, `V1AlbumService` | `V1AladinControllerTests`, `RestClientAladinAlbumClientTests`, `SecurityConfigTests` |
| 완료 | `GET /api/v1/aladin/{albumId}` 상세 구현 | `V1AladinController`, `V1AlbumService` | `V1ClientApiIntegrationTests` |

### Phase 4: 컬렉션과 시세

| 진행 | 작업 | 대상 파일 | 검증 |
| --- | --- | --- | --- |
| 완료 | CollectionItem 엔티티와 상태/컨디션 enum 추가 | `entity/CollectionItemEntity.java` | JPA 테스트 |
| 완료 | 컬렉션 CRUD API 구현 | `V1CollectionController`, `V1CollectionService` | `V1ClientApiIntegrationTests` |
| 완료 | `GET /api/v1/collections/summary` 구현 | `V1CollectionService` | `V1ClientApiIntegrationTests` |
| 완료 | `DELETE /api/v1/albums/{albumId}/wishlist` 구현 | `V1WishlistController`, `V1CollectionService` | `V1ClientApiIntegrationTests` |
| 완료 | 현재 추정 시세 산출 방식 결정 | 최신 유효 중고 시세 우선, 없으면 기존 추정가 사용. 총액은 OWNED만 합산 | `CollectionValuationServiceTests`, `V1PortfolioIntegrationTests` |
| 완료 | 내 포트폴리오·가치 이력·장르 집계 | `V1PortfolioService`, `PortfolioSnapshotEntity`, `V1PortfolioController` | `V1PortfolioIntegrationTests`, `PortfolioRepositoryTests` |
| 완료 | 보유 음반 일별 시세 수집 | `MarketPriceCollectionService`, `MarketPriceSnapshotStore`, `PortfolioScheduler` | `MarketPriceCollectionServiceTests`, `V1PortfolioIntegrationTests` |

### Phase 5: 리뷰

| 진행 | 작업 | 대상 파일 | 검증 |
| --- | --- | --- | --- |
| 완료 | Review 엔티티와 rating/content 제약 추가 | `entity/ReviewEntity.java` | JPA 테스트 |
| 완료 | 앨범 리뷰 목록/작성 API 구현 | `V1ReviewController`, `V1ReviewService` | `V1ClientApiIntegrationTests` |
| 완료 | 리뷰 수정/삭제와 작성자 권한 검증 구현 | `V1ReviewController`, `V1ReviewService` | `V1ClientApiIntegrationTests` |
| 완료 | `GET /api/v1/me/reviews` 구현 | `V1UserController`, `V1ReviewService` | `V1ClientApiIntegrationTests` |
| 완료 | 리뷰 신고와 신고 기반 목록 필터·블라인드 구현 | `ReviewReportEntity`, `ReviewReportRepository`, `V1ReviewReportService`, `V1ReviewController`, `ReviewRepository` | `V1ReviewReportServiceTests`, `V1ReviewReportTests`, `AccountDeletionServiceTests` |

### Phase 6: 홈, 마켓

| 진행 | 작업 | 대상 파일 | 검증 |
| --- | --- | --- | --- |
| 완료 | `GET /api/v1/aladin/new-releases` 저장 신보 목록 및 필터 구현 | `V1AladinController`, `V1NewReleaseService`, `AladinMusicReleaseRepository` | `V1AladinControllerTests`, `V1NewReleaseServiceTests`, `AladinMusicReleaseRepositoryTests` |
| 완료 | 중고 거래 데이터 모델, 외부 소스, 필터 구현 | MVP는 알라딘 중고 음반 ItemList/ItemLookUp API 기반으로 구현하고 `mediaType`, `genre` 필터는 서버에서 정규화 | 정책 문서화, `V1MarketServiceTests`, `RestClientAladinUsedMusicClientTests` |

## 최초 MVP 우선순위

1. 공통 응답, 오류 포맷, 인증 정책 정렬
2. `GET /api/v1/me`와 관심 아티스트 온보딩 API
3. 알라딘 앨범 목록/상세 API
4. 컬렉션 등록/목록/상세 API
5. 리뷰 API
6. 저장 신보 목록
7. 마켓

## 출시 DB 유지 결정

2026-11-24에 출시 DB를 현재 상태로 유지하기로 결정했다. 기존 알라딘 리뷰·컬렉션·위시리스트는 저장된 음반 ID로 계속 조회한다. 예스24 카탈로그에는 별도 범위의 음반 ID를 사용하며, 같은 판본의 리뷰·컬렉션도 각 음반 ID를 기준으로 조회한다. DB 초기화, 기존 음반 ID 이관, 양사 카탈로그의 자동 판본 연결은 출시 범위에서 제외한다.

## 후속 작업에서 결정할 사항

- 중고 베스트셀러와 개별 매물로 제공할 수 있는 탐색 범위, 전체 매물 시세에 필요한 공급처, 가격·매물 수 집계 기준을 정한다. [예스24 실호출 결과](yes24-catalog.md#예약판매와-중고-api-실호출-결과)

## 중고 마켓 및 시세 구현 계획

2026-11-24에 Spring 스케줄러로 실제 중고 가격을 수집해 기존 MySQL에 저장하기로 결정했다. 수집 기준은 사용자가 등록한 음반의 동일 판본과 판매 중 매물의 최저 등록가다. 예스24의 신품 상세 페이지에서 중고 최저가와 매물 수를 표시하는 사례를 확인했다. 이 페이지를 공급처로 쓰는 경우 자동 조회와 가격 이력 보관·표시가 허용되는 범위를 확인한 뒤 수집을 활성화한다. 판매처가 제공하는 API나 정기 파일도 같은 저장 흐름에 연결할 수 있다. [예스24 음반 상세 사례](https://www.yes24.com/product/goods/111114968) · [예스24 자동 접근 지침](https://www.yes24.com/robots.txt)

### 1. 일별 수집과 저장

- `MarketPriceCollectionService`의 공급처 조회와 사용자별 포트폴리오 총액 기록을 분리한다. 시세 수집은 별도 `@Scheduled`에서 실행하고 한국시간 03:10을 기본값으로 제안한다. 수집 활성화와 시각은 설정값으로 제어한다. 기존 `PortfolioScheduler`의 23:30 총액 기록은 유지한다.
- `OWNED`, `WISHLIST`, 활성 가격 알림에서 수집할 DiscPedia 음반 ID를 중복 제거한다. 가격 알림만 만든 음반도 포함한다. 최초 일별 실행에서 가격을 관측한 날짜부터 이력을 기록한다. 기존 알라딘 ID의 이력은 기존 ID로 조회한다.
- 공급처 조회 결과에 최저 등록가, 매물 수, 출처, 관측 시각을 담는다. 대표가와 매물 수는 같은 공급처의 동일한 판본·판매 범위를 사용한다. 원화 이력은 가격 기준이 같은 관측값끼리 비교한다.
- `market_price_snapshots`와 `MarketPriceSnapshotStore`를 재사용한다. `albumId + 한국시간 날짜`당 한 건만 저장하고, 날짜는 실제 조회 성공 시각으로 잡는다. 공급처가 매물 0건을 명시하면 `representativePrice=null`, `listingCount=0`을 저장한다. 시간 초과, 파싱 오류, 매물 요약 누락은 가격 미확인으로 처리해 그날 관측값을 쓰지 않고 재시도할 수 있게 한다.
- 수집 결과에 성공·매물 없음·실패 건수를 기록한다. 시연과 당일 재시도에는 `MARKET_PRICE_RUN_ON_STARTUP=true`로 앱 시작 시 같은 수집기를 실행한다. 같은 날 재실행 시 이미 저장된 가격과 발행된 알림의 중복을 막는다.

### 2. 시세·마켓 읽기 API

| API | 구현 방식 |
| --- | --- |
| `GET /albums/{albumId}/market-prices` | `V1P2MarketController`에서 저장 시세를 날짜 오름차순으로 조회한다. `WEEK`, `MONTH`, `ALL`에 맞춰 최신·최저·최고와 첫/마지막 유효 관측값 간 변동을 계산한다. 이력이 없으면 `200`, `points=[]`, 요약값 `null`을 반환한다. 관측 날짜가 하나면 변동값은 `null`이다. |
| `GET /market/movers` | 7일·30일의 첫/마지막 유효 가격으로 변동률을 계산한다. 유효값이 2개 이상이고 방향이 일치하는 음반에 장르·페이지 조건을 적용한다. 변동률 동률은 음반 ID 오름차순이다. 페이지를 자르기 전에 DB에서 집계·정렬하고, 목록 응답마다 상품별 외부 조회를 발생시키지 않는다. |
| `GET /catalog/{albumId}` | 상세 응답에 마지막 중고 관측일, 최저가와 매물 수를 표시할 수 있게 저장 시세를 연결한다. 매물 없음과 미확인·과거 관측을 구분할 수 있도록 기존 `used` 응답의 호환성을 확인하고 필드를 정한다. |
| `GET /catalog/used` | 중고 탐색 목록은 베스트셀러 등 목록을 제공하는 공급처에 별도로 연결한다. 매체·장르 필터, 페이지네이션, 구매 링크를 제공하고 목록의 공급 범위를 명세에 표시한다. 등록 음반별 시세 수집과는 독립적으로 구현할 수 있다. |

### 3. 가격 알림 API와 발행

| API | 구현 방식 |
| --- | --- |
| `GET /me/price-alerts` | `price_alerts`에서 JWT 사용자의 조건만 최근 수정순으로 조회한다. `active` 필터와 페이지네이션을 적용한다. |
| `POST /albums/{albumId}/price-alerts` | 음반 존재와 요청을 검증한 후 조건을 저장한다. 목표가 조건은 `targetPrice > 0`, 변동률 조건은 `0 < changeRateThreshold <= 1000`을 검증한다. 각 조건에 필요한 기준값만 허용한다. |
| `PATCH /price-alerts/{priceAlertId}` | 소유자 검증 후 보낸 필드만 적용하고 변경 결과 전체를 검증한다. 조건·기준값이 바뀌면 이전 조건 충족 상태를 초기화하고 다음 관측부터 평가한다. |
| `DELETE /price-alerts/{priceAlertId}` | 소유자 검증 후 알림 조건을 삭제한다. 다른 사용자의 조건은 `403`, 존재하지 않는 조건은 `404`로 처리한다. 발행된 알림 이력은 보존한다. |

- 새 유효 시세의 목표가 충족 여부나 직전 유효 시세 대비 변동률을 평가한다. `ONCE`는 첫 발행 후 비활성화하고, `REPEAT`는 유효 가격이 조건을 벗어났다가 다시 충족할 때 발행한다. 매물 없음이나 조회 실패는 조건 해제로 간주하지 않는다.
- `notificationsEnabled`와 `priceAlertEnabled`를 적용하고, 기존 인앱 발행·FCM 대기열을 사용한다. 알림 조건과 관측일로 중복을 판별한다. 현재 `album_notifications`의 사용자·유형·음반 유니크 제약은 반복 가격 알림을 막으므로, 기존 신보·예약판매의 1회 발행을 보존하는 중복 방지 키로 변경한다. 기존 MySQL 데이터가 있는 환경에서 제약 교체와 기존 알림 조회를 검증한다.
- 시세 저장 후 발행이 실패하면 이미 저장된 관측값도 재평가할 수 있게 한다. 가격 알림 상태 변경과 인앱 알림 예약은 같은 트랜잭션에서 처리한다. 이미 처리한 관측값으로 중복 발행되지 않도록 DB에서 보장한다.

### 4. 컬렉션·포트폴리오 반영과 검증

- 기존 포트폴리오가 읽는 최신 유효 시세에 새 관측값을 연결한다. 보유액·월별 총액 계산은 기존 서비스를 재사용한다. 컬렉션의 `priceChangeAmount`, `priceChangeRate`를 직전 시세 기준으로 전환하는 작업은 클라이언트의 필드 의미·`null` 처리와 함께 반영한다.
- 수집기는 고정 시계와 모의 응답으로 첫 수집, 자정 경계, 같은 날 재실행, 매물 0건, 부분 실패와 재시도를 검증한다. API는 `MockMvc`로 빈 이력, 관측값 1건, 변동률 정렬·페이지, 사용자별 접근, `ONCE`·`REPEAT`·중복 발행, Swagger 응답을 검증한다.
- 공급처의 이용 범위를 확인한 뒤 실제 등록 음반 몇 건으로 원본 화면의 최저가·매물 수와 DB 저장값을 대조한다. 같은 날짜에 재실행해 중복이 없는지 확인하고, 서로 다른 날짜의 유효 관측이 생기면 차트·급등락·가격 알림을 검증한다.
- 구현은 **시세 저장과 차트 → 가격 알림 CRUD·평가 → 급등락과 상세·컬렉션 반영** 순으로 진행한다. 중고 탐색 목록은 공급 범위가 확정되는 시점에 별도로 진행한다. 단계별 완료 시 P2 명세·Swagger·정적 API 문서와 구현 계획 상태를 갱신한다.

## 검증 전략

- 공통/컨트롤러: `MockMvc`로 status, `ApiResponse` envelope, validation 오류, 인증 오류를 검증한다.
- 서비스: Mockito 기반 단위 테스트로 도메인 계산, 권한 검증, 외부 API mapping을 검증한다.
- JPA: H2 MySQL 호환 모드에서 엔티티 mapping을 `ddl-auto: create-drop`으로 검증한다.
- 보안: 공개 경로와 인증 필요 경로를 `SecurityConfigTests`로 고정한다.
- 회귀: 각 phase 완료 시 `./gradlew test`를 실행하고 결과를 이 문서의 변경 이력에 남긴다.

## 변경 이력

| 날짜 | 변경 | 진행 상태 업데이트 | 검증 |
| --- | --- | --- | --- |
| 2026-05-03 | 클라이언트 API 명세 기준 최초 구현 계획 작성 | 현재 구현 범위 분석 및 endpoint별 상태 표기 | 문서 변경만 수행, 테스트 미실행 |
| 2026-05-03 | `/api/v1` Swagger 전달용 컨트롤러/DTO 껍데기 추가 | 서비스/엔티티 없이 샘플 `ApiResponse<T>`를 반환하는 `V1*Controller`와 DTO 추가 | `./gradlew test` 통과 |
| 2026-05-04 | Phase 0 API 기반 정렬 착수 및 완료 | `/api/v1` 공개/보호 경로 정책, v1 오류 envelope, JWT Bearer 인증 명세 보정 완료 | `./gradlew test` 통과 |
| 2026-05-05 | Phase 1 OAuth + JWT 사용자 API 구현 | OAuth authorize/login, v1 logout, 사용자 프로필 필드, `GET /api/v1/me` 완료. 자체 signup/login은 보류 API로 확정 | `./gradlew test` 통과 |
| 2026-05-14 | 내 프로필 수정 API 제거 | `PATCH /api/v1/me` 컨트롤러/서비스/DTO/문서 계약 제거 | `./gradlew test` 통과 |
| 2026-05-13 | `/api/v1/artists`를 내부 아티스트 검색 응답으로 정리 | 내부 `artists` 테이블 검색 결과를 페이지 응답으로 반환하도록 변경 | `./gradlew test` 통과 |
| 2026-05-07 | Phase 2-6 클라이언트 API 구현 완료 | Artist, FavoriteArtist, Album, CollectionItem, Review, Home, Portfolio, Market JPA 모델과 `/api/v1` 엔드포인트 구현. 샘플 컨트롤러 응답을 실제 서비스/엔티티 기반 응답으로 교체 | `./gradlew test` 통과 |
| 2026-05-07 | OAuth-only 인증 계약 반영 | 자체 signup/login API와 공개 경로를 제거하고, OAuth authorize/login 기반 자동 가입 계약으로 문서 갱신 | `./gradlew test` 통과 |
| 2026-05-11 | refresh/logout API 경로 정렬 | `/api/v1/auth/refresh` 추가, `/api/v1/auth/logout` 공개 refresh-cookie cleanup API로 정렬, v1 refresh 실패 응답 envelope 적용 | `./gradlew test --tests com.discpedia.controller.v1.V1AuthControllerTests --tests com.discpedia.config.SecurityConfigTests` 통과 |
| 2026-05-13 | 중고 음반 최신 등록순 목록을 알라딘 API 기반으로 변경 | `/api/v1/aladin/used`와 홈 `usedMarketAlbums`를 알라딘 최신 중고 음반 상품 응답으로 전환 | `./gradlew test` 통과 |
| 2026-05-14 | 알림 관련 API 제거 | `V1NotificationController`, `V1NotificationService`, 알림 DTO/엔티티/리포지토리와 문서 계약 제거 | `./gradlew test` 통과 |
| 2026-05-14 | `/api/v1/artists` 기본 목록 조회 지원 | `q`를 optional로 바꾸고 검색어가 없거나 빈 값이면 이름순 전체 목록 페이지를 반환하도록 변경 | `./gradlew test` 통과 |
| 2026-05-13 | 중고 거래 요약 API를 알라딘 상품 상세 API로 대체 | `/api/v1/aladin/used/{aladinItemId}/summary` 제거, `/api/v1/aladin/used/{aladinItemId}` 추가 | `./gradlew test` 통과 |
| 2026-05-13 | 홈 통합 피드 제거 및 저장 신보 목록 API 추가 | `/api/v1/home` 제거, `/api/v1/aladin/new-releases`를 알라딘 신보 저장 테이블 기반 페이지 응답으로 구현 | `./gradlew test` 통과 |
| 2026-05-13 | 신보 상세 조회 API 추가 | `/api/v1/aladin/new-releases/{aladinItemId}`를 알라딘 `ItemLookUp` 실시간 조회 기반으로 구현 | `./gradlew test` 통과 |
| 2026-05-14 | 알라딘 상세 API 통합 | 신보 상세와 중고 상세 별도 API를 제거하고 `/api/v1/aladin/{albumId}`가 상품 상세, 중고 정보, 리뷰 요약을 항상 반환하도록 통합 | `./gradlew test` 통과 |
| 2026-05-14 | 알라딘 목록 경로 및 컨트롤러 통합 | 알라딘 검색/상세/신보 목록/중고 목록을 `V1AladinController`와 `/api/v1/aladin` 하위 경로로 통합 | `./gradlew test` 통과 |
| 2026-05-13 | 앨범 컨트롤러 통합 | 앨범 검색 엔드포인트를 `V1AlbumController`로 통합하고 테스트를 `V1AlbumControllerTests`로 이동 | `./gradlew test` 통과 |
| 2026-05-13 | 내부 앨범 엔티티 제거 및 기준키 전환 | 앨범 상세/리뷰/컬렉션/포트폴리오 기준을 알라딘 `aladinItemId` 상품 스냅샷 기준으로 변경 | `./gradlew test` 통과 |
| 2026-05-14 | 포트폴리오 리포트 API 제거 | 구현 전 샘플 API인 `GET /api/v1/portfolio/report` 컨트롤러, DTO, 테스트, 명세 문서 항목 제거 | `./gradlew test` 통과 |
| 2026-05-13 | 알라딘 음반 API 전환 | 앨범 검색/상세/리뷰 기준을 알라딘 `itemId`로 통일하고 이전 외부 음반 API 설정/서비스/DTO/테스트를 제거 | `./gradlew test` 통과 |
| 2026-06-03 | 앨범 기준 위시리스트 저장 취소 API 추가 | `DELETE /api/v1/albums/{albumId}/wishlist`를 추가하고 `WISHLIST` 컬렉션 항목만 멱등 삭제하도록 구현 | `./gradlew test --tests com.discpedia.controller.v1.V1ClientApiIntegrationTests.deletesWishlistItemByAladinAlbumIdIdempotently` 통과 |
| 2026-06-04 | 내 프로필 컬렉션 카운트 기준 수정 | `GET /api/v1/me`의 `collectionCount`가 `WISHLIST` 항목을 제외하고 `OWNED` 항목만 집계하도록 수정 | `./gradlew test` 통과 |
| 2026-06-07 | 신보/중고 음반 목록 필터 추가 | `GET /api/v1/aladin/new-releases`, `GET /api/v1/aladin/used`에 `mediaType`, `genre` 쿼리 필터 추가. 알라딘 `CategoryId`는 내부 `MusicGenre`로 정규화 | `./gradlew test` 통과 |
| 2026-10-01 | P2 알림·시세·공연 API 계약 공개 | 컨트롤러·문서용 DTO로 22개 API 공개. Swagger·Markdown·정적 HTML에 `[2학기 구현 범위: 구현 전]` 표시. 인증 요청은 `501 P2_NOT_IMPLEMENTED` 반환. RNK 제외, 실제 기능 개발은 미착수 | `./gradlew test` 통과. 22개 경로의 `501`·미인증 `401`·OpenAPI 스키마 검증, 정적 HTML/Markdown 경로 일치 및 JSON 예시 검증 통과 |
| 2026-10-12 | 내 포트폴리오 백엔드 구현 | 총 가치·월별 실제 보유 총액 이력·전월 대비 변화·장르별 보유 개수 분포 API 추가. OWNED 시세 일별 수집, 컬렉션 평가 연동, 변경/삭제 후 당일 이력 갱신과 과거 보존. 환경 변수·API·운영 문서 갱신 | 전체 Gradle test 183개 통과, bootJar 성공. 임시 JaCoCo init script로 전체 라인 84.25%, 브랜치 62.98%, V1PortfolioService 라인 100%. H2 unique 제약·시세 하락·조회 실패/재시도·한국 자정·nullable OpenAPI·사용자 분리 검증. 정적 HTML JS·schema 참조·JSON 예시 검증 통과. 실제 외부 API·운영 MySQL 연동은 미실행 |
| 2026-10-13 | 운영 알라딘 응답 형식 호환 보완 | 운영 검색·중고 목록의 text/html 변환 실패 확인. 두 알라딘 전용 RestClient에 JSON 변환기 추가, 일반 JSON 유지 및 실제 HTML 파싱 실패 검증. 소스 수정 완료, 재배포 후 운영 재검증 필요 | 회귀 6개 포함 전체 test 189개 통과, bootJar 성공. 임시 JaCoCo 전체 라인 84.31%, 브랜치 62.98%, AladinClientConfig 라인 100%. 코드·보안 diff 검토, diff check 통과 |
| 2026-10-13 | 알라딘 HTTP 리다이렉트 원인 보완 | 첫 재배포 후 실제 HTML 본문 확인. 기본 주소를 HTTPS로 변경하고 기존 공식 HTTP endpoint 설정은 요청 시 HTTPS로 자동 전환. 이전 text/html 변환기 제거. 운영 이미지 재배포·재검증 필요 | 전체 test 192개 통과, bootJar 성공. 전체 라인 84.36%, 브랜치 63.39%, 변경한 설정 클래스 라인 100%·브랜치 90%. 수정 RestClient의 실제 HTTP→HTTPS 전환 및 알라딘 JSON 수신·파싱 확인(인증 키 없음). 코드·보안 diff 검토, diff check 통과 |
| 2026-10-13 | 알라딘 검색·중고 목록 운영 정상화 확인 | 재배포 후 두 API의 기존 500 오류 해결 확인. 검색·중고 목록 운영 연동 검증 완료, 상품 상세·포트폴리오 일별 수집은 후속 검증 대상 | 01:04 KST 인증 GET 요청: 검정치마 검색 200·총 32건/반환 5건, 중고 목록 200·총 14,068건/반환 5건. 실제 ID·제목·가수·가격 및 페이지 정보 확인. 요청 ID req-82a1b2, req-dafedc. 문서만 갱신, Gradle 테스트 재실행 없음 |
| 2026-10-13 | 포트폴리오 실제 상품 기반 더미 SQL 제공 | 미등록 테스트 계정용 실제 알라딘 상품 메타데이터와 모의 보유·과거 기록 입력 SQL 및 기대 응답 문서 추가. 공용 시세 읽기만 수행, 재실행·기존 계정 데이터 보호. 운영 입력·API 검증 대기 | 분리된 로컬 MySQL 9.3에서 SQL 실행: 총액 92,400원·보유/fallback 4개·장르 50%/50%·월별 마지막 기록·변화율 76.67% 확인. 시세 우선 시 89,400원/fallback 3개, 미래·null 시세 제외 확인. 없는 사용자·기존 컬렉션/이력·재실행 건너뛰기, source 배치 입력과 중간 SQL 오류 롤백 통과. SQL/code diff 검토, diff check 통과. Gradle 재실행 없음, 운영 MySQL 8.4 미실행 |
| 2026-10-13 | 더미 보유 데이터의 운영 포트폴리오 조회 검증 완료 | 사용자 SQL 입력 후 총액·월별 마지막 기록·장르 분포가 기대값과 일치. 추정가 기반 조회/집계 확인, 정기 시세 수집은 후속 검증 | 12:25 KST 사용자 1의 인증된 GET 4개 모두 200. 보유 4개 평가 금액 합계=컬렉션 요약=리포트 92,400원, 위시리스트 1개 제외. 월별 15,000/37,300/52,300/92,400, 9월 30일 대비 +40,100원·+76.67%, 장르 2개씩 50% 확인. fallbackCount=4. 실제 응답으로 13개 일치 조건 검산. 요청 ID req-392feb/req-fb36f6/req-8ea294. 문서만 갱신, Gradle 재실행 없음 |
| 2026-11-19 | 예스24 기본 카탈로그 전환 | 음반 검색·상세·신보와 리뷰·컬렉션 등록을 예스24 데이터로 연결. 기존 경로·ID와 저장 데이터 호환. 신규 중고 시세 수집은 공급처 확보 전 중단 | H2 전체 테스트 197개 통과, 정적 OpenAPI JavaScript 및 명세 JSON 검사 통과 |
| 2026-11-20 | 예스24 전환 문서 정리 | 현행 연동·호환 경로·포트폴리오 정책을 갱신하고 중고 API 실호출 결과와 예약판매 감지 기획을 반영 | 격리 H2에서 Gradle 전체 테스트 198개 통과, 정적 OpenAPI와 명세 JSON 검증 통과 |
| 2026-11-20 | 신보·예약판매 인앱 알림 | 예스24 모드에서 한국시간 03:00 수집·DB 저장, 09:00 발행, 알림 설정·목록·읽음 API 6개 구현. 신보 최초 관측 기준, 위시리스트 상세 감지, 중복 방지와 발행 지연 처리 적용 | 격리 H2 전체 196개 테스트와 `bootJar` 통과. 09:00 전후, 중복 수집·발행, 소유자 제한, 수신 해제, 상류 응답 장애 후 만기 발행, 실제 예스24 상품 필드 및 정적 OpenAPI·명세 예시 확인 |
| 2026-11-20 | FCM 기기 푸시 연동 | 기기 토큰 등록·갱신·해제, 동의자 발송 대기열, 일시 오류 재시도와 미등록 토큰 해제 구현. Firebase 신규 프로젝트와 HTTP v1 활성 상태 확인. 서버 자격 증명·앱 등록은 후속 연결 | 격리 H2 전체 201개 테스트와 `bootJar` 통과. FCM Java SDK HTTP v1 요청과 오류 응답을 모의 통신으로 검증하고 정적 OpenAPI와 명세를 확인 |
| 2026-11-20 | FCM 백엔드 인증 준비 | 전용 서비스 계정에 DiscPedia 프로젝트의 FCM API 관리자 역할 부여 확인. Docker Compose secret 및 앱·DB 없이 실행하는 `checkFcmConnection` 작업 추가 | 격리 H2 전체 202개 테스트와 `bootJar` 통과. 모의 HTTP v1 요청의 `validate_only=true`와 로컬·운영 Compose 설정 확인. 실제 백엔드 인증 확인은 유효한 ADC 연결 후 진행 |
| 2026-11-20 | Firebase Android·iOS 앱 등록 | Firebase 프로젝트 `discpedia-a724c`에 두 플랫폼의 `com.discpedia.app` 등록 | Firebase 프로젝트 설정의 앱 목록과 플랫폼별 Firebase App ID 확인 |
| 2026-11-20 | 로컬 백엔드 FCM 인증 연결 | 전용 서비스 계정 자격 증명을 로컬 ADC에 연결하고 실행 환경에 FCM을 활성화 | 실제 FCM HTTP v1의 `validate_only` 요청 성공, Docker Compose 앱 전용 자격 증명 마운트 설정 확인 |
| 2026-11-24 | 공연 관람 기록 정책 및 데이터 소스 검토 | 수동 입력 보장, KOPIS 후보, 회차·중복·예정/완료·본인 조회 정책을 P2 명세와 결정 문서에 반영. 콘서트 API 8개는 계속 501이며 화면 설계·구현 대기 | 문서만 변경. `git diff --check` 및 명세 간 일치 여부 확인, Gradle 테스트는 실행하지 않음 |
| 2026-11-24 | 출시 DB 유지 결정 | 기존 데이터와 음반 ID를 보존하고 DB 초기화·ID 이관·양사 카탈로그 자동 판본 연결을 출시 범위에서 제외 | 문서와 현행 동작 대조 및 `git diff --check` |
| 2026-11-24 | 중고 마켓·시세 구현 계획 | Spring 스케줄러·MySQL 기반 실측값 수집과 P2 시세 API 구현 순서 기록 | 기존 스케줄러·저장 모델·알림 제약 대조 및 `git diff --check` |
| 2026-11-24 | 시세 이력 API 구현 | `GET /albums/{albumId}/market-prices` 구현 및 계약 문서 반영 | MockMvc/API 계약 테스트 및 `git diff --check` |
| 2026-11-24 | 가격 알림 목록 API 구현 | `GET /me/price-alerts` 구현 및 계약 문서 반영 | MockMvc/API 계약 테스트 및 `git diff --check` |
| 2026-11-24 | 가격 알림 등록 API 구현 | `POST /albums/{albumId}/price-alerts` 구현 및 계약 문서 반영 | MockMvc/API 계약 테스트 및 `git diff --check` |
| 2026-11-24 | 가격 알림 수정 API 구현 | `PATCH /price-alerts/{priceAlertId}` 구현 및 계약 문서 반영 | MockMvc/API 계약 테스트 및 `git diff --check` |
| 2026-11-24 | 가격 알림 삭제 API 구현 | `DELETE /price-alerts/{priceAlertId}` 구현 및 계약 문서 반영 | MockMvc/API 계약 테스트 및 `git diff --check` |
| 2026-11-24 | 시세 급등락 API 구현 | `GET /market/movers` 구현 및 계약 문서 반영 | MockMvc/API 계약 테스트 및 `git diff --check` |
| 2026-11-24 | 시세 알림 발행 구현 | 일별 관측 기반 조건 평가, ONCE·REPEAT, 기존 알림함·FCM 발송 연동 | 가격 알림 및 기존 알림 회귀 테스트와 `git diff --check` |
| 2026-11-24 | 음반 상세 중고 요약 구현 | `GET /catalog/{albumId}`에 마지막 저장 매물가·수·관측일 연결 | 예스24 통합 테스트 및 `git diff --check` |
| 2026-11-24 | 예스24 중고 목록 API 구현 | `GET /catalog/used`에 중고 베스트셀러 매핑, 판매 중 필터와 페이지 적용 | 실제 공급 응답 필드 확인, 통합 테스트 및 `git diff --check` |
| 2026-11-24 | 컬렉션 목록에 시세 변동 반영 | `GET /collections`가 최근 두 유효 관측을 비교 | 컬렉션·포트폴리오 통합 테스트 및 `git diff --check` |
| 2026-11-24 | 컬렉션 상세에 시세 변동 반영 | 상세 및 수정 응답이 최근 두 유효 관측을 비교 | 전체 Gradle 테스트와 `git diff --check` |
| 2026-11-24 | 예스24 시세 실행·검증 정리 | 한국시간 03:10 정기 실행 및 선택적 시작 시 수집, 시세 API 6개 완료 상태 반영 | Gradle 테스트 213개와 bootJar 통과. 격리 MySQL 9.3에서 기존 알림 보존·반복 알림 제약 전환 확인. 예스24 실측 1건 저장 후 같은 날 재실행 시 한 건 유지 확인. 정적 OpenAPI JavaScript 검증 |
| 2026-11-27 | AI 음반 추천 | LLM 후보의 카탈로그 매칭, 주간 추천·피드백·채팅 4개 API, 신규 테이블 3개 구현 | 전체 Gradle 테스트 228개와 bootJar 통과. 격리 MySQL 9.3 스키마 추가 및 기존 사용자 보존, 예스24 실제 검색 응답, 정적·런타임 OpenAPI 확인. 실제 LLM 호출은 모델 설정 후 검증 |
| 2026-11-27 | AI 대화방과 문맥 압축 | 대화방·메시지 4개 API, 원본 보관, 롤링 요약, 이전 추천 카드·중고가 조회 추가 | Gradle 테스트 234개와 bootJar 통과. 실제 Luna 가상 대화 압축·참조, 격리 MySQL 9.3 스키마 추가와 인증된 대화방 API 확인 |
| 2026-11-27 | AI 대화방 후속 기능 | 이전 추천 검색, 중고가 비교, 대체 매체 검색, 명시적 위시리스트 저장 추가. 대화 응답 저장 열 확장 | Gradle 테스트 237개와 bootJar 통과. 실제 Luna·예스24, 격리 MySQL로 네 가지 시나리오와 기존 열 업그레이드 확인 |
| 2026-11-30 | 공연 관람 기록 구현 계약 확정 | 미래 날짜 완료 거부, 후기·셋리스트 상태 제한과 보존, 중복 정규화, PATCH null 의미, 셋리스트 기본값, 포스터 업로드 후속 범위를 정책·P2 명세에 반영. 콘서트 API 8개는 계속 501 | 문서만 변경. `git diff --check` 및 명세 간 일치 여부 확인, Gradle 테스트는 실행하지 않음 |
| 2026-12-05 | 공연 관람 기록 등록·목록·상세 | 수동 입력·내부 아티스트 스냅샷, 한국시간 관람 완료 날짜, 중복 회차 제한, 소유자 조회, 후기 미리보기·셋리스트 수를 반환하는 첫 3개 API 구현 | MockMvc 통합 테스트 및 P2 계약 테스트 통과. 남은 5개 경로는 501 유지 |
| 2026-12-05 | 공연 관람 기록 수정·삭제 | PATCH 생략·null 구분, 아티스트 변경, 날짜·중복·소유자 검증과 후기·셋리스트 동시 삭제 구현 | 관람 기록 MockMvc 및 P2 계약 테스트로 검증. 후기·셋리스트 3개 경로는 501 유지 |
| 2026-12-05 | 관람 후기 작성·수정·삭제 | `V1ConcertReviewService`로 후기 변경 로직 분리. PUT 전체 교체·DELETE 멱등 삭제, 1~5점·필수 본문 5000자 제한, 관람 완료 상태·소유자 검증, 기존 사용자 잠금을 통한 동시 변경 제어 구현 | 전체 Gradle 테스트 255개 통과. 서비스 분리 후 관람 기록·P2 계약 테스트 41개 재검증 통과. 후기 생성·교체·멱등 삭제, 소수·문자열 별점과 숫자 본문 거부, 이모지 포함 5000자 저장·조회, 상태·소유자 및 OpenAPI 계약 검증. 셋리스트 1개 경로는 501 유지 |
| 2026-12-05 | 셋리스트 저장·전체 교체 | 별도 서비스, 사용자 잠금·소유자·관람 완료 검증, 최대 100곡과 연속 순번, 반복 연주·기본값·빈 배열 삭제 구현. 전체 교체를 단일 트랜잭션으로 처리 | 전체 Gradle 테스트 258개 통과. 전체 교체·정렬·기본값·빈 배열 삭제, 100곡·150자 아티스트 스냅샷, 오류 시 기존 목록 보존, 소유자·관람 상태·미인증 및 P2 22개 경로 OpenAPI 검증 |
| 2026-12-06 | 셋리스트 입력·응답 계약 보완 | 요청·응답 DTO 분리로 직접 입력 아티스트명 100자·응답 스냅샷 150자 스키마 명시. 제목·아티스트명·메모의 코드 포인트 길이 검증 적용 | 관람 기록·P2 계약 테스트 45개 통과. 이모지 경계값 저장·조회·초과 거부와 OpenAPI 요청·응답 길이 검증. H2 길이 보정은 테스트 메서드의 @Sql로 적용 |
| 2026-12-06 | 리뷰 좋아요 알림 | 최초 좋아요 이력, 작성자 알림 설정·알림함·FCM 연동. 앱은 딥링크의 `reviewId`로 리뷰 위치를 표시해야 함 | 전체 Gradle 테스트 262개와 bootJar 통과. 격리 MySQL에서 기존 알림 ENUM에 REVIEW_LIKE 추가 확인 |
| 2026-12-06 | KOPIS 클라이언트·공연 목록 검색 | GET /performances, 대중음악 장르, 최대 31일 기간·공연명 검색·페이지 처리, XML 파싱·누락값·외부 오류 응답 구현. 인증키·타임아웃 설정 추가 | 최신 main 통합 후 전체 Gradle 테스트 272개 통과. XML·HTTP 오류·타임아웃·인증키 누락·검색 인코딩·페이지·인증·OpenAPI 검증. 기존 연결 점검 명령으로 목록 5건·상세 1건 실호출 확인. 상세 API·캐시·프런트 연결은 후속 |
| 2026-12-06 | KOPIS 공연 상세 | GET /performances/{kopisId}, 출연진·공연시간 안내 원문과 공연 기본 정보 반환. HTTP·XML 공통 처리 재사용, ID 형식·단일 결과·응답 ID 일치 검증과 404 처리 | 전체 Gradle 테스트 279개 통과. 상세 정상·선택값 누락·404·ID 불일치·복수 결과·XXE·인증·오류 응답 검증. 최종 Swagger ID 패턴을 포함한 공연 API 통합 테스트 9개 재검증 통과. 캐시·프런트 연결은 후속 |
| 2026-12-07 | 회원 탈퇴 | DELETE /me 추가. 리뷰·좋아요(타인 리뷰 likeCount 보정), 컬렉션·위시리스트, 관심 아티스트, 관람 기록·후기·셋리스트, AI 대화·추천·피드백, 알림·알림 설정·가격 알림, 내 좋아요로 타인에게 발행된 REVIEW_LIKE 알림, 푸시 기기·발송 대기열, 포트폴리오 이력, refresh token, 사용자 행 삭제. 스키마 변경 없음 | 전체 Gradle 테스트 284개 통과(H2 MySQL 모드). 서비스 테스트로 모든 테이블 삭제·타인 데이터 보존·likeCount 보정·재호출 무동작, 통합 테스트로 응답·cookie 삭제·refresh 거부·401·동일 OAuth 계정 재가입 시 새 사용자 확인. 실제 MySQL 검증과 unlink는 후속 |
| 2026-12-07 | 리뷰 신고 | POST /reviews/{reviewId}/reports 추가(Google Play UGC 정책의 앱 내 신고). 신규 테이블 `review_reports`(ddl-auto). 신고자 본인 목록·음반 상세 리뷰 요약에서 즉시 제외, 서로 다른 사용자 3명 이상 신고 시 공개 목록 블라인드(작성자의 `/me/reviews`에는 표시). 재신고 멱등, 내 리뷰 신고 400, 리뷰 삭제·회원 탈퇴 시 신고 삭제 | 전체 Gradle 테스트 299개 통과(H2 MySQL 모드). 서비스 테스트로 저장·상세 정규화·멱등·본인 리뷰·404·임계값 블라인드, MockMvc로 성공·멱등·400·404·검증 오류·401·신고자 목록 제외·3명 블라인드·리뷰 삭제·회원 탈퇴 확인. 실제 MySQL 스키마 생성 검증은 후속 |
| 2026-12-07 | 내 리뷰 블라인드 표시 | `GET /me/reviews` 항목과 리뷰 작성·수정 응답에 `hidden` 추가(신고 3명 이상 블라인드 여부). 기존 필드 유지. 작성자는 블라인드 리뷰를 삭제한 뒤 같은 음반에 새 리뷰 작성 가능(삭제 시 신고도 삭제) | 전체 Gradle 테스트 300개 통과(H2 MySQL 모드). MockMvc로 평소 false, 3명 신고 후 true, 수정 응답 true 유지, 작성자 삭제, 같은 음반 재작성 201·새 리뷰 false·공개 목록 재노출 확인 |
