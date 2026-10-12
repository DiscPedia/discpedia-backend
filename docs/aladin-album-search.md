# Aladin 앨범 검색 API

DiscPedia는 알라딘 Open API의 음반 상품을 앨범 데이터 소스로 사용합니다.

## 환경 변수

```text
ALADIN_TTB_KEY=your-aladin-ttb-key
ALADIN_ALBUM_SEARCH_ENDPOINT=http://www.aladin.co.kr/ttb/api/ItemSearch.aspx
ALADIN_ALBUM_LOOKUP_ENDPOINT=http://www.aladin.co.kr/ttb/api/ItemLookUp.aspx
```

- `ALADIN_TTB_KEY`는 서버 환경 변수로만 관리합니다.
- 검색은 `ItemSearch.aspx`에 `SearchTarget=Music`, `QueryType=Keyword`, `Cover=Big`, `output=JS`, `Version=20131101`을 사용합니다.
- 상세 조회는 `ItemLookUp.aspx`에 `ItemIdType=ItemId`를 사용합니다.

## API

```http
GET /api/v1/aladin?q=team+baby&artist=검정치마&limit=5&offset=0
Authorization: Bearer {access_token}
```

Query parameter:

- `q`: 검색어, 필수
- `artist`: 가수명, 선택. 제공되면 `q`와 합쳐 알라딘 `Keyword` 검색어로 사용합니다.
- `limit`: 선택, 기본 `5`, 범위 `1..50`
- `offset`: 선택, 기본 `0`, 범위 `0..199`

응답은 알라딘 `itemId`와 상품 스냅샷 필드를 반환합니다. 검색 결과는 DB에 저장하지 않고, 리뷰 생성 시점의 상세 조회 결과만 리뷰 스냅샷으로 저장합니다.

## 운영 응답 형식

- 알라딘이 `output=JS` 응답에 `Content-Type: text/html`을 지정하면 기본 JSON 변환기는 DTO를 읽지 못해 `UnknownContentTypeException`이 발생한다. 운영 음반 검색·중고 목록에서 이 오류가 확인되었다.
- `AladinClientConfig`의 두 전용 RestClient에 `text/html` JSON 변환기를 추가했다. 음반 검색·상세·신보 수집과 중고 목록·상세·포트폴리오 시세 수집에 함께 적용된다. 일반 JSON 응답도 계속 지원한다.
- 본문이 실제 HTML 오류 페이지이면 JSON 파싱에 실패한다. 이때는 알라딘 원본 응답과 API 키·endpoint 설정을 확인해야 한다. `text/html` 헤더만으로 API 키 오류라고 단정할 수 없다.
- 이 수정은 소스 재빌드·이미지 재배포가 필요하다. 기존 컨테이너만 재시작하면 기존 코드가 그대로 실행된다.
- 회귀 테스트: `./gradlew test --tests com.discpedia.config.AladinClientConfigTests`. JSON/text-html 응답에서 한글과 중고 가격 필드 보존, 실제 HTML 페이지의 파싱 실패를 검증한다.
