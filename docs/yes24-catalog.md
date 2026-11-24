# 예스24 음반 카탈로그 연동

DiscPedia는 예스24 Open API로 음반 검색, 상세 조회, 신보 목록을 제공한다. 리뷰와 컬렉션 등록 시에도 이 카탈로그의 상품 정보를 사용한다.

## 실행 설정

로컬 `bootRun`과 Docker Compose는 프로젝트 루트의 Git 제외 파일 `.env`에서 키를 읽는다. 운영에서는 서버의 `.env`를 사용한다. 발급받은 `YES24_API_KEY`를 해당 환경의 `.env`에 넣는다.

```dotenv
CATALOG_PROVIDER=yes24
YES24_API_KEY=your-yes24-api-key
YES24_TIMEOUT=5s
```

`yes24`가 기본 공급처다. 서버는 `https://apis.yes24.com/v1`에만 `X-Api-Key` 헤더를 보낸다. 키는 서버에 보관한다. [키 발급 안내](https://developers.yes24.com/docs/apikey) · [이용약관](https://developers.yes24.com/support/terms)

## 예스24와 DiscPedia의 경로

| DiscPedia 경로 | 예스24 Open API | 동작 |
| --- | --- | --- |
| `GET /api/v1/catalog` | `GET /v1/goods/itemList` | `category=MUSIC`으로 검색한다. `q`에 선택한 `artist`를 합치며 `limit`, `offset`을 공급처 페이지로 변환한다. |
| `GET /api/v1/catalog/{albumId}` | `GET /v1/goods/itemDetail` | `searchType=ItemId`, `detail=Y`로 조회하고 DiscPedia 리뷰 요약을 결합한다. |
| `GET /api/v1/catalog/new-releases` | `GET /v1/category/newproduct` | 음반 카테고리 `003`을 등록일순으로 조회한다. 매체·장르 필터는 최근 최대 200건을 대상으로 적용하고 5분간 메모리에 보관한다. |
| `GET /api/v1/catalog/used` | `GET /v1/category/bestseller` | 중고 음반(`018001003`) 베스트셀러 상위 최대 200건에서 판매 중인 매물을 제공한다. |

기존 `/api/v1/aladin` 경로는 같은 응답을 제공하는 호환 경로다. 기존 `aladinItemId` JSON 필드 및 DB 열의 이름을 유지한다. 예스24 상품에 부여한 DiscPedia 음반 ID는 검색 결과에서 받아 상세, 리뷰, 컬렉션에 그대로 사용한다. 기존 알라딘 음반은 저장된 상품 스냅샷을 조회한다. [클라이언트 API 명세](discpedia-client-api-spec.md)

출시 시 기존 DB와 음반 ID를 그대로 사용한다. 기존 알라딘 리뷰·컬렉션·위시리스트는 기존 음반 ID에 남으며, 예스24 상품 상세는 예스24에 할당된 음반 ID의 기록을 사용한다. [출시 DB 유지 결정](discpedia-client-api-implementation-plan.md#출시-db-유지-결정)

`goodsType`은 LP/CD 구분에, `goodsSortNm`은 DiscPedia 장르 분류에 사용한다. `publishDate`는 발매일이며 응답에서 `YYYY-MM-DD`로 정규화한다. `itemStatus`는 음반 상세의 `stockStatus`로 반환한다. 상품 링크는 예스24 원본 상세 링크를 제공한다. [예스24 검색](https://developers.yes24.com/api-doc/goods-item-list) · [상품 상세](https://developers.yes24.com/api-doc/goods-item-detail) · [신상품 조회](https://developers.yes24.com/api-doc/category-newproduct)

## 예약판매와 중고 API 실호출 결과

- 예약음반 카테고리 `003001018`과 개별 상품 상세에서 `itemStatus=예약판매`를 확인했다. 검증한 응답에서는 예약판매 시작 날짜나 시각을 찾지 못했다. 예약판매 알림은 관심 아티스트 또는 위시리스트 음반의 상태를 감지한 날 한국시간 오전 9시에 알림함에 발행한다. [인앱 알림 정책](discpedia-p2-api-spec.md#31-알림-생성-기준)
- 중고 매물 ID를 이미 알고 있으면 상세에서 `salePrice`를 조회할 수 있다. 중고 음반 카테고리 `018001003`의 [종합 베스트셀러 API](https://developers.yes24.com/api-doc/category-bestseller)에서도 일부 매물 가격을 조회했다. 조회한 목록은 판매 순위 기준이며, 같은 카테고리의 신상품·실시간 베스트셀러 요청에서는 결과가 없었다.
- 검정치마 *TEAM BABY* 동일 LP 판본의 신품 및 중고 상품에 같은 바코드가 있었지만, 제목·바코드 검색과 바코드 상세 조회에서는 신품만 반환됐다. 확인한 API로는 음반별 판매 중 매물 전체, 최저가, 매물 수를 확보할 수 없었다. 매물 ID가 있는 경우 조회되는 가격은 등록 판매가이며 거래 체결가는 제공되지 않는다. [중고 매물 사례](https://www.yes24.com/product/goods/117228145) · [예스24 API 카탈로그](https://developers.yes24.com/docs/catalog)

포트폴리오는 저장 시세와 컬렉션 추정가를 사용한다. 음반별 시세 수집에는 다음 절의 일별 수집 설정을 사용한다. [포트폴리오 평가 정책](portfolio.md#가격-평가-정책)

## 일별 중고 가격 수집

예스24 상품 상세에 표시되는 중고 최저가와 매물 수를 등록된 DiscPedia 음반 ID별로 읽는다. `MARKET_PRICE_SCHEDULING_ENABLED=true`에서 수집 스케줄러를 켤 수 있으며, `MARKET_PRICE_CRON` 기본값은 한국시간 03:10이다. 자동 조회와 가격 이력 보관·표시가 허용되는 범위에서 활성화한다. 중고 상품 상세 링크는 요약과 음반 ID가 일치하는지 확인하는 데만 사용한다. 요약을 확인할 수 없는 날은 기록하지 않는다. 시연 또는 당일 재시도에는 `MARKET_PRICE_SCHEDULING_ENABLED=true MARKET_PRICE_RUN_ON_STARTUP=true ./gradlew bootRun`으로 같은 수집기를 앱 시작 시 실행할 수 있다. [구현 계획](discpedia-client-api-implementation-plan.md#중고-마켓-및-시세-구현-계획)

## 신보·예약판매 알림

예스24 모드에서는 매일 한국시간 03:00에 신상품(`003`), 예약음반(`003001018`)과 위시리스트의 예스24 상품을 조회한다. 대상은 DB에 저장하고 09:00에 알림함에 발행한다. `NOTIFICATIONS_SCHEDULING_ENABLED=false`로 수집·발행 작업을 중지할 수 있다. [알림 API와 처리 기준](discpedia-p2-api-spec.md#3-알림-api-ntf)
