# Spotify 앨범 검색 API

Discpedia는 Spotify Web API의 Search API를 사용해 앨범을 검색합니다.

## 환경 변수

```text
SPOTIFY_CLIENT_ID=your-spotify-client-id
SPOTIFY_CLIENT_SECRET=your-spotify-client-secret
SPOTIFY_DEFAULT_MARKET=KR
```

- `SPOTIFY_CLIENT_ID`, `SPOTIFY_CLIENT_SECRET`는 Spotify Developer Dashboard에서 발급받은 값을 사용합니다.
- `SPOTIFY_DEFAULT_MARKET`은 검색 결과를 필터링할 기본 ISO 3166-1 alpha-2 국가 코드입니다. 기본값은 `KR`입니다.
- 실제 secret 값은 커밋하지 않고 로컬 환경 변수로만 설정합니다.

## API

```http
GET /api/v1/albums?q=iu&limit=5&offset=0
Authorization: Bearer {access_token}
```

Query parameter:

- `q`: 검색어, 필수
- `market`: 선택, 예: `KR`, `US`
- `limit`: 선택, 기본 `5`, 범위 `1..10`
- `offset`: 선택, 기본 `0`, 범위 `0..1000`

응답은 paging metadata와 Spotify album item 목록을 반환합니다. 검색 결과는 DB에 저장하지 않습니다.
