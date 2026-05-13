# DiscPedia 클라이언트 API Endpoint 명세

## 문서 목적

이 문서는 Figma UI 분석 문서인 `docs/figma-ui-analysis.md`를 바탕으로 클라이언트 앱 구현에 필요한 REST API 계약을 정리한다. 현재 저장소에는 기존 협업 에디터용 API가 일부 구현되어 있으므로, 이 문서의 DiscPedia API는 신규 구현 대상 명세로 본다.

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
AlbumStatus: NEW, PRE_ORDER, NORMAL
CollectionStatus: OWNED, WISHLIST
Condition: NEW, SEALED, USED
ReviewSort: LATEST, RATING_DESC, RATING_ASC
```

## Endpoint 요약

| 영역 | Method | Endpoint | 설명 | 인증 |
| --- | --- | --- | --- | --- |
| Auth | POST | `/auth/refresh` | Access token 재발급 | Cookie |
| Auth | POST | `/auth/logout` | 로그아웃 | Cookie |
| Auth | GET | `/auth/oauth/{provider}/authorize` | OAuth 로그인 URL 발급 | N |
| Auth | POST | `/auth/oauth/{provider}/login` | OAuth 인가 코드 로그인 | N |
| User | GET | `/me` | 내 프로필 조회 | Y |
| User | PATCH | `/me` | 내 프로필 수정 | Y |
| New Releases | GET | `/new-releases` | 저장된 알라딘 신보 목록 | Y |
| New Releases | GET | `/new-releases/{aladinItemId}` | 알라딘 신보 상세 | Y |
| Artists | GET | `/artists` | 아티스트 검색/목록 | Y |
| Artists | GET | `/me/favorite-artists` | 관심 아티스트 조회 | Y |
| Artists | PUT | `/me/favorite-artists` | 관심 아티스트 저장 | Y |
| Albums | GET | `/albums` | 음반 검색/목록 | Y |
| Albums | GET | `/albums/{albumId}` | 음반 상세 조회 | Y |
| Reviews | GET | `/albums/{albumId}/reviews` | 음반 리뷰 목록 | Y |
| Reviews | POST | `/albums/{albumId}/reviews` | 리뷰 작성 | Y |
| Reviews | PATCH | `/reviews/{reviewId}` | 리뷰 수정 | Y |
| Reviews | DELETE | `/reviews/{reviewId}` | 리뷰 삭제 | Y |
| Reviews | PUT | `/reviews/{reviewId}/like` | 리뷰 좋아요 | Y |
| Reviews | DELETE | `/reviews/{reviewId}/like` | 리뷰 좋아요 취소 | Y |
| Reviews | GET | `/me/reviews` | 내 리뷰 모아보기 | Y |
| Collections | GET | `/collections` | 내 컬렉션 목록 | Y |
| Collections | POST | `/collections` | 컬렉션 등록 | Y |
| Collections | GET | `/collections/{collectionItemId}` | 컬렉션 상세 | Y |
| Collections | PATCH | `/collections/{collectionItemId}` | 컬렉션 수정 | Y |
| Collections | DELETE | `/collections/{collectionItemId}` | 컬렉션 삭제 | Y |
| Collections | GET | `/collections/summary` | 컬렉션 총 가치/통계 | Y |
| Portfolio | GET | `/portfolio/report` | 포트폴리오 리포트 | Y |
| Market | GET | `/market/albums` | 중고 거래 음반 목록 | Y |
| Market | GET | `/market/albums/{aladinItemId}` | 중고 거래 음반 상세 | Y |
| Notifications | GET | `/notifications` | 알림 목록 | Y |
| Notifications | PATCH | `/notifications/{notificationId}/read` | 알림 읽음 처리 | Y |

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

### PATCH `/me`

내 프로필을 수정한다.

Request:

```json
{
  "nickname": "레코드콜렉터",
  "bio": "인디 록 매니아",
  "profileImageUrl": "https://cdn.example.com/profile/alice.png"
}
```

Response `200`: `GET /me`와 동일한 `UserProfile` 반환

## 신보 API

### GET `/new-releases`

스케줄러가 알라딘 음반 신보 조회를 통해 저장한 신보 목록을 최신 저장순으로 조회한다.
상세 조회는 목록 응답의 `aladinItemId`를 사용한다.

Query parameters:

- `page`: 기본 `0`
- `size`: 기본 `20`, `1~50` 범위로 보정

Response `200`:

```json
{
  "success": true,
  "message": "New releases retrieved",
  "data": {
    "items": [
      {
        "newReleaseId": 1,
        "aladinItemId": 111222333,
        "title": "Team Baby LP",
        "artistName": "검정치마",
        "mediaType": "LP",
        "releaseDate": "2026-05-13",
        "priceSales": 39000,
        "priceStandard": 55000,
        "coverImageUrl": "https://example.com/new-release.jpg",
        "productUrl": "https://example.com/new-release",
        "categoryName": "음반>가요>LP",
        "publisher": "알라딘(디폴트)"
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

### GET `/new-releases/{aladinItemId}`

알라딘 음반 신보 상품 상세 정보를 조회한다.
목록 응답의 `aladinItemId`를 path parameter로 전달하며, 서버는 알라딘 `ItemLookUp` API를 실시간 조회한다.

Response `200`:

```json
{
  "success": true,
  "message": "New release detail retrieved",
  "data": {
    "aladinItemId": 111222333,
    "title": "Team Baby LP",
    "artistName": "검정치마",
    "mediaType": "LP",
    "priceSales": 39000,
    "priceStandard": 55000,
    "coverImageUrl": "https://example.com/new-release.jpg",
    "productUrl": "https://example.com/new-release",
    "categoryName": "음반>가요>LP",
    "publisher": "알라딘(디폴트)",
    "description": "신보 설명",
    "pubDate": "2026-05-13",
    "isbn": null,
    "isbn13": "9790000000001",
    "mallType": "MUSIC",
    "stockStatus": "",
    "mileage": 0,
    "salesPoint": 31,
    "adult": false,
    "fixedPrice": true,
    "customerReviewRank": 0,
    "subInfo": null
  },
  "timestamp": "2026-05-03T12:00:00Z"
}
```

Response `404`:

```json
{
  "success": false,
  "message": "New release not found",
  "error": {
    "status": 404,
    "error": "Not Found",
    "code": "NEW_RELEASE_NOT_FOUND",
    "path": "/api/v1/new-releases/111222333",
    "fieldErrors": {}
  },
  "timestamp": "2026-05-03T12:00:00Z"
}
```

## 아티스트 API

### GET `/artists`

Spotify 카탈로그에서 아티스트를 검색한다. 검색 결과는 DiscPedia DB에 저장하지 않는다.

Query parameters:

- `q`: 검색어, 필수
- `market`: 선택, ISO 3166-1 alpha-2 국가 코드. 예: `KR`, `US`
- `limit`: 선택, 기본 `20`, 범위 `1..50`
- `offset`: 선택, 기본 `0`, 범위 `0..1000`

Response `200`:

```json
{
  "limit": 20,
  "offset": 0,
  "total": 1,
  "next": null,
  "previous": null,
  "items": [
    {
      "id": "artist-1",
      "name": "IU",
      "spotifyUrl": "https://open.spotify.com/artist/artist-1",
      "href": "https://api.spotify.com/v1/artists/artist-1",
      "uri": "spotify:artist:artist-1",
      "images": [],
      "genres": ["k-pop"],
      "popularity": 85,
      "followersTotal": 1234567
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

### GET `/albums`

Spotify 카탈로그에서 앨범을 검색한다. DiscPedia에서 앨범 검색 결과는 Spotify에서 조회되는 앨범을 의미하며, 검색 결과는 DB에 저장하지 않는다.

Query parameters:

- `q`: 검색어, 필수
- `market`: 선택, ISO 3166-1 alpha-2 국가 코드. 예: `KR`, `US`
- `limit`: 선택, 기본 `5`, 범위 `1..10`
- `offset`: 선택, 기본 `0`, 범위 `0..1000`

Response `200`:

```json
{
  "limit": 5,
  "offset": 0,
  "total": 1,
  "next": null,
  "previous": null,
  "items": [
    {
      "id": "album-1",
      "name": "OK Computer",
      "albumType": "album",
      "totalTracks": 12,
      "releaseDate": "1997-05-28",
      "releaseDatePrecision": "day",
      "spotifyUrl": "https://open.spotify.com/album/album-1",
      "uri": "spotify:album:album-1",
      "images": [],
      "artists": []
    }
  ]
}
```

### GET `/albums/{albumId}`

음반 상세 화면을 조회한다.

Response `200`:

```json
{
  "success": true,
  "message": "Album detail retrieved",
  "data": {
    "albumId": 201,
    "title": "정규 4집 개화",
    "artist": {
      "artistId": 10,
      "name": "악뮤"
    },
    "releaseDate": "2026-04-07",
    "mediaType": "CD",
    "genre": "K_POP",
    "categoryPath": "음반>가요>발라드/R&B",
    "status": "PRE_ORDER",
    "coverImageUrl": "https://cdn.example.com/albums/201.jpg",
    "listPrice": 24900,
    "salePrice": 20800,
    "specifications": [
      "1 CD (스탠다드 블랙 / 컬러 바이닐 랜덤 발송)",
      "포스터, 가사지, 포토카드 포함 (초회 한정판 기준)",
      "악뮤 (AKMU) - 정규 4집 개화 - 하드커버 북+CD+가사북"
    ],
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
    },
    "marketSummary": {
      "lowestPrice": 20800,
      "listingCount": 2
    },
    "collectionState": {
      "inCollection": false,
      "collectionItemId": null,
      "inWishlist": false
    }
  },
  "timestamp": "2026-05-03T12:00:00Z"
}
```

## 리뷰 API

### GET `/albums/{albumId}/reviews`

음반 상세의 리뷰 목록을 조회한다.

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

리뷰를 작성한다.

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
    "albumId": 201,
    "rating": 4.5,
    "content": "처음 입문하기 좋은 앨범인 것 같아요. 추천합니다.",
    "createdAt": "2026-05-03T12:00:00"
  },
  "timestamp": "2026-05-03T12:00:00Z"
}
```

### PATCH `/reviews/{reviewId}`

내가 작성한 리뷰를 수정한다.

Request:

```json
{
  "rating": 5.0,
  "content": "수정된 리뷰 내용"
}
```

Response `200`: 수정된 `Review` 반환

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

리뷰에 좋아요를 누른다. 이미 좋아요한 리뷰에 다시 호출해도 `likeCount`는 증가하지 않는다.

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

리뷰 좋아요를 취소한다. 좋아요하지 않은 리뷰에 호출해도 성공하며 `likeCount`는 0 미만으로 내려가지 않는다.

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

### GET `/me/reviews`

마이 페이지의 `내 리뷰 모아보기` 화면에 사용한다.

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
          "albumId": 201,
          "title": "정규 4집 개화",
          "artistName": "악뮤",
          "coverImageUrl": "https://cdn.example.com/albums/201.jpg"
        },
        "rating": 5.0,
        "content": "좋음, 좋음, 좋음!",
        "createdAt": "2026-04-05T12:00:00"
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

### GET `/collections/summary`

컬렉션 탭 상단의 총 가치와 보유 통계를 조회한다.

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
          "albumId": 201,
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

Request:

```json
{
  "albumId": 201,
  "status": "OWNED",
  "condition": "SEALED",
  "purchasePrice": 45000,
  "purchaseDate": "2026-04-05",
  "purchasePlace": "알라딘",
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
      "albumId": 201,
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
    "purchasePlace": "알라딘",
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

## 포트폴리오 API

### GET `/portfolio/report`

포트폴리오 변동 내역 화면을 조회한다.

Query parameters:

- `months`: 기본 `7`

Response `200`:

```json
{
  "success": true,
  "message": "Portfolio report retrieved",
  "data": {
    "totalValue": 1274000,
    "monthlyChangeAmount": 24000,
    "monthlyChangeRate": 15.2,
    "albumCount": 25,
    "valueHistory": [
      {
        "month": "2025-10",
        "label": "10월",
        "value": 320000
      },
      {
        "month": "2026-04",
        "label": "4월",
        "value": 1274000
      }
    ],
    "genreDistribution": [
      {
        "genre": "ROCK",
        "label": "록",
        "count": 8,
        "ratio": 32.0
      },
      {
        "genre": "CLASSIC",
        "label": "클래식",
        "count": 6,
        "ratio": 24.0
      }
    ]
  },
  "timestamp": "2026-05-03T12:00:00Z"
}
```

## 중고 거래 API

### GET `/market/albums`

홈 화면의 `중고 거래 음반` 목록 또는 중고 거래 탐색 화면에 사용한다.
알라딘 `ItemList` API의 `QueryType=ItemNewAll`, `SearchTarget=Used`, `SubSearchTarget=Music` 조합으로 최신 등록순 중고 음반 상품을 조회한다.
상세 조회는 목록 응답의 `aladinItemId`를 사용한다.

Query parameters:

- `page`: 0부터 시작하는 페이지 번호. 알라딘 API의 `start`는 `page + 1`로 변환한다.
- `size`: 페이지 크기. 1~50 범위로 보정해 알라딘 API의 `MaxResults`로 전달한다.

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

### GET `/market/albums/{aladinItemId}`

알라딘 중고 음반 상품 상세 정보를 조회한다.
목록 응답의 `aladinItemId`를 path parameter로 전달한다.

Response `200`:

```json
{
  "success": true,
  "message": "Market album detail retrieved",
  "data": {
    "aladinItemId": 393132321,
    "title": "Team Baby LP",
    "artistName": "검정치마",
    "mediaType": "LP",
    "usedPrice": 39000,
    "originalPrice": 55000,
    "coverImageUrl": "https://image.aladin.co.kr/product/39313/23/coversum/example.jpg",
    "productUrl": "https://www.aladin.co.kr/shop/wproduct.aspx?ItemId=393132321",
    "usedType": "userUsed",
    "categoryName": "중고샵>음반>LP>가요",
    "publisher": "알라딘(디폴트)",
    "description": "상세 설명",
    "pubDate": "2017-05-30",
    "isbn": "U123",
    "isbn13": "",
    "mallType": "USED",
    "stockStatus": "",
    "mileage": 0,
    "salesPoint": 31,
    "adult": false,
    "customerReviewRank": 0,
    "subInfo": {
      "usedType": "userUsed",
      "usedList": {
        "userUsed": {
          "itemCount": 1,
          "minPrice": 39000,
          "link": "https://www.aladin.co.kr/shop/UsedShop/wuseditemall.aspx?ItemId=393132321"
        }
      }
    }
  },
  "timestamp": "2026-05-03T12:00:00Z"
}
```

## 알림 API

### GET `/notifications`

관심 아티스트 신보, 예약판매, 시스템 알림 목록을 조회한다.

Query parameters:

- `unreadOnly`: 기본 `false`
- `page`, `size`

Response `200`:

```json
{
  "success": true,
  "message": "Notifications retrieved",
  "data": {
    "items": [
      {
        "notificationId": 1,
        "type": "FAVORITE_ARTIST_RELEASE",
        "title": "한로로 신보 발매 예정",
        "body": "자몽살구 클럽 정규 1집 발매 예정",
        "targetType": "ALBUM",
        "targetId": 101,
        "read": false,
        "createdAt": "2026-05-03T12:00:00"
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

### PATCH `/notifications/{notificationId}/read`

알림을 읽음 처리한다.

Response `200`:

```json
{
  "success": true,
  "message": "Notification marked as read",
  "data": {
    "notificationId": 1,
    "read": true
  },
  "timestamp": "2026-05-03T12:00:00Z"
}
```

## 클라이언트 화면별 필요 API 매핑

| 화면 | 필요한 API |
| --- | --- |
| 로그인 | `GET /auth/oauth/{provider}/authorize`, `POST /auth/oauth/{provider}/login`, `POST /auth/refresh` |
| 온보딩 | `GET /artists`, `PUT /me/favorite-artists` |
| 홈 | `GET /new-releases` |
| 탐색/검색 | `GET /albums` |
| 음반 상세 | `GET /albums/{albumId}`, `GET /albums/{albumId}/reviews`, `POST /albums/{albumId}/reviews` |
| 컬렉션 | `GET /collections/summary`, `GET /collections` |
| 컬렉션 등록 | `GET /albums/{albumId}`, `POST /collections` |
| 컬렉션 상세 | `GET /collections/{collectionItemId}`, `PATCH /collections/{collectionItemId}`, `DELETE /collections/{collectionItemId}` |
| 마이 페이지 | `GET /me`, `POST /auth/logout` |
| 내 리뷰 모아보기 | `GET /me/reviews` |
| 포트폴리오 변동 내역 | `GET /portfolio/report` |
| 중고 거래 음반 상세 | `GET /market/albums/{aladinItemId}` |
| 관심 아티스트 관리 | `GET /artists`, `GET /me/favorite-artists`, `PUT /me/favorite-artists` |
| 알림 | `GET /notifications`, `PATCH /notifications/{notificationId}/read` |

## 우선 구현 범위

MVP에서는 다음 순서로 구현하는 것이 클라이언트 화면 연결에 가장 효율적이다.

1. `GET /auth/oauth/{provider}/authorize`, `POST /auth/oauth/{provider}/login`, `POST /auth/refresh`, `POST /auth/logout`, `GET /me`
2. `GET /artists`, `PUT /me/favorite-artists`
3. `GET /new-releases`
4. `GET /albums`, `GET /albums/{albumId}`
5. `GET /collections/summary`, `GET /collections`, `POST /collections`, `GET /collections/{collectionItemId}`
6. `GET /albums/{albumId}/reviews`, `POST /albums/{albumId}/reviews`, `GET /me/reviews`
7. `GET /portfolio/report`
8. `GET /market/albums`, `GET /market/albums/{aladinItemId}`, `GET /notifications`
