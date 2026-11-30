# KOPIS 연결 점검

이 작업은 KOPIS 공연 목록과 첫 공연의 상세 정보를 한 번 조회하는 수동 점검이다. 애플리케이션이나 DB를 실행하지 않으며, 공연 관람 기록 API와 KOPIS 연동 기능은 추가하지 않는다.

## 실행

1. [KOPIS Open API](https://kopis.or.kr/por/cs/openapi/openApiList.do?menuId=MNU_00074)에서 발급받은 **원본 인증키**를 로컬 `.env`의 `KOPIS_API_KEY`에 넣는다. `.env`는 Git에 포함하지 않는다. 이미 URL 인코딩된 키라면 원본 키를 사용한다.
2. 백엔드 루트에서 `./gradlew checkKopisConnection`을 실행한다. Windows PowerShell에서는 `.\gradlew.bat checkKopisConnection`을 사용한다.

기본 조회 범위는 한국시간 오늘부터 30일 뒤까지이며, 대중음악 장르 코드 `CCCD`의 첫 페이지 5건을 읽는다. 다른 31일 범위를 시험하려면 `.env`에 `KOPIS_CHECK_START_DATE=20261130`, `KOPIS_CHECK_END_DATE=20261230`처럼 `yyyyMMdd` 날짜를 지정한다.

명령은 목록의 공연 ID·공연명·공연장·포스터 URL을 출력하고, 첫 공연의 상세 API에서 공연시간 문구까지 확인한다. 인증키와 응답 XML 전체는 출력하지 않는다. KOPIS는 잘못된 키도 HTTP 200과 XML 오류 코드로 응답할 수 있으므로 코드 `02` 등은 실패로 처리한다. `04`는 해당 기간에 데이터가 없다는 뜻으로 처리한다.

KOPIS 공식 가이드는 HTTP 주소를 예시로 쓰지만 이 점검 작업은 확인된 HTTPS 주소만 호출한다. 성공해도 국내 공연 수록률, 포스터 표시 가능 여부와 이용 조건, 회차별 날짜·시간 정확성을 보장하지 않는다. 이 항목은 실제 데이터 표본과 이용 조건을 별도로 평가해야 한다.

- [공식 Open API 개발가이드](https://kopis.or.kr/upload/openApi/%EA%B3%B5%EC%97%B0%EC%98%88%EC%88%A0%ED%86%B5%ED%95%A9%EC%A0%84%EC%82%B0%EB%A7%9DOpenAPI%EA%B0%9C%EB%B0%9C%EA%B0%80%EC%9D%B4%EB%93%9C.pdf)
- [공식 장르 코드](https://kopis.or.kr/upload/openApi/%EA%B3%B5%EC%97%B0%EC%98%88%EC%88%A0%ED%86%B5%ED%95%A9%EC%A0%84%EC%82%B0%EB%A7%9DOpenAPI%EA%B3%B5%ED%86%B5%EC%BD%94%EB%93%9C.pdf)
