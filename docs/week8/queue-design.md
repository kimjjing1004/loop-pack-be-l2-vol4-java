# 8주차 — 대기열 설계

## 1. 왜 대기열이 필요한가

블랙 프라이데이 같은 순간에 트래픽이 평시의 수십 배로 폭증하면:
- DB 커넥션이 고갈되어 정상 요청까지 실패
- 응답이 지연되면 사용자는 이탈하거나 새로고침 스팸으로 부하 가중
- 재고/결제 시스템 뒤쪽까지 도미노 실패

**해결의 두 축**:
1. **유량 제어**: 뒤쪽 시스템의 처리량 한계에 맞춰 앞단에서 요청 흐름을 제한
2. **공정한 대기 경험**: 무작정 실패 대신 "몇 번째, 몇 분 뒤" 라는 정보를 주면 이탈률 감소

## 2. 자료구조 선택

### Redis Sorted Set (ZSET)
| 연산 | Redis 명령 | 우리 유스케이스 |
|---|---|---|
| 진입 | `ZADD NX key score userId` | 중복 진입 방지 + 진입 순서 보존 |
| 순번 조회 | `ZRANK key userId` | 0-indexed rank 반환 |
| 총 인원 | `ZCARD key` | 대기 인원 |
| 앞에서 pop | `ZPOPMIN key count` | 스케줄러가 앞에서 N명 원자적으로 꺼냄 |
| 이탈 | `ZREM key userId` | 사용자 취소 |

### 왜 ZSET 인가
- List (`LPUSH/LPOP`): O(1) push/pop 은 좋지만 **중복 진입 감지 불가** + **rank 조회 O(N)**
- Hash + Sorted Set 조합: 관리 복잡도만 증가
- Stream: 순서 보장은 좋으나 rank/pop 시맨틱이 어울리지 않음
- **ZSET 은 (member=userId, score=진입시각) 조합으로 모든 요구를 만족** — 가장 자연스러운 매핑

### Score 값 결정
- `System.nanoTime() << 12 | (counter & 0xFFF)`
- 같은 tick 안 여러 요청도 counter tie-break 으로 결정적 순서 확보
- Redis 는 score 를 double 로 저장 → long 원문 정보 손실 가능하지만, 우리는 정렬 순서만 필요해서 문제 없음

## 3. 상태 흐름

```
[Client]  POST /api/v1/queue/enter (X-Loopers-User-Id)
              │
              ▼
        ┌──────────────┐        토큰 이미 있으면
        │ QueueFacade  │───────────────→ NOOP (기존 상태 반환)
        └──────────────┘
              │
              ▼
      ZADD NX queue:waiting {score}={member=userId}
              │
              ▼
        상태: WAITING (rank=N, token=null)
              │
              │  [Scheduler: @Scheduled 500ms]
              │  ZPOPMIN queue:waiting 12
              │  각자에게 SET NX EX 300 queue:token:{userId}
              ▼
        상태: ADMITTED (rank=0, token=UUID)
              │
              │  [Client: GET /queue/position 폴링으로 token 확인]
              │
              ▼
      POST /api/v1/orders (X-Queue-Token=UUID)
              │
              ▼
     [Interceptor] queue:token:{userId} 값 = 헤더 UUID ?
              │  (실패 시 429)
              ▼
        OrderFacade.placeOrder
              │
              ▼
     DEL queue:token:{userId}  (자리 반환)
              │
              ▼
        상태: NOT_IN_QUEUE
```

## 4. 토큰 발급 정책

- **`SET NX EX`**: 이미 유효 토큰이 있으면 재발급 안 함 → 스케줄러 재실행 / 사용자 재요청 시 기존 유효 시간 유지 (재발급으로 TTL 리셋되는 버그 방지)
- **TTL 5분**: 토큰 받고 결제/주문 완료까지 충분한 시간. 이탈 시 자연 소멸로 자리 반환
- **토큰 회수 시점**: 인터셉터가 아니라 <b>주문 완료 후</b> — 인터셉터에서 회수하면 주문 처리 실패 시 자리 잃음

## 5. 순번 계산 & 예상 대기 시간

```
estimatedSeconds = ceil((rank + 1) / batchSize) * (batchIntervalMs / 1000)
```

- `batchSize=12`, `batchIntervalMs=500` 기준 초당 24명 입장 → rank=24 면 약 1초, rank=1200 이면 약 50초
- 부하 스파이크는 반영 안 함 → **추정치** 임을 UI 로 표기

## 6. 관문 인터셉터

- `HandlerInterceptor` 로 `/api/v1/orders/**` 만 커버
- 헤더 검증: `X-Loopers-User-Id` + `X-Queue-Token`
- 실패 시 `CoreException(TOO_MANY_REQUESTS)` → 429 응답
- 통과한 경우에만 컨트롤러 진입

## 7. 책임 분리

| 레이어 | 책임 |
|---|---|
| `interfaces.api.queue.QueueV1Controller` | POST /enter, GET /position, GET /total — HTTP 변환만 |
| `interfaces.api.queue.QueueTokenInterceptor` | Order API 앞 관문 |
| `application.queue.QueueFacade` | 유스케이스 조립 + score 생성 |
| `application.queue.QueueAdmissionScheduler` | @Scheduled admit(batchSize, ttl) |
| `application.queue.WaitTimeEstimator` | rank → 예상 대기 시간 계산 |
| `domain.queue.QueueService` | WaitingQueue + EntryTokenStore 협력 조정 |
| `domain.queue.WaitingQueue` | ZSET 추상화 (port) |
| `domain.queue.EntryTokenStore` | String+TTL 추상화 (port) |
| `infrastructure.queue.RedisWaitingQueue` | Redis ZADD/ZRANK/ZPOPMIN 어댑터 |
| `infrastructure.queue.RedisEntryTokenStore` | Redis SET NX EX / GET / DEL 어댑터 |
