# DiscPedia 클라이언트 API Endpoint 명세

## 문서 목적

이 문서는 Figma UI 분석 문서인 `docs/figma-ui-analysis.md`를 바탕으로 클라이언트 앱 구현에 필요한 REST API 계약을 정리한다. 현재 저장소에는 기존 협업 에디터용 API가 일부 구현되어 있으므로, 이 문서의 DiscPedia API는 신규 구현 대상 명세로 본다.

홈과 대화형 음반 추천은 [AI 음반 추천 API](#ai-음반-추천-api)를 참고한다.

P2(2학기) 기능의 계약은 [P2 API 명세](discpedia-p2-api-spec.md)를 참고한다. 예스24 신보·예약판매 인앱 알림, FCM 기기 등록·해제와 푸시 발송, 시세 차트·가격 알림·급등락 조회를 지원한다. 구현 전인 공연 관람 기록 8개 API는 `501 P2_NOT_IMPLEMENTED`를 반환한다.

`GET /portfolio/report`는 보유 음반의 사용자별 가치 이력을 제공한다. [내 포트폴리오](portfolio.md)

2026-11-19부터 기본 음반 카탈로그는 예스24다. `/catalog` 하위 경로를 사용하며 `/aladin` 하위 기존 경로도 같은 동작으로 제공한다. 명세의 경로는 `/api/v1` 기준이다. 공급처 설정과 실호출 확인 범위는 [예스24 음반 카탈로그 연동](yes24-catalog.md)을 참고한다.

## 공통 규칙

### Base URL

```text
/api/v1
```

### 인증 방식

- 현재 백엔드 구조와 모바일 클라이언트 연동 가능성을 고려해 JWT Bearer 인증을 우선 사용한다.
- 클라이언트는 로그인 성공 후 발급되는 access token을 `Authorization: Bearer {accessToken}` 헤더로 포함해 인증 API를 호출한다.
- refresh token은 기존 구현처럼 HttpOnly cookie 기반 rotation으로 관리하며, access token 재발급 API는 `POST /api/v1/auth/refresh`를 사용한다.

### 공통 응답 포맷

기존 `ApiResponse<T>` 포맷을 유지한다.

```json
{
  "success": true,
  "message": "OK",
  "data": {},
  "timestamp": "2026-05-03T12:00:00Z"
}
```

실패 응답 예시:

```json
{
  "success": false,
  "message": "Validation failed",
  "data": {
    "status": 400,
    "error": "Bad Request",
    "errorCode": "VALIDATION_ERROR",
    "path": "/api/v1/collections",
    "fieldErrors": {
      "purchasePrice": "purchasePrice must be positive"
    }
  },
  "timestamp": "2026-05-03T12:00:00Z"
}
```

### Pagination

목록 API는 기본적으로 `page`, `size`, `sort` query parameter를 지원한다.

```text
?page=0&size=20&sort=createdAt,desc
```

페이지 응답은 다음 구조를 사용한다.

```json
{
  "items": [],
  "page": 0,
  "size": 20,
  "totalItems": 120,
  "totalPages": 6,
  "hasNext": true
}
```

### Enum

```text
MediaType: LP, CD, ETC
CollectionStatus: OWNED, WISHLIST
Condition: NEW, SEALED, USED
ReviewSort: LATEST, RATING_DESC, RATING_ASC
```

### 음반 ID

`albumId`와 기존 JSON 필드명 `aladinItemId`는 DiscPedia에서 사용하는 동일한 숫자 ID다. 클라이언트는 검색·신보 응답에 포함된 ID를 그대로 상세, 리뷰, 위시리스트, 컬렉션에 전달한다. 기존 알라딘 ID는 그대로 사용하며, 예스24 상품에는 기존 ID와 겹치지 않는 별도 범위를 사용한다. 기존 알라딘 음반 상세는 DB에 남은 신보·컬렉션·리뷰의 상품 정보로 조회한다.

리뷰와 컬렉션(위시리스트 포함)은 저장된 음반 ID를 기준으로 조회한다. 알라딘과 예스24에 같은 판본이 있어도 각 상품은 별개의 음반 ID로 조회된다. [출시 DB 유지 결정](discpedia-client-api-implementation-plan.md#출시-db-유지-결정)

## Endpoint 요약

| 영역 | Method | Endpoint | 설명 | 인증 |
| --- | --- | --- | --- | --- |
| Auth | POST | `/auth/refresh` | Access token 재발급 | Cookie |
| Auth | POST | `/auth/logout` | 로그아웃 | Cookie |
| Auth | GET | `/auth/oauth/{provider}/authorize` | OAuth 로그인 URL 발급 | N |
| Auth | POST | `/auth/oauth/{provider}/login` | OAuth 인가 코드 로그인 | N |
| User | GET | `/me` | 내 프로필 조회 | Y |
| User | DELETE | `/me` | 회원 탈퇴 (계정과 모든 사용자 데이터 영구 삭제) | Y |
| New Releases | GET | `/catalog/new-releases` | 예스24 등록일순 음반 신상품 목록 | Y |
| Artists | GET | `/artists` | 아티스트 검색/목록 | Y |
| Artists | GET | `/me/favorite-artists` | 관심 아티스트 조회 | Y |
| Artists | PUT | `/me/favorite-artists` | 관심 아티스트 저장 | Y |
| Albums | GET | `/catalog` | 음반 검색/목록 | Y |
| Albums | GET | `/catalog/{albumId}` | 음반 상세 조회 | Y |
| Wishlists | DELETE | `/albums/{albumId}/wishlist` | 음반 위시리스트 저장 취소 | Y |
| Reviews | GET | `/albums/{albumId}/reviews` | 음반 리뷰 목록 | Y |
| Reviews | POST | `/albums/{albumId}/reviews` | 리뷰 작성 | Y |
| Reviews | PATCH | `/reviews/{reviewId}` | 리뷰 수정 | Y |
| Reviews | DELETE | `/reviews/{reviewId}` | 리뷰 삭제 | Y |
| Reviews | PUT | `/reviews/{reviewId}/like` | 리뷰 좋아요 | Y |
| Reviews | DELETE | `/reviews/{reviewId}/like` | 리뷰 좋아요 취소 | Y |
| Reviews | POST | `/reviews/{reviewId}/reports` | 리뷰 신고 | Y |
| Reviews | GET | `/me/reviews` | 내 리뷰 모아보기 | Y |
| Collections | GET | `/collections` | 내 컬렉션 목록 | Y |
| Collections | POST | `/collections` | 컬렉션 등록 | Y |
| Collections | GET | `/collections/{collectionItemId}` | 컬렉션 상세 | Y |
| Collections | PATCH | `/collections/{collectionItemId}` | 컬렉션 수정 | Y |
| Collections | DELETE | `/collections/{collectionItemId}` | 컬렉션 삭제 | Y |
| Collections | GET | `/collections/summary` | 컬렉션 총 가치/통계 | Y |
| Portfolio | GET | `/portfolio/report` | 내 총 가치·월별 추이·장르 분포 | Y |
| Market | GET | `/catalog/used` | 판매 중인 예스24 중고 음반 베스트셀러 목록 | Y |

## 인증 API

자체 ID/password 기반 `POST /auth/signup`, `POST /auth/login`은 지원하지 않는다. 회원가입은 별도 API가 아니라 OAuth 최초 로그인 성공 시 자동 생성으로 처리한다.

### POST `/auth/refresh`

`refresh_token` HttpOnly cookie를 검증하고 refresh token rotation으로 새 access token과 새 refresh cookie를 발급한다.

Response `200`:

```json
{
  "success": true,
  "message": "Token refreshed successfully",
  "data": {
    "accessToken": {
      "token": "eyJhbGciOiJIUzI1NiJ9...",
      "tokenType": "Bearer",
      "expiresIn": 3600
    },
    "userId": "1",
    "nickname": "준서초이",
    "provider": "KAKAO",
    "onboardingCompleted": false
  },
  "timestamp": "2026-05-03T12:00:00Z"
}
```

실패 시 `401 Unauthorized`와 함께 refresh cookie를 삭제한다.

### POST `/auth/logout`

현재 `refresh_token` cookie가 있으면 해당 token을 revoke하고 refresh cookie를 삭제한다. Bearer access token이 만료된 상태에서도 호출할 수 있다.

Response `200`:

```json
{
  "success": true,
  "message": "Logout completed successfully",
  "data": null,
  "timestamp": "2026-05-03T12:00:00Z"
}
```

### GET `/auth/oauth/{provider}/authorize`

카카오/구글 OAuth 인가 URL을 발급한다.

Path parameters:

- `provider`: `kakao`, `google`

Response `200`:

```json
{
  "success": true,
  "message": "OAuth authorization URL created",
  "data": {
    "provider": "kakao",
    "authorizationUrl": "https://kauth.kakao.com/oauth/authorize?...",
    "state": "opaque-state"
  },
  "timestamp": "2026-05-03T12:00:00Z"
}
```

### POST `/auth/oauth/{provider}/login`

OAuth 인가 코드를 받아 로그인 또는 회원가입을 완료한다.

Request:

```json
{
  "code": "authorization-code",
  "state": "opaque-state"
}
```

Response `200`:

```json
{
  "success": true,
  "message": "OAuth login completed successfully",
  "data": {
    "accessToken": {
      "token": "eyJhbGciOiJIUzI1NiJ9...",
      "tokenType": "Bearer",
      "expiresIn": 3600
    },
    "userId": "1",
    "nickname": "준서초이",
    "provider": "KAKAO",
    "onboardingCompleted": false
  },
  "timestamp": "2026-05-03T12:00:00Z"
}
```

## 사용자 API

### GET `/me`

마이 페이지 진입 시 내 프로필과 화면 통계를 조회한다.

Response `200`:

```json
{
  "success": true,
  "message": "My profile retrieved",
  "data": {
    "userId": "1",
    "nickname": "준서초이",
    "bio": "내 프로필을 확인하세요",
    "profileImageUrl": null,
    "provider": "KAKAO",
    "onboardingCompleted": true,
    "stats": {
      "collectionCount": 0,
      "wishlistCount": 0,
      "reviewCount": 0
    }
  },
  "timestamp": "2026-05-03T12:00:00Z"
}
```

### DELETE `/me`

회원 탈퇴. 로그인한 사용자 계정과 그 사용자에게 속한 모든 데이터를 하나의 트랜잭션에서 영구 삭제한다. 복구할 수 없다.

- 인증: `Authorization: Bearer {accessToken}` 필수. 없거나 유효하지 않으면 기존과 같은 `401 UNAUTHORIZED` 응답.
- Request body 없음.
- 응답과 함께 `refresh_token` cookie를 로그아웃과 같은 방식(`Max-Age=0`)으로 삭제한다. 서버에 저장된 이 사용자의 refresh token도 모두 삭제되므로 이후 `POST /auth/refresh`는 `401 INVALID_REFRESH_TOKEN`을 반환한다.
- 이미 발급된 access token은 만료(기본 1시간) 전까지 서명상 유효하지만 사용자 행이 없으므로 `GET /me`는 `404 USER_NOT_FOUND`를 반환한다. 클라이언트는 성공 응답을 받으면 보관 중인 access token을 즉시 폐기한다.
- 이미 탈퇴한 사용자의 access token으로 다시 호출해도 아무 것도 하지 않고 같은 `200` 응답을 반환한다(재시도 안전).
- 같은 카카오/구글 계정으로 다시 로그인하면 기존 데이터와 무관한 새 사용자로 생성되며 `onboardingCompleted=false`다.
- 카카오/구글 연결 끊기(unlink)는 호출하지 않는다.

삭제 대상:

| 데이터 | 테이블 |
| --- | --- |
| 사용자 | `users` |
| refresh token | `refresh_tokens` |
| 내가 쓴 리뷰, 내 리뷰에 달린 좋아요, 내가 누른 리뷰 좋아요 | `reviews`, `review_likes` (다른 사용자 리뷰의 `likeCount`는 내 활성 좋아요만큼 감소) |
| 내가 한 리뷰 신고, 내 리뷰에 달린 신고 | `review_reports` (내 신고가 지워지면 다른 사용자 리뷰의 누적 신고 수도 줄어든다) |
| 컬렉션(보유·위시리스트) | `collection_items` |
| 관심 아티스트 | `user_favorite_artists` (`artists` 자체는 유지) |
| 공연 관람 기록, 관람 후기, 셋리스트 | `concert_records`, `concert_reviews`, `concert_setlist_tracks` |
| AI 대화방·메시지 | `ai_conversations`, `ai_conversation_turns` |
| AI 주간 추천·추천 항목·추천 피드백 | `ai_weekly_recommendation_sets`, `ai_weekly_recommendation_items`, `ai_recommendation_feedback` |
| 알림, 알림 설정, 가격 알림 | `album_notifications`, `notification_settings`, `price_alerts` |
| 내가 누른 좋아요로 다른 사용자에게 발행된 `REVIEW_LIKE` 알림 | `album_notifications` (내 닉네임이 포함되어 함께 삭제) |
| 푸시 기기와 발송 대기열 | `push_devices`, `push_deliveries` |
| 포트폴리오 일별 가치 이력 | `portfolio_snapshots` |

온보딩 상태(`onboardingCompleted`)는 `users` 행의 컬럼이라 사용자 행과 함께 삭제된다.

Response `200`:

```json
{
  "success": true,
  "message": "Account deleted",
  "data": null,
  "timestamp": "2026-05-03T12:00:00Z"
}
```

Response header 예시 (cookie 속성은 `JWT_REFRESH_COOKIE_*` 설정을 따르며 운영에서는 `Secure`가 붙는다):

```text
Set-Cookie: refresh_token=; Path=/; Max-Age=0; Expires=Thu, 01 Jan 1970 00:00:00 GMT; HttpOnly; SameSite=Strict
```

## 신보 API

### GET `/catalog/new-releases`

예스24 CD/LP 신상품을 등록일순으로 조회한다.
상세 조회는 목록 응답의 `aladinItemId`를 사용한다.

Query parameters:

- `mediaType`: 선택. `LP`, `CD`, `ETC`
- `genre`: 선택. 내부 정규화 장르. `INDIE_ROCK`, `K_POP`, `JAZZ`, `CLASSIC`, `POP`, `HIPHOP_RNB`, `ELECTRONIC`, `OST`, `NEW_AGE`, `WORLD`, `ETC`
- `page`: 기본 `0`
- `size`: 기본 `20`, `1~50` 범위로 보정

필터를 지정하면 예스24 최신 신상품 최대 200건에 `goodsType`과 `goodsSortNm`을 적용한다. 필터 응답의 총 건수와 페이지 수는 이 범위를 기준으로 계산한다. 필터용 목록은 5분간 메모리에 캐싱한다.

Response `200`:

```json
{
  "success": true,
  "message": "New releases retrieved",
  "data": {
    "items": [
      {
        "newReleaseId": 1000201048079,
        "aladinItemId": 1000201048079,
        "title": "Day, One day [블루 컬러 LP]",
        "artistName": "미노이",
        "mediaType": "LP",
        "releaseDate": "2027-01-07",
        "priceSales": 37600,
        "priceStandard": 46400,
        "coverImageUrl": "https://image.yes24.com/goods/201048079/L",
        "productUrl": "https://www.yes24.com/product/goods/201048079",
        "categoryName": "CD/LP-가요 LP",
        "publisher": "YGPLUS / corpmee"
      }
    ],
    "page": 0,
    "size": 20,
    "totalItems": 1,
    "totalPages": 1,
    "hasNext": false
  },
  "timestamp": "2026-05-03T12:00:00Z"
}
```

## 아티스트 API

### GET `/artists`

DiscPedia 내부 아티스트 목록에서 아티스트를 검색한다. `q`가 없거나 빈 값이면 전체 목록을 이름순으로 조회한다.

Query parameters:

- `q`: 검색어, 선택. 없거나 빈 값이면 전체 목록 조회
- `limit`: 선택, 기본 `20`, 범위 `1..50`
- `offset`: 선택, 기본 `0`, 범위 `0..1000`

Response `200`:

```json
{
  "limit": 20,
  "offset": 0,
  "total": 1,
  "items": [
    {
      "artistId": 1,
      "name": "IU",
      "initial": "I"
    }
  ]
}
```

### GET `/me/favorite-artists`

내 관심 아티스트 목록을 조회한다.

Response `200`:

```json
{
  "success": true,
  "message": "Favorite artists retrieved",
  "data": [
    {
      "artistId": 1,
      "name": "잔나비",
      "initial": "Z"
    },
    {
      "artistId": 4,
      "name": "한로로",
      "initial": "H"
    }
  ],
  "timestamp": "2026-05-03T12:00:00Z"
}
```

### PUT `/me/favorite-artists`

관심 아티스트 선택 결과를 저장한다. 온보딩 완료 처리에도 사용한다.

Request:

```json
{
  "artistIds": [1, 4],
  "completeOnboarding": true
}
```

Response `200`:

```json
{
  "success": true,
  "message": "Favorite artists updated",
  "data": {
    "favoriteArtists": [
      {
        "artistId": 1,
        "name": "잔나비",
        "initial": "Z"
      },
      {
        "artistId": 4,
        "name": "한로로",
        "initial": "H"
      }
    ],
    "onboardingCompleted": true
  },
  "timestamp": "2026-05-03T12:00:00Z"
}
```

## 음반 API

### GET `/catalog`

예스24 음반 상품을 검색한다. 검색 결과는 DB에 저장하지 않는다.

Query parameters:

- `q`: 검색어, 필수
- `artist`: 선택, 가수명. 제공되면 서버가 `q + " " + artist`로 합쳐 예스24 음반 검색을 수행한다.
- `limit`: 선택, 기본 `5`, 범위 `1..50`
- `offset`: 선택, 기본 `0`, 범위 `0..199`

Response `200`:

```json
{
  "limit": 5,
  "offset": 0,
  "total": 1,
  "items": [
    {
      "aladinItemId": 1000201048079,
      "title": "Day, One day [블루 컬러 LP]",
      "artistName": "미노이",
      "mediaType": "LP",
      "releaseDate": "2027-01-07",
      "coverImageUrl": "https://image.yes24.com/goods/201048079/L",
      "productUrl": "https://www.yes24.com/product/goods/201048079",
      "publisher": "YGPLUS / corpmee",
      "categoryName": "CD/LP-가요 LP",
      "priceSales": 37600,
      "priceStandard": 46400
    }
  ]
}
```

### GET `/catalog/{albumId}`

기본 예스24 모드의 `used`에는 마지막 저장 관측의 `usedPrice`, `listingCount`, 한국시간 기준 `observedDate`가 포함된다. 관측값이 없으면 가격은 0, 매물 수와 관측일은 `null`이다. 매물 0건을 확인한 날에는 매물 수 0과 관측일을 반환한다.

DiscPedia 음반 ID로 상품 기본 정보와 리뷰 요약을 조회한다. `reviewSummary`는 `GET /albums/{albumId}/reviews`와 같은 기준으로 조회자가 신고한 리뷰와 블라인드된 리뷰를 제외하고 계산한다. 예스24 모드에서 `used` 객체는 호환용으로 유지된다. `usedType`과 `subInfo`가 비어 있으면 현재 중고 정보를 제공하지 않는 상태를 뜻한다.

Response `200`:

```json
{
  "success": true,
  "message": "Album detail retrieved",
  "data": {
    "aladinItemId": 1000201048079,
    "title": "Day, One day [블루 컬러 LP]",
    "artistName": "미노이",
    "mediaType": "LP",
    "releaseDate": "2027-01-07",
    "coverImageUrl": "https://image.yes24.com/goods/201048079/L",
    "productUrl": "https://www.yes24.com/product/goods/201048079",
    "publisher": "YGPLUS / corpmee",
    "categoryName": "CD/LP-가요 LP",
    "priceSales": 37600,
    "priceStandard": 46400,
    "description": "상품 설명",
    "isbn": null,
    "isbn13": null,
    "mallType": "MUSIC",
    "stockStatus": "일시품절",
    "mileage": 0,
    "salesPoint": 31,
    "adult": false,
    "fixedPrice": null,
    "customerReviewRank": 0,
    "subInfo": null,
    "used": {
      "usedPrice": 0,
      "originalPrice": 0,
      "usedType": null,
      "subInfo": null
    },
    "reviewSummary": {
      "averageRating": 4.5,
      "ratingCount": 3,
      "ratingDistribution": {
        "5": 1,
        "4": 1,
        "3": 1,
        "2": 0,
        "1": 0
      }
    }
  },
  "timestamp": "2026-05-03T12:00:00Z"
}
```

## 리뷰 API

### GET `/albums/{albumId}/reviews`

DiscPedia 음반 ID를 기준으로 리뷰 목록을 조회한다.

신고 필터링:

- 조회자 본인이 신고한 리뷰는 목록과 `totalItems`에서 제외된다.
- 서로 다른 사용자 3명 이상이 신고한 리뷰(블라인드)는 작성자를 포함한 모든 사용자의 목록에서 제외된다. 작성자는 `GET /me/reviews`에서 계속 볼 수 있다.

Query parameters:

- `sort`: `LATEST`, `RATING_DESC`, `RATING_ASC`
- `page`, `size`

Response `200`:

```json
{
  "success": true,
  "message": "Reviews retrieved",
  "data": {
    "items": [
      {
        "reviewId": 1,
        "writer": {
          "userId": "user-1",
          "nickname": "음악매니아",
          "profileInitial": "음"
        },
        "rating": 5.0,
        "content": "음질이 너무 좋네요. 역시 명반입니다. 꼭 들어보세요!",
        "likeCount": 1993,
        "likedByMe": true,
        "commentCount": 0,
        "createdAt": "2026-04-05T12:00:00"
      }
    ],
    "page": 0,
    "size": 20,
    "totalItems": 3,
    "totalPages": 1,
    "hasNext": false
  },
  "timestamp": "2026-05-03T12:00:00Z"
}
```

### POST `/albums/{albumId}/reviews`

DiscPedia 음반 ID를 기준으로 리뷰를 작성한다. 서버는 상품 상세 또는 기존 저장 메타데이터를 조회해 음반 존재를 확인한다.

Request:

```json
{
  "rating": 4.5,
  "content": "처음 입문하기 좋은 앨범인 것 같아요. 추천합니다."
}
```

Response `201`:

```json
{
  "success": true,
  "message": "Review created",
  "data": {
    "reviewId": 10,
    "albumId": 393132321,
    "rating": 4.5,
    "content": "처음 입문하기 좋은 앨범인 것 같아요. 추천합니다.",
    "createdAt": "2026-05-03T12:00:00",
    "hidden": false
  },
  "timestamp": "2026-05-03T12:00:00Z"
}
```

`hidden`은 `GET /me/reviews`와 같은 의미다. 새로 작성한 리뷰는 항상 `false`다.

### PATCH `/reviews/{reviewId}`

내가 작성한 리뷰를 수정한다.

Request:

```json
{
  "rating": 5.0,
  "content": "수정된 리뷰 내용"
}
```

Response `200`: 리뷰 작성 응답과 같은 형식으로 수정된 리뷰를 반환한다. 블라인드된 리뷰를 수정해도 신고는 유지되므로 `hidden`은 그대로 `true`다.

### DELETE `/reviews/{reviewId}`

내가 작성한 리뷰를 삭제한다.

Response `200`:

```json
{
  "success": true,
  "message": "Review deleted",
  "data": null,
  "timestamp": "2026-05-03T12:00:00Z"
}
```

### PUT `/reviews/{reviewId}/like`

리뷰에 좋아요를 누른다. 다른 사용자의 첫 좋아요는 작성자의 수신 설정에 따라 `REVIEW_LIKE` 알림을 발행한다. 이미 좋아요한 리뷰에 다시 호출해도 `likeCount`는 증가하지 않는다.

Response `200`:

```json
{
  "success": true,
  "message": "Review liked",
  "data": {
    "reviewId": 1,
    "likeCount": 12,
    "likedByMe": true
  },
  "timestamp": "2026-05-03T12:00:00Z"
}
```

### DELETE `/reviews/{reviewId}/like`

리뷰 좋아요를 취소한다. 기존 알림은 유지하고 다시 좋아요를 눌러도 추가 알림을 보내지 않는다. 좋아요하지 않은 리뷰에 호출해도 성공하며 `likeCount`는 0 미만으로 내려가지 않는다.

Response `200`:

```json
{
  "success": true,
  "message": "Review unliked",
  "data": {
    "reviewId": 1,
    "likeCount": 11,
    "likedByMe": false
  },
  "timestamp": "2026-05-03T12:00:00Z"
}
```

### POST `/reviews/{reviewId}/reports`

다른 사용자의 리뷰를 신고한다(Google Play UGC 정책의 앱 내 신고 기능).

- 신고 직후 해당 리뷰는 신고자의 `GET /albums/{albumId}/reviews` 목록과 음반 상세 `reviewSummary`에서 제외된다.
- 서로 다른 사용자 3명 이상이 신고하면(서버 상수 `ReviewReportEntity.HIDE_THRESHOLD`) 모든 사용자의 공개 리뷰 목록에서 숨겨진다(블라인드). 작성자의 `GET /me/reviews`에는 `hidden=true`로 계속 표시된다.
- 같은 사용자가 같은 리뷰를 다시 신고하면 새 신고를 만들지 않고 기존 `reportId`로 `200`을 반환한다. 사유·상세 내용은 갱신하지 않고, 신고 수도 늘지 않는다.
- 리뷰를 삭제하거나 신고자·작성자가 탈퇴하면 관련 신고도 함께 삭제된다.

Request:

```json
{
  "reason": "SPAM",
  "detail": "광고 링크가 반복해서 올라옵니다."
}
```

| 필드 | 타입 | 필수 | 설명 |
| --- | --- | --- | --- |
| `reason` | string | Y | `SPAM`, `ABUSE`, `SEXUAL`, `PERSONAL_INFO`, `OTHER` |
| `detail` | string \| null | N | 최대 500자. 앞뒤 공백을 제거하고 빈 문자열은 `null`로 저장 |

Response `200`:

```json
{
  "success": true,
  "message": "Review reported",
  "data": {
    "reportId": 1,
    "hidden": false
  },
  "timestamp": "2026-05-03T12:00:00Z"
}
```

`hidden`은 이번 신고 이후 이 리뷰가 모든 사용자의 공개 리뷰 목록에서 숨겨진 상태인지 나타낸다.

오류:

| 상황 | HTTP | `errorCode` | `message` |
| --- | --- | --- | --- |
| 리뷰가 없음 | 404 | `REVIEW_NOT_FOUND` | `Review not found` |
| 내 리뷰를 신고 | 400 | `CANNOT_REPORT_OWN_REVIEW` | `Cannot report own review` |
| `reason` 누락·허용되지 않은 값, `detail` 500자 초과 | 400 | `VALIDATION_ERROR` (`fieldErrors.reason` 또는 `fieldErrors.detail`) | `Validation failed` |
| JSON 형식 오류 | 400 | `BAD_REQUEST` | `Bad request` |
| 인증 없음·유효하지 않은 토큰 | 401 | `UNAUTHORIZED` | 기존 인증 오류와 동일 |

### GET `/me/reviews`

마이 페이지의 `내 리뷰 모아보기` 화면에 사용한다. 내가 쓴 리뷰는 신고 수와 관계없이(블라인드 포함) 모두 반환한다. 웹 클라이언트는 이 목록에서 앨범별 내 리뷰도 찾는다.

- `hidden`: 서로 다른 사용자 3명 이상의 신고로 모든 사용자의 공개 리뷰 목록에서 숨겨진 리뷰면 `true`. 클라이언트는 `true`인 항목에 `신고된 리뷰` 표시를 한다.
- 작성자는 숨겨진 리뷰도 `DELETE /reviews/{reviewId}`로 삭제할 수 있다. 삭제하면 그 리뷰의 신고도 함께 삭제되므로, 같은 음반에 `POST /albums/{albumId}/reviews`로 새 리뷰를 쓸 수 있고 새 리뷰는 `hidden=false`로 시작한다.

Query parameters:

- `page`, `size`

Response `200`:

```json
{
  "success": true,
  "message": "My reviews retrieved",
  "data": {
    "items": [
      {
        "reviewId": 1,
        "album": {
          "albumId": "album-1",
          "title": "OK Computer",
          "artistName": "Radiohead",
          "coverImageUrl": "https://i.scdn.co/image/cover"
        },
        "rating": 5.0,
        "content": "좋음, 좋음, 좋음!",
        "createdAt": "2026-04-05T12:00:00",
        "hidden": false
      }
    ],
    "page": 0,
    "size": 20,
    "totalItems": 12,
    "totalPages": 1,
    "hasNext": false
  },
  "timestamp": "2026-05-03T12:00:00Z"
}
```

## 컬렉션 API

위시리스트는 컬렉션 항목의 `status = WISHLIST`로 표현한다.

### DELETE `/albums/{albumId}/wishlist`

DiscPedia 음반 ID로 위시리스트 저장을 취소한다.
해당 사용자의 `WISHLIST` 상태 컬렉션 항목만 삭제하며, 이미 저장되어 있지 않은 음반에 호출해도 성공한다. 같은 음반을 `OWNED` 상태로 보유 중인 컬렉션 항목은 삭제하지 않는다.

Response `200`:

```json
{
  "success": true,
  "message": "Album wishlist deleted",
  "data": null,
  "timestamp": "2026-05-03T12:00:00Z"
}
```

### GET `/collections/summary`

컬렉션 탭 상단의 총 가치와 보유 통계를 조회한다.

`totalValue`는 `OWNED` 항목만 합산하는 원 단위 `int64`다. 최신 유효 저장 시세를 우선하며, 없으면 기존 추정가를 사용한다. `counts`는 위시리스트를 포함하는 기존 계약을 유지한다. 순수 보유 수는 `GET /portfolio/report`의 `ownedCount`를 사용한다.

Response `200`:

```json
{
  "success": true,
  "message": "Collection summary retrieved",
  "data": {
    "totalValue": 1274000,
    "counts": {
      "total": 25,
      "lp": 18,
      "cd": 7,
      "wishlist": 5,
      "etc": 18
    }
  },
  "timestamp": "2026-05-03T12:00:00Z"
}
```

### GET `/collections`

목록과 상세의 `currentEstimatedPrice`는 최신 유효 시세(없으면 기존 추정가)다. 목록·상세의 `priceChangeAmount`, `priceChangeRate`는 직전 유효 시세 대비 변화이며, 유효 관측이 두 건 미만이면 `null`이다.

내 컬렉션 목록을 조회한다.

Query parameters:

- `mediaType`: `LP`, `CD`, `ETC`
- `status`: `OWNED`, `WISHLIST`
- `q`: 앨범명/아티스트 검색
- `page`, `size`, `sort`

Response `200`:

```json
{
  "success": true,
  "message": "Collection items retrieved",
  "data": {
    "items": [
      {
        "collectionItemId": 1001,
        "album": {
          "aladinItemId": 111222333,
          "title": "리스트 : 피아노 협주곡 1번 / 라벨 : 피아노 협주곡",
          "artistName": "리스트",
          "releaseDate": "2026-03-31",
          "mediaType": "CD",
          "coverImageUrl": "https://cdn.example.com/albums/201.jpg"
        },
        "status": "OWNED",
        "condition": "SEALED",
        "purchasePrice": 45000,
        "currentEstimatedPrice": 55000,
        "priceChangeRate": 22.0,
        "priceChangeAmount": 10000
      }
    ],
    "page": 0,
    "size": 20,
    "totalItems": 25,
    "totalPages": 2,
    "hasNext": true
  },
  "timestamp": "2026-05-03T12:00:00Z"
}
```

### POST `/collections`

음반을 내 컬렉션에 등록한다.
검색 또는 상세 응답에서 받은 DiscPedia 음반 ID를 호환 필드 `aladinItemId`로 보낸다.

Request:

```json
{
  "aladinItemId": 111222333,
  "status": "OWNED",
  "condition": "SEALED",
  "purchasePrice": 45000,
  "purchaseDate": "2026-04-05",
  "purchasePlace": "예스24",
  "memo": "너무너무 좋았다"
}
```

Response `201`:

```json
{
  "success": true,
  "message": "Collection item created",
  "data": {
    "collectionItemId": 1001
  },
  "timestamp": "2026-05-03T12:00:00Z"
}
```

### GET `/collections/{collectionItemId}`

컬렉션 상세 화면을 조회한다.

Response `200`:

```json
{
  "success": true,
  "message": "Collection item detail retrieved",
  "data": {
    "collectionItemId": 1001,
    "album": {
      "aladinItemId": 111222333,
      "title": "리스트 : 피아노 협주곡 1번 / 라벨 : 피아노 협주곡",
      "artistName": "리스트",
      "releaseDate": "2026-03-31",
      "mediaType": "CD",
      "categoryPath": "음반>클래식>협주곡",
      "coverImageUrl": "https://cdn.example.com/albums/201.jpg",
      "listPrice": 25600
    },
    "status": "OWNED",
    "condition": "SEALED",
    "purchasePrice": 45000,
    "purchaseDate": "2026-04-05",
    "purchasePlace": "예스24",
    "memo": "너무너무 좋았다",
    "marketValue": {
      "currentEstimatedPrice": 55000,
      "priceChangeRate": 22.0,
      "priceChangeAmount": 10000
    }
  },
  "timestamp": "2026-05-03T12:00:00Z"
}
```

### PATCH `/collections/{collectionItemId}`

컬렉션 항목의 구매 정보, 컨디션, 메모, 위시리스트 상태를 수정한다.

Request:

```json
{
  "aladinItemId": 111222333,
  "status": "OWNED",
  "condition": "USED",
  "purchasePrice": 42000,
  "purchaseDate": "2026-04-06",
  "purchasePlace": "바이닐샵",
  "memo": "상태 양호"
}
```

Response `200`: `GET /collections/{collectionItemId}`와 동일한 상세 데이터 반환

### DELETE `/collections/{collectionItemId}`

컬렉션 항목을 삭제한다.

Response `200`:

```json
{
  "success": true,
  "message": "Collection item deleted",
  "data": null,
  "timestamp": "2026-05-03T12:00:00Z"
}
```

## 내 포트폴리오 API

### GET `/portfolio/report`

인증된 사용자의 `OWNED` 컬렉션 총 가치, 보유 수, 전월 대비 가치 변화, 월별 가치 추이, 보유 개수 기준 장르별 분포를 조회한다.

- `months`: 기본 `6`, 허용 범위 `1~24`. 현재 월을 포함한다.
- 응답 `data`: `totalValue`(`int64`), `ownedCount`, `fallbackCount`, nullable `changeAmount`·`changeRate`·`comparisonDate`, `asOf`, `valueHistory`, `genreDistribution`.
- 과거 월은 해당 월의 마지막 저장 총액, 현재 월은 현재 평가 총액을 반환한다. 기록이 없는 과거 월은 응답에 포함하지 않는다.
- 가격·날짜·장르·전월 비교 정책과 전체 응답 예시는 [내 포트폴리오](portfolio.md)를 참고한다.

## 중고 거래 API

### GET `/catalog/used`

기본 예스24 모드는 중고 음반 종합 베스트셀러 상위 최대 200건 중 판매 중이고 가격이 확인된 상품을 순위순으로 제공한다. 매체·장르 필터와 페이지는 이 범위에 적용하며, 공급처 응답은 5분간 메모리에 보관한다. `usedType`은 `yes24Used`이며 `productUrl`은 예스24 매물 상세 링크다. 아래 예시는 알라딘 호환 모드의 형식이다.

알라딘 `ItemList` API의 `QueryType=ItemNewAll`, `SearchTarget=Used`, `SubSearchTarget=Music` 조합으로 최신 등록순 중고 음반 상품을 조회한다.
상세 조회는 목록 응답의 `aladinItemId`를 사용한다.

Query parameters:

- `mediaType`: 선택. `LP`, `CD`, `ETC`
- `genre`: 선택. 내부 정규화 장르. `INDIE_ROCK`, `K_POP`, `JAZZ`, `CLASSIC`, `POP`, `HIPHOP_RNB`, `ELECTRONIC`, `OST`, `NEW_AGE`, `WORLD`, `ETC`
- `page`: 0부터 시작하는 페이지 번호. 알라딘 API의 `start`는 `page + 1`로 변환한다.
- `size`: 페이지 크기. 1~50 범위로 보정해 알라딘 API의 `MaxResults`로 전달한다.

`genre`가 제공되면 서버가 장르에 매핑된 알라딘 `CategoryId` 목록을 조회하고 `aladinItemId` 기준으로 중복을 제거한다. 알라딘 카테고리별 페이지를 합치는 구조이므로 `totalItems`는 합쳐진 유니크 결과 기준이다.
`mediaType`만 제공되면 알라딘 중고 최신 목록을 최대 5페이지까지 스캔해 LP/CD를 서버에서 분류한다. 이때 `totalItems`는 스캔 범위 안에서 필터링된 결과 수이다.

Response `200`:

```json
{
  "success": true,
  "message": "Market albums retrieved",
  "data": {
    "items": [
      {
        "aladinItemId": 393132321,
        "title": "[수입][LP] Kaori Momoi - Kaori Momoi Live [Gatefold] [2LP]",
        "artistName": "",
        "mediaType": "LP",
        "usedPrice": 10000,
        "originalPrice": 70900,
        "coverImageUrl": "https://image.aladin.co.kr/product/39313/23/coversum/scm123780796463.jpg",
        "productUrl": "https://www.aladin.co.kr/shop/wproduct.aspx?ItemId=393132321",
        "usedType": "userUsed",
        "categoryName": "중고샵>음반>LP>팝",
        "publisher": "알라딘(디폴트)"
      }
    ],
    "page": 0,
    "size": 20,
    "totalItems": 10,
    "totalPages": 1,
    "hasNext": false
  },
  "timestamp": "2026-05-03T12:00:00Z"
}
```

## AI 음반 추천 API

모든 AI 요청은 JWT Bearer 인증을 사용한다. 응답의 `albumId`는 기존 음반 상세와 컬렉션에 사용하는 DiscPedia 음반 ID다. 서버가 카탈로그에서 확인한 후보를 최대 5장 반환한다. 분위기와 세부 장르는 모델이 후보를 고르는 데 사용한다. 판매가와 중고가는 원화이며 확인되지 않은 값은 `null`이다. 중고가가 있는 카드에는 `usedPriceObservedDate`를 함께 반환한다.

### GET `/ai/recommendations/current`

최근 주간 추천을 조회한다. `limit`은 1~5이며 기본값은 5다. 홈에는 `limit=3`을 사용한다. 활동 건수는 취향 분석에 실제 사용한 항목 수다. `weekStart`는 한국시간 기준 추천 주차의 월요일이다.

- `NOT_GENERATED`는 저장된 세트가 없는 상태다. `weekStart`, `generatedAt`, `tasteSummary`는 `null`이고 `items`는 빈 배열이다.
- `READY`는 표시할 카드가 있는 상태다.
- `NO_MATCH`는 확인된 후보가 없거나 모든 카드가 숨겨진 상태다.
- `stale=true`이면 이전 주차의 마지막 성공 결과다.

`data` 예시

```json
{
  "status": "READY",
  "weekStart": "2026-11-23",
  "generatedAt": "2026-11-23T01:00:00Z",
  "stale": false,
  "tasteSummary": "국내 인디 록을 자주 들어요.",
  "tasteTags": ["#인디록"],
  "analysisCounts": {"owned": 8, "reviews": 3, "wishlist": 2},
  "items": [
    {
      "albumId": 1000000000001,
      "title": "TEAM BABY",
      "artistName": "검정치마",
      "coverImageUrl": null,
      "mediaType": "CD",
      "salePrice": 16000,
      "usedPrice": null,
      "usedPriceObservedDate": null,
      "reason": "기타 중심의 인디 록을 좋아하셔서 골랐어요.",
      "wishlisted": false
    }
  ]
}
```

### POST `/ai/recommendations/refresh`

요청 본문 없이 호출한다. 최초 추천 또는 이번 주 취향 재분석을 실행해 조회와 같은 형식의 `200` 응답을 반환한다. 동시 요청으로 같은 주 결과가 먼저 갱신되면 `409 AI_RECOMMENDATION_REFRESH_CONFLICT`를 반환한다. 클라이언트는 조회 API로 최신 결과를 가져올 수 있다.

### PUT `/ai/recommendations/feedback/{albumId}`

`{"action":"DISMISSED"}`를 보내 내 추천에서 음반을 숨긴다. `200` 응답의 `data`는 `null`이다. 반복 호출도 `200`을 반환하며, 본인 추천에 없는 음반은 `404 AI_RECOMMENDATION_NOT_FOUND`를 반환한다.

### POST `/ai/chat`

첫 질문은 `text`만 보낸다. 후속 요청은 직전 응답의 `criteria`를 `previousCriteria`에 넣는다. 새 대화는 이 필드를 생략한다. `text`는 공백을 제외한 내용이 있어야 하며 최대 500자다.

```json
{
  "text": "CD로도 보여줘",
  "previousCriteria": {"mediaType": "LP", "maxPrice": 50000, "genre": "INDIE_ROCK"}
}
```

`200` 응답의 `data`는 `reply`, 적용된 `criteria`, 주간 추천과 같은 형식의 `items`, 후속 질문 문구인 `suggestedReplies`를 포함한다. 조건에 맞는 상품이 없거나 비교 가격이 필요한 경우 `items`는 빈 배열이며 `reply`에 이유나 확인 질문이 담긴다. 조건 필드는 `mediaType`(LP/CD), `maxPrice`(양의 원화 정수), `usedOnly`, `genre`, `region`(`DOMESTIC`/`INTERNATIONAL`), `mood`(최대 120자)다. 서버에 채팅 이력을 저장하지 않는다.

모델을 호출하는 두 API는 설정 누락, 공급자 장애, 모델 응답 검증 실패, 후보를 검증할 수 없는 카탈로그 장애에 `503`을 반환한다. 오류 코드는 `AI_MODEL_NOT_CONFIGURED`, `AI_MODEL_UNAVAILABLE`, `AI_MODEL_INVALID_OUTPUT`, `AI_CATALOG_UNAVAILABLE`이다.

### 대화방과 메시지

대화방을 사용하는 클라이언트는 메시지를 보낼 때 서버가 발급한 `conversationId`를 사용한다. 서버가 대화방 안의 검색 조건, 질문·답변, 추천 카드를 저장하고 다음 요청의 문맥을 구성한다. 모든 대화방 조회와 쓰기는 생성한 계정의 JWT로 인증한다. 다른 계정의 대화방 ID는 `404 AI_CONVERSATION_NOT_FOUND`를 반환한다.

| API | 동작 |
| --- | --- |
| `POST /ai/conversations` | 요청 본문 없이 새 대화방을 만든다. `201`의 `data`는 `conversationId`, `lastTurnNumber`, `createdAt`, `updatedAt`을 포함한다. |
| `GET /ai/conversations` | 내 대화방을 최근 갱신순으로 조회한다. |
| `GET /ai/conversations/{id}/messages` | 질문과 답변을 담은 턴을 최근 순번부터 조회한다. 압축된 구간의 원본도 조회할 수 있다. |
| `POST /ai/conversations/{id}/messages` | 질문을 처리하고 답변과 함께 한 턴을 저장한다. `201`의 `data`는 `turnNumber`, `clientMessageId`, `text`, `response`(`/ai/chat`의 데이터 형식), `createdAt`을 포함한다. |

두 조회 API는 `page`(기본 0), `size`(기본 20, 최대 50)와 기존 `PageResponse<T>`를 사용한다. 한 턴의 순번은 1부터 시작한다.

메시지 요청 예시

```json
{
  "clientMessageId": "a4907a38-ad9b-476e-b1b6-d2e59f35d7b1",
  "text": "1번 대화에서 두 번째로 추천한 음반 중고가 알려줘"
}
```

클라이언트는 새 질문마다 UUID를 만들고 같은 질문을 재시도할 때는 같은 `clientMessageId`를 보낸다. 이미 저장된 ID와 같은 질문은 기존 턴을 반환하며, 같은 ID에 다른 질문을 보내면 `409 AI_CONVERSATION_MESSAGE_ID_CONFLICT`다. 동시 요청으로 다른 턴이 먼저 저장되면 `409 AI_CONVERSATION_CHANGED`다. 이 경우 대화 기록을 새로 읽고 다시 시도할 수 있다.

요약되지 않은 이전 턴이 11개가 되면 다음 요청에서 최근 6개를 두고 앞선 턴을 기존 요약과 통합한다. 모델에는 압축 요약과 최근 대화가 전달된다. 회차와 카드 위치로 특정한 음반은 원본에서 다시 읽는다. 오래된 세부사항이 요약에서 누락될 수 있으며, 대상을 특정할 수 없는 경우 확인 질문을 반환한다. 요약 또는 답변 생성에 실패하면 해당 턴을 저장하지 않고 공급자 오류를 반환한다.

대화방 메시지에서 다음 요청을 처리한다.

- “전에 추천한 검정치마 CD 다시 보여줘”는 같은 방의 저장된 추천 카드에서 앨범명 또는 아티스트명을 검색한다. 판본이 여러 개면 후보를 보여 주고 하나를 고르도록 묻는다.
- “아까 추천한 CD 중 중고로 가장 싼 건 뭐야?”는 최근 추천 그룹의 CD 중 저장된 최근 중고가가 있는 상품을 가격순으로 반환한다. 최근 관측가가 확인된 음반의 관측일을 카드에 표시한다.
- “5만 원 이하 LP가 없으면 CD로 보여줘”는 LP 검증 결과가 비었을 때만 CD를 한 번 검색하고 예산 등 나머지 조건을 유지한다. 다른 매체가 명시되지 않은 빈 결과에서는 변경할 조건을 묻는다.
- “두 번째 음반 위시리스트에 담아줘”는 현재 질문에 저장 의사가 명시되고 기존 추천 카드 한 장이 특정되면 본인의 위시리스트에 저장한다. 같은 상품이 이미 있으면 기존 항목을 사용한다. 성공 카드의 `wishlisted`는 `true`다.


## 클라이언트 화면별 필요 API 매핑

| 화면 | 필요한 API |
| --- | --- |
| 로그인 | `GET /auth/oauth/{provider}/authorize`, `POST /auth/oauth/{provider}/login`, `POST /auth/refresh` |
| 온보딩 | `GET /artists`, `PUT /me/favorite-artists` |
| 홈 | `GET /catalog/new-releases` |
| 탐색/검색 | `GET /catalog` |
| 음반 상세 | `GET /catalog/{albumId}`, `DELETE /albums/{albumId}/wishlist`, `GET /albums/{albumId}/reviews`, `POST /albums/{albumId}/reviews` |
| 컬렉션 | `GET /collections/summary`, `GET /collections` |
| 내 포트폴리오 | `GET /portfolio/report?months=6` |
| 컬렉션 등록 | `GET /catalog/new-releases`, `GET /catalog/{albumId}`, `POST /collections` |
| 컬렉션 상세 | `GET /collections/{collectionItemId}`, `PATCH /collections/{collectionItemId}`, `DELETE /collections/{collectionItemId}` |
| 마이 페이지 | `GET /me`, `POST /auth/logout`, `DELETE /me` |
| 내 리뷰 모아보기 | `GET /me/reviews` |
| 중고 거래 음반 상세 | `GET /catalog/{albumId}` |
| 관심 아티스트 관리 | `GET /artists`, `GET /me/favorite-artists`, `PUT /me/favorite-artists` |

## 우선 구현 범위

MVP에서는 다음 순서로 구현하는 것이 클라이언트 화면 연결에 가장 효율적이다.

1. `GET /auth/oauth/{provider}/authorize`, `POST /auth/oauth/{provider}/login`, `POST /auth/refresh`, `POST /auth/logout`, `GET /me`
2. `GET /artists`, `PUT /me/favorite-artists`
3. `GET /catalog/new-releases`
4. `GET /catalog`, `GET /catalog/{albumId}`
5. `GET /collections/summary`, `GET /collections`, `GET /catalog/{albumId}`, `POST /collections`, `DELETE /albums/{albumId}/wishlist`, `GET /collections/{collectionItemId}`
6. `GET /albums/{albumId}/reviews`, `POST /albums/{albumId}/reviews`, `GET /me/reviews`
7. `GET /catalog/used`, `GET /catalog/{albumId}`
