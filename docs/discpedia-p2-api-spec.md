# DiscPedia P2 API Endpoint 명세

## 문서 목적

이 문서는 `DiscPedia 기능명세서 — P2 (2학기 구현 범위)`를 기준으로 P2에서 추가되거나 변경되는 클라이언트 REST API 계약을 정의한다.

- P0·P1 API의 기본 계약은 `docs/discpedia-client-api-spec.md`를 따른다.
- P0·P1 API의 동작은 기존 명세를 따른다. P2 구현 여부는 아래 상태와 각 경로에 명시한다.
- 모든 시간은 ISO 8601 형식으로 응답하고, 절대 시각은 UTC(`Z`), 공연 날짜와 시세 기준일은 `Asia/Seoul`을 기준으로 한다.
- 작성 기준일: 2026-09-20
- 수정 기준일: 2026-12-05

## 현재 구현 상태

알림 설정·알림함·FCM 기기 관리 API 8개를 구현했다. 랭킹·메달·프로필 전시(RNK)는 이번 범위에서 제외한다.

- 예스24 신보·예약판매를 인앱 알림으로 발행하고, FCM을 켠 서버는 수신 동의 기기에 푸시를 전송한다. 시세 고도화 API 6개와 공연 관람 기록 CRUD 5개 API를 구현했다. 후기 작성·수정·삭제 2개와 셋리스트 전체 교체 API 1개를 구현했다. 미인증 요청은 `401`을 반환한다.
- Swagger에서 구현된 P2 API 22개의 요청·응답 계약을 확인할 수 있다.
- `GET /portfolio/report`와 사용자별 일일 포트폴리오 총액 기록은 구현됐다. 예스24 모드에서는 저장된 유효 시세와 컬렉션 추정가를 사용하며, 신규 수집은 별도 설정으로 켤 수 있다. [내 포트폴리오](portfolio.md)

## 1. 공통 규칙

### 1.1 Base URL·인증·응답

- Base URL: `/api/v1`
- 본 문서의 API는 별도 표시가 없으면 JWT Bearer 인증이 필요하다.
- 응답은 기존 `ApiResponse<T>` envelope를 사용한다.
- 목록은 기존 `PageResponse<T>`와 0부터 시작하는 `page`를 사용한다.
- 금액은 별도 표시가 없으면 원(KRW) 단위의 0 이상 정수이다.

### 1.2 추가 Enum

```text
NotificationType: ARTIST_NEW_RELEASE, PREORDER_REMINDER, PRICE_TARGET_REACHED, PRICE_CHANGE, REVIEW_LIKE
NotificationChannel: IN_APP, PUSH
PushPlatform: FCM (Android·iOS·웹 앱의 FCM 토큰)
PriceAlertCondition: AT_OR_BELOW, AT_OR_ABOVE, CHANGE_RATE_UP, CHANGE_RATE_DOWN
PriceAlertRepeatPolicy: ONCE, REPEAT
MarketPeriod: WEEK, MONTH, ALL
MarketMoverDirection: RISE, FALL
NotificationReadFilter: ALL, UNREAD, READ
MusicGenre: INDIE_ROCK, K_POP, JAZZ, CLASSIC, POP, HIPHOP_RNB, ELECTRONIC, OST, NEW_AGE, WORLD, ETC
AttendanceStatus: PLANNED, ATTENDED
```

### 1.3 추가 오류 코드

| HTTP | `errorCode` | 의미 |
| --- | --- | --- |
| 400 | `INVALID_PUSH_DEVICE` | 기기 등록 입력값이 올바르지 않음 |
| 400 | `UNSUPPORTED_PUSH_PLATFORM` | FCM 토큰이 필요한 요청에 다른 플랫폼을 지정함 |
| 400 | `INVALID_NOTIFICATION_SETTING` | 알림 설정 값이 허용 범위를 벗어남 |
| 400 | `INVALID_PRICE_ALERT_CONDITION` | 조건과 기준값의 조합이 올바르지 않음 |
| 400 | `INVALID_CONCERT_DATE` | 공연 날짜가 올바르지 않음 |
| 400 | `INVALID_ATTENDANCE_DATE` | 미래 날짜의 공연을 `ATTENDED`로 등록·변경하려 함 |
| 403 | `RESOURCE_ACCESS_DENIED` | 다른 사용자의 알림 조건, 관람 기록에 접근 |
| 404 | `PUSH_DEVICE_NOT_FOUND` | 요청한 기기가 본인의 등록 목록에 없음 |
| 404 | `NOTIFICATION_NOT_FOUND` | 내 알림함에 해당 항목이 없음 |
| 404 | `PRICE_ALERT_NOT_FOUND` | 시세 알림 조건이 없음 |
| 404 | `CONCERT_RECORD_NOT_FOUND` | 공연 관람 기록이 없음 |
| 409 | `PUSH_TOKEN_ALREADY_REGISTERED` | 해당 push token이 다른 디바이스 또는 계정에 등록됨 |
| 409 | `CONCERT_RECORD_ALREADY_EXISTS` | 같은 사용자의 동일 공연·날짜·회차 기록이 이미 있음 |
| 409 | `CONCERT_RECORD_NOT_ATTENDED` | 관람 예정 기록의 후기·셋리스트를 변경하려 함 |

## 2. Endpoint 요약

| 기능 ID | 영역 | Method | Endpoint | 설명 |
| --- | --- | --- | --- | --- |
| NTF 선행 | Notifications | GET | `/me/notification-settings` | 내 알림 설정 조회 |
| NTF 선행 | Notifications | PATCH | `/me/notification-settings` | 내 알림 설정 변경 |
| NTF 선행 | Notifications | POST | `/me/push-devices` | push 디바이스 등록/토큰 갱신 |
| NTF 선행 | Notifications | DELETE | `/me/push-devices/{deviceId}` | push 디바이스 해제 |
| NTF-04 | Notifications | GET | `/notifications` | 내 알림 목록 조회 |
| NTF-04 | Notifications | GET | `/notifications/unread-count` | 읽지 않은 알림 수 조회 |
| NTF-04 | Notifications | PUT | `/notifications/{notificationId}/read` | 알림 읽음 처리 |
| NTF-04 | Notifications | PUT | `/notifications/read-all` | 모든 알림 읽음 처리 |
| MKT-02 | Market | GET | `/albums/{albumId}/market-prices` | 음반 시세 이력/차트 조회 |
| MKT-03 | Market | GET | `/me/price-alerts` | 내 시세 알림 조건 목록 |
| MKT-03 | Market | POST | `/albums/{albumId}/price-alerts` | 시세 알림 조건 등록 |
| MKT-03 | Market | PATCH | `/price-alerts/{priceAlertId}` | 시세 알림 조건 수정 |
| MKT-03 | Market | DELETE | `/price-alerts/{priceAlertId}` | 시세 알림 조건 삭제 |
| MKT-04 | Market | GET | `/market/movers` | 시세 급등/급락 음반 목록 |
| CON-01,03 | Concerts | GET | `/concert-records` | 내 관람 타임라인 |
| CON-01 | Concerts | POST | `/concert-records` | 관람 기록 등록 |
| CON-01 | Concerts | GET | `/concert-records/{concertRecordId}` | 관람 기록 상세 |
| CON-01 | Concerts | PATCH | `/concert-records/{concertRecordId}` | 관람 기록 수정 |
| CON-01 | Concerts | DELETE | `/concert-records/{concertRecordId}` | 관람 기록 삭제 |
| CON-02 | Concerts | PUT | `/concert-records/{concertRecordId}/review` | 관람 후기 작성/수정 |
| CON-02 | Concerts | DELETE | `/concert-records/{concertRecordId}/review` | 관람 후기 삭제 |
| CON-04 | Concerts | PUT | `/concert-records/{concertRecordId}/setlist` | 셋리스트 저장/전체 교체 |

신보·예약판매 수집과 알림 발행, 예정된 시세 알림과 스냅샷 저장은 서버 내부 작업이다.

## 3. 알림 API (NTF)

### 3.1 알림 생성 기준

- 다른 사용자가 리뷰에 처음 좋아요를 누르면 작성자에게 `REVIEW_LIKE`를 즉시 발행한다. 본인 좋아요는 제외한다. 취소해도 알림과 읽음 상태를 유지하며 같은 사용자의 재등록은 새 알림을 만들지 않는다. 수신을 끈 동안의 좋아요도 이후 소급 발행하지 않는다.
- 제목에는 좋아요를 누른 사용자의 닉네임, 본문에는 음반명을 표시한다. 알림함과 FCM의 `deepLink`는 `discpedia://albums/{albumId}?reviewId={reviewId}`다. 앱은 음반 상세에서 해당 리뷰로 이동하고, 리뷰가 삭제된 경우 음반 상세를 표시한다.

- 예스24 모드에서는 매일 한국시간 03:00에 상품을 조회하고 수신 대상별로 DB에 저장한다. 09:00에 알림함으로 발행하며, 09:00 이후 서버가 재시작되면 다음 분 단위 작업에서 만기 알림을 발행한다. `NOTIFICATIONS_SCHEDULING_ENABLED=false`로 두 작업을 중지할 수 있다.
- `NTF-01`: 등록일순 예스24 음반 신상품(`003`)을 최대 1,000건 조회한다. 최초 음반 수집은 기준 목록에 기록한다. 이후 새로 관측한 상품의 아티스트명(`author`)이 관심 아티스트의 이름 또는 표시명과 일치하면 `ARTIST_NEW_RELEASE`를 예약한다. 공백·대소문자를 정규화하고 괄호 안 별칭도 비교한다.
- `NTF-02`: 신상품·예약음반(`003001018`) 목록과 예스24 상품의 `WISHLIST` 상세에서 `itemStatus=예약판매`를 확인하면 관심 아티스트 또는 위시리스트 등록을 기준으로 `PREORDER_REMINDER`를 예약한다. 알림 기준일은 감지한 날짜다. 위시리스트 등록을 통한 감지는 예스24 음반 ID를 대상으로 한다. [예스24 실호출 결과](yes24-catalog.md#예약판매와-중고-api-실호출-결과)
- `NTF-01`과 `NTF-02`는 예스24가 LP·CD로 분류한 음반을 대상으로 하며 사용자·알림 유형·음반 조합당 한 번만 발행한다. 알림 수신을 끄면 해당 유형의 대기 알림을 취소하고 발행된 알림은 보관한다.
- `NTF-03`은 일별 수집에 성공한 관측값에서 활성 시세 알림 조건을 평가하고 `PRICE_TARGET_REACHED` 또는 `PRICE_CHANGE`를 발행한다. FCM 푸시는 발행 트랜잭션에서 기기별 전송 대기열에 넣는다. 발행 후 수신 설정을 다시 검사하며 일시 실패는 재시도한다. FCM이 `UNREGISTERED`를 반환하면 해당 토큰을 비활성화한다. [FCM 설정](fcm.md)

### GET `/me/notification-settings`

내 알림 수신 설정을 조회한다. 최초 변경 전에는 전체·신보·예약판매·리뷰 좋아요 알림이 켜져 있고 푸시·시세 알림은 꺼져 있다. `updatedAt`은 최초 변경 전 `null`이다.

Response `200`:

```json
{
  "success": true,
  "message": "Notification settings retrieved",
  "data": {
    "notificationsEnabled": true,
    "pushEnabled": false,
    "artistNewReleaseEnabled": true,
    "preorderReminderEnabled": true,
    "reviewLikeEnabled": true,
    "priceAlertEnabled": false,
    "updatedAt": "2026-09-20T03:00:00Z"
  },
  "timestamp": "2026-09-20T03:00:00Z"
}
```

### PATCH `/me/notification-settings`

보낸 필드만 변경한다. `notificationsEnabled=false`이면 전체 대기 알림을 취소하고 이후 생성도 멈춘다. 신보·예약판매 개별 설정을 끄면 해당 유형에 같은 규칙을 적용한다. `reviewLikeEnabled=false`이면 새 리뷰 좋아요 알림과 해당 푸시를 받지 않는다. 이미 발행된 알림은 유지한다. `pushEnabled`는 FCM 기기 푸시만 제어한다. 시세 알림을 새로 받으려면 전체 알림과 `priceAlertEnabled`를 켜야 한다.

Request:

```json
{
  "notificationsEnabled": true,
  "pushEnabled": false,
  "artistNewReleaseEnabled": true,
  "preorderReminderEnabled": true,
  "priceAlertEnabled": false,
  "reviewLikeEnabled": true
}
```

Response `200`: `GET /me/notification-settings`의 `data`와 동일하다.

### POST `/me/push-devices`

FCM 등록 토큰을 등록한다. 사용자가 같은 `installationId`로 다시 호출하면 토큰과 갱신 시각을 업데이트한다. iOS 앱도 `platform: "FCM"`과 Firebase SDK에서 받은 FCM 토큰을 보낸다. 토큰은 응답에 포함하지 않는다.

Request:

```json
{
  "installationId": "9ce81e24-2fd1-4bd7-98df-6cd4b750fc04",
  "platform": "FCM",
  "token": "fcm-registration-token",
  "appVersion": "2.0.0"
}
```

신규 `installationId`는 `201`, 기존 등록의 갱신은 `200`으로 응답한다. 다른 기기·계정에서 사용 중인 토큰은 `409 PUSH_TOKEN_ALREADY_REGISTERED`를 반환한다.

Response:

```json
{
  "success": true,
  "message": "Push device registered",
  "data": {
    "deviceId": 21,
    "installationId": "9ce81e24-2fd1-4bd7-98df-6cd4b750fc04",
    "platform": "FCM",
    "active": true,
    "updatedAt": "2026-09-20T03:00:00Z"
  },
  "timestamp": "2026-09-20T03:00:00Z"
}
```

### DELETE `/me/push-devices/{deviceId}`

로그아웃, 알림 권한 해제 또는 토큰 폐기 시 본인 기기의 토큰을 해제한다. 이미 해제한 기기에 호출해도 성공한다. 본인 기기 목록에 없는 ID는 `404`를 반환한다.

Response `200`: `data` is `null`.

### GET `/notifications`

발행된 내 알림을 발행 시각 내림차순으로 조회한다. `createdAt`은 발행된 시각이며, 대기 중인 알림은 목록과 미읽 개수에 포함하지 않는다.

Query parameters:

- `type`: 선택. `NotificationType`
- `read`: 선택. `ALL`(기본), `UNREAD`, `READ`
- `page`: 기본 `0`
- `size`: 기본 `20`, 최대 `100`

Response `200`:

```json
{
  "success": true,
  "message": "Notifications retrieved",
  "data": {
    "items": [
      {
        "notificationId": 501,
        "type": "ARTIST_NEW_RELEASE",
        "title": "관심 아티스트의 신보가 등록됐어요",
        "body": "한로로의 새 음반을 확인해 보세요.",
        "imageUrl": "https://example.com/album-cover.jpg",
        "action": {
          "type": "ALBUM_DETAIL",
          "targetId": "393132321",
          "deepLink": "discpedia://albums/393132321"
        },
        "read": false,
        "readAt": null,
        "createdAt": "2026-09-20T00:00:00Z"
      }
    ],
    "page": 0,
    "size": 20,
    "totalItems": 1,
    "totalPages": 1,
    "hasNext": false,
    "unreadCount": 1
  },
  "timestamp": "2026-09-20T03:00:00Z"
}
```

`unreadCount`는 현재 페이지와 `type`, `read` 필터에 관계없이 사용자의 전체 읽지 않은 알림 수를 나타낸다.

### GET `/notifications/unread-count`

앱 배지 표시용 미읽 개수를 조회한다.

Response `200` data:

```json
{
  "unreadCount": 3
}
```

### PUT `/notifications/{notificationId}/read`

내 알림을 멱등적으로 읽음 처리한다. 다른 사용자와 대기 중인 알림 ID는 `404 NOTIFICATION_NOT_FOUND`를 반환한다.

Response `200` data:

```json
{
  "notificationId": 501,
  "read": true,
  "readAt": "2026-09-20T03:10:00Z"
}
```

### PUT `/notifications/read-all`

호출 시점에 발행된 내 알림 중 읽지 않은 모든 항목을 읽음 처리한다.

Response `200` data:

```json
{
  "updatedCount": 7,
  "readAt": "2026-09-20T03:10:00Z"
}
```

## 4. 중고 시세 고도화 API (MKT)

### 4.1 시세 스냅샷·계산 기준

기존 `OWNED` 음반에서 저장한 시세는 포트폴리오 평가에 사용한다. 예스24 모드에서는 별도 설정을 켜면 상품 상세에 표시된 중고 최저 등록가와 매물 수를 일별로 기록한다. 예스24에서 일부 중고 매물의 등록 가격을 확인했으며, 판본별 판매 중 매물 전체와 최저가·매물 수는 확인하지 못했다. [예스24 실호출 결과](yes24-catalog.md#예약판매와-중고-api-실호출-결과)

- 서버는 매일 1회 `Asia/Seoul` 기준일로 음반별 중고 시세 스냅샷을 저장한다.
- 대표가는 확정한 공급처의 판매 중 매물과 집계 기준으로 계산한다. 유효 대표가를 확보할 수 없는 날은 `null`로 저장한다. 알라딘으로 수집한 기존 이력의 대표가는 당시 `userUsed.minPrice`다.
- 같은 DiscPedia 음반 ID와 `snapshotDate` 조합은 한 건만 저장하며 스케줄러 재시도는 멱등적이다.
- 예스24 수집은 활성 시세 알림, `OWNED`, `WISHLIST`에서 예스24 음반 ID를 모아 중복 제거한다. 상품에서 중고 요약을 확인할 수 없는 날은 가격 관측을 저장하지 않는다.
- 변동률은 비교 기간의 첫 유효 대표가와 마지막 유효 대표가를 기준으로 `(last - first) / first * 100`으로 계산한다. 비교 가능한 값이 2개 미만이면 변동률은 `null`이다.

### GET `/albums/{albumId}/market-prices`

음반의 시세 차트 데이터를 오래된 날짜순으로 조회한다. `{albumId}`는 DiscPedia 음반 ID다. 예시의 `aladinItemId`도 같은 ID를 담는 기존 JSON 필드명이다.

Query parameters:

- `period`: `WEEK`(기본, 최근 7일), `MONTH`(최근 30일), `ALL`

Response `200`:

```json
{
  "success": true,
  "message": "Market price history retrieved",
  "data": {
    "album": {
      "aladinItemId": 393132321,
      "title": "Team Baby LP",
      "artistName": "검정치마",
      "coverImageUrl": "https://example.com/team-baby.jpg"
    },
    "period": "MONTH",
    "currency": "KRW",
    "summary": {
      "currentPrice": 39000,
      "lowestPrice": 35000,
      "highestPrice": 45000,
      "changeAmount": -6000,
      "changeRate": -13.33,
      "firstSnapshotDate": "2026-08-22",
      "lastSnapshotDate": "2026-09-20"
    },
    "points": [
      {
        "date": "2026-08-22",
        "representativePrice": 45000,
        "listingCount": 3
      },
      {
        "date": "2026-09-20",
        "representativePrice": 39000,
        "listingCount": 1
      }
    ]
  },
  "timestamp": "2026-09-20T03:00:00Z"
}
```

스냅샷이 없으면 `200`으로 응답하고 `points=[]`, `summary` 내 가격·변동 필드는 `null`로 반환한다.

### GET `/me/price-alerts`

내 시세 알림 조건을 최근 수정순으로 조회한다.

Query parameters:

- `active`: 선택. `true`, `false`
- `page`: 기본 `0`
- `size`: 기본 `20`, 최대 `50`

목록 item 예시:

```json
{
  "priceAlertId": 81,
  "album": {
    "aladinItemId": 393132321,
    "title": "Team Baby LP",
    "artistName": "검정치마",
    "coverImageUrl": "https://example.com/team-baby.jpg"
  },
  "condition": "AT_OR_BELOW",
  "targetPrice": 35000,
  "changeRateThreshold": null,
  "repeatPolicy": "ONCE",
  "active": true,
  "lastTriggeredAt": null,
  "createdAt": "2026-09-20T03:00:00Z",
  "updatedAt": "2026-09-20T03:00:00Z"
}
```

### POST `/albums/{albumId}/price-alerts`

특정 음반의 목표 가격 또는 변동률 조건을 등록한다. 해당 음반을 컬렉션/위시리스트에 추가하지 않은 사용자도 등록할 수 있다.

Request:

```json
{
  "condition": "AT_OR_BELOW",
  "targetPrice": 35000,
  "changeRateThreshold": null,
  "repeatPolicy": "ONCE",
  "active": true
}
```

검증 규칙:

- `AT_OR_BELOW`, `AT_OR_ABOVE`: `targetPrice > 0`이고 `changeRateThreshold=null`이어야 한다.
- `CHANGE_RATE_UP`, `CHANGE_RATE_DOWN`: `changeRateThreshold`는 `0 < value <= 1000`이고 `targetPrice=null`이어야 한다.
- 변동률 조건은 직전 유효 스냅샷 대비 당일 변동률을 사용한다.
- `ONCE`는 최초 발송 후 비활성화하고, `REPEAT`는 조건이 해제된 뒤 다시 충족될 때만 재발송한다.

Response `201`: `GET /me/price-alerts`의 item 구조를 반환한다.

### PATCH `/price-alerts/{priceAlertId}`

보낸 필드만 변경한다. 조건 또는 기준값을 변경하면 기존 trigger 상태를 초기화하고 다음 스냅샷부터 재평가한다.

Response `200`: 수정된 시세 알림 item을 반환한다.

### DELETE `/price-alerts/{priceAlertId}`

내 시세 알림 조건을 삭제한다.

Response `200`: `data` is `null`.

### GET `/market/movers`

비교 기간 동안 대표가 변동이 큰 음반을 조회한다.

Query parameters:

- `direction`: `RISE`(기본), `FALL`
- `period`: `WEEK`(기본), `MONTH`
- `genre`: 선택. `MusicGenre`
- `page`: 기본 `0`
- `size`: 기본 `20`, 최대 `50`

정렬 규칙:

- `RISE`: `changeRate desc`, 동률이면 `aladinItemId asc`
- `FALL`: `changeRate asc`, 동률이면 `aladinItemId asc`
- 유효 스냅샷이 2개 미만인 음반은 제외한다.

Response `200` item 예시:

```json
{
  "album": {
    "aladinItemId": 393132321,
    "title": "Team Baby LP",
    "artistName": "검정치마",
    "mediaType": "LP",
    "genre": "INDIE_ROCK",
    "coverImageUrl": "https://example.com/team-baby.jpg"
  },
  "startPrice": 35000,
  "currentPrice": 45000,
  "changeAmount": 10000,
  "changeRate": 28.57,
  "firstSnapshotDate": "2026-09-14",
  "lastSnapshotDate": "2026-09-20"
}
```

### 4.2 컬렉션 시세 반영 상태

2026-10-12 포트폴리오 구현에서 다음 변경을 적용했다.

- `GET /collections`, `GET /collections/{collectionItemId}`의 `currentEstimatedPrice`: 최신 유효 `representativePrice`, 없으면 기존 추정가.
- `GET /collections/summary`의 `totalValue`: `OWNED` 항목만 합산한 최신 평가 금액(`int64`).
- 컬렉션 등록·수정·삭제 때와 일별 스케줄러에서 사용자별 당일 총액을 기록한다. 월별 추이·전월 대비 변화·보유 개수 기준 장르 분포는 `GET /portfolio/report`로 조회한다.

컬렉션 목록·상세의 `priceChangeAmount`, `priceChangeRate`는 최근 두 유효 관측값을 비교한다. 유효 관측이 두 건 미만이면 두 필드는 `null`이다. 저장 시세가 없는 음반은 기존 추정가를 현재 평가액으로 유지한다.

## 5. 공연 관람 기록 API (CON)

KOPIS 대중음악 공연 목록·검색은 `GET /performances`로 제공한다. 등록 폼 자동 입력용 공연 상세 조회는 `GET /performances/{kopisId}`로 제공한다. 수록률·회차 데이터·이용 조건 검증은 계속 진행한다. API 연동 여부와 관계없이 사용자가 공연 정보를 직접 입력할 수 있게 한다. 기존 DiscPedia 아티스트를 선택할 수 있고, DB에 없는 아티스트는 이름을 직접 입력한다. 관람 기록은 본인만 조회하며 음반 컬렉션과의 연결은 후속 범위다. 포스터는 선택 URL로만 저장하고 사용자 이미지 파일 업로드는 후속 범위다. [공연 기록 정책 및 데이터 소스 검토](concert-records-policy.md)

등록·목록·상세·수정·삭제 5개 경로는 구현됐으며 아래 계약대로 응답한다. 후기 작성·수정·삭제와 셋리스트 전체 교체까지 콘서트 API 8개를 구현했다.

### GET `/performances`

로그인한 사용자가 KOPIS 대중음악 공연을 검색한다. `q`, `startDate`, `endDate`, `page`, `size`를 받으며 기본 기간은 한국시간 오늘부터 31일이다. 목록 항목에 공연 ID·공연명·기간·공연장·포스터 URL을 반환한다. 응답은 `items/page/size/hasNext`이며 전체 건수는 제공하지 않는다. 날짜·페이지 제한, 응답 예시와 오류 코드는 [KOPIS 연동 문서](kopis-api-check.md#공연-목록검색-api)에 정리했다.

### GET `/performances/{kopisId}`

선택한 공연의 ID·공연명·기간·공연장·포스터와 출연진 원문 `cast`, 공연시간 안내 원문 `schedule`을 조회한다. 빈 조회는 `404 PERFORMANCE_NOT_FOUND`, 잘못된 ID 형식은 `400 BAD_REQUEST`다. 아티스트와 실제 관람 날짜·회차는 사용자가 확인하며, 값이 없는 선택 필드는 `null`이다. 상세 응답 예시와 오류 처리는 [KOPIS 연동 문서](kopis-api-check.md#선택한-공연-정보-api)에 정리했다.

### GET `/concert-records`

내 공연 관람 기록을 조회한다. 관람 예정과 관람 완료를 모두 포함한다. 기본 순서는 공연 날짜 내림차순이며 추가 정렬·필터는 후속 범위다.

Query parameters:

- `page`, `size`: 0부터 시작하는 페이지 번호와 1~50개의 페이지 크기. 기본값은 각각 0, 20
- 연도·아티스트 필터와 추가 정렬은 후속 범위다.

Response `200` item 예시:

```json
{
  "concertRecordId": 301,
  "concertName": "2026 한로로 단독 공연",
  "artist": {
    "artistId": 4,
    "name": "한로로"
  },
  "concertDate": "2026-09-12",
  "startTime": "19:00",
  "sessionLabel": "2회차",
  "attendanceStatus": "ATTENDED",
  "venue": "올림픽홀",
  "seat": "1층 B구역 12열 8번",
  "posterImageUrl": null,
  "review": {
    "rating": 5,
    "contentPreview": "오프닝부터 앵콜까지 좋았다."
  },
  "setlistTrackCount": 14,
  "createdAt": "2026-09-13T02:00:00Z",
  "updatedAt": "2026-09-13T02:00:00Z"
}
```

`review.contentPreview`는 후기 본문의 앞 100자이며, 후기가 없으면 `review`는 `null`이다.

### POST `/concert-records`

공연 관람 기록 또는 관람 예정 공연을 등록한다. DiscPedia 내부 아티스트는 `artistId`로 선택하고, 등록되지 않은 아티스트는 `artistName`을 직접 입력한다. 두 값은 정확히 하나만 지정한다. `artistId`가 있으면 서버가 현재 아티스트 이름을 스냅샷으로 저장한다. 관람 상태는 사용자가 명시적으로 변경하며 날짜가 지나도 자동으로 `ATTENDED`가 되지 않는다.

Request:

```json
{
  "artistId": 4,
  "concertName": "2026 한로로 단독 공연",
  "concertDate": "2026-09-12",
  "startTime": "19:00",
  "sessionLabel": "2회차",
  "attendanceStatus": "ATTENDED",
  "venue": "올림픽홀",
  "seat": "1층 B구역 12열 8번",
  "posterImageUrl": null
}
```

검증 규칙:

- `artistId`, `artistName`: 정확히 하나 필수. `artistName`을 직접 입력하면 1~100자
- `concertName`: 1~200자
- `concertDate`: 필수. 미래 날짜도 관람 예정 기록으로 허용
- `startTime`, `sessionLabel`: 둘 다 선택. 시작 시간은 한국시간 `HH:mm` 형식이며 이를 기본 회차 식별값으로 사용한다. 시간을 모르면 `1회차` 같은 회차명을 직접 입력할 수 있다. 둘 다 없으면 같은 공연명·날짜·공연장의 기록은 사용자당 하나만 허용
- `attendanceStatus`: 선택. `PLANNED` 또는 `ATTENDED`이며 생략하면 `PLANNED`. 날짜 경과만으로 자동 변경하지 않음. 한국시간 기준 미래 날짜는 `PLANNED`만 허용하며 `ATTENDED`면 `400 INVALID_ATTENDANCE_DATE`. 과거 날짜의 `PLANNED`는 허용
- `venue`: 1~200자
- `seat`: 선택, 최대 200자
- `posterImageUrl`: 선택, HTTP(S) 이미지 URL. 파일 본문이나 `data:` URL은 받지 않으며 사용자 이미지 업로드 API는 후속 범위
- 중복 기준: 사용자·공연명·공연 날짜·공연장·회차가 같으면 `409 CONCERT_RECORD_ALREADY_EXISTS`. 공연명·공연장·회차명은 비교할 때 앞뒤 공백 제거, 연속 공백 통일, 영문 대소문자 무시. 시작 시간이 있으면 `HH:mm`을 회차 식별값으로, 없으면 정규화한 회차명을 사용하며 둘 다 없으면 회차 미지정으로 식별. 시간 입력 기록과 회차명만 입력한 기록의 동일성은 추측하지 않는다. 표시 값은 원래 표기를 유지한다. 좌석·아티스트·관람 상태는 중복 기준에 포함하지 않는다. KOPIS 연동 시 외부 공연 ID를 사용할지 추가 검토

Response `201`: `GET /concert-records/{concertRecordId}`와 같은 `data`를 반환한다.

### GET `/concert-records/{concertRecordId}`

내 공연 관람 기록·후기·셋리스트를 조회한다. `ATTENDED`에서 `PLANNED`로 되돌린 기록의 후기·셋리스트도 소유자 상세 응답에는 보존하여 반환한다. 예정 화면에서는 이를 숨긴다.

Response `200` data:

```json
{
  "concertRecordId": 301,
  "concertName": "2026 한로로 단독 공연",
  "artist": {
    "artistId": 4,
    "name": "한로로"
  },
  "concertDate": "2026-09-12",
  "startTime": "19:00",
  "sessionLabel": "2회차",
  "attendanceStatus": "ATTENDED",
  "venue": "올림픽홀",
  "seat": "1층 B구역 12열 8번",
  "posterImageUrl": null,
  "review": {
    "rating": 5,
    "content": "오프닝부터 앵콜까지 좋았다.",
    "updatedAt": "2026-09-13T02:00:00Z"
  },
  "setlist": [
    {
      "order": 1,
      "title": "입춘",
      "artistName": "한로로",
      "encore": false,
      "memo": null
    }
  ],
  "createdAt": "2026-09-13T02:00:00Z",
  "updatedAt": "2026-09-13T02:00:00Z"
}
```

### PATCH `/concert-records/{concertRecordId}`

기본 공연 정보, 회차, 관람 상태의 보낸 필드만 변경한다. 후기와 셋리스트는 전용 API로 변경한다. 필드 생략은 기존 값을 유지하고, `seat`·`posterImageUrl`·`startTime`·`sessionLabel`의 명시적 `null`은 저장된 값을 삭제한다. 필수 필드의 `null`은 허용하지 않는다. 아티스트를 바꿀 때는 `artistId` 또는 `artistName` 중 정확히 하나만 지정하며, `artistId`를 선택하면 당시 이름을 새로 스냅샷으로 저장한다. 변경 후 결과에도 날짜와 중복 기준을 적용한다.

`ATTENDED`에서 `PLANNED`로 되돌릴 수 있다. 기존 후기·셋리스트는 삭제하지 않고 보존하며 다시 `ATTENDED`로 변경하면 재표시한다. 미래 날짜의 기록을 `ATTENDED`로 변경하거나, `ATTENDED` 상태인 기록의 날짜를 미래로 변경하면 `400 INVALID_ATTENDANCE_DATE`다.

Response `200`: 상세 `data`를 반환한다.

### DELETE `/concert-records/{concertRecordId}`

관람 기록을 후기·셋리스트와 함께 삭제한다.

Response `200`: `data` is `null`.

### PUT `/concert-records/{concertRecordId}/review`

관람 후기를 생성하거나 전체 교체한다. `ATTENDED` 기록에서만 허용하며 `PLANNED`면 `409 CONCERT_RECORD_NOT_ATTENDED`다.

Request:

```json
{
  "rating": 5,
  "content": "오프닝부터 앵콜까지 좋았다."
}
```

- `rating`: JSON 정수 1~5
- `content`: 공백만으로 구성할 수 없는 JSON 문자열. 유니코드 코드 포인트 기준 1~5000자

Response `200` data:

```json
{
  "rating": 5,
  "content": "오프닝부터 앵콜까지 좋았다.",
  "updatedAt": "2026-09-20T03:00:00Z"
}
```

### DELETE `/concert-records/{concertRecordId}/review`

후기를 멱등적으로 삭제한다. 기본 관람 기록은 유지한다. 후기 변경과 마찬가지로 `ATTENDED`에서만 허용하며 `PLANNED`면 `409 CONCERT_RECORD_NOT_ATTENDED`다.

Response `200`: `data` is `null`.

### PUT `/concert-records/{concertRecordId}/setlist`

기존 셋리스트를 요청 목록으로 전체 교체한다. 빈 배열은 셋리스트 전체 삭제로 처리한다. `ATTENDED`에서만 허용하며 `PLANNED`면 `409 CONCERT_RECORD_NOT_ATTENDED`다.

Request:

```json
{
  "tracks": [
    {
      "order": 1,
      "title": "입춘",
      "artistName": "한로로",
      "encore": false,
      "memo": null
    },
    {
      "order": 2,
      "title": "입춘 (Encore)",
      "artistName": "한로로",
      "encore": true,
      "memo": "어쿠스틱 버전"
    }
  ]
}
```

- `tracks`: 최대 100개
- `order`: 1부터 시작하는 중복 없는 연속 JSON 정수. 요청 배열은 순서가 달라도 허용하며 응답은 `order` 오름차순
- `title`: 유니코드 코드 포인트 기준 1~200자
- `artistName`: 선택. 직접 입력하면 코드 포인트 기준 최대 100자이며, 생략하면 기록에 저장된 아티스트 이름 스냅샷(최대 150자)을 사용
- `encore`: 선택, 생략하면 `false`
- `memo`: 선택, 코드 포인트 기준 최대 500자. 생략하면 `null`
- 같은 곡을 여러 번 연주한 경우 동일한 `title`을 다른 순번에 기록할 수 있다.

Response `200`: 저장된 `setlist` 배열을 반환한다. 요청은 `P2SetlistTrackRequest`, 응답은 `P2SetlistTrack` 스키마를 사용하며 응답의 `artistName`은 최대 150자다.

## 6. PWA 홈 화면 추가 (CMN-09)

CMN-09는 REST API를 추가하지 않는다. 클라이언트 배포물에 다음을 추가한다.

- `/manifest.webmanifest`
- service worker 등록 및 offline fallback
- 앱 아이콘(192×192, 512×512, maskable)
- `display: standalone`, `start_url`, `theme_color`, `background_color`
- iOS용 `apple-touch-icon`과 필요 meta tag

인증된 API 응답을 service worker에 영구 cache하지 않으며, 로그아웃 시 사용자별 임시 cache를 삭제한다.

## 7. 클라이언트 화면별 API 매핑

| 화면 | 필요 API |
| --- | --- |
| 알림 센터 | `GET /notifications`, `GET /notifications/unread-count`, `PUT /notifications/{notificationId}/read`, `PUT /notifications/read-all` |
| 알림 설정 | `GET/PATCH /me/notification-settings`, `POST/DELETE /me/push-devices` |
| 시세 차트 | `GET /albums/{albumId}/market-prices` |
| 시세 알림 관리 | `GET /me/price-alerts`, `POST /albums/{albumId}/price-alerts`, `PATCH/DELETE /price-alerts/{priceAlertId}` |
| 급등·급락 탐색 | `GET /market/movers` |
| 관람 타임라인 | `GET /concert-records` |
| 관람 기록 등록/상세 | `POST/GET/PATCH/DELETE /concert-records`, 후기·셋리스트 전용 API |

## 8. 구현 순서·선행 조건

1. 완료된 작업은 인앱 알림 저장·설정·목록·읽음 처리와 `NTF-01`, `NTF-02`다.
2. 완료된 FCM 기기 등록·해제 및 발송 대기열을 클라이언트 앱에 연결한다.
3. 중고 공급처·판본 매칭·대표가 기준 확정 및 시세 스냅샷 수집 재개
4. 시세 차트, 시세 알림(`NTF-03`), 급등·급락 목록
5. 공연 관람 기록·후기·셋리스트
6. PWA manifest, service worker, 아이콘·설치 UX

## 9. 구현 전 확정할 정책

API 설계에 영향을 줄 수 있어 구현 전에 제품·데이터 정책을 확정한다.

- 중고 매물 공급처, 동일 판본 매칭, 대표가·매물 수 집계 범위
- 시세 스냅샷 보관 기간과 `ALL` 구간의 down-sampling 여부
- 공연은 본인만 조회하고 음반 컬렉션 연결은 후속 범위로 확정했다. KOPIS의 실제 데이터·이용 조건을 검증한 뒤 연동 시점을 결정한다. [결정 기록](concert-records-policy.md)
- 공연의 미래 날짜·관람 상태, 후기·셋리스트 작성 상태, 상태 되돌리기 시 데이터 보존, 포스터 업로드 후속 범위는 [계약 결정](concert-records-policy.md)에 확정했다.

## 10. 검증 기준

관람 기록 CRUD·후기·셋리스트의 성공·오류 응답, 모든 P2 경로의 미인증 `401`과 OpenAPI 계약을 검증한다. 예스24 모의 응답과 고정 시계로 한국시간 09:00 전후의 발행, 중복 방지, 소유자 검증과 장애 후 발행을 확인한다.

- 인증은 모든 P2 API의 미인증 `401`을 확인한다. 다른 사용자의 알림 조회·읽음 요청은 본인 범위를 벗어나며, 알림 ID로 호출하면 `404`를 반환한다.
- 멱등성: 알림 읽음, 전체 읽음, push 디바이스 해제, 후기 삭제, 스냅샷 저장·알림 생성 재시도
- 경계값: 빈 시세 이력, 스냅샷 1건, 셋리스트 100개
- 공연 구현 시: 직접 입력한 아티스트, 미래 날짜의 예정 기록과 완료 거부, 완료 상태에서만 후기·셋리스트 변경, 상태 되돌리기 시 내용 보존, 같은 날 다른 회차 허용, 정규화 후 동일 회차 중복 409, 본인 조회·수정·삭제, PATCH 생략·명시적 `null` 구분, 셋리스트 기본값·반복 연주를 검증한다.
- 스케줄러: 한국 시간 날짜 경계, 재시도, 외부 API 일시 실패, 부분 성공
- 개인정보: push token을 API 응답·로그에 노출하지 않음
- 성능: 급등락 목록은 요청 시 전체 집계하지 않고 사전 집계 또는 적절한 DB index를 사용
