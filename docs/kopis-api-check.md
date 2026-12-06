# KOPIS 연결 점검

이 작업은 KOPIS 공연 목록과 첫 공연의 상세 정보를 한 번 조회하는 수동 점검이다. 애플리케이션이나 DB를 실행하지 않으며, 공연 관람 기록 API와 KOPIS 연동 기능은 추가하지 않는다.

## 실행

앱의 공연 목록 API 설정과 요청 형식은 아래 '공연 목록·검색 API'를 따른다.

1. [KOPIS Open API](https://kopis.or.kr/por/cs/openapi/openApiList.do?menuId=MNU_00074)에서 발급받은 **원본 인증키**를 로컬 `.env`의 `KOPIS_API_KEY`에 넣는다. `.env`는 Git에 포함하지 않는다. 이미 URL 인코딩된 키라면 원본 키를 사용한다.
2. 백엔드 루트에서 `./gradlew checkKopisConnection`을 실행한다. Windows PowerShell에서는 `.\gradlew.bat checkKopisConnection`을 사용한다.

기본 조회 범위는 한국시간 오늘부터 30일 뒤까지이며, 대중음악 장르 코드 `CCCD`의 첫 페이지 5건을 읽는다. 다른 31일 범위를 시험하려면 `.env`에 `KOPIS_CHECK_START_DATE=20261130`, `KOPIS_CHECK_END_DATE=20261230`처럼 `yyyyMMdd` 날짜를 지정한다.

명령은 목록의 공연 ID·공연명·공연장·포스터 URL을 출력하고, 첫 공연의 상세 API에서 공연시간 문구까지 확인한다. 인증키와 응답 XML 전체는 출력하지 않는다. KOPIS는 잘못된 키도 HTTP 200과 XML 오류 코드로 응답할 수 있으므로 코드 `02` 등은 실패로 처리한다. `04`는 해당 기간에 데이터가 없다는 뜻으로 처리한다.

KOPIS 공식 가이드는 HTTP 주소를 예시로 쓰지만 이 점검 작업은 확인된 HTTPS 주소만 호출한다. 성공해도 국내 공연 수록률, 포스터 표시 가능 여부와 이용 조건, 회차별 날짜·시간 정확성을 보장하지 않는다. 이 항목은 실제 데이터 표본과 이용 조건을 별도로 평가해야 한다.

- [공식 Open API 개발가이드](https://kopis.or.kr/upload/openApi/%EA%B3%B5%EC%97%B0%EC%98%88%EC%88%A0%ED%86%B5%ED%95%A9%EC%A0%84%EC%82%B0%EB%A7%9DOpenAPI%EA%B0%9C%EB%B0%9C%EA%B0%80%EC%9D%B4%EB%93%9C.pdf)
- [공식 장르 코드](https://kopis.or.kr/upload/openApi/%EA%B3%B5%EC%97%B0%EC%98%88%EC%88%A0%ED%86%B5%ED%95%A9%EC%A0%84%EC%82%B0%EB%A7%9DOpenAPI%EA%B3%B5%ED%86%B5%EC%BD%94%EB%93%9C.pdf)

## 공연 목록·검색 API

로그인 후 `GET /api/v1/performances`로 KOPIS 대중음악 공연을 조회한다.

| 쿼리 | 기본값 | 의미 |
| --- | --- | --- |
| `q` | 빈 문자열 | 공연명 검색어. 앞뒤 공백 제거, 최대 100자 |
| `startDate` | 한국시간 오늘 | 조회 시작일. `yyyy-MM-dd` |
| `endDate` | 시작일 + 30일 | 조회 종료일. 양 끝 포함 최대 31일이며 과거 기간도 허용 |
| `page` | 0 | 0~998. KOPIS의 1~999 페이지로 변환 |
| `size` | 20 | 1~50 |

서버에는 원본 `KOPIS_API_KEY`와 `KOPIS_TIMEOUT`(기본 8초)을 설정한다.

예를 들어 `GET /api/v1/performances?q=한로로&startDate=2026-12-01&endDate=2026-12-31&page=0&size=20`으로 검색한다.

응답은 `ApiResponse` 안에 다음 `data`를 담는다.

```json
{
  "items": [{
    "kopisId": "PF123456",
    "concertName": "공연명",
    "startDate": "2026-12-12",
    "endDate": "2026-12-13",
    "venue": "공연장",
    "posterImageUrl": "https://kopis.or.kr/poster.jpg"
  }],
  "page": 0,
  "size": 20,
  "hasNext": false
}
```

KOPIS 목록은 전체 건수를 제공하지 않아 `items/page/size/hasNext`를 반환한다. 현재 페이지가 가득 차면 같은 크기로 다음 페이지를 한 번 조회해 `hasNext`를 확인한다. 지원하는 마지막 페이지인 998에서는 `false`다. 누락된 공연 기간·공연장·포스터는 `null`이다.

- 요청 검증 실패는 `400 BAD_REQUEST`다.
- 인증키 미설정은 `503 KOPIS_NOT_CONFIGURED`다.
- 외부 호출·타임아웃·XML 오류는 `502 KOPIS_UNAVAILABLE`다. 외부 오류 본문과 요청 URL은 응답·예외에 포함하지 않는다.

공연 기간은 실제 관람일과 별도이며 사용자가 등록 화면에서 날짜·회차를 확인한다. 캐시와 프런트엔드 연결은 후속 작업이다.

## 선택한 공연 정보 API

로그인 후 `GET /api/v1/performances/{kopisId}`로 등록 폼에 채울 공연 정보를 조회한다. `kopisId`는 목록 응답의 공연 ID이며 `PF` 뒤에 숫자가 오는 형식을 사용한다.

응답 `data`는 다음 형식이다.

```json
{
  "kopisId": "PF123456",
  "concertName": "공연명",
  "startDate": "2026-12-12",
  "endDate": "2026-12-13",
  "venue": "공연장",
  "posterImageUrl": "https://kopis.or.kr/poster.jpg",
  "cast": "한로로, 잔나비",
  "schedule": "토요일(17:00, 20:00), 일요일(18:00)"
}
```

`cast`는 KOPIS `prfcast`, `schedule`은 `dtguidance`의 원문이다. 출연진은 여러 명일 수 있어 사용자가 등록할 아티스트를 확인한다. 공연시간 안내 역시 요일별 여러 회차를 포함할 수 있어 관람 날짜·회차·시작 시간을 직접 확인한다. 값이 누락되거나 비어 있으면 `null`이다.

- 잘못된 ID 형식은 `400 BAD_REQUEST`다.
- 빈 조회 결과, KOPIS 코드 `04`, 외부 HTTP 404는 `404 PERFORMANCE_NOT_FOUND`다.
- 요청과 다른 공연 ID, 복수 상세 결과, 잘못된 XML·외부 호출 오류는 `502 KOPIS_UNAVAILABLE`다.
- 인증키 미설정은 목록과 동일하게 `503 KOPIS_NOT_CONFIGURED`다.
