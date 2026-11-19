# 내 포트폴리오

## 구현 범위

`GET /api/v1/portfolio/report`는 인증된 사용자의 보유 컬렉션 총 가치, 전월 대비 가치 변화, 월별 가치 추이, 장르별 개수·비율을 반환한다. 화면 UI는 클라이언트에서 구현한다.

- 집계 대상은 `CollectionStatus.OWNED`이며 `WISHLIST`는 제외한다.
- 컬렉션 항목 1건을 음반 1개로 센다. 동일 음반을 여러 건 등록하면 각각 보유 수·총액에 반영한다.
- 각 날짜의 실제 보유 구성으로 총액을 기록한다. 음반 추가·삭제와 상태 변경도 가치 변화에 포함하므로 투자 수익률로 표시하지 않는다.
- 장르별 분포는 현재 보유 개수 기준이다. 신규 등록은 알라딘 category ID를 우선하고 카테고리 경로를 보조로 사용한다. 기존 항목은 저장된 경로로 분류하며, 분류할 수 없으면 `ETC`다.
- 시세 알림, 급등·급락 탐색, 개별 음반 시세 차트 REST API, 공연, PWA는 이번 범위에 포함하지 않는다. 기존 P2 22개 API는 계속 `501 P2_NOT_IMPLEMENTED`를 반환한다.

## 가격 평가 정책

1. 해당 날짜까지 저장된 최신 유효 알라딘 `subInfo.usedList.userUsed.minPrice`를 사용한다. 실제 중고 시세는 구매가보다 낮을 수 있다.
2. 매물이 없으면 원시 시세를 `null`, 매물 수를 `0`으로 저장한다. 기존 유효 시세는 계속 평가에 사용한다.
3. 유효 시세가 한 번도 없으면 기존 `currentEstimatedPrice`를 사용한다. 기존 추정가는 구매가와 상품 판매가(없으면 정가) 중 큰 값이다.
4. `fallbackCount`는 기존 추정가를 사용한 컬렉션 항목 수다. 가격의 합계는 원 단위 정수 `long`으로 처리한다.
5. 외부 조회 실패·잘못된 ID·잘못된 가격은 정상적인 매물 없음과 구분한다. 실패한 음반에는 당일 스냅샷을 저장하지 않으며 같은 날 재실행 시 재조회한다.

컬렉션 목록·상세의 `currentEstimatedPrice`와 요약 `totalValue`도 동일한 평가 정책을 사용한다. 목록·상세의 `priceChangeAmount`와 `priceChangeRate`는 기존 **구매가 대비** 의미를 유지한다. 포트폴리오의 `changeAmount`와 `changeRate`는 **전월 대비 총 가치 변화**다.

`GET /collections/summary`의 `totalValue`는 `OWNED`만 합산한다. 기존 `counts.total`, `lp`, `cd`, `etc`는 위시리스트를 포함하는 기존 계약을 유지하고, 순수 보유 수는 포트폴리오의 `ownedCount`로 조회한다.

## API 계약

- JWT Bearer 인증이 필요하다. 사용자 ID를 요청받지 않고 JWT subject로 본인만 조회한다.
- `months`: 현재 월을 포함한 조회 개월 수. 기본 `6`, 허용 범위 `1~24`; 범위를 벗어나면 `400`이다.
- `changeAmount`: 현재 총액 - 전월 마지막 저장 총액. 비교 기록이 없으면 `null`이다.
- `changeRate`: `changeAmount / 전월 총액 * 100`. 비교 기록이 없거나 전월 총액이 `0`이면 `null`이다.
- `comparisonDate`: 전월 비교 기록의 실제 기준일. 월말 기록이 없는 경우를 클라이언트에서 구분할 수 있다.
- `asOf`: 현재 총액 계산 시각(UTC). 실시간 외부 시세 조회 시각을 의미하지 않는다.
- `valueHistory`: 과거 월은 그 월의 마지막 일별 저장값, 현재 월은 현재 보유 구성의 최신 평가 총액이다. 과거 데이터가 없는 월을 `0`으로 채우지 않는다. 빈 신규 포트폴리오는 `[]`다.
- `genreDistribution`: 보유 수가 있는 장르만 내부 enum 순서로 반환한다. `percentage`는 소수점 둘째 자리 반올림이므로 전체 합계가 반올림 오차로 100과 조금 다를 수 있다.

요청:

```http
GET /api/v1/portfolio/report?months=6
Authorization: Bearer <access-token>
```

응답 예시:

```json
{
  "success": true,
  "message": "Portfolio report retrieved",
  "data": {
    "totalValue": 70000,
    "ownedCount": 2,
    "fallbackCount": 1,
    "changeAmount": -10000,
    "changeRate": -12.5,
    "comparisonDate": "2026-09-30",
    "asOf": "2026-10-12T00:00:00Z",
    "valueHistory": [
      {"month": "2026-09", "snapshotDate": "2026-09-30", "totalValue": 80000, "ownedCount": 2, "fallbackCount": 0},
      {"month": "2026-10", "snapshotDate": "2026-10-12", "totalValue": 70000, "ownedCount": 2, "fallbackCount": 1}
    ],
    "genreDistribution": [
      {"genre": "INDIE_ROCK", "count": 1, "percentage": 50.0},
      {"genre": "JAZZ", "count": 1, "percentage": 50.0}
    ]
  },
  "timestamp": "2026-10-12T00:00:00Z"
}
```

## 저장·운영 방식

- `market_price_snapshots`: 음반별 기준일, 대표가, 매물 수, 수집 시각. `aladin_item_id + snapshot_date` unique 제약으로 중복 저장 방지.
- `portfolio_snapshots`: 사용자별 기준일, 총액, 보유 수, 추정가 사용 수, 기록 시각. `user_id + snapshot_date` unique 제약으로 당일 한 건만 유지.
- 컬렉션 등록·수정·삭제와 당일 총액 갱신은 동일 트랜잭션에서 실행한다. 사용자 행을 잠가 동시 변경을 직렬화한다. 삭제한 컬렉션을 참조하지 않으므로 과거 총액은 보존된다.
- 읽기 API는 외부 시세 API를 호출하거나 이력을 쓰지 않는다. 수집 시작 이전의 보유 내역과 가격을 역산하지 않는다.
- 기존 `ALADIN_TTB_KEY`와 중고 상품 상세 클라이언트를 재사용한다. 새 외부 서비스 키는 필요하지 않다.
- 정기 작업은 한국 시간 매일 23:30에 실행한다. 모든 사용자의 `OWNED` 음반 ID를 중복 제거한 뒤 수집하고, 보유 사용자와 이력이 있는 사용자(전량 삭제 후 0원 기록 포함)의 총액을 갱신한다.
- 이미 당일 성공한 음반은 재조회하지 않는다. 실패 음반·사용자는 다른 항목을 중단시키지 않으며 다음 실행 시 다시 시도한다. 누락된 과거 날짜를 오늘 데이터로 채우지 않는다.
- 여러 인스턴스가 동시에 실행해도 저장 중복은 방지한다. 외부 호출까지 중복되지 않게 하려면 운영에서 스케줄러를 한 인스턴스에만 활성화한다.
- 최초 정기 수집 전에는 기존 추정가를 사용한다. 장기 미실행·매물 없음에서는 과거 유효 시세가 유지될 수 있으므로 실시간 거래 가격으로 표시하지 않는다.
- 운영 스키마는 기존 Hibernate `ddl-auto: update`, 테스트는 H2 MySQL 호환 모드 `create-drop`을 따른다.

환경 변수(`.env.example`에 예시 포함):

```dotenv
PORTFOLIO_SCHEDULING_ENABLED=true
PORTFOLIO_SNAPSHOT_CRON="0 30 23 * * *"
```

테스트에서는 스케줄러를 비활성화하고 시계·외부 응답을 고정해 검증한다.

```bash
./gradlew test
```

## 실제 알라딘 상품으로 만드는 테스트 데이터

[portfolio-demo-seed.sql](portfolio-demo-seed.sql)은 MySQL 8.4용 데이터 입력 스크립트다. 2026-10-13 01:04 KST 운영 알라딘 검색·중고 목록에서 확인한 상품 ID·제목·아티스트·카테고리·이미지·가격을 사용한다. 구매 날짜·구매가와 과거 보유/가치 기록은 화면과 API를 검증하기 위한 모의 데이터다.

| 상태 | 실제 상품 | 장르 | 저장 시세가 없을 때 평가 금액 |
| --- | --- | --- | --- |
| OWNED | [검정치마 THIRSTY](https://www.aladin.co.kr/shop/wproduct.aspx?ItemId=180019951) | INDIE_ROCK | 15,000원 |
| OWNED | [검정치마 TEEN TROUBLES](https://www.aladin.co.kr/shop/wproduct.aspx?ItemId=301181906) | INDIE_ROCK | 22,300원 |
| OWNED | [베토벤 바이올린·첼로 소나타 LP](https://www.aladin.co.kr/shop/wproduct.aspx?ItemId=404219263) | CLASSIC | 15,000원 |
| OWNED | [월튼 벨사자르의 향연 LP](https://www.aladin.co.kr/shop/wproduct.aspx?ItemId=404219216) | CLASSIC | 40,100원 |
| WISHLIST | [검정치마 201](https://www.aladin.co.kr/shop/wproduct.aspx?ItemId=315171728) | INDIE_ROCK | 총액·보유 수·장르 분포에서 제외 |

실행 방법:

1. Swagger의 `GET /api/v1/me`에서 `data.userId`를 확인한다. SQL의 `SET @target_user_id = NULL;`을 해당 숫자로 변경한다. 예: `SET @target_user_id = 1;`.
2. 수정한 SQL 내용을 서버의 `/tmp/portfolio-demo-seed.sql` 파일로 저장한다. 해당 파일을 MySQL 컨테이너로 복사한 뒤 아래 명령으로 실행한다. 아래 `discpedia`는 기본 DB 이름이며 별도로 설정했다면 실제 DB 이름을 사용한다. 비밀번호는 MySQL root 비밀번호를 프롬프트에 입력한다.

   ```bash
   docker cp /tmp/portfolio-demo-seed.sql discpedia-mysql:/tmp/portfolio-demo-seed.sql
   docker exec -it discpedia-mysql mysql --default-character-set=utf8mb4 -u root -p discpedia -e "source /tmp/portfolio-demo-seed.sql"
   ```

3. `seed_result=INSERTED`가 나오면 삽입 완료다. `SKIPPED`라면 사용자 ID가 미지정/존재하지 않거나 컬렉션 또는 포트폴리오 이력이 이미 있는 계정이다. 재실행도 중복 없이 건너뛴다. 위 배치 실행 방식은 SQL 오류 시 종료하고 미완료 트랜잭션을 롤백한다. `--force` 옵션은 사용하지 않는다.
4. `GET /api/v1/portfolio/report?months=6`, `GET /api/v1/collections`, `GET /api/v1/collections/summary`를 같은 계정으로 호출한다.

저장 시세가 전혀 없는 경우의 기대값:

| 필드 | 기대값 |
| --- | --- |
| `totalValue` | `92400` |
| `ownedCount` / `fallbackCount` | `4` / `4` |
| `changeAmount` / `changeRate` | `40100` / `76.67` |
| `comparisonDate` | 전월 마지막 날짜 |
| `genreDistribution` | INDIE_ROCK 2개·50%, CLASSIC 2개·50% |
| `valueHistory` | 현재 월 기준 3개월 전 15,000원 → 2개월 전 37,300원 → 전월 52,300원 → 현재 92,400원 |
| 컬렉션 요약 `counts` | total=5, lp=2, cd=3, wishlist=1, etc=0 |

전월에는 중간 기록과 마지막 기록을 모두 넣어 월별 마지막 값 선택을 확인한다. 실행 시점의 한국 날짜로 월을 계산하므로 다음 달에도 사용할 수 있다. 개별 상품의 유효 저장 시세가 이미 있으면 현재 총액·fallback 수·전월 변화는 달라진다. SQL 마지막의 `expected_*` 출력이 실행 시점의 검산 기준이다. 공용 `market_price_snapshots`에는 쓰지 않는다.

이 스크립트는 조회 결과와 집계 계산을 검증하기 위한 것으로, 컬렉션 변경 트랜잭션이나 정기 시세 수집 실행을 검증하지는 않는다. 2026-10-13 분리된 로컬 MySQL 9.3에서 실제 삽입, 중복 재실행, 미지정/없는 사용자, 기존 컬렉션·이력 보존, 최신 유효 시세 우선·미래 시세 제외, 총액·장르·월별 마지막 기록과 위 `-e "source ..."` 배치 실행의 정상 입력·중간 오류 롤백을 검증했다. 운영 MySQL 8.4에는 agent가 실행하지 않았다.

## 더미 데이터 입력 후 운영 조회 결과 (2026-10-13)

사용자가 운영 DB에 스크립트를 실행한 뒤 12:25 KST에 사용자 1로 조회했다. 포트폴리오·컬렉션·요약·내 프로필 API가 모두 200을 반환했고 입력한 더미 데이터의 기대값과 일치했다.

- 보유 평가 금액: 40,100 + 15,000 + 22,300 + 15,000 = **92,400원**. 컬렉션 요약·포트폴리오 총액과 일치했다. 위시리스트 17,800원은 제외됐다.
- 보유 4개·위시리스트 1개. 프로필 통계와 컬렉션 목록도 일치했다. `fallbackCount=4`로 현재 4개 모두 기존 추정가를 사용한다.
- 월별 마지막 값: 2026-07-31 15,000원 → 08-31 37,300원 → 09-30 52,300원 → 10-13 92,400원. 9월 중간 기록 37,300원 대신 마지막 기록 52,300원을 선택했고 기록이 없는 5·6월은 생성하지 않았다.
- 전월 비교 기준일 2026-09-30, 변화액 +40,100원, 변화율 +76.67%.
- `INDIE_ROCK` 2개·50%, `CLASSIC` 2개·50%. 장르 개수 합계 4개·비율 합계 100%로 확인했다.

포트폴리오 요청 ID `req-392feb`, 컬렉션 `req-fb36f6`, 요약 `req-8ea294`. 이 결과는 더미 보유·과거 기록을 이용한 조회/집계 검증이며 실제 과거 시세나 정기 수집 실행을 검증한 결과는 아니다.
