# 8주차 — 처리량 산정 근거

## 1. 관측/가정 값

| 항목 | 값 | 출처 |
|---|---|---|
| HikariCP `maximum-pool-size` | 40 | `modules/jpa/src/main/resources/jpa.yml` |
| 주문 API 평균 처리 시간 | ~200ms | 로컬 관측 (실측 필요) |
| 커넥션 안전율 | 0.3 | 결제/조회 등 타 API 와 공유하는 커넥션 여유분 |
| 유효 커넥션 | 40 × 0.3 = **12** | 대기열이 배타적으로 쓸 수 있는 상한 |

## 2. 배치 크기 산정

목표: 커넥션 풀을 <b>과부하 없이 지속적으로 채워둔다</b>.

### 공식
```
batchSize = 유효 커넥션 수
batchIntervalMs = 주문 API 평균 처리 시간
```

### 대입
```
batchSize = 12
batchIntervalMs = 500 ms   // 여유 있게 평균 처리(200ms)의 2.5배
```

### 실제 초당 입장 인원
```
throughput = batchSize / (batchIntervalMs / 1000)
           = 12 / 0.5
           = 24 명/초
```

## 3. 지속 부하 시나리오

가정: 대기열 1만 명, 배치 산정대로 초당 24명 입장.

| 시점 | 남은 대기 인원 | 예상 대기 시간 |
|---|---|---|
| t=0s   | 10,000 | ~417초 (약 7분) |
| t=60s  | 8,560  | ~357초 |
| t=300s | 2,800  | ~117초 |
| t=417s | 0      | 0초 |

## 4. 배치 크기 튜닝 지침

### 늘려야 할 때
- CPU/DB 여유가 있고 사용자 대기가 길다
- `Hikari active connections` 지속 낮음 (풀 절반 이하 활용)

### 줄여야 할 때
- `Hikari getConnection wait time` 이 증가
- 주문 API p99 latency 가 임계치 초과
- DB CPU 지속 80%+

### 관측 지표
- `hikaricp_active_connections` (Prometheus)
- `hikaricp_pending_connections` (0 이 아닌 값이 지속되면 batchSize 과다)
- 주문 API `http.server.requests` p95 / p99

## 5. Redis 부하

각 사이클마다:
- `ZPOPMIN`: O(log N)
- 발급된 인원 수만큼 `SET NX EX`: O(1) × batchSize

초당 24 × (1 zpopmin + 12 set) = **초당 ~48 명령**. 단일 마스터로 여유.

## 6. Polling 부하

사용자 1만 명이 5초 간격 폴링 → 초당 2,000 요청 GET /queue/position:
- 각 요청: `GET queue:token:{userId}` + `ZRANK` + `ZCARD` = 3 명령
- 초당 6,000 명령 → 여전히 단일 Redis 로 가능하지만 read replica 활용 권장

### Nice-to-Have (본 PR 미적용)
- Polling 주기 동적 조절: rank 가 뒤일수록 폴링 간격 확대 (rank>1000 → 30초, rank<10 → 1초)
- 응답에 `Retry-After` 헤더 포함해 클라이언트 협조 유도
