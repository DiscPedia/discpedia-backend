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

`.github/workflows/deploy.yml`은 `main` 브랜치 push 또는 수동 실행(`workflow_dispatch`)에서 동작합니다.

1. `./gradlew test`
2. Docker 이미지 빌드
3. GHCR에 `latest`, commit SHA 태그 푸시
4. SSH 서버에 운영 Compose 파일과 FCM Compose 파일 업로드
5. 서버 `.env`에서 `FCM_ENABLED=true`이면 FCM Compose 파일을 추가합니다. 값이 `false`이거나 비어 있으면 운영 Compose 파일만 사용합니다.
6. 선택한 Compose 설정 검증 및 이미지 다운로드. FCM을 켠 경우 앱 컨테이너에서 키 파일을 읽을 수 있는지도 확인합니다. 검증에 실패하면 `docker compose up -d` 전에 배포를 중단합니다.
7. 선택한 Compose 파일로 `docker compose up -d` 실행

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

운영 `.env`는 `deploy/.env.prod.example`을 참고해 서버의 `DEPLOY_PATH/.env`에 직접 만듭니다. GitHub Actions는 이 파일을 업로드하거나 덮어쓰지 않습니다. 최소한 다음 값은 운영 값으로 바꿔야 합니다.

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

FCM 기기 푸시를 사용하려면 서버 `.env`에 `FCM_ENABLED=true`, `FIREBASE_PROJECT_ID`, `FCM_CREDENTIALS_HOST_PATH`를 설정하세요. JSON 키 파일은 서버에 직접 보관합니다. [FCM 서버 설정](fcm.md#서버-설정)

`DISCPEDIA_IMAGE`는 `ghcr.io/<owner>/<repo>:latest`로 설정합니다. Actions 배포 중에는 현재 저장소의 이미지 주소를 환경 변수로 전달하며, 서버의 `.env`를 수정하지 않습니다. GitHub Secrets에 남아 있는 기존 `PROD_ENV_FILE`은 서버 `.env`를 준비한 뒤 삭제할 수 있습니다.

## 서버 최초 준비

서버에는 Docker와 Docker Compose plugin이 설치되어 있어야 합니다.

```bash
docker --version
docker compose version
sudo mkdir -p /opt/discpedia
sudo chown "$USER":"$USER" /opt/discpedia
cd /opt/discpedia
umask 077
touch .env
chmod 600 .env
${EDITOR:-vi} .env
```

`.env`에는 `deploy/.env.prod.example`의 항목을 복사하고 실제 운영 값을 입력합니다. 비밀값을 명령행 인수나 Git 저장소에 넣지 마세요. 첫 배포 전에 `.env`를 완성해야 합니다. 설정을 수정한 뒤에는 `Build and Deploy` 워크플로를 수동으로 다시 실행하면 앱에 적용됩니다. MySQL 초기화 이후에는 `.env`의 DB 비밀번호만 바꿔도 기존 DB 사용자 비밀번호가 바뀌지 않으므로 별도 변경 작업이 필요합니다.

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

## 다음 스텝

- GitHub Actions의 package write 권한을 허용합니다.
- 위 Secrets를 등록합니다.
- SSH 서버에 Docker/Compose와 배포 경로를 준비합니다.
- Google/Kakao OAuth 콘솔에 운영 redirect URI를 등록합니다.
- `main`에 push한 뒤 Actions 로그, GHCR package, 서버 컨테이너 상태를 순서대로 확인합니다.
- 운영 도메인과 HTTPS가 준비되면 Nginx 또는 Caddy 같은 reverse proxy를 추가합니다.
