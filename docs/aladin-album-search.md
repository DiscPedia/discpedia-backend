# 보관 문서 · 알라딘 앨범 검색 API

> 현재 기본 카탈로그와 실행 설정은 [예스24 음반 카탈로그 연동](yes24-catalog.md)을 참고하세요. 아래 설정은 기존 알라딘 통합 테스트와 과거 운영 기록을 위한 자료입니다.

이 문서는 기존 알라딘 모드의 앨범 검색 방식과 운영 이력을 기록합니다.

## 환경 변수

```text
ALADIN_TTB_KEY=your-aladin-ttb-key
ALADIN_ALBUM_SEARCH_ENDPOINT=https://www.aladin.co.kr/ttb/api/ItemSearch.aspx
ALADIN_ALBUM_LOOKUP_ENDPOINT=https://www.aladin.co.kr/ttb/api/ItemLookUp.aspx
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

- 2026-10-13 운영 로그에서 검색·중고 목록의 응답 본문이 `<`로 시작하는 실제 HTML임을 확인했다. 알라딘 HTTP 검색 주소를 인증 키 없이 직접 호출하면 `301`과 HTML 페이지를 반환하고 HTTPS로 이동한다. HTTPS 응답은 JSON이다. 기존 HTTP 기본 주소와 이 리다이렉트 경로가 운영 오류의 원인으로 판단된다.
- 모든 기본 endpoint와 환경 변수 예시를 HTTPS로 변경했다. `AladinClientConfig`의 두 전용 RestClient는 기존 설정의 `http://www.aladin.co.kr/ttb/api/` 주소도 요청 전에 HTTPS로 전환한다. 포트·path·host가 다른 사용자 지정 endpoint는 유지한다. 인코딩된 검색어와 쿼리 파라미터는 그대로 보존한다.
- 이전의 text/html JSON 변환기는 제거했다. 실제 HTML 리다이렉트/오류 페이지를 음반 데이터로 변환하지 않는다. 변경은 음반 검색·상세·신보 수집과 중고 목록·상세·포트폴리오 시세 수집에 함께 적용된다.
- 운영 `.env`에 표준 알라딘 HTTP 주소가 남아 있어도 자동 전환하므로 즉시 수정할 필요는 없다. 새 설정에는 HTTPS 주소를 사용한다. API 키 오류나 다른 HTML 오류 페이지가 남으면 원본 응답·endpoint·키 설정을 별도로 확인한다.
- 이 수정은 소스 재빌드·이미지 재배포가 필요하다. 기존 컨테이너만 재시작하면 기존 코드가 그대로 실행된다.
- 회귀 테스트: `./gradlew test --tests com.discpedia.config.AladinClientConfigTests --tests 'com.discpedia.service.aladin.RestClientAladin*ClientTests'`. 기본 HTTPS 요청, 기존 HTTP 설정 전환, 한글 쿼리·중고 가격 보존, 사용자 지정 endpoint 유지 및 실제 HTML 본문의 실패를 검증한다.
- 재배포 후 2026-10-13 01:04 KST 운영에서 검색(`q=검정치마`, `limit=5`, `offset=0`)과 중고 목록(`page=0`, `size=5`)이 모두 200과 실제 음반 데이터를 반환함을 확인했다. 당시 검색 총 32건·중고 총 14,068건 중 각각 5건을 받았고 ID·제목·가수·가격과 중고 페이지 정보를 확인했다. 요청 ID는 `req-82a1b2`, `req-dafedc`이다.
