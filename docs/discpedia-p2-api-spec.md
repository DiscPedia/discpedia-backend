# DiscPedia P2 API Endpoint 명세

## 문서 목적

이 문서는 `DiscPedia 기능명세서 — P2 (2학기 구현 범위)`를 기준으로 P2에서 추가되거나 변경되는 클라이언트 REST API 계약을 정의한다.

- P0·P1 API의 기본 계약은 `docs/discpedia-client-api-spec.md`를 따른다.
- 이 문서에서 명시적으로 변경한 내용이 기존 명세와 충돌하면 이 문서를 우선한다.
- 모든 시간은 ISO 8601 형식으로 응답하고, 절대 시각은 UTC(`Z`), 공연 날짜와 시세 기준일은 `Asia/Seoul`을 기준으로 한다.
- 작성 기준일: 2026-09-20

## 1. 공통 규칙

### 1.1 Base URL·인증·응답

- Base URL: `/api/v1`
- 본 문서의 API는 별도 표시가 없으면 JWT Bearer 인증이 필요하다.
- 응답은 기존 `ApiResponse<T>` envelope를 사용한다.
- 목록은 기존 `PageResponse<T>`와 0부터 시작하는 `page`를 사용한다.
- 금액은 별도 표시가 없으면 원(KRW) 단위의 0 이상 정수이다.

### 1.2 추가 Enum

```text
NotificationType: ARTIST_NEW_RELEASE, PREORDER_REMINDER, PRICE_TARGET_REACHED, PRICE_CHANGE
NotificationChannel: IN_APP, PUSH
PushPlatform: FCM, APNS
PreorderReminderTiming: DAY_BEFORE, START_DAY
PriceAlertCondition: AT_OR_BELOW, AT_OR_ABOVE, CHANGE_RATE_UP, CHANGE_RATE_DOWN
PriceAlertRepeatPolicy: ONCE, REPEAT
MarketPeriod: WEEK, MONTH, ALL
MarketMoverDirection: RISE, FALL
NotificationReadFilter: ALL, UNREAD, READ
MusicGenre: INDIE_ROCK, K_POP, JAZZ, CLASSIC, POP, HIPHOP_RNB, ELECTRONIC, OST, NEW_AGE, WORLD, ETC
MedalStatus: LOCKED, EARNED
```

### 1.3 추가 오류 코드

| HTTP | `errorCode` | 의미 |
| --- | --- | --- |
| 400 | `INVALID_NOTIFICATION_SETTING` | 알림 설정 값이 허용 범위를 벗어남 |
| 400 | `INVALID_PRICE_ALERT_CONDITION` | 조건과 기준값의 조합이 올바르지 않음 |
| 400 | `INVALID_CONCERT_DATE` | 관람일이 올바르지 않음 |
| 400 | `INVALID_MEDAL_SHOWCASE` | 미획득 메달, 중복 메달 또는 최대 전시 개수 초과 |
| 403 | `RESOURCE_ACCESS_DENIED` | 다른 사용자의 알림, 알림 조건, 관람 기록에 접근 |
| 404 | `NOTIFICATION_NOT_FOUND` | 알림이 없음 |
| 404 | `PRICE_ALERT_NOT_FOUND` | 시세 알림 조건이 없음 |
| 404 | `CONCERT_RECORD_NOT_FOUND` | 공연 관람 기록이 없음 |
| 404 | `MEDAL_NOT_FOUND` | 메달이 없음 |
| 409 | `PUSH_TOKEN_ALREADY_REGISTERED` | 해당 push token이 다른 디바이스 또는 계정에 등록됨 |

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
| RNK-01,03 | Rankings | GET | `/rankings/collections` | 전체/장르별 수집 랭킹 |
| RNK-02 | Medals | GET | `/medals` | 메달 종류와 달성 조건 조회 |
| RNK-02,04 | Medals | GET | `/me/medals` | 내 메달 획득 현황 |
| RNK-04 | Medals | PUT | `/me/medals/showcase` | 프로필 전시 메달 설정 |
| RNK-04 | Users | GET | `/users/{userId}/profile` | 공개 프로필·전시 메달 조회 |

`NTF-01`, `NTF-02`, `NTF-03`, `RNK-02`의 발송·판정 처리와 시세 스냅샷 저장 스케줄러는 서버 내부 작업이므로 공개 API를 두지 않는다.

## 3. 알림 API (NTF)

### 3.1 알림 생성 기준

- `NTF-01`: 새로 수집된 신보의 아티스트가 사용자의 관심 아티스트에 포함되면 `ARTIST_NEW_RELEASE` 알림을 생성한다.
- `NTF-02`: 관심 아티스트의 신보 또는 사용자의 `WISHLIST` 음반에 예약판매 시작일이 존재하면 설정된 시점에 `PREORDER_REMINDER` 알림을 생성한다.
- `NTF-03`: 활성 시세 알림 조건이 매일 스냅샷 저장 후 최초로 충족되면 `PRICE_TARGET_REACHED` 또는 `PRICE_CHANGE` 알림을 생성한다.
- 인앱 알림을 정본(source of truth)으로 저장한 뒤, 사용자 설정과 push 디바이스 유효성에 따라 FCM/APNs로 보조 발송한다.
- 중복 발송을 막기 위해 `userId + type + sourceId + scheduledDate` 조합을 멱등 키로 사용한다.

### GET `/me/notification-settings`

내 알림 수신 설정을 조회한다.

Response `200`:

```json
{
  "success": true,
  "message": "Notification settings retrieved",
  "data": {
    "notificationsEnabled": true,
    "pushEnabled": true,
    "artistNewReleaseEnabled": true,
    "preorderReminderEnabled": true,
    "preorderReminderTimings": ["DAY_BEFORE", "START_DAY"],
    "priceAlertEnabled": true,
    "updatedAt": "2026-09-20T03:00:00Z"
  },
  "timestamp": "2026-09-20T03:00:00Z"
}
```

### PATCH `/me/notification-settings`

보낸 필드만 변경한다. `notificationsEnabled=false`이면 이후 알림을 생성하지 않으며 기존 알림은 유지한다. `pushEnabled=false`는 인앱 알림은 유지하고 외부 push 발송만 중지한다.

Request:

```json
{
  "notificationsEnabled": true,
  "pushEnabled": true,
  "artistNewReleaseEnabled": true,
  "preorderReminderEnabled": true,
  "preorderReminderTimings": ["DAY_BEFORE", "START_DAY"],
  "priceAlertEnabled": true
}
```

Response `200`: `GET /me/notification-settings`의 `data`와 동일하다.

### POST `/me/push-devices`

FCM/APNs token을 등록한다. 같은 `installationId`로 다시 호출하면 token과 최종 접속 시각을 갱신한다.

Request:

```json
{
  "installationId": "9ce81e24-2fd1-4bd7-98df-6cd4b750fc04",
  "platform": "FCM",
  "token": "provider-issued-push-token",
  "appVersion": "2.0.0"
}
```

신규 `installationId`는 `201`, 기존 등록의 token 갱신은 `200`으로 응답한다.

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

로그아웃, 알림 권한 해제 또는 token 폐기 시 push 디바이스를 비활성화한다. 이미 비활성화된 디바이스에 호출해도 성공한다.

Response `200`: `data` is `null`.

### GET `/notifications`

내 알림을 생성 시각 내림차순으로 조회한다.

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

알림을 멱등적으로 읽음 처리한다.

Response `200` data:

```json
{
  "notificationId": 501,
  "read": true,
  "readAt": "2026-09-20T03:10:00Z"
}
```

### PUT `/notifications/read-all`

호출 시점에 읽지 않은 모든 알림을 읽음 처리한다.

Response `200` data:

```json
{
  "updatedCount": 7,
  "readAt": "2026-09-20T03:10:00Z"
}
```

## 4. 중고 시세 고도화 API (MKT)

### 4.1 시세 스냅샷·계산 기준

- 서버는 매일 1회 `Asia/Seoul` 기준일로 음반별 중고 시세 스냅샷을 저장한다.
- 1차 대표가는 알라딘 중고 `userUsed.minPrice`이며, 매물이 없는 날은 `0`이 아닌 `null`로 저장한다.
- 같은 `aladinItemId + snapshotDate`는 한 건만 저장하며 스케줄러 재시도는 멱등적이다.
- 활성 시세 알림, `OWNED` 컬렉션, `WISHLIST`, 최근 알라딘 중고 목록 중 하나 이상에 해당하는 음반을 수집한다. 외부 API 한도가 있으면 알림·컬렉션·위시리스트 음반을 우선한다.
- 변동률은 비교 기간의 첫 유효 대표가와 마지막 유효 대표가를 기준으로 `(last - first) / first * 100`으로 계산한다. 비교 가능한 값이 2개 미만이면 변동률은 `null`이다.

### GET `/albums/{albumId}/market-prices`

음반의 시세 차트 데이터를 오래된 날짜순으로 조회한다. `{albumId}`는 알라딘 `itemId`다.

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
- `page`, `size`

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

### 4.2 기존 API 변경

P2 시세 스냅샷이 생성된 음반은 다음 기존 필드를 최신 스냅샷 기준으로 응답한다.

- `GET /collections`, `GET /collections/{collectionItemId}`
  - `currentEstimatedPrice`: 최신 유효 `representativePrice`
  - `priceChangeAmount`, `priceChangeRate`: 직전 유효 스냅샷 대비 변동
  - 스냅샷이 없으면 기존 상품 스냅샷 기반 추정가를 fallback으로 사용하고 변동 필드는 `null`로 반환한다.
- `GET /collections/summary`
  - `totalValue`: `OWNED` 항목의 최신 시세 합계. 최신 시세가 없는 항목만 기존 fallback 추정가를 사용한다.

`priceChangeAmount`, `priceChangeRate`는 P2부터 시세 이력이 부족한 경우 `null`이 될 수 있으므로 클라이언트는 nullable 필드로 처리한다.

## 5. 공연 관람 기록 API (CON)

P2에서는 외부 공연 데이터와 연동하지 않고 사용자 수동 입력을 기준으로 한다. 기존 DiscPedia 아티스트를 선택할 수 있지만 음반 컬렉션과의 연결은 이 차수에서 제외한다.

### GET `/concert-records`

내 공연 관람 기록을 관람일 내림차순으로 조회한다.

Query parameters:

- `year`: 선택. 4자리 연도
- `artistId`: 선택. DiscPedia 아티스트 ID
- `page`, `size`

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

### POST `/concert-records`

공연 관람 기록을 등록한다. DiscPedia 내부 아티스트는 `artistId`로 선택하고, 등록되지 않은 아티스트는 `artistName`을 직접 입력한다. `artistId`가 있으면 서버가 현재 아티스트 이름을 스냅샷으로 저장한다.

Request:

```json
{
  "artistId": 4,
  "concertName": "2026 한로로 단독 공연",
  "concertDate": "2026-09-12",
  "venue": "올림픽홀",
  "seat": "1층 B구역 12열 8번",
  "posterImageUrl": null
}
```

검증 규칙:

- `artistId`, `artistName`: 둘 중 하나만 필수. `artistName`을 직접 입력하면 1~100자
- `concertName`: 1~200자
- `concertDate`: 필수. 미래 관람 예정 기록은 허용하지 않음
- `venue`: 1~200자
- `seat`: 선택, 최대 200자
- `posterImageUrl`: 선택, HTTP(S) URL

Response `201`: `GET /concert-records/{concertRecordId}`와 같은 `data`를 반환한다.

### GET `/concert-records/{concertRecordId}`

내 공연 관람 기록·후기·셋리스트를 조회한다.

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

기본 관람 정보의 보낸 필드만 변경한다. 후기와 셋리스트는 전용 API로 변경한다.

Response `200`: 상세 `data`를 반환한다.

### DELETE `/concert-records/{concertRecordId}`

관람 기록을 후기·셋리스트와 함께 삭제한다.

Response `200`: `data` is `null`.

### PUT `/concert-records/{concertRecordId}/review`

관람 후기를 생성하거나 전체 교체한다.

Request:

```json
{
  "rating": 5,
  "content": "오프닝부터 앵콜까지 좋았다."
}
```

- `rating`: 1~5 정수
- `content`: 1~5000자

Response `200` data:

```json
{
  "rating": 5,
  "content": "오프닝부터 앵콜까지 좋았다.",
  "updatedAt": "2026-09-20T03:00:00Z"
}
```

### DELETE `/concert-records/{concertRecordId}/review`

후기를 멱등적으로 삭제한다. 기본 관람 기록은 유지한다.

Response `200`: `data` is `null`.

### PUT `/concert-records/{concertRecordId}/setlist`

기존 셋리스트를 요청 목록으로 전체 교체한다. 빈 배열은 셋리스트 전체 삭제로 처리한다.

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
- `order`: 1부터 시작하는 중복 없는 연속 정수
- `title`: 1~200자
- `artistName`: 선택, 최대 100자
- `memo`: 선택, 최대 500자

Response `200`: 저장된 `setlist` 배열을 반환한다.

## 6. 수집 랭킹·메달 API (RNK)

### 6.1 집계 규칙

- 랭킹 보유 수는 `CollectionStatus.OWNED` 컬렉션 항목 수를 기준으로 한다. `WISHLIST`는 제외한다.
- 같은 음반을 여러 장 보유한 별도 컬렉션 항목이면 각각 1개로 집계한다.
- 장르별 랭킹은 컬렉션에 저장된 음반 스냅샷의 내부 `MusicGenre`를 기준으로 한다.
- 순위는 보유 수가 같으면 같은 순위를 부여하는 `DENSE_RANK`이며, 동점자 표시 순서는 `userId asc`다.
- P2 기본 구현은 매일 자정 후 배치 집계하고 응답에 `asOf`를 포함한다. 컬렉션 변경은 다음 배치에 반영된다.
- 메달 달성은 관련 도메인 이벤트 처리 시 즉시 평가하고, 주기적 보정 배치로 누락을 복구한다.

### GET `/rankings/collections`

전체 또는 장르별 컬렉션 랭킹을 조회한다.

Query parameters:

- `genre`: 선택. 없으면 전체 랭킹, 있으면 해당 `MusicGenre` 랭킹
- `page`: 기본 `0`
- `size`: 기본 `20`, 최대 `100`

Response `200`:

```json
{
  "success": true,
  "message": "Collection ranking retrieved",
  "data": {
    "genre": "JAZZ",
    "asOf": "2026-09-20T00:10:00Z",
    "myRank": {
      "rank": 12,
      "ownedCount": 24
    },
    "items": [
      {
        "rank": 1,
        "user": {
          "userId": "17",
          "nickname": "재즈콜렉터",
          "profileImageUrl": null,
          "displayedMedals": [
            {
              "medalId": "COLLECTION_100",
              "name": "100장 컬렉터",
              "iconUrl": "https://example.com/medals/collection-100.png"
            }
          ]
        },
        "ownedCount": 153,
        "isMe": false
      }
    ],
    "page": 0,
    "size": 20,
    "totalItems": 230,
    "totalPages": 12,
    "hasNext": true
  },
  "timestamp": "2026-09-20T03:00:00Z"
}
```

`myRank`는 집계 대상 보유 항목이 없으면 `null`이다.

### GET `/medals`

전체 메달 카탈로그와 현재 사용자의 획득 여부를 조회한다.

Response `200` item 예시:

```json
{
  "medalId": "COLLECTION_10",
  "name": "열 장의 시작",
  "description": "음반 10장을 컬렉션에 등록했어요.",
  "iconUrl": "https://example.com/medals/collection-10.png",
  "category": "COLLECTION",
  "criteria": {
    "type": "OWNED_COLLECTION_COUNT",
    "threshold": 10
  },
  "status": "EARNED",
  "earnedAt": "2026-09-01T02:30:00Z"
}
```

P2 기본 메달:

| `medalId` | 달성 조건 |
| --- | --- |
| `COLLECTION_FIRST` | 첫 `OWNED` 음반 등록 |
| `COLLECTION_10` | `OWNED` 10장 |
| `COLLECTION_50` | `OWNED` 50장 |
| `COLLECTION_100` | `OWNED` 100장 |
| `REVIEW_FIRST` | 첫 음반 리뷰 작성 |

조건을 이미 달성한 상태에서 기능이 배포되면 보정 배치가 소급해 메달을 부여한다. 획득한 메달은 후에 보유 수가 감소해도 회수하지 않는다.

### GET `/me/medals`

내 메달 달성 현황과 프로필 전시 여부를 조회한다.

Response `200` data:

```json
{
  "earnedCount": 2,
  "totalCount": 5,
  "items": [
    {
      "medalId": "COLLECTION_10",
      "name": "열 장의 시작",
      "description": "음반 10장을 컬렉션에 등록했어요.",
      "iconUrl": "https://example.com/medals/collection-10.png",
      "status": "EARNED",
      "earnedAt": "2026-09-01T02:30:00Z",
      "displayed": true,
      "displayOrder": 1
    }
  ]
}
```

### PUT `/me/medals/showcase`

프로필에 전시할 메달을 순서대로 저장한다. 최대 3개며 빈 배열은 전시 해제를 의미한다.

Request:

```json
{
  "medalIds": ["COLLECTION_10", "REVIEW_FIRST"]
}
```

Response `200` data:

```json
{
  "displayedMedals": [
    {
      "medalId": "COLLECTION_10",
      "name": "열 장의 시작",
      "iconUrl": "https://example.com/medals/collection-10.png",
      "displayOrder": 1
    },
    {
      "medalId": "REVIEW_FIRST",
      "name": "첫 리뷰",
      "iconUrl": "https://example.com/medals/review-first.png",
      "displayOrder": 2
    }
  ]
}
```

### GET `/users/{userId}/profile`

랭킹 등에서 진입하는 사용자 공개 프로필을 조회한다. OAuth provider, 이메일, 보유 음반 가격, 구매 정보는 공개하지 않는다.

Response `200` data:

```json
{
  "userId": "17",
  "nickname": "재즈콜렉터",
  "bio": "재즈 LP를 모으고 있어요.",
  "profileImageUrl": null,
  "stats": {
    "collectionCount": 153,
    "reviewCount": 12
  },
  "displayedMedals": [
    {
      "medalId": "COLLECTION_100",
      "name": "100장 컬렉터",
      "iconUrl": "https://example.com/medals/collection-100.png",
      "displayOrder": 1
    }
  ]
}
```

### 6.2 기존 API 변경

`GET /me` 응답에 다음 필드를 추가한다.

```json
{
  "displayedMedals": [
    {
      "medalId": "COLLECTION_10",
      "name": "열 장의 시작",
      "iconUrl": "https://example.com/medals/collection-10.png",
      "displayOrder": 1
    }
  ]
}
```

## 7. PWA 홈 화면 추가 (CMN-09)

CMN-09는 REST API를 추가하지 않는다. 클라이언트 배포물에 다음을 추가한다.

- `/manifest.webmanifest`
- service worker 등록 및 offline fallback
- 앱 아이콘(192×192, 512×512, maskable)
- `display: standalone`, `start_url`, `theme_color`, `background_color`
- iOS용 `apple-touch-icon`과 필요 meta tag

인증된 API 응답을 service worker에 영구 cache하지 않으며, 로그아웃 시 사용자별 임시 cache를 삭제한다.

## 8. 클라이언트 화면별 API 매핑

| 화면 | 필요 API |
| --- | --- |
| 알림 센터 | `GET /notifications`, `GET /notifications/unread-count`, `PUT /notifications/{notificationId}/read`, `PUT /notifications/read-all` |
| 알림 설정 | `GET/PATCH /me/notification-settings`, `POST/DELETE /me/push-devices` |
| 시세 차트 | `GET /albums/{albumId}/market-prices` |
| 시세 알림 관리 | `GET /me/price-alerts`, `POST /albums/{albumId}/price-alerts`, `PATCH/DELETE /price-alerts/{priceAlertId}` |
| 급등·급락 탐색 | `GET /market/movers` |
| 관람 타임라인 | `GET /concert-records` |
| 관람 기록 등록/상세 | `POST/GET/PATCH/DELETE /concert-records`, 후기·셋리스트 전용 API |
| 수집 랭킹 | `GET /rankings/collections` |
| 메달 | `GET /medals`, `GET /me/medals`, `PUT /me/medals/showcase` |
| 사용자 공개 프로필 | `GET /users/{userId}/profile` |

## 9. 구현 순서·선행 조건

1. 시세 스냅샷 스케줄러와 저장 모델
2. 인앱 알림 저장 모델, 사용자 알림 설정, push 디바이스 등록
3. `NTF-01`, `NTF-02`, 알림 목록·읽음 처리
4. 시세 차트, 시세 알림, 급등·급락 목록
5. 랭킹 집계와 메달 판정·전시
6. 공연 관람 기록·후기·셋리스트
7. PWA manifest, service worker, 아이콘·설치 UX

## 10. 구현 전 확정할 정책

API 설계에 영향을 줄 수 있어 구현 전에 제품·데이터 정책을 확정한다.

- 예약판매 시작일·상태 데이터의 제공처와 갱신 주기
- 알라딘 중고 최저가를 대표 시세로 볼지, 다른 마켓 소스를 합산할지
- 시세 스냅샷 보관 기간과 `ALL` 구간의 down-sampling 여부
- 랭킹 공개 거부·프로필 비공개 옵션의 P2 포함 여부
- 공연 기록의 공개 범위(본 명세는 본인만 조회)와 외부 공연 데이터 연동 시점
- 공연 기록과 보유 음반의 연결 기능 포함 여부

## 11. 검증 기준

- 인증: 모든 P2 API의 미인증 `401`, 다른 사용자 자원 접근 `403`
- 멱등성: 알림 읽음, 전체 읽음, push 디바이스 해제, 후기 삭제, 스냅샷 저장·알림 생성 재시도
- 경계값: 빈 시세 이력, 스냅샷 1건, 랭킹 동점, 메달 3개 전시, 셋리스트 100개
- 스케줄러: 한국 시간 날짜 경계, 재시도, 외부 API 일시 실패, 부분 성공
- 개인정보: push token을 API 응답·로그에 노출하지 않고, 공개 프로필에 구매·OAuth 정보를 포함하지 않음
- 성능: 랭킹·급등락 목록은 요청 시 전체 집계하지 않고 사전 집계 또는 적절한 DB index를 사용
