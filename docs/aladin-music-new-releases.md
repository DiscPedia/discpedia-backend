# 보관 문서 · 알라딘 음반 신보 조회 API

> 현재 기본 카탈로그와 실행 설정은 [예스24 음반 카탈로그 연동](yes24-catalog.md)을 참고하세요. 아래 설정은 기존 알라딘 통합 테스트와 과거 운영 기록을 위한 자료입니다.

이 문서는 기존 알라딘 모드의 음반 신보 수집 방식을 기록합니다.

공식 참고 문서:

- 알라딘 Open API 공식 문서: https://docs.google.com/document/d/1mX-WxuoGs8Hy-QalhHcvuV17n50uGI2Sg_GHofgiePE/edit?tab=t.0
- 알라딘 Open API 안내: https://blog.aladin.co.kr/openapi/popup/6695306
- 알라딘 전체 카테고리 분류정보: https://docs.google.com/spreadsheets/d/1yF4Vi4e46qXzYAAr3JUrVyF5qsuw9NJH4lOtIV1K8pA/edit?usp=sharing

## 목적

음반 신보 목록은 알라딘 **상품 리스트 API(ItemList API)** 로 가져온다.
음반 신보 상세는 목록 응답의 `itemId`를 사용해 **상품 조회 API(ItemLookUp API)** 로 가져온다.

필수 조합:

- `QueryType=ItemNewAll`: 전체 신보
- `SearchTarget=Music`: 음반/음악 상품 대상

주목할 만한 신보만 필요하면 `QueryType=ItemNewSpecial`을 사용한다.

## Endpoint

```http
GET https://www.aladin.co.kr/ttb/api/ItemList.aspx
```

상세 조회:

```http
GET https://www.aladin.co.kr/ttb/api/ItemLookUp.aspx
```

브라우저에서 직접 호출하지 말고 서버에서 HTTPS endpoint를 호출한다. `ttbkey`는 서버에서만 관리한다. HTTP 주소는 HTTPS로의 301 리다이렉트 HTML을 반환할 수 있어 JSON 변환에 실패할 수 있다.

## 필수 파라미터

| 파라미터 | 값 | 설명 |
| --- | --- | --- |
| `ttbkey` | 알라딘 TTB key | API 인증 키. 서버 환경 변수로 관리한다. |
| `QueryType` | `ItemNewAll` | 전체 신보 조회. |
| `SearchTarget` | `Music` | 음반/음악 상품으로 제한. |
| `output` | `JS` | JSON 형태 응답. |
| `Version` | `20131101` | API version. |

## 선택 파라미터

| 파라미터 | 예시 | 설명 |
| --- | --- | --- |
| `MaxResults` | `20` | 페이지당 결과 수. |
| `start` | `1` | 페이지 번호. |
| `CategoryId` | category CID | 특정 음반 카테고리로 제한. 공식 카테고리 시트에서 CID를 확인한다. |
| `Cover` | `Big` | 표지 이미지 크기. 응답 타입/version에서 지원되는 경우 사용한다. |

## 요청 예시

```http
GET https://www.aladin.co.kr/ttb/api/ItemList.aspx?ttbkey=YOUR_TTB_KEY&QueryType=ItemNewAll&MaxResults=20&start=1&SearchTarget=Music&output=JS&Version=20131101
```

상세 조회 예시:

```http
GET https://www.aladin.co.kr/ttb/api/ItemLookUp.aspx?ttbkey=YOUR_TTB_KEY&ItemId=111222333&ItemIdType=ItemId&output=JS&Version=20131101
```

## JavaScript Example

```js
const params = new URLSearchParams({
  ttbkey: process.env.ALADIN_TTB_KEY,
  QueryType: "ItemNewAll",
  MaxResults: "20",
  start: "1",
  SearchTarget: "Music",
  output: "JS",
  Version: "20131101",
});

const response = await fetch(
  `https://www.aladin.co.kr/ttb/api/ItemList.aspx?${params}`,
);

if (!response.ok) {
  throw new Error(`Aladin API request failed: ${response.status}`);
}

const data = await response.json();

const albums = (data.item ?? []).map((item) => ({
  title: item.title,
  artist: item.author,
  publisher: item.publisher,
  pubDate: item.pubDate,
  priceSales: item.priceSales,
  cover: item.cover,
  link: item.link,
  isbn13: item.isbn13,
}));
```

## Kotlin/Spring Example

Spring Boot에서 `WebClient`나 `RestClient`로 호출할 URI를 만들 때는 아래처럼 구성한다.

```kotlin
val uri = UriComponentsBuilder
    .fromHttpUrl("https://www.aladin.co.kr/ttb/api/ItemList.aspx")
    .queryParam("ttbkey", aladinTtbKey)
    .queryParam("QueryType", "ItemNewAll")
    .queryParam("MaxResults", 20)
    .queryParam("start", 1)
    .queryParam("SearchTarget", "Music")
    .queryParam("output", "JS")
    .queryParam("Version", "20131101")
    .build()
    .toUri()
```

## 저장하면 좋은 응답 필드

응답 필드는 상품과 옵션에 따라 달라질 수 있다. 음반 신보 기능에서는 아래 필드를 우선 검토한다.

| 필드 | 용도 |
| --- | --- |
| `title` | 앨범 제목. |
| `author` | 아티스트명. 알라딘 API는 도서 중심 필드명을 쓰므로 음반에서는 아티스트로 해석한다. |
| `publisher` | 기획사/유통사/레이블. |
| `pubDate` | 발매일. |
| `priceSales` | 판매가. |
| `cover` | 커버 이미지 URL. |
| `link` | 알라딘 상품 페이지 URL. |
| `isbn13` | 존재하는 경우 안정적인 상품 식별자. |
| `itemId` | 존재하는 경우 알라딘 내부 상품 ID. |

## 카테고리 필터링

특정 음반 섹션만 필요하면 `CategoryId`를 추가한다.

예시:

```http
GET https://www.aladin.co.kr/ttb/api/ItemList.aspx?ttbkey=YOUR_TTB_KEY&QueryType=ItemNewAll&SearchTarget=Music&CategoryId=CATEGORY_ID&output=JS&Version=20131101
```

CID는 공식 카테고리 시트에서 확인한다.

https://docs.google.com/spreadsheets/d/1yF4Vi4e46qXzYAAr3JUrVyF5qsuw9NJH4lOtIV1K8pA/edit?usp=sharing

## 구현 체크리스트

- `ALADIN_TTB_KEY` 같은 서버 환경 변수로 TTB key를 관리한다.
- 매일 음반 신보 수집 cron은 `ALADIN_MUSIC_NEW_RELEASES_CRON`으로 조정한다. 기본값은 `0 0 3 * * *`이며 `Asia/Seoul` 기준이다.
- 음반 신보 상세 조회 endpoint는 `ALADIN_MUSIC_NEW_RELEASES_LOOKUP_ENDPOINT`로 조정한다.
- 수동 수집은 인증 후 `POST /admin/aladin/music-new-releases/import`로 실행한다.
- API 호출에는 timeout을 둔다.
- 실패 시 무한 재시도하지 말고 제한된 retry/backoff 정책을 둔다.
- 알라딘 API는 일일 호출 제한이 있으므로 가능하면 응답을 캐싱한다.
- 모든 필드는 nullable로 취급한다. 음반 상품이라고 해서 항상 모든 필드가 채워진다고 가정하지 않는다.
- 내부 중복 제거 키는 `isbn13`을 우선 사용하고, 없으면 `itemId`를 사용한다.
- HTTPS 기반 애플리케이션에서는 백엔드에서 호출한 뒤 프론트엔드에 필요한 데이터만 내려준다.
- 외부 API 응답 DTO와 서비스 내부 도메인 모델을 분리한다.
- `author`는 API 필드명 그대로 받되, 화면/도메인에서는 `artist`로 매핑하는 것을 권장한다.
