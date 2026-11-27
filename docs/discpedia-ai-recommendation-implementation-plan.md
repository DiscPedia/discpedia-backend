# DiscPedia AI 음반 추천 구현 계획

모델 연동, 주간 추천·피드백, 대화형 추천과 로컬 검증을 완료했다. 실제 LLM 호출 검증은 운영 키와 모델 설정 후 진행한다. 대상은 홈의 추천 요약, 주간 AI 추천, AI에게 물어보기다.

- [홈 추천 요약](https://www.figma.com/design/rlRk6PTek7hKGaJ26I1Ei7/%EC%A1%B8%ED%94%84?node-id=594-271&m=dev)
- [주간 AI 추천](https://www.figma.com/design/rlRk6PTek7hKGaJ26I1Ei7/%EC%A1%B8%ED%94%84?node-id=594-345&m=dev)
- [AI에게 물어보기](https://www.figma.com/design/rlRk6PTek7hKGaJ26I1Ei7/%EC%A1%B8%ED%94%84?node-id=594-439&m=dev)

## 구현 범위

LLM이 추천 순서대로 앨범명, 아티스트, 추천 이유를 제안한다. 서버는 `CatalogClient`에서 실제 상품을 찾아 조건에 맞는 후보를 그 순서대로 반환한다. 자체 음반 마스터, 태그 테이블, 임베딩, RAG, 별도 랭킹 없이 시작한다. MySQL에는 사용자별 주간 추천 결과와 피드백을 저장한다. 채팅의 직전 조건은 클라이언트가 다음 요청에 전달한다.

## 후보 생성과 검증

1. `CollectionItemRepository`, `ReviewRepository`, `UserFavoriteArtistRepository`에서 최근 보유 음반·위시리스트·높은 별점·관심 아티스트를 읽는다. 분석 입력은 정해진 개수로 제한하고 실제로 사용한 건수를 서버에서 집계한다. 외부 모델에는 음반명, 아티스트, 별점 등 추천에 필요한 요약과 사용자 질문을 전달한다. 계정 식별정보, 컬렉션 메모, 리뷰 원문은 입력에서 제외한다.
2. 주간 추천은 모델에 `tasteSummary`, `tasteTags`, `candidates[]`를 요청한다. 채팅은 자연어를 해석한 `criteria`와 후보를 요청한다. 후보는 `title`, `artist`, `reason`을 포함한다. 서버가 응답 구조, 필드 길이, 매체 값, 예산 범위, 후보 수를 검사한다. 추천 이유는 사용자의 활동이나 요청에 근거해 작성하도록 한다.
3. 초기에는 요청당 후보를 최대 8개 받아 앨범명과 아티스트로 `CatalogClient.search`를 호출한다. 대소문자, 공백, 표기용 구두점 등을 정규화해 제목과 아티스트가 일치하는지 확인한다. 요청 매체에 맞는 판본을 고르고, 다른 음반이나 판본을 구분하기 어려운 결과는 건너뛴다. 확실히 매칭된 DiscPedia `albumId`로 중복을 제거한다.
4. 매체·예산·판매 조건은 카탈로그와 기존 시세 데이터로 확인한다. 예산 제한이 있으면 판매가가 확인된 결과에 적용한다. 중고 요청은 최근 관측에서 매물이 확인되고 가격이 있는 후보에 한해 적용하며, 관측일을 응답에 포함한다. 관측 허용 기간의 초기값은 7일로 제안한다. 분위기나 세부 장르는 모델의 후보 선정에 활용하고, 카탈로그에서 확인 가능한 장르·지역 조건은 검증에도 사용한다. 확인되지 않은 가격·재고·리프레스 정보를 추천 이유나 답변의 사실로 사용하지 않는다.
5. 검증된 후보를 모델이 제안한 순서대로 최대 5장 반환한다. 일부만 통과하면 통과한 카드만 보여준다. 정상 조회 후 조건에 맞는 상품이 없으면 빈 목록을 반환한다. 카탈로그 장애로 후보를 검증할 수 없으면 일시 오류로 처리해 정상적인 빈 결과와 구분한다.

기본 카탈로그는 예스24다. 새 API의 `albumId`는 기존 검색·상세·컬렉션에서 공유하는 DiscPedia 음반 ID를 사용한다. 예스24 모드의 중고 시세는 수집 설정이 켜져 있고 해당 상품의 관측값이 저장된 경우에만 제공할 수 있다. [예스24 카탈로그 연동](yes24-catalog.md) · [카탈로그 인터페이스](../src/main/java/com/discpedia/service/catalog/CatalogClient.java)

## 화면별 동작

### 홈과 주간 AI 추천

- 주간 추천 상세는 최대 5장, 홈은 같은 결과의 상위 3장을 사용한다. 중복 추천을 줄이기 위해 주간 목록에서 이미 보유한 음반을 제외한다. 취향 분석 결과와 추천 이유는 하나의 세트로 저장한다.
- 최초 조회에 저장 결과가 없으면 `NOT_GENERATED`를 반환한다. 클라이언트는 갱신 API를 호출해 처음 생성한다. 데이터가 적으면 관심 아티스트를 우선 사용하고, 선호 신호가 없으면 검증된 입문 후보를 보여주며 취향 태그는 비워 둔다.
- 한국시간 월요일에 전주 추천 기록이 있는 사용자를 페이지 단위로 갱신한다. `weekStart`는 한국시간 기준 추천 주차의 월요일이다. **취향 다시 분석**은 최신 활동으로 이번 주 세트를 다시 생성한다. 갱신 실패 시 직전 성공 세트를 보존하고, 조회 결과가 이전 주차이면 `stale=true`로 표시한다.
- **관심 없어요**를 누른 음반은 현재 조회에서 바로 숨기고 이후 주간 생성 후보에서도 제외한다. 숨김 처리로 목록이 짧아질 수 있으며 다음 갱신 때 새 후보를 채운다.

### AI에게 물어보기

- 첫 요청에 `text`를 보낸다. 후속 요청에는 서버가 직전 응답에서 반환한 `criteria`를 `previousCriteria`로 보낸다. 클라이언트가 보낸 값은 매번 재검증한다. **새 대화**는 화면 기록과 직전 조건을 초기화한다.
- 예를 들어 `5만 원 이하 국내 인디 LP` 뒤의 `CD로도 보여줘`는 매체만 바꾸고 기존 예산을 유지한다. `중고로 더 싸게`는 직전 예산이나 사용자가 지정한 비교 기준을 이어받는다. 비교 기준이 없으면 답변에서 확인 질문을 한다.
- 후속 질문 버튼은 같은 메시지 API에 보낸다. 채팅은 MVP에서 현재 화면의 대화만 이어가며, 재접속 후 복원과 대화 목록은 후속 범위다.

## API 계약

기존 `/api/v1` 하위에 추가하며 JWT subject로 사용자를 식별한다. 성공 응답은 `ApiResponse<T>`, 오류는 기존 전역 예외 처리 규칙을 따른다.

| 메서드와 경로 | 계약 |
| --- | --- |
| `GET /ai/recommendations/current` | `limit=3`은 홈, 기본값 `5`는 상세에서 사용한다. `status`(`NOT_GENERATED`, `READY`, `NO_MATCH`), `weekStart`, `generatedAt`, `stale`, `tasteSummary`, `tasteTags`, 분석 건수, 카드를 반환한다. 저장 결과가 없을 때는 주차와 생성 시각을 비워 둔다. |
| `POST /ai/recommendations/refresh` | 최초 생성 또는 이번 주 취향 재분석을 요청한다. MVP에서는 제한 시간 안에 동기 처리하고 저장된 결과를 `200`으로 반환한다. 다른 요청이 같은 주차를 먼저 갱신해 저장이 충돌하면 `409`, 공급자 장애나 타임아웃이면 `503`을 반환한다. 저장된 성공 결과는 조회로 확인한다. |
| `PUT /ai/recommendations/feedback/{albumId}` | `{ "action": "DISMISSED" }`를 저장한다. JWT 사용자의 추천 결과에 포함된 음반만 처리하고, 같은 사용자와 음반에 반복 호출하면 `200`을 반환한다. |
| `POST /ai/chat` | `{ "text": "CD로도 보여줘", "previousCriteria": { "mediaType": "LP", "maxPrice": 50000 } }`를 받을 수 있다. `reply`, 적용된 `criteria`, `items`, `suggestedReplies`를 반환한다. 첫 요청에는 `previousCriteria`가 없어도 된다. |

추천 카드는 `albumId`, `title`, `artistName`, `coverImageUrl`, `mediaType`, `salePrice`, `usedPrice`, `usedPriceObservedDate`, `reason`, `wishlisted`를 공통으로 사용한다. 확인되지 않은 가격은 `null`로 표현한다. `wishlisted`는 조회 시 기존 컬렉션 상태로 계산한다. 위시리스트 담기와 해제는 `POST /collections`와 `DELETE /albums/{albumId}/wishlist`를 재사용한다. 등록 요청에 필수인 `condition`, `purchasePrice`의 기존 클라이언트 처리 방식은 한 번에 담기 버튼을 연결하기 전에 확인한다. [컬렉션 API 명세](discpedia-client-api-spec.md#컬렉션-api)

## DB 변경

| 신규 테이블 | 주요 컬럼과 제약 |
| --- | --- |
| `ai_weekly_recommendation_sets` | `id`, `user_id` FK, `week_start`, `taste_summary`, `taste_tags`, 보유·리뷰·위시리스트 분석 건수, `generated_at`, `version`. `(user_id, week_start)` 유니크. 배치의 전주 대상 조회를 위해 `(week_start, user_id)` 인덱스 추가 |
| `ai_weekly_recommendation_items` | `id`, `set_id` FK, `album_id`, `position`, `reason`, 제목·아티스트·커버·매체·가격 등 표시용 데이터, 가격 확인 시각과 중고가 관측일. `(set_id, position)`과 `(set_id, album_id)` 각각 유니크 |
| `ai_recommendation_feedback` | `user_id` FK, `album_id`, `action`, `created_at`. `(user_id, album_id)`를 복합 기본 키로 사용 |

`album_id`는 외부 카탈로그 상품을 가리키므로 음반 마스터 FK 없이 저장한다. 취향 태그는 세트와 함께 읽는 짧은 목록으로 저장한다. 기존 컬렉션·리뷰·시세 테이블은 그대로 재사용하며 기존 데이터 백필은 필요하지 않다. 스키마 관리는 프로젝트의 Hibernate `ddl-auto` 방식을 따른다.

모델·카탈로그 호출은 DB 트랜잭션 밖에서 실행한다. 저장 직전에 짧은 트랜잭션으로 사용자별 쓰기를 직렬화하고 읽었던 생성 버전과 피드백을 재확인한다. 더 최근 결과가 있으면 느린 요청이 덮어쓰지 않도록 하며, 세트와 항목은 함께 교체한다. 배치 재실행 시 완성된 이번 주 결과를 건너뛴다. 저장 제약과 버전 검사는 여러 서버에서 호출하더라도 결과 중복을 방지하는 기준으로 삼는다.

## 구현 순서와 검증

| 단계 | 작업 | 완료 기준 |
| --- | --- | --- |
| 1. 모델 연동과 후보 검증 | `service/ai`에서 LLM 호출, 응답 검증, `CatalogClient` 매칭을 구현한다. 모델 공급자·이름·키·호출 제한 시간은 서버 설정으로 둔다. | 가짜 음반, 동명 타 아티스트, 다른 판본, 예산 초과, 시세 미확인, 중복 후보를 제외하고 통과한 순서를 유지한다. |
| 2. 주간 추천과 피드백 | `controller/v1`, `dto/v1`, 신규 JPA 엔티티와 저장소에 조회·갱신·피드백을 구현하고, 기존 `@Scheduled` 방식으로 주간 작업을 추가한다. | 홈과 상세의 추천 순서가 일치한다. 피드백 저장은 멱등이고, 실패한 재생성이나 중복 배치 실행이 기존 성공 결과를 훼손하지 않는다. |
| 3. 대화형 추천 | 기존 후보 검증을 재사용하고 `POST /ai/chat`에 직전 조건 병합을 연결한다. | 매체 변경 시 예산을 유지한다. 중고 요청은 조건을 만족하는 관측값을 사용하며, 새 대화 요청은 이전 조건 없이 처리한다. |
| 4. 계약 및 운영 검증 | MockMvc로 JWT 인증, 사용자별 피드백 권한, 정상·빈 결과·오류를 검증한다. H2 MySQL 호환 모드에서 매핑과 제약을, 기존 데이터가 있는 MySQL에서 신규 테이블 생성을 확인한다. | `./gradlew test`를 통과하고, 실제 설정이 필요한 카탈로그·LLM 연동을 확인한 뒤 API 명세, `.env.example`, 구현 진행 문서를 갱신한다. |

## 환경 변수와 실행

로컬은 `.env`, Docker Compose는 앱 컨테이너에 전달하는 환경 파일에 설정한다. 활성 카탈로그가 예스24인 경우 기존 `YES24_API_KEY`가 필요하다.

| 환경 변수 | 기본값과 용도 |
| --- | --- |
| `AI_MODEL` | 필수. JSON 모드를 지원하는 사용 가능한 Chat Completions 모델명 |
| `AI_MODEL_API_KEY` | 필수. 선택한 공급자의 서버용 API 키 |
| `AI_MODEL_BASE_URL` | `https://api.openai.com/v1`. 다른 공급자는 해당 Chat Completions 호환 HTTPS 기본 URL 사용 |
| `AI_MODEL_TIMEOUT` | `12s`. 연결·응답 타임아웃 |
| `AI_USED_PRICE_MAX_AGE_DAYS` | `7`. 최근 중고가 관측 허용 기간 |
| `AI_WEEKLY_SCHEDULING_ENABLED` | `false`. `true`로 설정하면 전주 이용자 대상 주간 배치 실행 |
| `AI_WEEKLY_CRON` | `0 0 6 * * MON`. 기본은 한국시간 월요일 06:00 |

모델 요청에 후보 8개와 최대 생성 토큰 2,000개를 적용한다. 주간 배치를 켜기 전에 공급자 사용량 한도를 설정한다. 실제 연동은 로그인한 테스트 사용자로 추천 갱신과 채팅 요청을 각각 한 번 호출해 확인한다. 위시리스트 버튼은 기존 클라이언트의 필수 입력값 규칙을 확인한 뒤 연결한다. 모델 요청 본문과 답변 원문은 서버 로그에 남기지 않는다. [Chat Completions API](https://developers.openai.com/api/reference/resources/chat/subresources/completions/methods/create)

## 검증 기록

- 1단계는 MockRestServiceServer로 JSON 모드와 오류 처리를, Mockito로 실제 상품 매칭·예산·시세 기준을 검증했다. 전체 `./gradlew test`가 통과했다.
- 2단계는 H2와 MockMvc로 사용자별 결과, 홈과 상세의 순서, 피드백의 멱등성·소유권, 갱신 실패 시 이전 결과 보존, 요청 검증을 확인했다. 전체 `./gradlew test`가 통과했다.
- 3단계는 MockMvc로 매체 변경 시 예산 유지, 검증 결과 반환, 비교 가격 확인 질문, JWT와 잘못된 요청 검증을 확인했다. 전체 `./gradlew test`가 통과했다.
- 4단계는 예스24 상품 검색 3건의 실제 제목과 분류를 확인해 매칭을 보강했다. 격리 MySQL 9.3에서 변경 전 스키마를 만든 뒤 새 JAR을 실행해 기존 사용자 행, 신규 테이블 3개와 제약조건을 확인했다. 동시 갱신 검증을 포함한 Gradle 테스트 228개와 bootJar가 통과했다. 런타임·정적 OpenAPI 및 명세 JSON을 확인했다. 실제 LLM 호출과 배포 대상 MySQL 8.4 검증은 남아 있다.
