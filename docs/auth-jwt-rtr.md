# JWT + RTR 인증 구조

OAuth 로그인이 성공하면 서버는 access token과 refresh token을 발급합니다.

- access token: JWT Bearer token입니다. 브라우저에서 소셜 로그인을 진행하면 `/me` 화면에 표시되고, JSON 요청에서는 응답 body의 `accessToken`에 포함됩니다.
- refresh token: opaque random token이며 `refresh_token` HttpOnly cookie로만 전달됩니다.
- refresh token 원문은 DB에 저장하지 않고 SHA-256 해시만 `refresh_tokens.token_hash`에 저장합니다.

## 브라우저 소셜 로그인 테스트

로컬 애플리케이션 실행 후 `/`에 접속하면 Google/Kakao 로그인 링크가 표시됩니다. 소셜 로그인이 성공하면 서버는 refresh token cookie를 설정하고 `/me`로 이동합니다. `/me`에서는 로그인 사용자 정보와 함께 Bearer 인증에 사용할 JWT access token을 확인할 수 있습니다.

## API

### POST /api/v1/auth/refresh

`refresh_token` cookie를 검증하고 refresh token rotation을 수행합니다.

- 성공: 기존 refresh token에 `rotated_at`을 기록하고 `ApiResponse` body에 새 access token을 담아 반환하며, 새 refresh cookie를 발급합니다.
- 실패: cookie가 없거나, 만료되었거나, 폐기되었거나, 이미 회전된 token이면 `401 Unauthorized`를 반환하고 cookie를 삭제합니다.
- 재사용 감지 시 token family 전체를 폐기하지 않고 해당 요청만 거부합니다.

### POST /api/v1/auth/logout

현재 `refresh_token` cookie가 있으면 해당 token을 폐기하고 cookie를 삭제합니다.

### DELETE /api/v1/me

회원 탈퇴입니다. Bearer access token으로 인증하며, 사용자 행과 함께 `refresh_tokens`의 해당 사용자 token을 모두 삭제하고 `refresh_token` cookie를 로그아웃과 같은 방식으로 삭제합니다. 이미 발급된 access token은 만료 전까지 서명상 유효하지만 사용자 행이 없으므로 `GET /api/v1/me`는 `404 USER_NOT_FOUND`를 반환합니다. 삭제 범위는 `docs/discpedia-client-api-spec.md`의 `DELETE /me`를 참고합니다.

## 설정

```text
JWT_SECRET=change-this-to-at-least-32-bytes-secret
JWT_ACCESS_TOKEN_TTL=1h
JWT_REFRESH_TOKEN_TTL=7d
JWT_REFRESH_COOKIE_NAME=refresh_token
JWT_REFRESH_COOKIE_PATH=/
JWT_REFRESH_COOKIE_SECURE=false
JWT_REFRESH_COOKIE_SAME_SITE=Strict
```

운영 환경에서는 HTTPS를 전제로 `JWT_REFRESH_COOKIE_SECURE=true`를 사용합니다.
