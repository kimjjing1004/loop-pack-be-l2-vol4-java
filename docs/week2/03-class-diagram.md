# 03. 클래스 다이어그램

> 도메인 객체의 책임과 의존 방향을 표현. Controller / Repository 인프라 계층은 생략하고 **핵심 도메인 모델**만.

---

## 3.1 도메인 모델

```mermaid
classDiagram
    class User {
        Long id
        LoginId loginId
    }
    note for User "1주차 산출물. 본 설계에서는 ID 참조용으로만 등장."

    class Brand {
        Long id
        String name
        String description
        BrandStatus status
        +activate()
        +softDelete()
    }

    class Product {
        Long id
        Long brandId
        String name
        Money price
        Stock stock
        long likeCount
        String imageUrl
        ProductStatus status
        +decreaseStock(qty)
        +increaseStock(qty)
        +incrementLikeCount()
        +decrementLikeCount()
        +softDelete()
    }

    class Like {
        Long id
        Long userId
        Long productId
        Instant createdAt
    }

    class Order {
        Long id
        Long userId
        OrderStatus status
        Money totalPrice
        Instant orderedAt
        +markPaid()
        +markFailed()
        +totalAmount() Money
    }

    class OrderItem {
        Long id
        Long orderId
        Long productId
        String productNameSnapshot
        String brandNameSnapshot
        Money priceSnapshot
        String imageUrlSnapshot
        int quantity
    }

    class Payment {
        Long id
        Long orderId
        Money amount
        PaymentStatus status
        String pgTxId
        Instant paidAt
        +markSucceeded(pgTxId)
        +markFailed(reason)
    }

    class Money {
        long amount
        +plus(Money) Money
        +times(int) Money
    }

    class Stock {
        int quantity
        +decrease(int)
        +increase(int)
    }

    class BrandStatus {
        <<enumeration>>
        ACTIVE
        DELETED
    }

    class ProductStatus {
        <<enumeration>>
        ACTIVE
        SOLD_OUT
        DELETED
    }

    class OrderStatus {
        <<enumeration>>
        PENDING
        PAID
        FAILED
        CANCELLED
    }

    class PaymentStatus {
        <<enumeration>>
        REQUESTED
        SUCCEEDED
        FAILED
        CANCELLED
    }

    Brand "1" --o "N" Product : 보유
    User "1" --o "N" Like : 누적
    Product "1" --o "N" Like : 받음
    User "1" --o "N" Order : 주문 이력
    Order "1" *-- "N" OrderItem : 구성 (소유)
    Order "1" --o "1" Payment : 1:1
    Product ..> Money
    Product ..> Stock
    Order ..> Money
    OrderItem ..> Money
    Payment ..> Money
    Brand ..> BrandStatus
    Product ..> ProductStatus
    Order ..> OrderStatus
    Payment ..> PaymentStatus
```

---

## 3.2 도메인 책임과 응집

### Brand
- **책임**: 자기 자신의 상태 전이(`ACTIVE` ↔ `DELETED`)만.
- **하지 않는 것**: Product 컬렉션을 직접 보유하지 않음. 브랜드 삭제 시 상품 캐스케이드는 도메인 서비스(`BrandService`/`ProductService` 조합) 의 책임
- **이유**: Brand 가 N 개 Product 를 들고 다니면 단순 조회에서도 모두 로딩 → 성능·응집 모두 손해

### Product
- **책임**: 재고 변경(`decreaseStock`/`increaseStock`)과 좋아요 카운트 변경 모두 Product 의 메서드로
- **하지 않는 것**: 외부에서 `product.stock--` 처럼 직접 조작 불가 (캡슐화). 정렬·검색 조건은 Product 가 아닌 Repository/Service 의 책임
- **VO 흡수**: `Money`, `Stock` 으로 원시 타입 사용 차단 (음수 재고, 0원 등 도메인 위반 방어)
- **denormalized field**: `likeCount` 는 정렬 인덱스용. 변경은 atomic UPDATE 로 (3.4 응집도 체크 참고)

### Like
- **책임**: User × Product 의 관계 존재만 표현
- **비즈니스 규칙은 DB UNIQUE 제약**(`user_id, product_id`) 으로 표현 — 중복 좋아요 금지
- `created_at` 으로 "내가 좋아요 한 목록" 의 정렬 키 제공

### Order / OrderItem
- **Order 가 Aggregate Root**. OrderItem 은 Order 의 일부 (합성 관계 `*--`)
- OrderItem 은 **스냅샷 필드**(`*Snapshot`) 를 보유 — 주문 시점 상품 정보를 보존. Product 의 현재 정보가 바뀌어도 영향 없음
- **상태 전이는 Order 가 책임** (`markPaid`, `markFailed`). 외부에서 `order.status = ...` 불가
- `totalAmount()` 는 OrderItem 들의 합 (도메인 계산)

### Payment
- **Order 1:1**. 외부 결제 시스템(PG) 연동의 결과를 보관
- `pgTxId` 는 **외부 멱등키** — 콜백 중복 수신 시 방어용
- **상태(`REQUESTED`/`SUCCEEDED`/`FAILED`/`CANCELLED`) 만 책임**. 재고 차감/복원, Order 상태 변경은 PaymentService(애플리케이션 계층)가 Order/Product 도메인 서비스를 호출해서 진행
  - → Payment 도메인은 결제사 연동 관심사만 책임지고, 다른 도메인을 직접 변경하지 않음

### Money / Stock (VO)
- 1주차 LoginId/Email VO 패턴과 동일한 방향성
- 검증 책임(음수 차단, 0원 차단 등)을 흡수
- 동등성은 값 기반

---

## 3.3 의존 방향

```
        Brand
          ↑ (brand_id)
        Product ←─── Like (user_id, product_id)
          ↑              ↑
       (snapshot)        |
          |              |
       OrderItem ──── Order ─── Payment
                       ↑
                       └─── User (외부 참조)
```

- 도메인 의존이 **단방향** (브랜드 ← 상품 ← 좋아요/주문 → 결제)
- User 는 모든 사용자 행동 엔티티가 ID 로만 참조 (1주차 산출물과 결합도 최소)
- Payment 는 Order 가 알지만, **결제 도메인이 주문 도메인을 모르게** 유지 (1:1 의 주인이 Payment 측에 FK 보유)

---

## 3.4 응집도 체크 / 토의 포인트

| 의문 | 검토 | 결정 |
|---|---|---|
| Product 가 `stock` + `likeCount` 둘 다 가지는 게 응집도를 낮추지 않나? | 좋아요는 "상품 인기 신호" 라서 상품 컨텍스트 내에 두는 게 자연스러움. 외부 카운터 시스템으로 분리는 트래픽 증가 시 진화 옵션 | **현재는 Product 내부에 보유** |
| Order 가 Payment 정보를 직접 들고 다녀야 하나? | 결제 수단·재시도 확장 시 Order 가 비대해짐 | **Payment 별도 Aggregate, Order 는 status 만 가짐** |
| Brand 가 자신의 Product 컬렉션을 가져야 하나? | 단순 조회/CRUD 에서도 N+1, lazy/eager 고민 발생 | **컬렉션 없음. ID 참조만** |
| OrderItem 의 스냅샷이 너무 많지 않나? | 영수증/주문 상세가 Product 테이블에 의존하지 않게 하는 게 목적 | **표준(S2): name + brand + price + image + quantity** |

---

## 3.5 클래스 다이어그램에서 보이지 않는 책임 (참고)

| 책임 | 위치 |
|---|---|
| API 입력 검증·바인딩 | `*Controller` (interfaces 계층) |
| 트랜잭션 경계 | `*Service` (domain 계층) |
| 다중 도메인 조합 (예: Order 생성 시 Product 조회 + 재고 차감) | `*Facade` (application 계층) |
| 외부 PG 연동 어댑터 | `PaymentClient` (infrastructure 계층) |
| 데이터 영속화 | `*JpaRepository` (infrastructure 계층) |

> 1주차 User 도메인의 layered 구조(domain ↔ application ↔ interfaces ↔ infrastructure) 와 동일한 패턴을 유지.
