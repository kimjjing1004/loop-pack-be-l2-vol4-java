# 04. ERD

> 영속성 구조와 관계의 주인을 표현. **정규화는 기본, denormalization 은 의도적으로 명시**.

---

## 4.1 ERD

```mermaid
erDiagram
    USERS ||--o{ LIKES : "좋아요 누름"
    USERS ||--o{ ORDERS : "주문"
    BRANDS ||--o{ PRODUCTS : "보유"
    PRODUCTS ||--o{ LIKES : "받음"
    PRODUCTS ||--o{ ORDER_ITEMS : "참조 (스냅샷 별도)"
    ORDERS ||--|{ ORDER_ITEMS : "구성"
    ORDERS ||--o| PAYMENTS : "1:1"

    USERS {
        BIGINT id PK
        VARCHAR(10) login_id UK
        VARCHAR(60) password
        VARCHAR(10) name
        DATE birth_date
        VARCHAR(254) email UK
        VARCHAR(10) gender
        DATETIME created_at
        DATETIME updated_at
    }

    BRANDS {
        BIGINT id PK
        VARCHAR(50) name
        VARCHAR(500) description
        VARCHAR(20) status "ACTIVE | DELETED"
        DATETIME created_at
        DATETIME updated_at
    }

    PRODUCTS {
        BIGINT id PK
        BIGINT brand_id FK
        VARCHAR(100) name
        BIGINT price
        INT stock
        BIGINT like_count "denormalized"
        VARCHAR(500) image_url
        VARCHAR(20) status "ACTIVE | SOLD_OUT | DELETED"
        DATETIME created_at
        DATETIME updated_at
    }

    LIKES {
        BIGINT id PK
        BIGINT user_id FK
        BIGINT product_id FK
        DATETIME created_at
    }

    ORDERS {
        BIGINT id PK
        BIGINT user_id FK
        VARCHAR(20) status "PENDING | PAID | FAILED | CANCELLED"
        BIGINT total_price
        DATETIME ordered_at
        DATETIME updated_at
    }

    ORDER_ITEMS {
        BIGINT id PK
        BIGINT order_id FK
        BIGINT product_id FK "참조용. 스냅샷이 우선"
        VARCHAR(100) product_name_snapshot
        VARCHAR(50) brand_name_snapshot
        BIGINT price_snapshot
        VARCHAR(500) image_url_snapshot
        INT quantity
    }

    PAYMENTS {
        BIGINT id PK
        BIGINT order_id FK
        BIGINT amount
        VARCHAR(20) status "REQUESTED | SUCCEEDED | FAILED | CANCELLED"
        VARCHAR(100) pg_tx_id "외부 멱등키"
        DATETIME paid_at
        DATETIME created_at
        DATETIME updated_at
    }
```

> 📌 USERS 테이블은 1주차 산출물. 본 설계는 ID 참조만 하며, 컬럼 정의는 참고용.

---

## 4.2 관계의 주인 (FK 보유 측)

| 관계 | FK 보유 측 | 이유 |
|---|---|---|
| Brand – Product | `products.brand_id` | 한 브랜드가 다수 상품을 보유. 카디널리티 큰 쪽이 외래키 |
| User – Like | `likes.user_id` | 행위 엔티티가 행위자를 가짐 |
| Product – Like | `likes.product_id` | 행위 엔티티가 대상을 가짐 |
| User – Order | `orders.user_id` | 동일 패턴 |
| Order – OrderItem | `order_items.order_id` | 자식이 부모 참조 |
| Order – Payment (1:1) | `payments.order_id` (UNIQUE) | Order 가 Payment 의 PK 를 알 필요 없음. 결제는 Order 사후 발생 |

---

## 4.3 인덱스 / 제약

| 테이블 | 인덱스 / 제약 | 목적 |
|---|---|---|
| `products` | `(brand_id, status, created_at DESC)` | 브랜드 필터 + `latest` 정렬 |
| `products` | `(status, price ASC, id)` | `price_asc` 정렬 |
| `products` | `(status, like_count DESC, id)` | `likes_desc` 정렬 (id 보조키로 keyset 친화) |
| `likes` | **UNIQUE `(user_id, product_id)`** | 멱등성 핵심. DB 레벨에서 중복 좋아요 차단 |
| `likes` | `(user_id, created_at DESC)` | "내가 좋아요 한 목록" 정렬 |
| `likes` | `(product_id)` | 좋아요 카운트 reconciliation 시 사용 |
| `orders` | `(user_id, ordered_at DESC)` | "내 주문 목록 (기간 필터)" |
| `order_items` | `(order_id)` | 주문 상세 조회 |
| `payments` | **UNIQUE `(order_id)`** | Order ↔ Payment 1:1 강제 |
| `payments` | `(pg_tx_id)` | PG 콜백 멱등키 검색 (NULL 허용, 값 있을 때 UNIQUE 적용 검토) |

---

## 4.4 정규화 vs Denormalization

### 정규화 유지
- 모든 관계는 FK 로 표현. **Brand 이름이 Product 에 중복 저장되지 않음** — 현재 정보는 항상 JOIN
- Like 는 별도 테이블 (User-Product M:N 의 정규화)

### 의도적 비정규화 (와 그 근거)
| 컬럼 | 정규화 위반 이유 | 정합성 위험 | 완화책 |
|---|---|---|---|
| `products.like_count` | `likes_desc` 정렬을 위해 인덱스 가능한 컬럼 필요. JOIN+COUNT 는 정렬 성능 비현실적 | 동시 좋아요 시 lost update | atomic UPDATE (`SET like_count = like_count + 1`). 4주차 동시성 챕터에서 강화 |
| `order_items.*_snapshot` | 주문 시점 상품 정보 보존이 **비즈니스 요구** (이건 정규화 위반이 아닌 **시간 차원의 정규화** = temporal data) | Product 가 변경되어도 과거 주문 그대로 (의도) | N/A (정확히 의도한 동작) |

---

## 4.5 데이터 정합성 고려 사항

| 항목 | 처리 |
|---|---|
| **좋아요 중복** | `likes` UNIQUE 제약 + `INSERT ... ON CONFLICT DO NOTHING` (MySQL: `INSERT IGNORE`) |
| **좋아요 카운트 동시성** | atomic `UPDATE products SET like_count = like_count + 1` (애플리케이션이 값 읽고 계산 후 SET ×) |
| **재고 차감 동시성** | `UPDATE products SET stock = stock - ? WHERE id=? AND stock >= ?` → affected rows 0 이면 재고 부족 |
| **주문 ↔ 결제 ↔ 재고 일관성** | TX 분리 (시퀀스 2.2 참고) + 결제 실패 시 보상 트랜잭션. PENDING 장기 잔존은 스케줄러로 정리 |
| **브랜드 삭제 → 상품 캐스케이드** | soft delete (`status=DELETED`) 로 처리. 과거 주문은 `order_items` 스냅샷으로 무결 |
| **PG 콜백 중복** | `payments.pg_tx_id` UNIQUE 검사 후 처리 |
| **이메일 중복** | `users.email` UNIQUE (1주차 산출물) |

---

## 4.6 잠재 리스크 (4주차 동시성 챕터로 이어짐)

| ID | 리스크 | 현재 완화 | 향후 옵션 |
|---|---|---|---|
| R1 | 결제 실패 보상 누락 (서버 다운 등) | 시퀀스 보상 TX | PENDING 스케줄러, outbox 패턴 |
| R2 | `like_count` lost update | atomic UPDATE | Redis 카운터 + 주기 reconcile |
| R3 | PG 콜백 중복 수신 | `pg_tx_id` UNIQUE | 인입 이벤트 큐 도입 |
| R4 | 다중 상품 재고 차감 데드락 | productId ASC 정렬 락 순서 | row-level lock 명시화 |
| R5 | `likes_desc` 페이지 중복/누락 (정렬 키 변동) | (이번 단계 미처리) | keyset pagination |
| R6 | soft delete 후 같은 이름 재등록 시 UNIQUE 충돌 | (이번 설계 status 컬럼 없음) | UNIQUE 를 `(name, status)` 또는 functional index 로 회피 |

---

## 4.7 ERD 읽는 법 (핵심 포인트 3가지)

1. **`order_items.product_id` 는 "참조용" 일 뿐** — 표시는 스냅샷이 우선. 이 분리가 본 설계의 가장 중요한 의도
2. **`payments.order_id` 가 UNIQUE** 라는 점이 Order ↔ Payment 1:1 의 실제 강제. 클래스 다이어그램의 1:1 표기가 DB 레벨에서 어디서 보장되는지 확인
3. **`likes` UNIQUE `(user_id, product_id)`** 가 곧 멱등성의 본체. 애플리케이션 if-then 이 아니라 DB 가 보장
