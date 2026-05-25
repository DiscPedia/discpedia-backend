# Docker 및 GitHub Actions CI/CD

이 문서는 `discpedia`를 Docker Compose로 실행하고, GitHub Actions에서 GHCR 이미지 빌드 후 SSH 서버에 배포하는 방법을 정리합니다.

## 로컬 Docker 실행

1. `.env.example`을 참고해 `.env`를 만듭니다.
2. OAuth, JWT, Aladin 값은 실제 로컬 테스트에 맞게 채웁니다.
3. 앱과 MySQL을 함께 실행합니다.

```bash
docker compose up --build
```

기본 접속 주소는 `http://localhost:8080`입니다. Compose 환경에서는 `DB_URL=jdbc:mysql://mysql:3306/discpedia`를 사용합니다. `./gradlew bootRun`으로 직접 실행할 때는 로컬 MySQL 기준으로 `DB_URL=jdbc:mysql://localhost:3306/discpedia`를 사용하세요.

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
4. SSH 서버에 compose 파일과 `.env` 업로드
5. 서버에서 `docker compose pull && docker compose up -d`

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
| `PROD_ENV_FILE` | 서버에 배치할 production `.env` 전체 내용 |

`PROD_ENV_FILE`은 `deploy/.env.prod.example`을 기준으로 작성합니다. 최소한 다음 값은 운영 값으로 바꿔야 합니다.

- `MYSQL_ROOT_PASSWORD`
- `DB_USERNAME`
- `DB_PASSWORD`
- `GOOGLE_CLIENT_ID`
- `GOOGLE_CLIENT_SECRET`
- `KAKAO_CLIENT_ID`
- `KAKAO_CLIENT_SECRET`
- `JWT_SECRET`
- `ALADIN_TTB_KEY`
- `APP_OPENAPI_SERVER_URL` (`https://discpedia.roundtable02.com`처럼 Swagger가 호출할 API 서버 URL)
- `APP_OAUTH_REDIRECT_BASE_URLS` (`http://localhost:5173`, `https://discpedia-frontend.vercel.app`처럼 OAuth 인가 코드가 돌아올 프론트엔드 callback base URL들을 쉼표로 구분)
- `APP_CORS_ALLOWED_ORIGINS` (`https://api.example.com`, `https://example.com`, `http://<EC2_PUBLIC_IP>:8080`처럼 Swagger UI 또는 프론트엔드를 여는 Origin을 쉼표로 구분)

`DISCPEDIA_IMAGE`는 Actions가 배포 시 현재 GHCR 이미지로 자동 덮어씁니다.

## 서버 최초 준비

서버에는 Docker와 Docker Compose plugin이 설치되어 있어야 합니다.

```bash
docker --version
docker compose version
sudo mkdir -p /opt/discpedia
sudo chown "$USER":"$USER" /opt/discpedia
```

방화벽 또는 클라우드 보안 그룹에서 SSH 포트와 앱 포트(기본 `8080`)를 허용합니다.

## 배포 확인

Actions 배포가 끝난 뒤 서버에서 다음 명령으로 상태를 확인합니다.

```bash
cd /opt/discpedia
docker compose ps
docker compose logs --tail=100 app
docker compose logs --tail=100 mysql
```

GHCR 이미지는 GitHub 저장소의 Packages 탭에서 확인할 수 있습니다.

## 다음 스텝

- GitHub Actions의 package write 권한을 허용합니다.
- 위 Secrets를 등록합니다.
- SSH 서버에 Docker/Compose와 배포 경로를 준비합니다.
- Google/Kakao OAuth 콘솔에 운영 redirect URI를 등록합니다.
- `main`에 push한 뒤 Actions 로그, GHCR package, 서버 컨테이너 상태를 순서대로 확인합니다.
- 운영 도메인과 HTTPS가 준비되면 Nginx 또는 Caddy 같은 reverse proxy를 추가합니다.
