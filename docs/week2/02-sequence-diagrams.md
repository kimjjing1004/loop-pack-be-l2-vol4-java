# 02. 시퀀스 다이어그램

> 책임 분리, 호출 순서, **트랜잭션 경계**를 검증하기 위한 다이어그램. 가장 결정이 많이 응축된 두 흐름을 그림.

---

## 2.1 좋아요 등록/취소 (멱등)

### 왜 그리는가
좋아요는 가장 작아 보이지만 두 가지 위험이 동시에 있다.
1. **멱등성** — 사용자의 더블탭/재시도가 항상 안전해야 함
2. **분리된 두 데이터의 일관성** — `Like` row 와 `Product.like_count` 가 어긋나지 않아야 함

이 다이어그램으로 검증할 것:
- 멱등성을 **DB 제약(UNIQUE) + INSERT IGNORE** 로 잡는 위치
- `like_count` 증감을 **실제 INSERT 가 발생한 경우에만** 호출하는 책임 분리
- 트랜잭션 경계가 한 서비스 안에서 닫히는지

### 다이어그램 — 등록

```mermaid
sequenceDiagram
    actor U as 고객
    participant API as LikeController
    participant LF as LikeFacade
    participant PS as ProductService
    participant LS as LikeService
    participant DB as DB

    U->>API: POST /api/v1/products/{id}/likes
    API->>LF: like(userId, productId)
    LF->>PS: getActiveProduct(productId)
    PS-->>LF: Product
    LF->>LS: registerIfAbsent(userId, productId)
    activate LS
    Note over LS,DB: TX 시작
    LS->>DB: INSERT INTO likes(user_id, product_id) ON CONFLICT DO NOTHING
    DB-->>LS: affected = 1 (신규) | 0 (이미 존재)
    alt affected = 1 (신규 좋아요)
        LS->>DB: UPDATE products SET like_count = like_count + 1 WHERE id = ?
    end
    Note over LS,DB: TX 커밋
    deactivate LS
    LS-->>LF: ok
    LF-->>API: 200 OK
    API-->>U: 200 OK
```

### 다이어그램 — 취소

```mermaid
sequenceDiagram
    actor U as 고객
    participant API as LikeController
    participant LF as LikeFacade
    participant LS as LikeService
    participant DB as DB

    U->>API: DELETE /api/v1/products/{id}/likes
    API->>LF: unlike(userId, productId)
    LF->>LS: removeIfExists(userId, productId)
    activate LS
    Note over LS,DB: TX 시작
    LS->>DB: DELETE FROM likes WHERE user_id=? AND product_id=?
    DB-->>LS: affected = 1 (삭제됨) | 0 (없었음)
    alt affected = 1
        LS->>DB: UPDATE products SET like_count = like_count - 1 WHERE id = ?
    end
    Note over LS,DB: TX 커밋
    deactivate LS
    LS-->>LF: ok
    LF-->>API: 200 OK
    API-->>U: 200 OK
```

### 읽는 법 (핵심 포인트)
- **멱등성은 애플리케이션 if-then 이 아니라 DB UNIQUE 제약** 으로 잡는다 → 동시 요청 race 완전 차단
- `like_count` 증감은 **실제 INSERT / DELETE 가 데이터를 변경했을 때만** 실행 → double counting / underflow 방지
- 트랜잭션은 `LikeService` 한 곳에서 시작·종료. Facade 는 단순 조립자

### 잠재 리스크
- **R2 (lost update)**: 동시 좋아요 시 `like_count` 가 잘못 증가할 수 있음. atomic UPDATE 사용으로 완화했지만, MySQL 격리수준 / Row lock 동작에 따라 추가 검증 필요. 4주차 동시성 챕터에서 강화 예정
- 추후 like_count 트래픽 폭증 시: **Redis 카운터 + 주기적 reconcile** 로 분리 가능

---

## 2.2 주문 생성 + 결제

### 왜 그리는가
이 흐름은 본 설계의 **가장 복잡한 결정 3개**가 모두 모여 있는 지점이다.
1. 다중 상품 재고 동시 차감
2. 외부 시스템(PG) 호출
3. 실패 시 보상 (재고 복원)

이 다이어그램으로 검증할 것:
- **트랜잭션 경계**가 외부 호출을 감싸지 않는가
- 재고 차감을 atomic 하게 수행하여 오버셀을 막는가
- 결제 실패 시 재고 복원 책임이 어디 있는가

### 다이어그램

```mermaid
sequenceDiagram
    actor U as 고객
    participant API as OrderController
    participant OF as OrderFacade
    participant OS as OrderService
    participant PS as ProductService
    participant PAY as PaymentService
    participant PG as 외부 PG
    participant DB as DB

    U->>API: POST /api/v1/orders { items: [...] }
    API->>OF: order(userId, items)

    OF->>PS: loadActiveProducts(productIds)
    PS->>DB: SELECT ... WHERE id IN (?) AND status = 'ACTIVE'
    PS-->>OF: List<Product>

    rect rgb(245,245,210)
    Note over OF,DB: TX1 — 주문 생성 + 재고 차감 (로컬 DB, 짧고 동기)
    OF->>OS: createOrder(userId, items, productsSnapshot)
    activate OS
    Note over OS: items를 productId ASC 정렬 (락 순서 통일 → 데드락 방어)
    loop 각 item
        OS->>PS: decreaseStock(productId, qty)
        PS->>DB: UPDATE products SET stock = stock - ? WHERE id = ? AND stock >= ?
        alt affected = 0 (재고 부족)
            PS-->>OS: throw OutOfStock
            OS-->>OF: throw 409
            OF-->>API: 409 Conflict
        end
    end
    OS->>DB: INSERT orders (status=PENDING), order_items (스냅샷)
    DB-->>OS: orderId
    deactivate OS
    OS-->>OF: Order(PENDING)
    end

    rect rgb(220,235,250)
    Note over OF,PG: TX2 — 결제 (외부 호출 포함. DB TX 와 분리)
    OF->>PAY: requestPayment(order)
    PAY->>DB: INSERT payments(status=REQUESTED, pg_tx_id=null)
    PAY->>PG: 결제 요청 (orderId, amount)
    PG-->>PAY: 결제 결과 (성공 + pgTxId | 실패)

    alt 결제 성공
        PAY->>DB: UPDATE payments SET status=SUCCEEDED, pg_tx_id=?
        PAY->>OS: markPaid(orderId)
        OS->>DB: UPDATE orders SET status=PAID
    else 결제 실패
        PAY->>DB: UPDATE payments SET status=FAILED
        PAY->>OS: markFailedAndRestoreStock(orderId)
        OS->>DB: UPDATE orders SET status=FAILED
        loop 각 item
            OS->>PS: increaseStock(productId, qty)
            PS->>DB: UPDATE products SET stock = stock + ?
        end
    end
    end

    OF-->>API: OrderResult
    API-->>U: 200 OK | 402 Payment Required
```

### 읽는 법 (핵심 포인트)

- **TX1 과 TX2 의 명확한 분리** — 외부 시스템 호출(PG)을 짧은 DB 트랜잭션 안에 가두지 않는다. PG 의 지연이 DB 커넥션 풀을 고갈시키는 사고를 차단 (R5)
- **재고 차감은 단일 UPDATE의 `stock >= ?` 조건문**으로 atomic 검증·차감 → 비관락 없이 동시성 안전 확보. affected rows 가 0 이면 재고 부족
- **다중 상품의 productId 오름차순 정렬**로 락 순서 통일 → 데드락 방어 (R4)
- **결제 실패 시 보상 트랜잭션** (주문 상태 변경 + 재고 복원). 분산 트랜잭션 없이 단방향 보상으로 처리
- **Payment 가 Order/Product 의 상태를 직접 바꾸지 않음** — PaymentService 는 Order/Product 도메인 서비스를 호출. 책임 경계 유지

### 잠재 리스크 (4주차 동시성 챕터로 이어짐)
- **PENDING 잔존**: TX2 진행 중 서버 다운 시 주문이 PENDING 으로 남음 → **스케줄러로 일정 시간 경과한 PENDING 주문 정리(재시도·취소)** 필요
- **콜백 비동기화**: 현재는 동기 응답을 가정. PG 가 비동기 콜백 모델이면 `pg_tx_id` UNIQUE 로 중복 처리 방어 (R3)
- **재고 복원 실패**: 보상 UPDATE 자체가 실패할 가능성 → 이벤트 큐 + outbox 패턴 도입 여지

---

## 2.3 (참고) 상품 목록 조회 — likes_desc

### 왜 짧게 그리는가
조회 흐름은 단순하지만, **정렬 책임이 DB 인덱스에 있다**는 것을 시각화하기 위함. 애플리케이션에서 정렬하지 않음.

```mermaid
sequenceDiagram
    actor U as 사용자
    participant API as ProductController
    participant PS as ProductService
    participant DB as DB

    U->>API: GET /api/v1/products?sort=likes_desc&page=0&size=20
    API->>PS: findProducts(sort=LIKES_DESC, page, size, brandId?)
    PS->>DB: SELECT ... WHERE status='ACTIVE' [AND brand_id=?]<br/>ORDER BY like_count DESC, id ASC<br/>LIMIT ? OFFSET ?
    Note over DB: 인덱스 (status, like_count DESC, id) 사용
    DB-->>PS: List<Product>
    PS-->>API: PageResponse
    API-->>U: 200 OK
```

### 읽는 법
- 정렬은 **인덱스 키 순서 그대로** 사용 → 별도 정렬 비용 없음
- 페이지네이션은 OFFSET 방식 (이번 단계). `like_count` 가 자주 바뀌면 같은 상품이 두 페이지에 나타날 수 있음 — keyset pagination 은 추후 도입
