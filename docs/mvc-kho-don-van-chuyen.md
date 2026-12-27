# Mô hình MVC: tổng quan và nghiệp vụ của Tân

Trích giáo trình: Murach's Java Servlets and JSP, 3rd Edition (2014). Số trang là số in trên sách.

## 1. Tổng quan

Sách (chương 2, tr. 32–33, hình 2-2) chia ứng dụng thành ba phần. Model là các đối tượng nghiệp vụ, View là HTML và JSP, Controller là servlet. Lớp truy cập dữ liệu như `UserDB` đọc và ghi đối tượng nghiệp vụ.

```mermaid
flowchart LR
    B[Trình duyệt]
    subgraph Tomcat
        F[Filter<br/>đăng nhập, quyền, CSRF]
        subgraph Controller
            C[Servlet<br/>controller/]
        end
        subgraph View
            V[JSP<br/>WEB-INF/views/]
        end
        subgraph Model
            S[Service<br/>service/]
            E[Đối tượng nghiệp vụ<br/>model/, enums/]
            D[DAO<br/>dao/]
        end
    end
    DB[(PostgreSQL)]
    B -->|1. request| F --> C
    C -->|2. gọi nghiệp vụ| S
    S --> E
    S --> D
    D <-->|3. SQL| DB
    C -->|4. setAttribute + forward| V
    V -->|5. HTML| B
    C -.->|API trả JSON| B
```

| Khái niệm trong sách | Lớp trong dự án |
|---|---|
| Controller: `EmailListServlet` (tr. 33) | `AdminOrderServlet`, `AdminShipmentServlet`, `AdminInventoryServlet` |
| Business object: `User` | `Order`, `OrderItem`, `Shipment`, `InventoryItem` |
| Data access class: `UserDB` | `OrderDAO`, `ShipmentDAO`, `InventoryItemDAO` |
| View: `thanks.jsp` | `inventory.jsp`, `orders.jsp` |
| `ConnectionPool` và `context.xml` (tr. 400–405) | `util/ConnectionPool`, `META-INF/context.xml` |
| `ServletContextListener` (tr. 572–573) | `AppContextListener` |
| Filter (tr. 590–591) | `AuthenticationFilter`, `AuthorizationFilter`, `CsrfFilter` |

**Phần nhóm làm thêm so với sách.** Trong ví dụ của sách, servlet gọi thẳng `UserDB`. Dự án thêm lớp Service vì một lần xuất kho phải sửa nhiều bảng. Nếu từng DAO tự mở kết nối thì không rollback chung được. Service vẫn thuộc Model.

## 2. Nghiệp vụ của Tân

```mermaid
flowchart TB
    subgraph View
        V1[inventory.jsp + inventory.js]
        V2[orders.jsp + order-admin.js]
    end
    subgraph Controller
        C1[AdminInventoryServlet<br/>AdminInventoryViewServlet]
        C2[AdminOrderServlet<br/>AdminOrdersViewServlet]
        C3[AdminShipmentServlet]
    end
    subgraph Model
        S1[InventoryService]
        S2[OrderService]
        S3[ShipmentService]
        T[TransactionManager<br/>một Connection cho cả thao tác]
        D1[InventoryItemDAO<br/>InventoryAdjustmentDAO]
        D2[OrderDAO, OrderItemDAO<br/>OrderStatusHistoryDAO]
        D3[ShipmentDAO]
    end
    V1 --> C1 --> S1
    V2 --> C2 --> S2
    V2 --> C3 --> S3
    S2 -->|giữ, nhả| S1
    S3 -->|trừ| S1
    S1 & S2 & S3 --> T
    S1 --> D1
    S2 --> D2
    S3 --> D3
    CK[CheckoutService - Hưng] -->|createOrder, cùng Connection| S2
```

`orders.jsp` và `order-admin.js` là giao diện do nhóm push lên, gọi API của Tân.

### Trạng thái đơn và số tồn

```mermaid
stateDiagram-v2
    [*] --> PENDING: khách đặt, giữ hàng (reserved tăng)
    PENDING --> CONFIRMED
    CONFIRMED --> PROCESSING
    PROCESSING --> SHIPPED: xuất kho (on_hand và reserved cùng giảm)
    SHIPPED --> DELIVERED: tồn không đổi
    PENDING --> CANCELLED: nhả hàng (reserved giảm)
    CONFIRMED --> CANCELLED: nhả hàng
    PROCESSING --> CANCELLED: nhả hàng, hủy vận đơn chờ
```

`có thể bán = on_hand - reserved`

### Một lần xuất kho

```mermaid
sequenceDiagram
    actor N as Nhân viên
    participant C as AdminShipmentServlet
    participant S as ShipmentService
    participant I as InventoryService
    participant DB as PostgreSQL
    N->>C: POST target=SHIPPED
    C->>S: transition(shipmentId, SHIPPED, staffId)
    S->>DB: BEGIN
    S->>DB: SELECT đơn FOR UPDATE
    S->>DB: UPDATE shipments ... WHERE status=PENDING
    S->>DB: UPDATE orders ... WHERE status=PROCESSING
    loop từng SKU, theo thứ tự SKU
        S->>I: deduct(connection, variantId, quantity)
        I->>DB: UPDATE inventory_items ... WHERE đủ hàng
    end
    S->>DB: INSERT lịch sử, INSERT email_outbox
    alt mọi bước thành công
        S->>DB: COMMIT
        C-->>N: 200
    else một bước thất bại
        S->>DB: ROLLBACK
        C-->>N: 409, dữ liệu như ban đầu
    end
```
