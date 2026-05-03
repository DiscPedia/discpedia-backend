# AGENTS.md

이 문서는 AI agent가 `discpedia` 프로젝트에서 작업할 때 따라야 할 구조, 컨벤션, 검증 절차를 정리합니다.

## 프로젝트 개요

`discpedia`는 Spring Boot 기반 OAuth 로그인 커뮤니티 부트스트랩입니다. 현재 Google/Kakao OAuth 로그인을 지원하며, 로그인한 사용자의 프로필을 DB에 저장하거나 갱신합니다.

- 언어: Java 17
- 빌드: Gradle Kotlin DSL
- 프레임워크: Spring Boot 4.0.6
- 주요 모듈: Spring MVC, Spring Security, OAuth2 Client, Spring Data JPA, Thymeleaf, Flyway
- 운영 DB: MySQL
- 테스트 DB: H2, MySQL 호환 모드

## 폴더 구조

```text
.
├── build.gradle.kts                  # Gradle 빌드 설정 및 의존성
├── settings.gradle.kts               # Gradle 프로젝트 이름
├── gradlew, gradlew.bat              # Gradle Wrapper
├── .env.example                      # 로컬 실행용 환경 변수 예시
├── docs/                             # 프로젝트 문서
├── src/main/java/com/discpedia/
│   ├── DiscpediaApplication.java     # 애플리케이션 진입점
│   ├── config/                       # Spring Security 등 설정
│   ├── controller/                   # MVC Controller
│   ├── entity/                       # JPA Entity
│   ├── repository/                   # Spring Data Repository
│   └── service/                      # 도메인/애플리케이션 서비스
├── src/main/resources/
│   ├── application.yml               # 런타임 설정
│   ├── db/migration/                 # Flyway SQL migration
│   └── templates/                    # Thymeleaf 템플릿
├── src/test/java/com/discpedia/      # 테스트 코드
└── src/test/resources/application.yml # 테스트 설정
```

## 실행 및 검증 명령

기본 검증은 Gradle Wrapper를 사용합니다.

```bash
./gradlew test
```

애플리케이션을 로컬에서 실행할 때는 필요한 환경 변수를 설정한 뒤 실행합니다.

```bash
./gradlew bootRun
```

필요한 환경 변수는 `.env.example`을 기준으로 확인합니다. `application.yml`은 `${DB_URL}`, `${DB_USERNAME}`, `${DB_PASSWORD}`, `${GOOGLE_CLIENT_ID}`, `${GOOGLE_CLIENT_SECRET}`, `${KAKAO_CLIENT_ID}`, `${KAKAO_CLIENT_SECRET}`를 참조합니다.

## 코드 컨벤션

- Java 17 문법을 기준으로 작성합니다.
- 패키지는 `com.discpedia` 하위에 기능별로 배치합니다.
- 들여쓰기는 현재 코드 스타일에 맞춰 탭을 사용합니다.
- 생성자 주입을 우선합니다.
- Lombok을 사용할 수 있는 보일러플레이트에는 Lombok을 우선 사용합니다.
  - 생성자 주입에는 `@RequiredArgsConstructor`를 사용합니다.
  - 단순 getter에는 `@Getter`를 사용하고, 설정 프로퍼티처럼 바인딩에 setter가 필요한 경우에만 `@Setter`를 함께 사용합니다.
  - JPA 엔티티의 기본 생성자는 `@NoArgsConstructor(access = AccessLevel.PROTECTED)`로 둡니다.
  - 도메인 의미가 있는 정적 팩토리 메서드, 상태 변경 메서드, 검증/매핑 로직은 Lombok으로 숨기지 않고 명시적으로 작성합니다.
- 엔티티는 JPA 요구사항을 위해 `protected` 기본 생성자를 두고, 외부 생성은 정적 팩토리 메서드로 제한하는 현재 패턴을 따릅니다.
- 서비스 계층에서 쓰기 작업은 `@Transactional`을 명시합니다.
- 컨트롤러는 화면 모델 구성과 라우팅에 집중하고, 프로필 파싱/저장 같은 비즈니스 로직은 서비스에 둡니다.
- 설정 클래스의 Bean 메서드는 필요한 범위만 공개합니다. 현재 패턴처럼 package-private Bean 메서드를 사용할 수 있습니다.

## 데이터베이스 및 JPA

- 스키마 변경은 `src/main/resources/db/migration/` 아래 Flyway migration으로 추가합니다.
- migration 파일명은 `V{번호}__{설명}.sql` 형식을 따릅니다.
- 운영 설정은 MySQL을 기준으로 합니다.
- 테스트는 H2의 MySQL 호환 모드를 사용하며, `src/test/resources/application.yml`에서 `ddl-auto: validate`로 migration과 엔티티 매핑을 검증합니다.
- JPA `open-in-view`는 꺼져 있습니다. lazy loading이 필요한 설계는 서비스 계층에서 트랜잭션 범위를 명확히 잡습니다.
- 컬럼명, 제약조건명, 길이 제한은 migration과 엔티티가 일치해야 합니다.

## 보안 및 OAuth

- 인증/인가 규칙은 `SecurityConfig`에서 관리합니다.
- `/`와 `/login`은 공개 경로이며, 그 외 경로는 인증이 필요합니다.
- OAuth 로그인 성공 후 기본 이동 경로는 `/me`입니다.
- OAuth 제공자별 프로필 파싱은 `OAuthUserProfileService`에 둡니다.
- 새 OAuth 제공자를 추가할 때는 다음을 함께 갱신합니다.
  - `application.yml`의 client registration/provider 설정
  - `OAuthUserProfileService`의 provider 분기 및 attribute 파싱
  - 관련 단위 테스트
  - 필요하면 로그인 템플릿
- OAuth profile에서 필수 식별자가 누락된 경우 명확한 예외를 발생시키고 테스트로 고정합니다.

## Thymeleaf 및 MVC

- 템플릿은 `src/main/resources/templates/`에 둡니다.
- Spring Security와 연동되는 화면은 `thymeleaf-extras-springsecurity6` 사용을 전제로 합니다.
- 컨트롤러 테스트는 `MockMvc`를 우선 사용합니다.
- 화면 문구 변경 시 관련 테스트가 문자열을 검증하는지 확인합니다.

## 테스트 컨벤션

- 테스트 클래스명은 현재처럼 `*Tests` 접미사를 사용합니다.
- JUnit 5, AssertJ, Mockito, Spring Test, Spring Security Test를 사용합니다.
- 서비스 로직은 가능한 한 Mockito 기반 단위 테스트로 빠르게 검증합니다.
- Security/MVC 흐름은 `@SpringBootTest`와 `@AutoConfigureMockMvc` 기반 통합 테스트로 검증합니다.
- Repository/JPA 변경은 H2 MySQL 호환 모드에서 migration과 매핑이 함께 검증되도록 테스트를 추가합니다.
- 버그 수정 시 재현 테스트를 먼저 추가하고, 기능 추가 시 핵심 성공/실패 경로를 함께 다룹니다.

## 문서 작업

- 프로젝트 문서는 `docs/`에 둡니다.
- 기능의 실행 방법, 외부 API 연동 방법, 환경 변수 요구사항이 바뀌면 문서와 `.env.example`을 함께 갱신합니다.
- `docs/discpedia-client-api-spec.md` 기반 API 구현 작업을 완료한 경우 `docs/discpedia-client-api-implementation-plan.md`의 진행 상태, 구현 근거, 남은 작업, 변경 이력, 검증 결과를 함께 업데이트합니다.
- 문서는 한국어로 작성해도 되며, 코드 식별자와 명령어는 원문을 유지합니다.

## 작업 시 주의사항

- 사용자의 기존 변경사항을 되돌리지 않습니다. 작업 전 `git status --short`로 변경 범위를 확인합니다.
- 비밀값, OAuth client secret, DB 비밀번호를 커밋하지 않습니다.
- `.env.example`에는 실제 비밀값이 아닌 placeholder만 둡니다.
- Gradle Wrapper를 사용하고, 시스템 Gradle에 의존하지 않습니다.
- 의존성 추가는 필요한 경우에만 하며, Spring Boot starter가 제공하는 기능을 우선 활용합니다.
- public API나 보안 규칙이 바뀌는 변경은 테스트와 문서를 같이 갱신합니다.
- 로컬 빌드 산출물(`build/`, `.gradle/`)과 IDE 설정은 의미 있는 프로젝트 설정이 아닌 한 변경하지 않습니다.

## AI Agent 체크리스트

작업 시작 전:

- `git status --short`로 사용자 변경사항을 확인합니다.
- 관련 파일을 먼저 읽고 기존 패턴을 따릅니다.
- Lombok 의존성과 기존 사용 패턴을 확인하고, getter/setter/생성자 같은 반복 코드를 직접 작성하지 않습니다.
- DB, 보안, OAuth, 테스트 설정 변경인지 판단합니다.

작업 중:

- 변경 범위를 요청과 직접 관련된 파일로 제한합니다.
- migration, entity, repository, service, controller, template, test 사이의 계약을 함께 확인합니다.
- 새 설정값이 필요하면 `.env.example`과 문서를 갱신합니다.

작업 완료 전:

- `docs/discpedia-client-api-implementation-plan.md`에 연결된 API 구현 작업이면 해당 계획 문서의 진행 여부를 최신 상태로 갱신합니다.
- 가능한 경우 `./gradlew test`를 실행합니다.
- 실행하지 못한 검증이 있으면 이유를 명확히 기록합니다.
- 변경한 파일과 검증 결과를 간결하게 보고합니다.
