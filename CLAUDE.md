# CLAUDE.md

이 파일은 Claude Code가 본 저장소에서 작업할 때 참고하는 가이드입니다.

## 개발 규칙 (최우선)

### 진행 Workflow — 증강 코딩
- **대원칙**: 방향성 및 주요 의사결정은 **개발자에게 제안만** 한다. 최종 승인된 사항을 기반으로만 작업을 수행한다.
- **중간 결과 보고**: AI가 반복 동작, 요청하지 않은 기능 구현, 테스트 임의 삭제 등을 진행할 경우 개발자가 개입한다.
- **설계 주도권 유지**: AI는 임의 판단을 하지 않는다. 방향성에 대한 제안은 가능하나, **개발자 승인 이후에만** 실제 작업을 수행한다.
- 모호한 부분이 있으면 코드 작성을 멈추고 질문한다.

### 개발 Workflow — TDD (Red → Green → Refactor)
모든 기능 구현은 다음 사이클을 따른다.

**1. Red Phase**: 실패하는 테스트 먼저 작성
- 요구사항을 만족하는 기능 테스트 케이스를 작성한다.
- 모든 테스트는 **3A 원칙**(Arrange - Act - Assert)으로 작성한다.

**2. Green Phase**: 테스트를 통과하는 최소 코드 작성
- Red Phase의 테스트가 통과할 수 있는 **최소한의** 코드만 작성한다.
- **오버엔지니어링 금지** — 미래 요구를 가정한 추상화, 사용처 없는 옵션, 불필요한 인터페이스 등 도입 금지.

**3. Refactor Phase**: 품질 개선
- 불필요한 `private` 함수 지양, 객체지향적 코드로 정리.
- unused import 제거.
- 성능 최적화 (필요한 경우).
- **모든 테스트 케이스가 통과해야 한다.**

## 주의사항

### Never Do (절대 하지 말 것)
- ❌ 실제로 동작하지 않는 코드, 불필요한 Mock 데이터를 이용한 가짜 구현
- ❌ null-safety를 무시한 코드 작성 — **Java에서는 `Optional`을 적극 활용**
- ❌ `System.out.println` 등 디버깅용 println 잔존

### Recommendation (권장)
- ✅ 실제 API를 호출해 검증하는 **E2E 테스트** 작성
- ✅ **재사용 가능한 객체** 설계 (단일 책임, 명확한 책임 분리)
- ✅ **성능 최적화 대안 및 제안** 적극 제시
- ✅ 개발 완료된 API는 `http/<app-name>/*.http` 에 분류해 작성 (예: `http/commerce-api/*.http`)
  - HTTP Client env 파일: `http/http-client.env.json`

### Priority (우선순위)
1. **실제 동작하는 해결책**만 고려한다 (가짜 구현/임시방편 금지)
2. **null-safety, thread-safety**를 항상 고려한다
3. **테스트 가능한 구조**로 설계한다 (DI, 인터페이스 분리)
4. **기존 코드 패턴을 먼저 분석**하고 일관성을 유지한다

## 프로젝트 개요

- **이름**: `loopers-java-spring-template` (Loopers 4기 백엔드 부트캠프 템플릿)
- **그룹**: `com.loopers`
- **도메인**: 커머스(commerce) — API / Batch / Streamer 형태의 멀티 애플리케이션 구조
- **빌드 도구**: Gradle (Kotlin DSL, `*.gradle.kts`)
- **버전 전략**: `git rev-parse --short HEAD` 결과를 버전으로 사용 (없으면 `init`)

## 기술 스택 및 버전

`gradle.properties`와 각 모듈 `build.gradle.kts` 기준.

### 코어
| 영역 | 기술 | 버전 |
|------|------|------|
| 언어 | Java | 21 (Toolchain) |
| 빌드 | Gradle Kotlin DSL | — |
| 프레임워크 | Spring Boot | **3.4.4** |
| 의존성 관리 | Spring Dependency Management | 1.1.7 |
| 마이크로서비스 BOM | Spring Cloud | 2024.0.1 |

### 영속성 / 인프라
| 영역 | 기술 | 버전 |
|------|------|------|
| ORM | Spring Data JPA, QueryDSL (`:jakarta`) | — |
| RDB | MySQL | 8.0 (도커) |
| 캐시 | Spring Data Redis | Redis 7.0 (master + read replica) |
| 메시징 | Spring Kafka | Kafka 3.5.1 (bitnamilegacy) |
| 배치 | Spring Batch | — |

### API / 문서 / 모니터링
| 영역 | 기술 | 버전 |
|------|------|------|
| API 문서 | springdoc-openapi (`webmvc-ui`) | 2.7.0 |
| 메트릭 | Micrometer + Prometheus | — |
| 트레이싱 | Micrometer Tracing (Brave) | — |
| 로깅 | Logback + Slack Appender | 1.6.1 |
| 직렬화 | Jackson (kotlin-module, jsr310) | — |

### 테스트 / 품질
| 영역 | 기술 | 버전 |
|------|------|------|
| 테스트 | JUnit 5, Spring Boot Test | — |
| 모킹 | Mockito | 5.14.0 |
| 모킹(kotlin) | SpringMockk | 4.0.2 |
| 픽스처 | Instancio JUnit | 5.0.2 |
| 통합테스트 | Testcontainers (mysql / redis / kafka) | — |
| 커버리지 | Jacoco | — |
| 코드스타일 | ktlint plugin / ktlint | 12.1.2 / 1.0.1 |
| 기타 | Lombok | (Spring BOM 관리) |

### CI / 협업
- **GitHub Actions**: `.github/workflows/main.yml` — PR 발생 시 `qodo-ai/pr-agent` 자동 리뷰
- **EditorConfig**: 라인 길이 130, 테스트 파일은 제한 없음

## 모듈 구조

멀티 모듈 Gradle 프로젝트. `settings.gradle.kts`에 명시된 9개 서브 프로젝트.

```
loop-pack-be-l2-vol4-java/
├── apps/                       # 실행 가능한 SpringBootApplication
│   ├── commerce-api            # REST API 서버 (Web + Actuator + SpringDoc)
│   ├── commerce-batch          # Spring Batch 잡 실행기
│   └── commerce-streamer       # Web + Kafka 컨슈머/스트리머
├── modules/                    # 도메인 비의존, 재사용 가능한 설정
│   ├── jpa                     # JPA + QueryDSL + MySQL (java-library, testFixtures)
│   ├── redis                   # Spring Data Redis (java-library, testFixtures)
│   └── kafka                   # Spring Kafka (java-library, testFixtures)
└── supports/                   # add-on 부가 기능
    ├── jackson                 # Jackson 설정
    ├── logging                 # Actuator + Micrometer + Slack Appender
    └── monitoring              # Actuator + Prometheus
```

### 모듈 위계 규칙 (README.md 기반)
- **apps**: `BootJar` 활성화, `Jar` 비활성화 — 실행 가능한 단위
- **modules / supports**: `java-library`로 빌드되어 apps에서 `implementation(project(...))` 으로 사용. `BootJar` 비활성화, 일반 `Jar` 활성화
- `apps`, `modules`, `supports` 컨테이너 프로젝트 자체는 task 비활성화 (그룹 폴더 역할만)

### apps별 의존성 매트릭스

| 모듈 | jpa | redis | kafka | jackson | logging | monitoring | 추가 starter |
|------|:---:|:-----:|:-----:|:-------:|:-------:|:----------:|--------------|
| commerce-api | ✅ | ✅ | — | ✅ | ✅ | ✅ | web, actuator, springdoc |
| commerce-batch | ✅ | ✅ | — | ✅ | ✅ | ✅ | batch |
| commerce-streamer | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | web, actuator |

모든 apps는 QueryDSL annotation processor를 직접 선언.

## 애플리케이션 아키텍처 (commerce-api 기준)

레이어드 패키지 구조 (DDD 영향). 패키지 루트: `com.loopers`

```
com.loopers
├── domain/                 # 도메인 모델 (예: example, product)
├── application/            # 응용 서비스 / 유즈케이스
├── interfaces/api/         # REST 컨트롤러 (어댑터 in)
├── infrastructure/         # 영속성 어댑터 (어댑터 out)
└── support/error/          # 공통 에러 처리
```

## 실행 / 빌드 명령

### 로컬 인프라 기동
```bash
# MySQL + Redis(master/replica) + Kafka + Kafka-UI
docker compose -f ./docker/infra-compose.yml up

# Prometheus + Grafana (http://localhost:3000, admin/admin)
docker compose -f ./docker/monitoring-compose.yml up
```

### 빌드 / 테스트
```bash
./gradlew build                              # 전체 빌드
./gradlew test                               # 전체 테스트
./gradlew :apps:commerce-api:bootRun         # API 서버 실행
./gradlew :apps:commerce-batch:bootRun       # 배치 실행
./gradlew :apps:commerce-streamer:bootRun    # 스트리머 실행
./gradlew jacocoTestReport                   # 커버리지 리포트 (XML)
```

### 테스트 정책 (루트 `build.gradle.kts`)
- `useJUnitPlatform()`
- `maxParallelForks = 1` (병렬 테스트 비활성화)
- `user.timezone = Asia/Seoul`
- `spring.profiles.active = test`
- JVM 옵션: `-Xshare:off`

## Spring 프로파일

`commerce-api/application.yml` 기준 프로파일 분리: `local`, `test`, `dev`, `qa`, `prd`
- 기본 활성화: `local`
- `prd` 프로파일에서는 SpringDoc API 문서 비활성화
- 공통 설정 import: `jpa.yml`, `redis.yml`, `logging.yml`, `monitoring.yml`

## 로컬 인프라 포트

| 서비스 | 포트 | 비고 |
|--------|------|------|
| MySQL | 3306 | db: `loopers`, user: `application/application` |
| Redis (master) | 6379 | AOF on |
| Redis (readonly) | 6380 | master의 read replica |
| Kafka | 9092 / 19092 | host listener 19092 |
| Kafka UI | 9099 | provectuslabs/kafka-ui |
| Grafana | 3000 | admin/admin |

## 작업 시 참고사항

- **새 도메인 추가**: `commerce-api/src/main/java/com/loopers/{domain,application,interfaces/api,infrastructure}/<도메인명>` 4곳에 패키지를 만들어 레이어 분리
- **공통 설정 추가**: 도메인 비의존 설정은 `modules/`, 부가 기능은 `supports/`에 추가 후 `settings.gradle.kts`에 등록
- **테스트 픽스처**: `modules/{jpa,redis,kafka}`는 `java-test-fixtures` 플러그인 사용 — `testImplementation(testFixtures(project(":modules:jpa")))` 형태로 재사용
- **QueryDSL Q-클래스**: 각 app의 build.gradle.kts에 annotation processor가 선언되어 있으므로 빌드 시 자동 생성됨
