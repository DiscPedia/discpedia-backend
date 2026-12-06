# Docker 및 GitHub Actions CI/CD

이 문서는 `discpedia`를 Docker Compose로 실행하고, GitHub Actions에서 GHCR 이미지 빌드 후 SSH 서버에 배포하는 방법을 정리합니다.

## 로컬 설정과 실행

1. `.env.example`을 참고해 `.env`를 만듭니다.
2. DB, OAuth, JWT, 예스24 API 값을 로컬 환경에 맞게 채웁니다. FCM을 켜려면 같은 파일의 `FCM_CREDENTIALS_HOST_PATH`에 Git 저장소 밖에 보관한 JSON 키의 절대 경로를 넣습니다. [FCM 설정](fcm.md#서버-설정)
3. Docker로 앱과 MySQL을 실행하려면 아래 명령을 사용합니다. FCM을 켠 경우 FCM Compose 파일을 함께 적용합니다.

```bash
# 기본 실행
docker compose up --build

# FCM_ENABLED=true인 로컬 설정으로 실행
docker compose -f docker-compose.yml -f deploy/docker-compose.fcm.yml up --build
```

기본 접속 주소는 `http://localhost:8080`입니다. `./gradlew bootRun`과 `./gradlew checkFcmConnection`도 프로젝트 루트의 같은 `.env`를 읽으며, 이미 지정한 셸 환경 변수가 우선합니다. `DB_URL`에는 직접 실행할 때 접근할 로컬 MySQL 주소를 쓰세요. Compose는 앱 컨테이너에 내부 MySQL 주소를 넘깁니다. Docker용 MySQL 계정이 로컬 MySQL과 다르면 같은 `.env`에 `MYSQL_USER`와 `MYSQL_PASSWORD`를 지정하세요. 기존 Docker 볼륨을 재사용할 때는 그 볼륨의 기존 계정 값을 사용합니다. [예스24 음반 카탈로그 연동](yes24-catalog.md)

`.env`에는 한 줄에 한 개씩 `KEY=value` 형식을 사용합니다. 경로는 변수를 참조하는 대신 절대 경로를 쓰고 공백이나 `$`·`#`이 포함된 값은 작은따옴표로 감쌉니다. 예전 `.env.yes24`와 `.env.fcm`을 사용했다면 값을 `.env`로 옮깁니다. Git 제외 로컬 Spring 프로필에 DB나 OAuth 값이 직접 들어 있다면 해당 값도 옮기고 프로필의 중복 설정을 정리합니다.

## CI

`.github/workflows/ci.yml`은 다음 조건에서 실행됩니다.

- Pull Request
- `main` 브랜치 push

검증 내용은 JDK 17 설정, Gradle 캐시, `./gradlew test` 실행입니다.

## CD

`.github/workflows/deploy.yml`은 `main` 브랜치에 push하거나 Actions에서 `main`을 선택해 수동 실행하면 동작합니다.

1. `./gradlew test`
2. Docker 이미지 빌드
3. GHCR에 `latest`, commit SHA 태그 푸시
4. `PROD_ENV_FILE`을 해석하고 `FCM_ENABLED=true`인 경우 FCM JSON을 검증합니다.
5. 서버 호스트 키를 확인한 SSH 연결로 Compose 설정과 운영 환경 파일을 전송합니다. FCM을 켠 경우 JSON도 전송합니다.
6. 서버의 임시 디렉터리에서 Compose 설정을 확인하고 해당 커밋의 이미지를 다운로드합니다. FCM을 켠 경우 앱 컨테이너의 실행 사용자로 키 파일 읽기도 확인합니다.
7. 검증이 끝나면 `DEPLOY_PATH/.env`와 Compose 파일을 갱신하고 앱을 실행합니다. FCM을 켠 경우에만 오버레이를 적용합니다.

이미지 이름은 `ghcr.io/<owner>/<repo>` 형식이며, Actions에서 저장소 이름을 소문자로 변환해 사용합니다.

## GitHub Secrets

Repository Settings > Secrets and variables > Actions에 다음 값을 등록합니다.

| Secret | 설명 |
| --- | --- |
| `SERVER_HOST` | SSH 서버 호스트 또는 IP |
| `SERVER_PORT` | SSH 포트. 없으면 `22`를 사용합니다. |
| `SERVER_USER` | SSH 사용자 |
| `SERVER_SSH_KEY` | SSH private key |
| `DEPLOY_PATH` | 서버 배포 경로. 예: `/opt/discpedia` |
| `SERVER_KNOWN_HOSTS` | 위 서버 주소와 포트에 대응하는, 검증된 OpenSSH `known_hosts` 행 |
| `PROD_ENV_FILE` | 운영 `.env` 전체 내용 |
| `FCM_CREDENTIALS_JSON` | `FCM_ENABLED=true`일 때 필요한 Firebase 서비스 계정 JSON 전체 내용 |

`PROD_ENV_FILE`은 [운영 예시](../deploy/.env.prod.example)를 참고해 실제 값이 들어 있는 운영 `.env` 전체로 등록합니다. 기존 서버에서 이전할 때는 기존 DB·OAuth·JWT 값과 운영 URL을 유지하세요. `${...}` 같은 문자가 있는 비밀값을 그대로 읽어야 한다면 작은따옴표로 감쌉니다. 예시에서 교체하거나 확인할 값은 다음과 같습니다.

- `MYSQL_ROOT_PASSWORD`
- `DB_USERNAME`
- `DB_PASSWORD`
- `GOOGLE_CLIENT_ID`
- `GOOGLE_CLIENT_SECRET`
- `KAKAO_CLIENT_ID`
- `KAKAO_CLIENT_SECRET`
- `JWT_SECRET`
- `YES24_API_KEY`
- `APP_OPENAPI_SERVER_URL` (`https://discpedia.roundtable02.com`처럼 Swagger가 호출할 API 서버 URL)
- `APP_OAUTH_REDIRECT_BASE_URLS` (`http://localhost:5173`, `https://discpedia-frontend.vercel.app`처럼 OAuth 인가 코드가 돌아올 프론트엔드 callback base URL들을 쉼표로 구분)
- `APP_CORS_ALLOWED_ORIGINS` (`https://api.example.com`, `https://example.com`, `http://<EC2_PUBLIC_IP>:8080`처럼 Swagger UI 또는 프론트엔드를 여는 Origin을 쉼표로 구분)

기기 푸시를 사용하려면 `PROD_ENV_FILE`에 `FCM_ENABLED=true`와 `FIREBASE_PROJECT_ID=discpedia-a724c`를 넣고, `FCM_CREDENTIALS_JSON`에 서비스 계정 JSON 원문을 저장합니다. 배포 시 `FCM_CREDENTIALS_HOST_PATH`와 컨테이너의 `GOOGLE_APPLICATION_CREDENTIALS`를 자동으로 지정합니다. `FCM_ENABLED=false`이면 인앱 알림을 계속 사용하며, 배포가 관리하던 서버의 키 파일은 서비스 갱신 후 삭제합니다. [FCM 서버 설정](fcm.md#서버-설정)

운영 Compose는 `MARKET_PRICE_SCHEDULING_ENABLED`가 비어 있으면 예스24 시세 수집을 켭니다. 기본 실행 시각은 한국시간 03:10입니다. 운영에서 수집을 중지하려면 `PROD_ENV_FILE`에 `MARKET_PRICE_SCHEDULING_ENABLED=false`를 지정하고 다시 배포합니다. [예스24 일별 시세 수집](yes24-catalog.md#일별-중고-가격-수집)

`DISCPEDIA_IMAGE`는 배포가 커밋 SHA 태그로 지정합니다. 파일을 준비했다면 CLI로도 등록할 수 있습니다.

```bash
gh secret set PROD_ENV_FILE -R DiscPedia/discpedia-backend < /secure/path/production.env
gh secret set SERVER_KNOWN_HOSTS -R DiscPedia/discpedia-backend < /secure/path/server.known_hosts
gh secret set FCM_CREDENTIALS_JSON -R DiscPedia/discpedia-backend < /secure/path/fcm-credentials.json
```

`SERVER_KNOWN_HOSTS`에는 기존에 신원을 검증해 둔 SSH 호스트 키를 사용합니다. 기존 기록을 추출할 때 포트가 22면 `ssh-keygen -F '호스트'`, 다른 포트면 `ssh-keygen -F '[호스트]:포트'`를 사용합니다. 기록이 없다면 신뢰할 수 있는 서버 콘솔에서 `/etc/ssh/ssh_host_ed25519_key.pub`를 확인하고 동일한 주소 형식으로 행을 구성합니다. 서버나 호스트 키가 바뀌면 이 Secret도 갱신합니다.

## 서버 최초 준비

서버에는 Docker와 Docker Compose plugin이 설치되어 있어야 합니다.

```bash
docker --version
docker compose version
sudo mkdir -p /opt/discpedia
sudo chown "$USER":"$USER" /opt/discpedia
cd /opt/discpedia
```

이후 설정 변경은 GitHub Secrets에서 하고 `Build and Deploy`를 수동으로 다시 실행합니다. MySQL 초기화 이후에는 `PROD_ENV_FILE`의 DB 비밀번호를 수정하는 것과 별도로 기존 DB 사용자 비밀번호도 변경해야 합니다.

방화벽 또는 클라우드 보안 그룹에서 SSH 포트와 앱 포트(기본 `8080`)를 허용합니다.

## 배포 확인

Actions 배포가 끝난 뒤 서버에서 다음 명령으로 상태를 확인합니다.

```bash
cd /opt/discpedia
docker compose -f docker-compose.yml ps
docker compose -f docker-compose.yml logs --tail=100 app
docker compose -f docker-compose.yml logs --tail=100 mysql
```

GHCR 이미지는 GitHub 저장소의 Packages 탭에서 확인할 수 있습니다.

## 운영 장애 로그 조회

콘솔 로그는 UTC 시각, 레벨, 로거, 요청 ID를 출력합니다. API 응답 헤더 `X-Request-Id`를 사용하면 같은 요청의 모델 호출, API 오류, HTTP 완료 이벤트를 함께 찾을 수 있습니다. 스케줄러처럼 HTTP 요청 밖에서 실행한 작업에는 `requestId=-`가 표시됩니다.

```bash
docker logs --since 2h discpedia-app 2>&1 | grep -F 'requestId=req-9e2b44 '
docker logs --since 2h discpedia-app 2>&1 | grep -F 'external_api_failed service=ai '
docker logs --since 2h discpedia-app 2>&1 | grep -F 'deliveryId=1 '
```

AI 호출에서 `reason=timeout`은 연결 또는 응답 시간 초과, `connection_error`는 전송 중 I/O 오류입니다. 공급자가 HTTP 오류를 반환하면 `reason=http_error`와 `upstreamStatus`를 기록합니다. 401·403은 인증·권한, 429는 사용량 제한, 5xx는 공급자 측 오류를 확인합니다. `response_error`는 그 밖의 HTTP 클라이언트 처리 오류, `invalid_output`은 모델 출력 형식 오류입니다. 모델 호출의 `durationMs`와 `http_request_completed`의 전체 소요 시간을 구분해 확인합니다.

FCM은 `fcm_delivery_accepted`로 공급자 수락을, `fcm_delivery_failed`로 전송 실패를, `fcm_delivery_skipped`로 전송 전 제외 사유를 기록합니다. 기기의 실제 수신·표시는 별도로 확인합니다.

## 다음 스텝

- GitHub Actions의 package write 권한을 허용합니다.
- 위 Secrets를 등록합니다.
- SSH 서버에 Docker/Compose와 배포 경로를 준비합니다.
- Google/Kakao OAuth 콘솔에 운영 redirect URI를 등록합니다.
- `main`에 push한 뒤 Actions 로그, GHCR package, 서버 컨테이너 상태를 순서대로 확인합니다.
- 운영 도메인과 HTTPS가 준비되면 Nginx 또는 Caddy 같은 reverse proxy를 추가합니다.
