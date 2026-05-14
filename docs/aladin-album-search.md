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
