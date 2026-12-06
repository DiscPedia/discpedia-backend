# Firebase Cloud Messaging 설정

DiscPedia는 신보·예약판매 알림을 한국시간 09:00에 인앱 알림함에 발행한다. FCM 연동을 켠 서버는 발행된 알림을 수신에 동의한 사용자의 활성 기기에도 전송한다. 발행 직후 분당 두 번 대기열을 처리하며, 일시적인 전송 실패는 재시도한다. 이미 발행된 알림은 인앱에서 계속 확인할 수 있다. [P2 알림 명세](discpedia-p2-api-spec.md#3-알림-api-ntf)

## 서버 설정

[DiscPedia Firebase 프로젝트](https://console.firebase.google.com/project/discpedia-a724c/overview)의 프로젝트 ID는 `discpedia-a724c`다. [Cloud Messaging 설정](https://console.firebase.google.com/project/discpedia-a724c/settings/cloudmessaging)에서 HTTP v1 API가 사용 설정됨을 확인했다. 전용 서비스 계정 `discpedia-fcm-sender@discpedia-a724c.iam.gserviceaccount.com`에 이 프로젝트의 Firebase Cloud Messaging API Admin 역할을 부여했다. [프로젝트 IAM](https://console.cloud.google.com/iam-admin/iam?project=discpedia-a724c)

Firebase Admin SDK는 Application Default Credentials(ADC)로 인증한다. 서버의 실행 계정에 대상 프로젝트의 `cloudmessaging.messages.create` 권한이 필요하다. Google 관리 환경에서는 실행 환경에 연결된 서비스 계정을 사용할 수 있다. JSON 자격 증명 파일을 사용하는 환경에서는 Git 저장소 밖에 파일을 두고 해당 환경의 `.env`에 파일 경로를 적는다. [Firebase 서버 설정](https://firebase.google.com/docs/admin/setup) · [FCM IAM 권한](https://cloud.google.com/iam/docs/roles-permissions/firebasecloudmessaging)

```dotenv
FCM_ENABLED=true
FIREBASE_PROJECT_ID=discpedia-a724c
FCM_CREDENTIALS_HOST_PATH='/absolute/path/to/fcm-credentials.json'
```

`./gradlew bootRun`은 같은 `.env`를 읽고 `FCM_CREDENTIALS_HOST_PATH`를 자식 프로세스의 `GOOGLE_APPLICATION_CREDENTIALS`로 연결한다. Compose는 같은 호스트 파일을 컨테이너에 마운트하고 컨테이너 경로를 설정한다. 관리 환경에서 ADC를 직접 제공할 때는 실행 환경의 `GOOGLE_APPLICATION_CREDENTIALS` 또는 연결된 서비스 계정을 사용한다. 기본값인 `FCM_ENABLED=false`에서는 기기 등록과 인앱 알림을 사용할 수 있다.

## 기기 없이 서버 인증 확인

`.env`에 Firebase 프로젝트 ID 및 키 파일 경로를 설정한 뒤 `./gradlew checkFcmConnection`을 실행한다. 이 작업은 `bootRun`과 같은 설정을 읽고, Firebase Admin SDK로 `validate_only` 요청을 보내 인증과 발송 권한을 확인한다. 앱, 기기 토큰, 로컬 DB 없이 실행할 수 있다. 기기 수신은 아래의 개발 빌드로 별도 확인한다. [FCM HTTP v1 검증 옵션](https://firebase.google.com/docs/reference/fcm/rest/v1/projects.messages/send#request-body)

## Docker Compose에서 자격 증명 연결

로컬 Docker Compose에서는 `.env`에 `FCM_ENABLED=true`, `FIREBASE_PROJECT_ID=discpedia-a724c`, `FCM_CREDENTIALS_HOST_PATH`를 설정한다. 호스트 경로는 Git 외부의 파일을 가리킨다. [FCM Compose 설정](../deploy/docker-compose.fcm.yml)은 앱에만 `fcm_credentials`를 마운트하고 ADC의 컨테이너 경로를 지정한다.

```bash
docker compose -f docker-compose.yml -f deploy/docker-compose.fcm.yml config --quiet
docker compose -f docker-compose.yml -f deploy/docker-compose.fcm.yml up -d --build app
```

운영에서는 GitHub Actions Secrets의 `PROD_ENV_FILE`에 `FCM_ENABLED=true`, `FIREBASE_PROJECT_ID=discpedia-a724c`를 넣고 `FCM_CREDENTIALS_JSON`에 서비스 계정 JSON을 등록한다. 워크플로는 FCM을 켰을 때만 키를 전송한다. 컨테이너에서 읽을 수 있는지 확인한 뒤 서버의 접근 제한된 디렉터리에 키를 설치하고 오버레이를 적용한다. [운영 배포 설정](docker-ci-cd.md#github-secrets)

## 모바일 또는 웹 앱 연결

Android 푸시는 FCM 전송 우선순위 `HIGH`와 알림 채널 ID `discpedia_default`를 사용한다. Android 8 이상에서 팝업을 표시하려면 앱이 첫 푸시 수신 전에 이 ID로 `IMPORTANCE_HIGH` 채널을 생성해야 한다. 실제 표시는 사용자의 채널 설정을 따른다.

DiscPedia의 Android와 iOS 앱은 같은 Firebase 프로젝트에 아래와 같이 등록되어 있다. 각 플랫폼의 설정 파일은 [Firebase 프로젝트 설정](https://console.firebase.google.com/project/discpedia-a724c/settings/general)에서 받는다.

| 플랫폼 | 앱 식별자 | Firebase App ID | 설정 파일 |
| --- | --- | --- | --- |
| Android | `com.discpedia.app` | `1:811446258046:android:ae01ef74692d7d66714b2f` | `google-services.json` |
| iOS | `com.discpedia.app` | `1:811446258046:ios:9aa7b1aafc57e588714b2f` | `GoogleService-Info.plist` |

1. 앱에 해당 설정 파일과 Firebase Messaging SDK를 연결한다. iOS에서 FCM을 받으려면 Apple Developer의 APNs 인증 키 또는 인증서를 Firebase에 연결한다. 웹은 HTTPS 환경에서 서비스 워커와 Web Push 키를 구성한다. [Android 설정](https://firebase.google.com/docs/cloud-messaging/android/get-started) · [Apple 플랫폼 설정](https://firebase.google.com/docs/cloud-messaging/ios/get-started) · [웹 설정](https://firebase.google.com/docs/cloud-messaging/web/get-started)
2. 알림 권한을 받은 뒤 Firebase Messaging SDK의 등록 토큰 API로 **FCM 등록 토큰**을 가져온다. 클라이언트는 설치마다 생성한 UUID를 보관하고, 로그인 또는 토큰 갱신 시 `POST /api/v1/me/push-devices`에 `installationId`, `platform: "FCM"`, `token`을 보낸다. iOS의 Firebase 앱도 이 API에는 FCM 등록 토큰을 보낸다.
3. 푸시에 동의하면 `PATCH /api/v1/me/notification-settings`에 `{"pushEnabled":true}`를 보낸다. 로그아웃이나 기기 동의 철회 시 해당 인증을 유지한 상태에서 `DELETE /api/v1/me/push-devices/{deviceId}`를 먼저 호출한다.
4. 알림을 누르면 FCM 데이터의 `deepLink` 또는 `albumId`로 음반 상세를 연다. 리뷰 좋아요 푸시는 `deepLink`의 `reviewId` 쿼리 파라미터로 리뷰 위치를 지정한다. `notificationId`로 알림함의 동일 항목을 식별한다. 서버가 FCM 요청을 수락했다는 응답과 기기에서 알림을 받았다는 확인을 각각 검증한다.

## 개발 빌드로 수신 테스트

스토어 출시에 앞서 Android Studio 또는 Xcode로 개발 빌드를 기기에 설치해 수신을 확인할 수 있다. Android는 Google API를 지원하는 에뮬레이터도 사용할 수 있다. iOS는 Firebase에 APNs 인증을 연결한 뒤 테스트한다. Firebase 콘솔에서 테스트 기기로 메시지를 보내면 클라이언트 수신을 먼저 확인할 수 있다. DiscPedia 발송 경로까지 검증하려면 FCM 자격 증명을 연결한 백엔드를 실행하고, 개발 빌드에서 토큰을 등록한다. [Android 개발 테스트](https://firebase.google.com/codelabs/fcm-and-fiam) · [iOS 수신 테스트](https://firebase.google.com/docs/cloud-messaging/ios/get-started#send_a_notification_message)
