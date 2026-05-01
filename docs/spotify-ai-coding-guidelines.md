# Spotify Web API: AI Coding 지침

AI agent가 Spotify Web API 연동 기능을 개발할 때 반드시 참고할 지침입니다.

공식 참고 문서:

- Spotify Building with AI: https://developer.spotify.com/documentation/web-api/tutorials/building-with-ai
- Spotify Web API OpenAPI schema: https://developer.spotify.com/reference/web-api/open-api-schema.yaml
- Authorization Code with PKCE: https://developer.spotify.com/documentation/web-api/tutorials/code-pkce-flow
- Authorization Code Flow: https://developer.spotify.com/documentation/web-api/tutorials/code-flow
- Client Credentials Flow: https://developer.spotify.com/documentation/web-api/tutorials/client-credentials-flow
- Redirect URI guide: https://developer.spotify.com/documentation/web-api/concepts/redirect_uri
- Scopes: https://developer.spotify.com/documentation/web-api/concepts/scopes
- Rate limits: https://developer.spotify.com/documentation/web-api/concepts/rate-limits
- Developer Terms: https://developer.spotify.com/terms

## 목적

Spotify API 연동 코드는 AI가 오래된 예제나 추측으로 endpoint, field, OAuth flow를 잘못 생성하기 쉽습니다. 구현 전에는 공식 OpenAPI schema와 관련 공식 문서를 기준으로 요구사항을 고정합니다.

핵심 원칙:

- endpoint path, query parameter, request/response schema는 OpenAPI schema를 기준으로 확인한다.
- endpoint나 응답 field 이름을 추측하지 않는다.
- 사용자별 데이터는 OAuth authorization flow를 사용한다.
- 공개 데이터만 필요한 기능에는 Client Credentials Flow를 검토한다.
- deprecated endpoint나 deprecated authorization flow를 사용하지 않는다.
- Spotify Developer Terms를 위반하는 캐싱, 표시, 데이터 사용 방식을 구현하지 않는다.

## AI Agent 기본 프롬프트

Spotify API 기능을 구현하기 전 AI agent에게 아래 내용을 함께 제공합니다.

```text
Spotify Web API를 사용하는 기능을 구현한다.

다음 규칙을 따른다.

- OpenAPI schema: endpoint path, parameter, request/response schema는 https://developer.spotify.com/reference/web-api/open-api-schema.yaml 을 기준으로 확인한다. endpoint나 field 이름을 추측하지 않는다.
- Authorization: 사용자별 데이터에는 Authorization Code with PKCE Flow를 우선 사용한다. 보안 백엔드에서 client secret을 안전하게 보관할 수 있으면 Authorization Code Flow도 사용할 수 있다. 공개 데이터만 필요한 경우에만 Client Credentials Flow를 사용한다. Implicit Grant Flow는 deprecated이므로 사용하지 않는다.
- Redirect URI: 운영 redirect URI는 HTTPS를 사용한다. 로컬 개발 예외는 http://127.0.0.1 만 사용한다. http://localhost 또는 wildcard redirect URI를 사용하지 않는다.
- Scopes: 기능에 필요한 최소 scope만 요청한다. 아직 쓰지 않는 broad scope를 미리 요청하지 않는다.
- Token management: token은 안전하게 저장한다. client secret은 client-side code에 노출하지 않는다. access token 만료를 고려해 refresh token 처리와 재시도 흐름을 구현한다.
- Rate limits: HTTP 429 응답을 받으면 Retry-After header를 존중하고 exponential backoff를 적용한다. 즉시 재시도하거나 tight loop로 재시도하지 않는다.
- Deprecated endpoints: deprecated endpoint를 사용하지 않는다. playlist item 조회/변경은 최신 playlist endpoint를 확인하고, library 기능은 최신 /me/library 계열 endpoint를 우선 검토한다.
- Error handling: OpenAPI schema에 문서화된 HTTP error code를 처리한다. Spotify가 반환한 error message를 읽고 사용자에게 의미 있는 실패 사유를 제공한다.
- Terms: Spotify Developer Terms를 준수한다. 즉시 사용에 필요한 범위를 넘어 Spotify content를 과도하게 캐싱하지 않고, Spotify attribution을 유지하며, Spotify API 데이터를 machine learning model 학습에 사용하지 않는다.
```

## 인증 Flow 선택 기준

| 상황 | 권장 flow | 비고 |
| --- | --- | --- |
| 로그인한 사용자의 profile, playlist, saved tracks, playback 등 사용자 데이터 접근 | Authorization Code with PKCE | public client와 frontend 중심 앱에 적합하다. |
| Spring Boot 백엔드에서 client secret을 안전하게 보관하고 사용자 권한이 필요한 기능 | Authorization Code Flow | secret은 환경 변수로 관리하고 client-side에 노출하지 않는다. |
| artist, album, track search처럼 사용자 권한이 필요 없는 공개 데이터 | Client Credentials Flow | refresh token이 없으며 사용자별 권한 API에는 사용할 수 없다. |
| 브라우저에서 token을 직접 받는 implicit 방식 | 사용 금지 | Spotify 공식 문서에서 deprecated로 안내한다. |

## 설정 및 비밀값 관리

새 Spotify 설정값이 필요하면 `application.yml`, `.env.example`, 관련 문서를 함께 갱신합니다.

권장 환경 변수:

```text
SPOTIFY_CLIENT_ID=your-spotify-client-id
SPOTIFY_CLIENT_SECRET=your-spotify-client-secret
SPOTIFY_REDIRECT_URI=http://127.0.0.1:8080/login/oauth2/code/spotify
```

주의사항:

- 실제 client secret, refresh token, access token을 커밋하지 않는다.
- `.env.example`에는 placeholder만 둔다.
- 운영 redirect URI는 HTTPS를 사용한다.
- Spotify Developer Dashboard에 등록된 redirect URI와 애플리케이션 설정이 정확히 일치해야 한다.
- 로컬 redirect URI는 `http://127.0.0.1` 기반으로 등록한다.

## Scope 설계

scope는 기능 단위로 최소화합니다.

예시:

| 기능 | 검토할 scope |
| --- | --- |
| 현재 사용자 프로필 조회 | `user-read-private`, `user-read-email` |
| 사용자 playlist 목록 조회 | `playlist-read-private` |
| playlist 생성 또는 수정 | `playlist-modify-private`, `playlist-modify-public` |
| 저장한 track 조회 | `user-library-read` |
| 저장한 track 변경 | `user-library-modify` |
| playback 상태 조회 | `user-read-playback-state`, `user-read-currently-playing` |
| playback 제어 | `user-modify-playback-state` |

scope 추가 전 확인할 것:

- 이 기능이 해당 scope 없이 동작할 수 있는가?
- read scope와 write scope가 분리되어 있는가?
- private/public playlist scope가 실제 요구사항과 맞는가?
- scope 누락으로 발생하는 `403 Forbidden`을 테스트 또는 명확한 에러 처리로 다루는가?

## API Client 구현 원칙

Spring Boot에서 Spotify API client를 구현할 때는 다음 패턴을 따릅니다.

- API 호출은 서버에서 수행한다.
- `RestClient` 또는 프로젝트에서 채택한 HTTP client를 사용한다.
- base URL은 `https://api.spotify.com/v1`로 둔다.
- token endpoint는 `https://accounts.spotify.com/api/token`을 사용한다.
- 요청 timeout을 둔다.
- 외부 API response DTO와 내부 도메인 모델을 분리한다.
- Spotify object id, URI, external URL을 혼동하지 않는다.
- nullable field를 방어적으로 처리한다.
- paging 응답은 `limit`, `offset`, `next`, `total`을 고려한다.
- market parameter가 결과에 영향을 줄 수 있으므로 기능 요구사항에 맞게 명시한다.

## Rate Limit 및 재시도

Spotify API가 `429 Too Many Requests`를 반환하면 `Retry-After` header를 우선합니다.

구현 기준:

- `Retry-After`가 있으면 해당 시간 이후 재시도한다.
- `Retry-After`가 없으면 제한된 exponential backoff를 적용한다.
- 재시도 횟수에는 상한을 둔다.
- 인증 실패(`401`), 권한 부족(`403`), 잘못된 요청(`400`)은 무작정 재시도하지 않는다.
- scheduler나 batch 작업에서는 API 호출량을 제한하고 필요하면 cache를 둔다.

## Error Handling

Spotify API 오류는 사용자와 개발자가 원인을 알 수 있게 처리합니다.

- `400 Bad Request`: parameter, market, id 형식 오류를 확인한다.
- `401 Unauthorized`: access token 만료 또는 invalid token 여부를 확인하고 refresh flow를 시도한다.
- `403 Forbidden`: scope 부족, premium-only 기능, 정책 제한을 확인한다.
- `404 Not Found`: resource id가 존재하지 않거나 market에서 제공되지 않을 수 있다.
- `429 Too Many Requests`: `Retry-After`를 반영한다.
- `5xx`: 제한된 retry/backoff 후 실패로 기록한다.

로그에는 token, authorization code, client secret을 남기지 않습니다.

## Deprecated 패턴 금지

아래 방식은 사용하지 않습니다.

- Implicit Grant Flow
- `http://localhost` redirect URI
- wildcard redirect URI
- client-side code에 client secret 포함
- 문서 확인 없이 AI가 생성한 endpoint 또는 field 이름 사용
- tight loop retry
- 과도한 Spotify content caching
- Spotify attribution 없이 content 표시
- Spotify API 데이터로 machine learning model 학습

## 리뷰 체크리스트

Spotify API 관련 AI-generated code를 merge하기 전 아래를 확인합니다.

- 인증 flow가 기능 요구사항과 맞는가?
- 사용자 데이터 API에 Client Credentials Flow를 사용하지 않았는가?
- Implicit Grant Flow를 사용하지 않았는가?
- redirect URI가 운영 HTTPS 또는 로컬 `http://127.0.0.1` 규칙을 따르는가?
- scope가 최소 권한으로 구성되었는가?
- client secret이 client-side code, 로그, 테스트 fixture에 노출되지 않는가?
- access token 만료와 refresh token 흐름을 처리하는가?
- `429`와 `Retry-After`를 처리하는가?
- OpenAPI schema 기준으로 endpoint, parameter, response field를 검증했는가?
- deprecated endpoint를 사용하지 않았는가?
- Spotify Developer Terms 관점에서 캐싱, attribution, 데이터 사용 방식이 적절한가?
- 관련 단위 테스트 또는 통합 테스트가 추가되었는가?
- 새 환경 변수가 `.env.example`과 문서에 반영되었는가?

## 구현 완료 전 검증

가능하면 아래 검증을 실행합니다.

```bash
./gradlew test
```

OAuth redirect, 외부 API 호출, rate limit 처리는 테스트 환경에서 실제 Spotify API에 의존하지 않도록 mock 또는 fake client로 검증합니다.
