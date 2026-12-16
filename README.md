# CashFlow

### 개인 금융 데이터 기반 소비 분석 및 미래 자금 관리 서비스

CashFlow는 사용자의 계좌와 거래내역을 통합 관리하고, 소비패턴 분석을 통해 효율적인 금융 생활을 지원하는 웹 애플리케이션입니다.

반복 결제내역을 기반으로 구독 서비스를 자동 탐지하고, 향후 30일간의 계좌 잔액을 예측하며, 개인의 소비패턴에 적합한 카드를 추천하여 체계적인 자금 관리를 돕습니다.

## 주요 기능

### 1. 계좌 및 거래내역 관리
- 사용자별 계좌 등록, 조회, 수정 및 삭제
- 수입·지출 거래내역 관리
- 거래내역에 따른 계좌 잔액 관리
- 소비 카테고리별 지출내역 조회

### 2. 구독 서비스 자동 관리
- 반복 결제 패턴 분석을 통한 구독 서비스 자동 탐지
- 구독 후보 등록 및 거절
- 구독 서비스 등록, 수정 및 삭제
- 월간 구독료 합계 및 결제 예정일 조회

### 3. 30일 잔액 예측
- 현재 계좌 잔액과 거래내역을 기반으로 향후 30일 잔액 예측
- 예상 수입과 지출을 반영한 잔액 변화 분석
- 일별 예상 잔액 시각화
- 잔액 부족 위험에 대한 알림 제공

### 4. 소비패턴 기반 카드 추천
- 카드사 공식 홈페이지에서 카드 상품 및 혜택 정보 수집
- 최근 30일 소비내역을 기반으로 소비 카테고리 분석
- 소비패턴과 카드별 혜택을 비교한 맞춤 추천
- 혜택률 기반 추천 순위 및 예상 혜택 비교
- 카드 상품 및 혜택 데이터 주기적 자동 갱신

## 기술 스택

| 구분 | 기술 |
|---|---|
| Backend | Java 17, Spring Boot |
| Database | MySQL |
| ORM | Spring Data JPA, Hibernate |
| Build Tool | Gradle |
| Web Crawling | Jsoup |
| API Documentation | Swagger / OpenAPI |
| API Testing | Postman |
| Version Control | Git, GitHub |

## 서비스 이용 방법

CashFlow는 별도의 설치 없이 웹 브라우저에서 이용할 수 있습니다.

**서비스 URL** [CashFlow 바로가기](https://team13be-production.up.railway.app/)

Spring Boot는 `src/main/resources/static`의 프런트엔드와 `/api`를 같은 주소에서 제공합니다. Railway는 이 저장소의 `main`을 배포합니다.

프런트엔드를 배포할 때는 `team13_frontend`의 변경을 `main`에 반영한 뒤 이 저장소에서 다음 명령을 실행하고, 생성된 커밋을 `main`에 반영합니다.

```sh
git subtree pull --prefix=src/main/resources/static https://github.com/cashflow-team13/team13_frontend.git main --squash
```

## API 문서

CashFlow의 주요 기능은 REST API를 통해 제공됩니다.

- [CashFlow 통합 API 명세서 (Notion)](https://app.notion.com/4061ef1ce887807892e8cb8109862f4e)
- [Swagger UI](https://team13be-production.up.railway.app/swagger-ui/index.html)

## 오픈소스 활용

Spring Boot, Spring Data JPA, Hibernate, Jsoup 등의 오픈소스 라이브러리를 활용하여 서비스를 구현했습니다.

Git과 GitHub를 이용한 버전 관리 및 협업 개발을 진행했습니다.

## 라이선스

프로젝트의 라이선스 및 이용 조건은 저장소의 `LICENSE` 파일을 참고해 주세요.
