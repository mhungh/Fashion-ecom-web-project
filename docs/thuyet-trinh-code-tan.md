# Thuyết trình code phần của Tân: Kho, Đơn hàng, Vận chuyển

Tài liệu đi từ nghiệp vụ, kiến trúc, từng file Java, đến luồng chạy từng dòng. Code trích từ nhánh `integration/tan-moc`. Số ở đầu mỗi dòng code là **số dòng thật trong file**, đã lược các dòng chú thích.

- Đoạn bắt đầu bằng **Nói:** là lời để đọc khi trình bày.
- Dấu ⭐ là phần bắt buộc nói. Phần còn lại để trả lời khi thầy hỏi.
- Đường dẫn Java tính từ `src/main/java/com/fashionstore/`.

## Mục lục

1. [Phạm vi và lịch trình bày](#1-phạm-vi-và-lịch-trình-bày)
2. [Nghiệp vụ](#2-nghiệp-vụ)
3. [Kiến trúc](#3-kiến-trúc)
4. [Model](#4-model-đối-tượng-tự-giữ-quy-tắc)
5. [DAO](#5-dao-câu-sql-có-điều-kiện)
6. [Service](#6-service-nơi-điều-phối-nghiệp-vụ)
7. [Controller](#7-controller-servlet)
8. [Bảy luồng chạy chi tiết](#8-bảy-luồng-chạy-chi-tiết)
9. [Hai người thao tác cùng lúc](#9-hai-người-thao-tác-cùng-lúc)
10. [Lỗi đi từ DB ra trình duyệt](#10-lỗi-đi-từ-db-ra-trình-duyệt)
11. [Kiểm thử](#11-kiểm-thử)
12. [Câu hỏi vấn đáp](#12-câu-hỏi-vấn-đáp)
13. [Giới hạn, nói thẳng khi được hỏi](#13-giới-hạn-nói-thẳng-khi-được-hỏi)

---

## 1. Phạm vi và lịch trình bày

### Các file của Tân

| Lớp | File | Việc |
|---|---|---|
| Controller | `controller/admin/AdminOrderServlet` | API xem và đổi trạng thái đơn |
| | `controller/admin/AdminShipmentServlet` | API tạo và đổi trạng thái vận đơn |
| | `controller/admin/AdminInventoryServlet` | API xem và điều chỉnh tồn |
| | `AdminOrdersViewServlet`, `AdminInventoryViewServlet`, `AdminShipmentsViewServlet` | Mở trang JSP |
| Service | `service/OrderService` | Tạo đơn, xác nhận, chuẩn bị, hủy |
| | `service/ShipmentService` | Tạo vận đơn, xuất kho, giao |
| | `service/InventoryService` | Giữ, nhả, trừ, điều chỉnh tồn |
| | `StaffServices`, `CommonValidation` | Ghép đối tượng, kiểm tra dùng chung |
| DAO | `OrderDAO`, `OrderItemDAO`, `OrderStatusHistoryDAO` | SQL của đơn |
| | `ShipmentDAO`, `InventoryItemDAO`, `InventoryAdjustmentDAO` | SQL của vận đơn và kho |
| Model | `Order`, `OrderItem`, `OrderStatusHistory`, `Shipment`, `InventoryItem` | Đối tượng nghiệp vụ |
| Enum | `OrderStatus`, `ShipmentStatus` | Danh sách trạng thái |

### Phần dùng chung hoặc của bạn khác mà code này gọi tới

`TransactionManager`, `ConnectionPool`, bốn filter, `CheckoutService` (gọi `createOrder`), `PaymentDAO` và `PaymentService`, `EmailOutboxDAO`. Khi trình bày, nói rõ đây là điểm nối, không nhận là phần mình viết.

### Lịch 15 phút

| Phút | Nội dung | File mở trên màn hình |
|---|---|---|
| 0–2 | Nghiệp vụ, hai con số của kho | Mục 2 |
| 2–4 | Kiến trúc và đường đi của một request | Mục 3 |
| 4–5 | Model tự giữ quy tắc | `Order.java`, `InventoryItem.java` |
| 5–6 | Servlet mỏng | `AdminShipmentServlet.java` |
| 6–11 | Xuất kho từng dòng | `ShipmentService.java`, `InventoryService.java`, `InventoryItemDAO.java` |
| 11–12 | Transaction | `TransactionManager.java` |
| 12–14 | Hai người bấm cùng lúc | Mục 9 |
| 14–15 | Kiểm thử và giới hạn | `StaffOrderChecks.java` |

Nếu chỉ có 8 phút: bỏ phần Model riêng và rút phần kiến trúc còn một phút.

---

## 2. Nghiệp vụ

### ⭐ 2.1. Kho có hai con số

| Cột | Ý nghĩa |
|---|---|
| `on_hand` | Số hàng đang nằm trong kho |
| `reserved` | Số hàng đã có người đặt nhưng chưa xuất |

`available = on_hand - reserved` là số còn bán được. Giá trị này được tính, không lưu thành cột.

| Thao tác | Khi nào | `on_hand` | `reserved` | `available` |
|---|---|---|---|---|
| `reserve` | Khách đặt đơn | giữ nguyên | tăng | giảm |
| `release` | Hủy trước khi xuất | giữ nguyên | giảm | tăng |
| `deduct` | Xuất kho | giảm | giảm | giữ nguyên |
| `adjust` | Nhân viên nhập hoặc kiểm kho | đổi theo delta | giữ nguyên | đổi theo delta |

> **Nói:** Kho của em có hai con số. on_hand là hàng đang có thật trong kho. reserved là hàng đã có người đặt nhưng chưa gửi đi. Khi khách đặt đơn, hàng vẫn nằm trên kệ, nên em chỉ tăng reserved. Đến lúc xuất kho thì em mới trừ cả hai. Nhờ vậy khách sau không mua được phần hàng đã có người đặt.

### ⭐ 2.2. Trạng thái đơn hàng

```mermaid
stateDiagram-v2
    [*] --> PENDING: khách đặt, reserve
    PENDING --> CONFIRMED: nhân viên xác nhận
    CONFIRMED --> PROCESSING: bắt đầu chuẩn bị
    PROCESSING --> SHIPPED: xuất kho, deduct
    SHIPPED --> DELIVERED: giao thành công
    PENDING --> CANCELLED: release
    CONFIRMED --> CANCELLED: release
    PROCESSING --> CANCELLED: release
```

### 2.3. Trạng thái vận đơn

```mermaid
stateDiagram-v2
    [*] --> PENDING: tạo vận đơn
    PENDING --> SHIPPED: xuất kho
    SHIPPED --> IN_TRANSIT
    SHIPPED --> DELIVERED
    SHIPPED --> FAILED
    IN_TRANSIT --> DELIVERED
    IN_TRANSIT --> FAILED
    FAILED --> IN_TRANSIT: giao lại, không trừ kho
    PENDING --> CANCELLED: chỉ khi hủy cả đơn
```

**Vì sao tách hai bộ trạng thái?** Giao thất bại rồi giao lại là chuyện của vận đơn. Trong lúc đó đơn hàng vẫn là `SHIPPED`, vì hàng đã rời kho.

### 2.4. Quy tắc nghiệp vụ và nơi viết trong code

| # | Quy tắc | Nơi kiểm tra |
|---|---|---|
| 1 | Không bán quá số còn bán được | `InventoryItem.reserve`, `InventoryItemDAO.reserve` |
| 2 | Đơn không nhảy cóc trạng thái | `Order.requireStatus` |
| 3 | Đã xuất kho thì không hủy được | `Order.cancel`, `OrderService.cancel` |
| 4 | Chỉ đơn `PROCESSING` mới tạo được vận đơn | `ShipmentService.create` |
| 5 | Mỗi đơn tối đa một vận đơn | `ShipmentService.create` và `UNIQUE(order_id)` trong DB |
| 6 | Chỉ trừ kho ở lần `PENDING` sang `SHIPPED` | `ShipmentService.transition` |
| 7 | Mỗi lần đổi trạng thái đơn có một dòng lịch sử | `OrderStatusHistoryDAO.append` |
| 8 | Giao xong không tự đánh dấu đã thu tiền COD | `ShipmentService.deliver` không gọi Payment |
| 9 | Gửi lại yêu cầu điều chỉnh tồn không cộng hai lần | `InventoryAdjustmentDAO` |

---

## 3. Kiến trúc

### ⭐ 3.1. Các lớp

```mermaid
flowchart TB
    B[Trình duyệt<br/>orders.jsp, order-admin.js] -->|HTTP JSON| F
    F[4 filter<br/>lỗi, đăng nhập, vai trò, CSRF] --> C
    C[Controller<br/>AdminShipmentServlet] --> S
    subgraph MODEL [Model]
        S[Service<br/>ShipmentService] --> S2[InventoryService]
        S --> M[Đối tượng<br/>Order, Shipment, InventoryItem]
        S --> D[DAO<br/>OrderDAO, ShipmentDAO, ...]
        S2 --> D
    end
    S -.->|mở giao dịch| T[TransactionManager]
    T -.->|mượn kết nối| P[ConnectionPool]
    D -->|SQL| DB[(PostgreSQL)]
```

| Lớp | Được làm | Không được làm |
|---|---|---|
| Servlet | Đọc request, gọi service, trả JSON hoặc JSP | Viết SQL, tự quyết quy tắc |
| Service | Mở giao dịch, ghép các bước nghiệp vụ | Biết về `HttpServletRequest` |
| Model | Kiểm tra dữ liệu của chính nó | Truy cập DB |
| DAO | Chạy SQL trên `Connection` được truyền vào | `commit`, `rollback`, đóng `Connection` |

> **Nói:** Em làm theo mô hình MVC. Servlet là controller, chỉ nhận yêu cầu và trả kết quả. Model gồm đối tượng nghiệp vụ, service và DAO. View là JSP và JavaScript. Trong ví dụ của giáo trình Murach, servlet gọi thẳng lớp UserDB. Nhóm em thêm lớp service ở giữa, vì một lần xuất kho phải ghi nhiều bảng và cần một nơi giữ chung một giao dịch.

Nguồn: Murach's Java Servlets and JSP, 3rd Edition. MVC ở tr. 32–33, `ConnectionPool` ở tr. 400–405.

### 3.2. Lúc ứng dụng khởi động

`config/AppContextListener.java`:

```java
// config/AppContextListener.java
 25  ConnectionPool pool = ConnectionPool.getInstance();
 27  try (Connection c = pool.getConnection()) {
 28      if (!c.isValid(5)) throw new SQLException("Connection validation failed");
 30      try (var statement = c.prepareStatement("SELECT 1 FROM email_outbox WHERE false");
 31           var ignored = statement.executeQuery()) { }
 32  } catch (SQLException e) {
 33      throw new IllegalStateException("Cannot connect to jdbc/fashionstore", e);
 34  }
 37  TransactionManager tx = new TransactionManager(pool);
 38  var context = event.getServletContext();
 39  context.setAttribute(TRANSACTION_MANAGER_KEY, tx);
```


1. Tomcat đọc `META-INF/context.xml`, tạo pool kết nối.
2. `ConnectionPool.getInstance()` tìm pool đó qua JNDI, chỉ tạo một lần.
3. Tạo một `TransactionManager` rồi đặt vào `ServletContext`. Mọi servlet lấy chung đối tượng này.

### 3.3. Ghép đối tượng: `StaffServices`

```java
// service/StaffServices.java
 10  public static InventoryService inventory(TransactionManager tx) {
 11      return new InventoryService(new InventoryItemDAO(), tx);
 12  }
 14  public static OrderService orders(TransactionManager tx) {
 15      return new OrderService(new OrderDAO(), new OrderItemDAO(), new OrderStatusHistoryDAO(),
 16              new ShipmentDAO(), inventory(tx), tx);
 17  }
 19  public static ShipmentService shipments(TransactionManager tx) {
 20      return new ShipmentService(new ShipmentDAO(), new OrderDAO(), new OrderItemDAO(),
 21              new OrderStatusHistoryDAO(), inventory(tx), tx);
 22  }
```


`OrderService` và `ShipmentService` nhận DAO qua constructor. Đây là **dependency injection viết tay**, không dùng Spring. Trước đây bốn servlet đều lặp lại đoạn `new ...DAO()`, nay gom về một chỗ.

### ⭐ 3.4. Transaction: `TransactionManager`

```java
// util/TransactionManager.java
 24      public <T> T inTransaction(Work<T> work) {
 26          try (Connection connection = pool.getConnection()) {
 28              connection.setAutoCommit(false);
 29              try {
 31                  T result = work.run(connection);
 33                  connection.commit();
 35                  return result;
 37              } catch (Throwable failure) {
 38                  try {
 40                      connection.rollback();
 42                  } catch (SQLException | RuntimeException rollbackFailure) {
 44                      failure.addSuppressed(rollbackFailure);
 48                      try { connection.abort(Runnable::run); }
 50                      catch (SQLException | RuntimeException abortFailure) { failure.addSuppressed(abortFailure); }
 51                  }
 53                  if (failure instanceof RuntimeException runtime) throw runtime;
 55                  if (failure instanceof Error error) throw error;
 57                  throw new DataAccessException("Transaction failed; do not retry a potentially committed write blindly", failure);
 58              }
 61          } catch (SQLException e) {
 63              throw new DataAccessException("Database connection or transaction cleanup failed", e);
 64          }
 65      }
 66  }
```


| Dòng | Giải thích |
|---|---|
| 24 | `Work<T>` là một hàm nhận `Connection` và trả kết quả. Service truyền vào dạng `c -> { ... }` |
| 26 | `try-with-resources` mượn kết nối, ra khỏi khối thì tự trả về pool |
| 28 | Tắt auto-commit. Từ đây các câu SQL chưa được chốt |
| 31 | Chạy toàn bộ nghiệp vụ trên cùng một `connection` |
| 33 | Mọi bước xong mới `commit` |
| 37–40 | Có bất kỳ lỗi nào thì `rollback` |
| 48 | Nếu rollback cũng lỗi thì bỏ hẳn kết nối đó, không trả lại pool |
| 53 | Ném lại đúng lỗi ban đầu để tầng trên trả đúng mã HTTP |

> **Nói:** Đây là lớp giúp nhiều câu SQL cùng thành công hoặc cùng bị hủy. Service đưa cho nó một đoạn việc. Nó mượn kết nối, tắt auto-commit, chạy đoạn việc đó, xong hết thì commit. Nếu giữa chừng có ngoại lệ, nó rollback. Vì vậy trong service, muốn hủy toàn bộ thao tác thì em chỉ cần throw một exception.

### 3.5. Bốn filter chạy trước servlet

Thứ tự khai báo trong `web.xml`, áp dụng cho `/api/admin/*`:

| Thứ tự | Filter | Chặn khi | Mã |
|---|---|---|---|
| 1 | `ErrorHandlingFilter` | Bọc ngoài, bắt exception | theo loại lỗi |
| 2 | `AuthenticationFilter` | Chưa đăng nhập, hoặc tài khoản đã bị khóa | 401 |
| 3 | `AuthorizationFilter` | Sai vai trò | 403 |
| 4 | `CsrfFilter` | POST thiếu hoặc sai `X-CSRF-Token` | 403 |

| Đường dẫn | ADMIN | SALES_STAFF | INVENTORY_STAFF |
|---|---|---|---|
| `/api/admin/orders`, `/orders/view` | có | có | không |
| `/api/admin/inventory`, `/inventory/view` | có | không | có |
| `/api/admin/shipments`, `/shipments/view` | có | có | có |

Đường dẫn chưa khai báo thì `rolesFor` trả `Set.of()`, tức là từ chối tất cả.

---

## 4. Model: đối tượng tự giữ quy tắc

### ⭐ 4.1. `model/Order.java`

**Dữ liệu.** Tiền được gom vào record `Amounts`, thông tin nhận hàng vào `DeliverySnapshot`. Chỉ `status` và `items` thay đổi được, các trường khác là `final`.

**Chuyển trạng thái:**

```java
// model/Order.java
 98  public void confirm() { requireStatus(OrderStatus.PENDING); status = OrderStatus.CONFIRMED; }
 99  public void startProcessing() { requireStatus(OrderStatus.CONFIRMED); status = OrderStatus.PROCESSING; }
100  public void markShipped() { requireStatus(OrderStatus.PROCESSING); status = OrderStatus.SHIPPED; }
101  public void markDelivered() { requireStatus(OrderStatus.SHIPPED); status = OrderStatus.DELIVERED; }
103  public void cancel(String reason) {
104      if (reason == null || reason.isBlank()) throw new IllegalArgumentException("Cần nhập lý do hủy");
105      if (status != OrderStatus.PENDING && status != OrderStatus.CONFIRMED && status != OrderStatus.PROCESSING)
106          throw new IllegalStateException("Không hủy được đơn đang ở trạng thái " + status);
107      status = OrderStatus.CANCELLED;
108  }
```

```java
// model/Order.java
120  private void requireStatus(OrderStatus expected) {
121      if (status != expected) throw new IllegalStateException("Không chuyển được trạng thái đơn từ " + status);
122  }
```


- Mỗi hàm chỉ chấp nhận một trạng thái nguồn. `confirm()` đòi `PENDING`, `startProcessing()` đòi `CONFIRMED`.
- Không có `setStatus()`. Code bên ngoài không thể gán trạng thái tùy ý.
- Sai thì ném `IllegalStateException`. Model không biết về HTTP, service sẽ đổi lỗi này thành 409.

**Kiểm tra tiền:**

```java
// model/Order.java
110  public static BigDecimal calculatePayableAmount(BigDecimal subtotal, BigDecimal discount, BigDecimal shippingFee) {
111      Objects.requireNonNull(subtotal, "subtotal");
112      Objects.requireNonNull(discount, "discount");
113      Objects.requireNonNull(shippingFee, "shippingFee");
114      if (subtotal.signum() < 0 || discount.signum() < 0 || discount.compareTo(subtotal) > 0
115              || shippingFee.signum() < 0)
116          throw new IllegalArgumentException("Số tiền của đơn không hợp lệ");
117      return subtotal.subtract(discount).add(shippingFee);
118  }
```

```java
// model/Order.java
124  private record Amounts(BigDecimal subtotal, BigDecimal discount, BigDecimal shippingFee, BigDecimal total) {
125      private Amounts {
126          if (total == null || total.compareTo(calculatePayableAmount(subtotal, discount, shippingFee)) != 0)
127              throw new IllegalArgumentException("Tổng tiền không khớp các khoản của đơn");
128      }
129  }
```


- Dùng `BigDecimal`, vì `double` không biểu diễn chính xác số thập phân.
- So sánh bằng `compareTo`, vì `equals` coi 10.0 và 10.00 là khác nhau.
- Constructor của `Amounts` tính lại tổng. Tổng sai thì không tạo được đối tượng `Order`.

**Vì sao lưu tên, số điện thoại, địa chỉ ngay trong đơn?** Khách có thể sửa địa chỉ sau khi đặt. Đơn cũ phải giữ thông tin lúc mua. Cách này gọi là **snapshot**. `OrderItem` cũng giữ tên, màu, cỡ, giá lúc mua.

> **Nói:** Lớp Order không có hàm setStatus. Muốn đổi trạng thái phải gọi confirm, startProcessing, markShipped. Mỗi hàm tự kiểm tra trạng thái hiện tại. Nhờ vậy quy tắc nằm ở một chỗ, servlet hay service đều không bỏ qua được.

### ⭐ 4.2. `model/InventoryItem.java`

```java
// model/InventoryItem.java
 51  public int available() { return onHand - reserved; }
 52  public int getAvailable() { return available(); }  // Cho phép JSP đọc item.available và Jackson xuất trường available.
 54  public void reserve(int quantity) {
 55      requirePositive(quantity);
 56      if (available() < quantity) throw new IllegalStateException("Không đủ hàng để bán");
 57      reserved += quantity;
 58  }
 60  public void release(int quantity) {
 61      requirePositive(quantity);
 62      if (reserved < quantity) throw new IllegalStateException("Số đang giữ không đủ để nhả");
 63      reserved -= quantity;
 64  }
```

```java
// model/InventoryItem.java
 73  public void adjustOnHand(int delta) {
 74      if (delta == 0) throw new IllegalArgumentException("Chênh lệch phải khác 0");
 75      long updated = (long) onHand + delta;
 76      if (updated < reserved || updated > Integer.MAX_VALUE)
 77          throw new IllegalStateException("Tồn mới thấp hơn số đang giữ hoặc vượt mức cho phép");
 78      onHand = (int) updated;
 79  }
 81  public void deduct(int quantity) {
 82      requirePositive(quantity);
 83      if (reserved < quantity || onHand < quantity)
 84          throw new IllegalStateException("Số đang giữ không đủ để xuất kho");
 85      onHand -= quantity;
 86      reserved -= quantity;
 87  }
 89  private static void requirePositive(int quantity) {
 90      if (quantity <= 0) throw new IllegalArgumentException("Số lượng phải lớn hơn 0");
 91  }
 93  private static void validateStock(int onHand, int reserved) {
 94      if (onHand < 0 || reserved < 0 || reserved > onHand)
 95          throw new IllegalArgumentException("Stock must satisfy 0 <= reserved <= onHand");
```


- Luôn giữ điều kiện `0 <= reserved <= onHand`. Constructor cũng kiểm tra điều này (dòng 20).
- Dòng 75 ép sang `long` trước khi cộng để không bị tràn `int`.
- Dòng 76: không cho giảm tồn xuống dưới số đã giữ. Ví dụ tồn 3, đang giữ 2 thì chỉ giảm được 1.

### 4.3. `model/OrderItem.java`

```java
// model/OrderItem.java
 11  public static final java.util.Comparator<OrderItem> STOCK_LOCK_ORDER =
 12          java.util.Comparator.comparing(OrderItem::sku).thenComparingLong(OrderItem::variantId);
```

```java
// model/OrderItem.java
 68  public BigDecimal lineTotal() { return calculateLineTotal(unitPrice, quantity); }
 70  public static BigDecimal calculateLineTotal(BigDecimal price, int quantity) {
 71      if (price == null || price.signum() < 0 || quantity <= 0)
 72          throw new IllegalArgumentException("Giá không được âm và số lượng phải lớn hơn 0");
 73      return price.multiply(BigDecimal.valueOf(quantity));
 74  }
```


- Mọi trường đều `final`: dòng hàng đã mua thì không sửa.
- `lineTotal` được tính từ giá và số lượng.
- `STOCK_LOCK_ORDER` quy định thứ tự khóa kho, xem mục 9.4.

### 4.4. `model/Shipment.java`

```java
// model/Shipment.java
 57  public void changeStatus(ShipmentStatus target) {
 58      if (target == null || !isAllowed(status, target))
 59          throw new IllegalStateException("Vận đơn không chuyển được sang trạng thái này");
 60      status = target;
 61  }
 63  public static boolean isAllowed(ShipmentStatus from, ShipmentStatus to) {
 64      return (from == ShipmentStatus.PENDING
 65                  && (to == ShipmentStatus.SHIPPED || to == ShipmentStatus.CANCELLED))
 66              || (from == ShipmentStatus.SHIPPED
 67                  && (to == ShipmentStatus.IN_TRANSIT || to == ShipmentStatus.DELIVERED || to == ShipmentStatus.FAILED))
 68              || (from == ShipmentStatus.IN_TRANSIT
 69                  && (to == ShipmentStatus.DELIVERED || to == ShipmentStatus.FAILED))
 70              || (from == ShipmentStatus.FAILED && to == ShipmentStatus.IN_TRANSIT);
 71  }
```


`isAllowed` là bảng chuyển trạng thái viết bằng điều kiện. Cặp nào không liệt kê thì bị từ chối. Ví dụ `DELIVERED` không đi tiếp được đâu nữa.

### 4.5. `model/OrderStatusHistory.java`

Một dòng nhật ký: từ trạng thái nào, sang trạng thái nào, ai làm, lý do, lúc nào. `fromStatus` là null ở dòng đầu tiên. `changedByStaffId` là null khi hệ thống tự ghi, ví dụ lúc khách đặt đơn.

---

## 5. DAO: câu SQL có điều kiện

Quy ước chung của mọi DAO trong phần này:

- Tham số đầu tiên là `Connection c` do service truyền vào.
- `PreparedStatement` và `ResultSet` nằm trong `try-with-resources` nên tự đóng.
- Giá trị đi qua dấu `?`, tránh SQL injection.
- Hàm ghi trả `executeUpdate() == 1`. `false` nghĩa là không có dòng nào thỏa điều kiện.

### ⭐ 5.1. `dao/InventoryItemDAO.java`

```java
// dao/InventoryItemDAO.java
 81  public boolean reserve(Connection c, long variantId, int quantity) throws SQLException {
 83      if (quantity <= 0 || !lockSellable(c,variantId)) return false;
 85      return update(c, "UPDATE inventory_items SET reserved=reserved+?, updated_at=now() " +
 87              "WHERE variant_id=? AND on_hand-reserved>=?", quantity, variantId, quantity);
 88  }
 91  public boolean release(Connection c, long variantId, int quantity) throws SQLException {
 93      if (quantity <= 0) return false;
 95      return update(c, "UPDATE inventory_items SET reserved=reserved-?, updated_at=now() " +
 97              "WHERE variant_id=? AND reserved>=?", quantity, variantId, quantity);
 98  }
101  public boolean deduct(Connection c, long variantId, int quantity) throws SQLException {
103      if (quantity <= 0) return false;
105      return update(c, "UPDATE inventory_items SET on_hand=on_hand-?, reserved=reserved-?, updated_at=now() " +
107              "WHERE variant_id=? AND on_hand>=? AND reserved>=?", ps -> {
109          ps.setInt(1, quantity); ps.setInt(2, quantity); ps.setLong(3, variantId);
111          ps.setInt(4, quantity); ps.setInt(5, quantity);
112      });
113  }
```


**Đọc câu `deduct`:**

| Phần | Ý nghĩa |
|---|---|
| `SET on_hand=on_hand-?, reserved=reserved-?` | Trừ hai cột trong cùng một câu lệnh |
| `WHERE variant_id=?` | Đúng một biến thể, ví dụ áo đen cỡ M |
| `AND on_hand>=? AND reserved>=?` | Chỉ trừ khi đủ hàng |

Dòng 107–112 gắn năm dấu `?`. Hàm `update` ở dòng 141 nhận phần gắn tham số dưới dạng lambda `Binder`, để không phải lặp lại `prepareStatement` và `executeUpdate`.

**Vì sao phải kiểm tra trong `WHERE`?** Nếu chỉ `SELECT` lên Java, so sánh, rồi `UPDATE`, thì giữa hai câu lệnh có thể có người khác đã lấy mất hàng. Đặt điều kiện trong `UPDATE` thì PostgreSQL kiểm tra đúng lúc ghi.

**`reserve` có thêm `lockSellable`:**

```java
// dao/InventoryItemDAO.java
 61  private boolean lockSellable(Connection c,long variantId) throws SQLException {
 63      try (PreparedStatement s=c.prepareStatement(
 65              "SELECT p.id FROM products p JOIN product_variants v ON v.product_id=p.id WHERE v.id=? AND p.active FOR SHARE OF p")) {
 67          s.setLong(1,variantId);
 69          try(ResultSet r=s.executeQuery()){if(!r.next())return false;}
 70      }
 72      try (PreparedStatement s=c.prepareStatement("SELECT id FROM product_variants WHERE id=? AND active FOR SHARE")) {
 74          s.setLong(1,variantId);
 76          try(ResultSet r=s.executeQuery()){return r.next();}
 77      }
 78  }
```


`FOR SHARE` giữ khóa đọc trên sản phẩm và biến thể. Quản trị viên muốn tắt bán đúng lúc khách đang đặt thì phải chờ. `release` và `deduct` không cần bước này: hàng đã giữ vẫn được nhả hoặc xuất dù sản phẩm đã ngừng bán.

**`adjustOnHand`:**

```java
// dao/InventoryItemDAO.java
116  public boolean adjustOnHand(Connection c, long variantId, int delta) throws SQLException {
118      try (PreparedStatement ps = c.prepareStatement(
120              "UPDATE inventory_items SET on_hand=on_hand+?, updated_at=now() " +
122                      "WHERE variant_id=? AND on_hand::bigint+? BETWEEN reserved AND 2147483647")) {
124          ps.setInt(1, delta); ps.setLong(2, variantId); ps.setInt(3, delta);
126          return ps.executeUpdate() == 1;
127      }
128  }
```


`BETWEEN reserved AND 2147483647`: tồn mới không được nhỏ hơn số đang giữ và không vượt kiểu `int`.

### ⭐ 5.2. `dao/OrderDAO.java`

```java
// dao/OrderDAO.java
 60  private Order find(Connection c, long id, boolean lock) throws SQLException {
 62      String sql = "SELECT " + COLUMNS + " FROM orders WHERE id=?" + (lock ? " FOR UPDATE" : "");
 65      try (PreparedStatement ps = c.prepareStatement(sql)) {
 67          ps.setLong(1, id);
 69          try (ResultSet rs = ps.executeQuery()) { return rs.next() ? map(rs) : null; }
 70      }
 71  }
```

```java
// dao/OrderDAO.java
 94  public boolean transition(Connection c, long id, OrderStatus from, OrderStatus to) throws SQLException {
 96      try (PreparedStatement ps = c.prepareStatement(
 98              "UPDATE orders SET status=?, updated_at=now() WHERE id=? AND status=?")) {
100          ps.setString(1, to.name()); ps.setLong(2, id); ps.setString(3, from.name());
102          return ps.executeUpdate() == 1;
103      }
104  }
```


- `findById` chỉ đọc. `findByIdForUpdate` thêm `FOR UPDATE` để khóa dòng đơn cho đến khi commit hoặc rollback.
- `transition` có `AND status=?`. Trạng thái trong DB phải còn đúng như lúc mình đọc.
- `insert` (dòng 22–45) dùng `RETURNING id` để lấy khóa chính ngay sau khi thêm.
- `map` (dòng 107): `rs.getLong` trả 0 khi cột là NULL, nên phải gọi `rs.wasNull()` ngay sau đó.

### 5.3. `dao/ShipmentDAO.java`

```java
// dao/ShipmentDAO.java
 74  public boolean transition(Connection c, long id, ShipmentStatus from, ShipmentStatus to) throws SQLException {
 76      String times = to == ShipmentStatus.SHIPPED ? ", shipped_at=COALESCE(shipped_at,now())"
 78              : to == ShipmentStatus.DELIVERED ? ", delivered_at=now()" : "";
 80      try (PreparedStatement ps = c.prepareStatement(
 82              "UPDATE shipments SET status=?,updated_at=now()" + times + " WHERE id=? AND status=?")) {
 84          ps.setString(1, to.name()); ps.setLong(2, id); ps.setString(3, from.name());
 86          return ps.executeUpdate() == 1;
 87      }
 88  }
```


Giống `OrderDAO.transition`, thêm giờ xuất hoặc giờ giao. Biến `times` chỉ nhận các chuỗi viết sẵn trong code, không ghép dữ liệu người dùng, nên không có SQL injection.

### 5.4. `OrderItemDAO` và `OrderStatusHistoryDAO`

- `OrderItemDAO.insert` ghi snapshot của từng dòng hàng. `findByOrder` đọc lại để hiển thị, hủy hoặc xuất.
- `OrderStatusHistoryDAO` chỉ có `append` và `findByOrder`. Không có hàm sửa hay xóa, nên lịch sử chỉ được ghi thêm.
- Cả hai ném `SQLException` nếu không ghi đúng một dòng. Lỗi này làm rollback cả giao dịch.

### 5.5. `dao/InventoryAdjustmentDAO.java`

```java
// dao/InventoryAdjustmentDAO.java
 12  public boolean insert(Connection c, UUID requestId, long variantId, int delta, Long staffId, String reason) throws SQLException {
 13      try (PreparedStatement ps = c.prepareStatement(
 14              "INSERT INTO inventory_adjustment_requests(request_id,variant_id,delta,staff_id,reason) VALUES (?,?,?,?,?) " +
 15                      "ON CONFLICT (request_id) DO NOTHING")) {
 16          ps.setObject(1, requestId); ps.setLong(2, variantId); ps.setInt(3, delta);
 17          ps.setObject(4, staffId, Types.BIGINT); ps.setString(5, reason);
 18          return ps.executeUpdate() == 1;
 19      }
 20  }
```


Mỗi dòng còn lưu `staff_id` và `reason` (V012), nên biết ai chỉnh và vì sao. Trang Tồn kho hiện 30 lần gần nhất.

`request_id` là khóa chính. Gửi lại cùng mã thì `ON CONFLICT DO NOTHING` không thêm dòng, hàm trả `false`.

---

## 6. Service: nơi điều phối nghiệp vụ

### ⭐ 6.1. `service/ShipmentService.java`

#### Tạo vận đơn

```java
// service/ShipmentService.java
 47  public Shipment create(long orderId, String carrier, String tracking) {
 49      String cleanCarrier = CommonValidation.required(carrier, "Đơn vị vận chuyển", 100);
 51      String cleanTracking = CommonValidation.required(tracking, "Mã vận đơn", 150);
 53      return transactions.inTransaction(c -> {
 55          Order order = requireOrder(c, orderId);
 57          if (order.status() != OrderStatus.PROCESSING)
 59              throw new ConflictException("Chỉ tạo vận đơn khi đơn đang chuẩn bị");
 61          if (shipments.findByOrder(c, orderId) != null)
 63              throw new ConflictException("Đơn đã có vận đơn");
 64          try {
 66              long id = shipments.insert(c, orderId, cleanCarrier, cleanTracking);
 68              return shipments.findById(c, id);
 70          } catch (SQLException e) {
 72              if ("23505".equals(e.getSQLState())) throw new ConflictException("Đơn đã có vận đơn");
 74              throw e;
 75          }
 76      });
 77  }
```


| Dòng | Việc |
|---|---|
| 49–51 | Kiểm tra đầu vào trước khi mở giao dịch |
| 55 | Khóa đơn. Không ai hủy được đơn này trong lúc tạo vận đơn |
| 57 | Đơn phải là `PROCESSING` |
| 61 | Đơn chưa có vận đơn |
| 66–68 | Thêm vận đơn `PENDING`, đọc lại để trả về. Bước này **chưa trừ kho** |
| 72 | Mã `23505` của PostgreSQL là trùng giá trị duy nhất. Đây là lớp chặn cuối ở DB |

#### Đổi trạng thái vận đơn

```java
// service/ShipmentService.java
 80  public Shipment transition(long shipmentId, ShipmentStatus target, long actor, String reason) {
 82      if (target == null) throw new ValidationException("Thiếu trạng thái cần chuyển tới");
 84      return transactions.inTransaction(c -> {
 86          Shipment current = shipments.findById(c, shipmentId);
 88          if (current == null) throw new NotFoundException("Không tìm thấy vận đơn");
 90          Order order = requireOrder(c, current.orderId()); // lock order before side effects
 91          if (target == ShipmentStatus.CANCELLED)
 92              throw new ConflictException("Muốn hủy vận đơn chờ thì hủy đơn hàng");
 93          ShipmentStatus from = current.status();
 94          try {
 95              current.changeStatus(target);
 96          } catch (IllegalStateException e) {
 97              throw new ConflictException("Vận đơn không chuyển được sang trạng thái này");
 98          }
100          if (from == ShipmentStatus.PENDING && target == ShipmentStatus.SHIPPED) {
102              dispatch(c, current, order, from, actor, reason);
104          } else if (target == ShipmentStatus.DELIVERED) {
106              deliver(c, current, order, from, actor, reason);
108          } else {
111              changeShipment(c, current.id(), from, target);
112          }
114          return shipments.findById(c, shipmentId);
115      });
116  }
```


| Dòng | Việc |
|---|---|
| 82 | Thiếu trạng thái đích thì báo 400, chưa đụng tới DB |
| 84 | Mở giao dịch. Mọi việc bên trong dùng chung `c` |
| 86 | Đọc vận đơn để biết nó thuộc đơn nào |
| 90 | **Khóa dòng đơn hàng** bằng `FOR UPDATE` |
| 91 | Không cho hủy lẻ vận đơn. Phải hủy cả đơn |
| 93–98 | Giữ lại trạng thái cũ, rồi nhờ model kiểm tra bước chuyển |
| 100 | Đúng cặp `PENDING` sang `SHIPPED` mới vào `dispatch`, là nơi trừ kho |
| 104 | Giao thành công thì vào `deliver` |
| 111 | Các bước còn lại chỉ đổi vận đơn, không đụng tới kho |
| 114 | Đọc lại dữ liệu mới để trả về |

#### ⭐ Xuất kho: `dispatch`

```java
// service/ShipmentService.java
119  private void dispatch(Connection c, Shipment shipment, Order order, ShipmentStatus shipmentFrom,
120                        long actor, String reason) throws SQLException {
123      changeShipment(c, shipment.id(), shipmentFrom, ShipmentStatus.SHIPPED);
125      try {
126          order.markShipped();
127      } catch (IllegalStateException e) {
128          throw new ConflictException("Chỉ xuất kho khi đơn đang chuẩn bị");
129      }
130      if (!orders.transition(c, order.id(), OrderStatus.PROCESSING, OrderStatus.SHIPPED))
132          throw new ConflictException("Đơn vừa được người khác cập nhật, hãy tải lại");
134      for (OrderItem item : items.findByOrder(c, order.id()).stream()
136              .sorted(OrderItem.STOCK_LOCK_ORDER).toList()) {
138          inventory.deduct(c, item.variantId(), item.quantity());
139      }
141      history.append(c, order.id(), OrderStatus.PROCESSING, OrderStatus.SHIPPED, actor, CommonValidation.reason(reason, "Cập nhật vận đơn"));
142      emails.enqueue(c, order.id(), OrderStatus.SHIPPED);
143  }
```


| Bước | Dòng | Bảng thay đổi |
|---|---|---|
| 1 | 123 | `shipments`: `PENDING` sang `SHIPPED`, ghi giờ xuất |
| 2 | 126 | Chưa ghi DB. Model kiểm tra đơn đang là `PROCESSING` |
| 3 | 130 | `orders`: `PROCESSING` sang `SHIPPED` |
| 4 | 134–139 | `inventory_items`: trừ từng SKU |
| 5 | 141 | `order_status_history`: thêm một dòng |
| 6 | 142 | `email_outbox`: xếp thư chờ gửi |

> **Nói:** Đây là hàm quan trọng nhất phần em. Dòng 123 đổi vận đơn sang SHIPPED. Dòng 130 đổi đơn hàng. Vòng lặp ở dòng 134 đi qua từng mặt hàng và trừ kho. Dòng 141 ghi lịch sử, có mã nhân viên thao tác. Dòng 142 xếp thư báo cho khách.
>
> Hàm này không có commit hay rollback. Nó nhận connection từ bên ngoài. Giả sử đơn có hai mặt hàng, món thứ hai không trừ được, thì deduct ném ConflictException. Lỗi đi ngược lên TransactionManager, nó rollback. Món thứ nhất, trạng thái đơn và vận đơn đều trở về như cũ.

**Vì sao đổi trạng thái trước, trừ kho sau?** Đổi trạng thái giống như nhận việc. Người thứ hai không đổi được trạng thái thì dừng ngay, không chạm tới kho.

#### Giao thành công: `deliver`

```java
// service/ShipmentService.java
146  private void deliver(Connection c, Shipment shipment, Order order, ShipmentStatus shipmentFrom,
147                       long actor, String reason) throws SQLException {
148      if (shipmentFrom != ShipmentStatus.SHIPPED && shipmentFrom != ShipmentStatus.IN_TRANSIT)
149          throw new ConflictException("Chỉ xác nhận giao khi vận đơn đã xuất kho");
151      changeShipment(c, shipment.id(), shipmentFrom, ShipmentStatus.DELIVERED);
153      try {
154          order.markDelivered();
155      } catch (IllegalStateException e) {
156          throw new ConflictException("Chỉ xác nhận giao khi đơn đã gửi hàng");
157      }
158      if (!orders.transition(c, order.id(), OrderStatus.SHIPPED, OrderStatus.DELIVERED))
160          throw new ConflictException("Đơn vừa được người khác cập nhật, hãy tải lại");
162      history.append(c, order.id(), OrderStatus.SHIPPED, OrderStatus.DELIVERED, actor, CommonValidation.reason(reason, "Cập nhật vận đơn"));
164  }
```


Đổi vận đơn và đơn sang `DELIVERED`, ghi lịch sử. Không trừ kho, vì đã trừ lúc xuất. Không đổi thanh toán, vì shipper giao xong chưa có nghĩa cửa hàng đã nhận tiền COD.

### ⭐ 6.2. `service/InventoryService.java`

`reserve`, `release`, `deduct` (dòng 71–84) là ba cửa vào, cùng gọi `mutate`:

```java
// service/InventoryService.java
 87  private void mutate(Connection c, long variantId, int quantity, Mutation operation) {
 89      CommonValidation.id(variantId, "variantId");
 91      if (quantity <= 0) throw new ValidationException("Số lượng phải lớn hơn 0");
 93      CommonValidation.callerTransaction(c, "Inventory mutation");
 94      try {
 95          InventoryItem item = dao.findByVariant(c, variantId);
 96          if (item == null) throw new ConflictException("Không tìm thấy mặt hàng trong kho");
 97          try {
 98              switch (operation) {
 99                  case RESERVE -> item.reserve(quantity);
100                  case RELEASE -> item.release(quantity);
101                  case DEDUCT -> item.deduct(quantity);
102              }
103          } catch (IllegalStateException e) {
104              throw new ConflictException(e.getMessage());
105          }
107          boolean changed = switch (operation) {
109              case RESERVE -> dao.reserve(c, variantId, quantity);
111              case RELEASE -> dao.release(c, variantId, quantity);
113              case DEDUCT -> dao.deduct(c, variantId, quantity);
114          };
116          if (!changed) throw new ConflictException("Tồn kho vừa thay đổi hoặc không đủ hàng");
118      } catch (SQLException e) {
120          throw new DataAccessException("Inventory operation failed", e);
121      }
122  }
```


| Dòng | Việc |
|---|---|
| 89–91 | Kiểm tra mã biến thể và số lượng |
| 93 | Bắt buộc đang ở trong giao dịch của bên gọi |
| 95–105 | **Lớp 1, model:** đọc tồn, kiểm tra quy tắc, cho thông báo lỗi rõ ràng |
| 107–114 | **Lớp 2, SQL:** ghi thật, có điều kiện trong `WHERE` |
| 116 | Không cập nhật được dòng nào thì ném lỗi để rollback |

**Vì sao kiểm tra hai lần?** Số tồn ở dòng 95 đọc mà không khóa, nên có thể đã cũ khi tới dòng 107. Lớp 1 giữ quy tắc trong Java và báo lỗi dễ hiểu. Lớp 2 quyết định cuối cùng.

**Vì sao cần `callerTransaction`?**

```java
// service/CommonValidation.java
 45  static void callerTransaction(Connection c, String operation) {
 46      try {
 47          if (c.getAutoCommit())
 48              throw new IllegalStateException(operation + " requires an existing caller-managed transaction");
 49      } catch (SQLException e) {
 50          throw new DataAccessException("Could not verify caller transaction", e);
 51      }
 52  }
```


Nếu ai đó gọi `deduct` với kết nối đang bật auto-commit, SKU đầu sẽ bị chốt ngay và không hoàn tác được. Hàm này báo lỗi ngay lập tức.

#### Điều chỉnh tồn: `adjust`

```java
// service/InventoryService.java
 39  public InventoryItem adjust(UUID requestId, long variantId, int delta, Long staffId, String reason) {
 40      if (requestId == null) throw new ValidationException("Thiếu mã yêu cầu requestId");
 42      CommonValidation.id(variantId, "variantId");
 44      if (delta == 0) throw new ValidationException("Chênh lệch phải khác 0");
 46      return transactions.inTransaction(c -> {
 47          InventoryItem item = dao.findByVariant(c, variantId);
 48          if (item == null) throw new ConflictException("Không tìm thấy mặt hàng trong kho");
 50          if (!adjustments.insert(c, requestId, variantId, delta, staffId, CommonValidation.reason(reason, null))) {
 51              if (!adjustments.matches(c, requestId, variantId, delta))
 52                  throw new ConflictException("Mã yêu cầu đã dùng cho một lần điều chỉnh khác");
 53              return dao.findByVariant(c, variantId);
 54          }
 55          try {
 56              item.adjustOnHand(delta);
 57          } catch (IllegalStateException e) {
 58              throw new ConflictException(e.getMessage());
 59          }
 61          if (!dao.adjustOnHand(c, variantId, delta))
 63              throw new ConflictException("Tồn mới thấp hơn số đang giữ, hoặc SKU không còn");
 65          return dao.findByVariant(c, variantId);
 66      });
 67  }
```


1. Trình duyệt sinh `requestId` cho mỗi lần điều chỉnh.
2. Dòng 50 thử ghi mã đó. Ghi được nghĩa là yêu cầu mới.
3. Không ghi được nghĩa là đã xử lý. Trả tồn hiện tại, không cộng nữa.
4. Cùng mã nhưng nội dung khác thì báo 409.
5. Mã và số tồn được ghi trong cùng giao dịch. Nếu điều chỉnh bị từ chối, mã cũng bị rollback, nên gửi lại được.

> **Nói:** Giả sử nhân viên nhập thêm 5 áo, server đã cộng xong nhưng mạng rớt nên trình duyệt không nhận được phản hồi. Nhân viên bấm lại. Nếu không có requestId thì kho cộng thành 10. Với requestId, server nhận ra yêu cầu cũ và chỉ trả lại số tồn hiện tại. Tính chất này gọi là idempotent.

### ⭐ 6.3. `service/OrderService.java`

#### Tạo đơn: `createOrder`

Hàm này không có URL riêng. `CheckoutService` của phần checkout gọi nó và truyền `Connection` vào.

```java
// service/OrderService.java
144  public long createOrder(Connection c, CreateRequest request, ExternalOrderValidator validator) {
146      Objects.requireNonNull(c); Objects.requireNonNull(validator);
148      callerTransaction(c, "createOrder");
150      if (request == null || request.lines() == null || request.lines().isEmpty())
152          throw new ValidationException("Đơn cần ít nhất một sản phẩm");
154      ValidatedOrder validated = validator.validate(c, request);
156      if (validated == null || validated.customerId() != request.sessionCustomerId())
158          throw new ValidationException("Khách hàng không khớp phiên đăng nhập");
160      List<CanonicalLine> lines = aggregateAndValidate(validated.lines());
162      assertRequestedQuantities(request.lines(), lines);
164      BigDecimal subtotal = lines.stream().map(line -> OrderItem.calculateLineTotal(line.unitPrice(), line.quantity()))
166              .reduce(BigDecimal.ZERO, BigDecimal::add);
168      money(validated.discount(), "discount"); money(validated.shippingFee(), "shippingFee");
170      BigDecimal total = Order.calculatePayableAmount(subtotal, validated.discount(), validated.shippingFee());
172      if (total.signum() < 0) throw new ValidationException("Tổng tiền không được âm");
173      try {
176          for (CanonicalLine line : lines) inventory.reserve(c, line.variantId(), line.quantity());
178          Order draft = new Order(0, "ORD-" + UUID.randomUUID(), validated.customerId(), null,
180                  OrderStatus.PENDING, subtotal, validated.discount(), validated.shippingFee(), total,
182                  required(validated.recipientName(), "recipientName"),
184                  required(validated.recipientPhone(), "recipientPhone"),
186                  required(validated.shippingAddress(), "shippingAddress"), null, null);
188          long orderId = orders.insert(c, draft);
190          for (CanonicalLine line : lines) {
192              items.insert(c, new OrderItem(0, orderId, line.variantId(), line.sku(), line.productName(),
194                      line.color(), line.size(), line.unitPrice(), line.quantity()));
195          }
197          history.append(c, orderId, null, OrderStatus.PENDING, null, "Khách đặt hàng");
199          emails.enqueue(c, orderId, OrderStatus.PENDING);
201          return orderId;
203      } catch (SQLException e) {
205          throw new DataAccessException("Order creation failed", e);
206      }
207  }
```


| Dòng | Việc |
|---|---|
| 148 | Phải nằm trong giao dịch của checkout |
| 154 | Gọi `validator`, checkout trả về giá, SKU, địa chỉ đã lấy từ DB |
| 156 | Chủ đơn phải là khách đang đăng nhập |
| 160 | Gộp các dòng trùng biến thể, sắp xếp theo SKU |
| 162 | Số lượng sau gộp phải khớp yêu cầu của khách |
| 164–170 | Tính tiền hàng, rồi tổng phải trả |
| 176 | **Giữ hàng từng SKU** |
| 178–188 | Ghi đơn `PENDING`, nhận `orderId` |
| 190–195 | Ghi các dòng hàng |
| 197 | Ghi dòng lịch sử đầu tiên |
| 199 | Xếp thư tiếp nhận đơn |

**Điểm đáng nói:** giá không lấy từ trình duyệt. `RequestedLine` chỉ có `variantId` và `quantity`. Giá đến từ `ValidatedOrder`, do server đọc trong DB.

**`ExternalOrderValidator` là gì?** Là interface có một phương thức. Checkout truyền vào bằng lambda. Nhờ vậy `OrderService` không phụ thuộc vào giỏ hàng hay mã giảm giá.

#### Gộp dòng trùng: `aggregateAndValidate`

```java
// service/OrderService.java
210  private List<CanonicalLine> aggregateAndValidate(List<CanonicalLine> source) {
212      if (source == null || source.isEmpty()) throw new ValidationException("Thiếu dòng hàng đã kiểm tra");
214      Map<Long, CanonicalLine> aggregate = new HashMap<>();
216      for (CanonicalLine line : source) {
218          validateLine(line);
220          aggregate.merge(line.variantId(), line, (a, b) -> {
222              if (!sameSnapshot(a, b)) throw new ValidationException("Thông tin SKU không thống nhất");
224              try { return new CanonicalLine(a.variantId(), a.sku(), a.productName(), a.color(), a.size(),
226                      a.unitPrice(), Math.addExact(a.quantity(), b.quantity())); }
228              catch (ArithmeticException e) { throw new ValidationException("Số lượng quá lớn"); }
229          });
230      }
232      return aggregate.values().stream()
234              .sorted(Comparator.comparing(CanonicalLine::sku).thenComparingLong(CanonicalLine::variantId)).toList();
235  }
```


`Map.merge` cộng dồn số lượng khi trùng `variantId`. `Math.addExact` báo lỗi nếu tràn số thay vì thành số âm.

#### Xác nhận và chuẩn bị: `transition`

```java
// service/OrderService.java
 67  public Order transition(long id, OrderStatus target, long actorId, String reason) {
 69      if (target == null) throw new ValidationException("Thiếu trạng thái cần chuyển tới");
 71      return transactions.inTransaction(c -> {
 73          Order current = requireOrder(c, id, true);
 75          var payment = new PaymentDAO().findByOrder(c,id,true);
 76          if (payment != null && payment.method() == com.fashionstore.enums.PaymentMethod.VNPAY
 77                  && payment.status() != com.fashionstore.enums.PaymentStatus.PAID
 78                  && target != OrderStatus.CANCELLED)
 79              throw new ConflictException("Đơn VNPay chưa được xác nhận thanh toán");
 80          if (target == OrderStatus.CANCELLED) return cancel(c, current, actorId, reason);
 81          OrderStatus from = current.status();
 82          try {
 83              switch (target) {
 84                  case CONFIRMED -> current.confirm();
 85                  case PROCESSING -> current.startProcessing();
 86                  default -> throw new ConflictException("Đơn không chuyển được sang trạng thái này");
 87              }
 88          } catch (IllegalStateException e) {
 89              throw new ConflictException("Đơn không chuyển được sang trạng thái này");
 90          }
 92          change(c, current.id(), from, target, actorId, reason);
 94          if (target == OrderStatus.CONFIRMED) emails.enqueue(c, current.id(), target);
 96          return requireOrder(c, id, false);
 97      });
 98  }
```


- Dòng 73: khóa đơn trước.
- Dòng 75–79: đơn VNPay chưa thanh toán thì chỉ được hủy, không được xác nhận.
- Dòng 80: hủy là nhánh riêng vì liên quan tới kho và vận đơn.
- Dòng 83–87: chỉ nhận `CONFIRMED` và `PROCESSING`. Gửi `SHIPPED` vào đây bị từ chối, vì xuất kho phải đi qua `ShipmentService`.
- Dòng 92: `change` đổi trạng thái và ghi lịch sử cùng lúc.

#### ⭐ Hủy đơn: `cancel`

```java
// service/OrderService.java
101  Order cancel(Connection c, Order current, Long actorId, String reason) throws SQLException {
103      Shipment shipment = shipments.findByOrder(c, current.id());
105      ShipmentStatus shipmentStatus = shipment == null ? null : shipment.status();
106      if (shipmentStatus != null && shipmentStatus != ShipmentStatus.PENDING
107              && shipmentStatus != ShipmentStatus.CANCELLED)
108          throw new ConflictException("Đơn không còn hủy được");
109      OrderStatus from = current.status();
110      String cancellationReason = CommonValidation.reason(reason, "Nhân viên cập nhật");
111      try {
112          current.cancel(cancellationReason);
113      } catch (IllegalStateException e) {
114          throw new ConflictException("Đơn không còn hủy được");
115      }
117      new PaymentService(transactions).cancelPending(c, current.id());
120      change(c, current.id(), from, OrderStatus.CANCELLED, actorId, cancellationReason);
122      if (shipmentStatus == ShipmentStatus.PENDING) {
123          shipment.changeStatus(ShipmentStatus.CANCELLED);
124          if (!shipments.transition(c, shipment.id(), ShipmentStatus.PENDING, ShipmentStatus.CANCELLED))
125              throw new ConflictException("Vận đơn vừa được người khác cập nhật, hãy tải lại");
126      }
128      for (OrderItem item : items.findByOrder(c, current.id()).stream()
130              .sorted(OrderItem.STOCK_LOCK_ORDER).toList()) {
132          inventory.release(c, item.variantId(), item.quantity());
133      }
135      return requireOrder(c, current.id(), false);
136  }
```


| Dòng | Việc |
|---|---|
| 103–108 | Vận đơn đã xuất thì không cho hủy |
| 111–115 | Model kiểm tra trạng thái đơn |
| 117 | Hủy khoản thanh toán đang chờ. Đã thu tiền thì báo lỗi, phải hoàn tiền riêng |
| 120 | Đơn sang `CANCELLED`, ghi lịch sử |
| 122–126 | Hủy vận đơn đang chờ nếu có |
| 128–133 | **Nhả hàng từng SKU**, cùng thứ tự với lúc xuất |

---

## 7. Controller: servlet

### ⭐ 7.1. `controller/admin/AdminShipmentServlet.java`

```java
// controller/admin/AdminShipmentServlet.java
 16  @WebServlet("/api/admin/shipments")
 18  public final class AdminShipmentServlet extends HttpServlet {
 20      private ShipmentService service;
 22      @Override public void init() throws ServletException {
 24          service = StaffServices.shipments(ServletSupport.transactionManager(getServletContext()));
 25      }
 27      @Override protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
 29          AdminApiSupport.actor(req);
 31          AdminApiSupport.json(resp, service.list(50));
 32      }
 34      @Override protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
 36          SessionUser actor = AdminApiSupport.actor(req);
 38          Command body = AdminApiSupport.body(req, Command.class);
 40          Object result = switch (body.action() == null ? "" : body.action()) {
 42              case "create" -> service.create(body.orderId(), body.carrier(), body.trackingNumber());
 44              case "transition" -> service.transition(body.shipmentId(), body.target(),
 46                      actor.staffId(), body.reason());
 48              default -> throw new ValidationException("Thao tác vận đơn không hợp lệ");
 49          };
 51          AdminApiSupport.json(resp, result);
 52      }
 54      public record Command(String action, long orderId, long shipmentId, String carrier,
 55                            String trackingNumber, ShipmentStatus target, String reason) {}
 56  }
```


| Dòng | Việc |
|---|---|
| 16 | `@WebServlet` gắn URL |
| 22–25 | `init()` chạy một lần. Lấy `TransactionManager` từ `ServletContext` |
| 36 | Lấy nhân viên đã được filter xác minh |
| 38 | Jackson đổi JSON thành record `Command` |
| 40–49 | Chọn `create` hoặc `transition` |
| 46 | `actor.staffId()` lấy từ phiên đăng nhập, **không** lấy từ JSON |
| 51 | Trả kết quả dạng JSON |

> **Nói:** Servlet của em rất mỏng. Nó đọc JSON, gọi service, trả JSON. Mã nhân viên lấy từ phiên đăng nhập, không lấy từ dữ liệu gửi lên, nên không ai giả làm người khác trong lịch sử được.

**Biến `service` có an toàn khi nhiều người dùng cùng lúc?** Có. Tomcat dùng chung một servlet cho nhiều luồng. `service` chỉ được gán một lần ở `init`, và các service không lưu dữ liệu của từng request. Mỗi giao dịch mượn kết nối riêng.

### 7.2. `AdminOrderServlet`

```java
// controller/admin/AdminOrderServlet.java
 27  @Override protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
 29      AdminApiSupport.actor(req);
 31      Long id = CatalogHttp.optionalId(req, "id");
 32      if (id != null) AdminApiSupport.json(resp, service.get(id));
 34      else if (req.getParameter("page") != null) AdminApiSupport.json(resp, service.search(new OrderFilter(
 35              AdminApiSupport.option(req, "status", OrderStatus.class), req.getParameter("q"),
 36              AdminApiSupport.option(req, "todo", OrderFilter.Todo.class)), CatalogHttp.integer(req, "page", 1), 20));
 37      else AdminApiSupport.json(resp, service.list(CatalogHttp.integer(req, "limit", 50)));
 38  }
 40  @Override protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
 42      SessionUser actor = AdminApiSupport.actor(req);
 44      Transition body = AdminApiSupport.body(req, Transition.class);
 46      AdminApiSupport.json(resp, service.transition(body.orderId(), body.target(),
 48              actor.staffId(), body.reason()));
 49  }
 51  public record Transition(long orderId, OrderStatus target, String reason) {}
```


`GET` có `page` thì tìm kiếm và trả một trang 20 đơn kèm tổng số (`OrderDAO.search`). Không có `page` thì trả mảng như trước. Có `id` thì trả chi tiết gồm đơn, dòng hàng, lịch sử, vận đơn, thanh toán.

### 7.3. `AdminInventoryServlet` và các servlet mở trang

- `AdminInventoryServlet`: `GET` trả danh sách tồn, `POST` gọi `adjust`.
- `AdminInventoryViewServlet`: MVC cổ điển. Gọi service, `setAttribute("stock", ...)`, forward sang `inventory.jsp`.
- `AdminShipmentsViewServlet`: cũng theo MVC cổ điển, mở `shipments.jsp`. Có `id` thì gọi thêm `ShipmentService.get` để lấy hàng cần đóng gói.
- `AdminOrdersViewServlet`: chỉ mở `orders.jsp`. JavaScript gọi API để lấy dữ liệu.

```java
// controller/admin/AdminInventoryViewServlet.java
 32  protected void doGet(HttpServletRequest request, HttpServletResponse response)
 33          throws ServletException, IOException {
 35      request.setAttribute("stock", inventory.list());
 36      request.setAttribute("labels", inventory.labels());
 37      request.setAttribute("lowStock", com.fashionstore.dao.StaffDashboardDAO.LOW_STOCK);
 38      request.setAttribute("adjustments", inventory.recentAdjustments(30));
 39      AdminApiSupport.dates(request);
 41      AdminApiSupport.view(request, response, "inventory.jsp");
 42  }
```


### 7.4. `AdminApiSupport`

```java
// controller/admin/AdminApiSupport.java
 22  static SessionUser actor(HttpServletRequest request) {
 25      Object value = request.getAttribute(SessionUser.SESSION_KEY);
 27      if (!(value instanceof SessionUser user)) throw new ForbiddenException("Trusted staff session required");
 29      return user;
 30  }
 32  static <T> T body(HttpServletRequest request, Class<T> type) throws IOException {
 33      return CatalogHttp.body(JSON.readValue(request.getInputStream(), type));
 34  }
 36  static void view(HttpServletRequest request, HttpServletResponse response, String jsp)
 37          throws ServletException, IOException {
 38      request.setAttribute("staffRole", actor(request).role());
 40      request.setAttribute("csrfToken", AuthServletSupport.getCsrfToken(request));
 42      response.setHeader("Cache-Control", "no-store");
 43      request.getRequestDispatcher("/WEB-INF/views/admin/" + jsp).forward(request, response);
 44  }
 46  static void json(HttpServletResponse response, Object value) throws IOException {
 48      response.setContentType("application/json");
 50      response.setCharacterEncoding("UTF-8");
 52      JSON.writeValue(response.getOutputStream(), value);
 53  }
```


Gom bốn việc servlet nào cũng cần: lấy nhân viên, đọc JSON, mở trang JSP, trả JSON.

---

## 8. Bảy luồng chạy chi tiết

Ví dụ xuyên suốt: áo đen cỡ M có tồn 10, đang giữ 0. Khách mua 2.

| Sau luồng | Đơn | Vận đơn | `on_hand` | `reserved` | Bán được | Dòng lịch sử |
|---|---|---|---|---|---|---|
| Ban đầu | – | – | 10 | 0 | 10 | 0 |
| A. Đặt đơn | PENDING | – | 10 | 2 | 8 | 1 |
| B. Xác nhận | CONFIRMED | – | 10 | 2 | 8 | 2 |
| B. Chuẩn bị | PROCESSING | – | 10 | 2 | 8 | 3 |
| C. Tạo vận đơn | PROCESSING | PENDING | 10 | 2 | 8 | 3 |
| **D. Xuất kho** | **SHIPPED** | **SHIPPED** | **8** | **0** | **8** | **4** |
| E. Giao xong | DELIVERED | DELIVERED | 8 | 0 | 8 | 5 |

### Luồng A. Khách đặt đơn

```
CheckoutServlet
└─ CheckoutService.place                      mở giao dịch, khóa khách và giỏ
   ├─ OrderService.createOrder(c, ...)        :144
   │  ├─ validator.validate                   :154   giá, địa chỉ từ server
   │  ├─ aggregateAndValidate                 :160   gộp và sắp theo SKU
   │  ├─ InventoryService.reserve             :176   reserved + 2
   │  ├─ OrderDAO.insert                      :188   đơn PENDING
   │  ├─ OrderItemDAO.insert                  :192
   │  ├─ OrderStatusHistoryDAO.append         :197   null -> PENDING
   │  └─ EmailOutboxDAO.enqueue               :199
   ├─ tạo thanh toán, gắn coupon, xóa giỏ     phần checkout
   └─ COMMIT
```

Điểm nối: checkout truyền `Connection` cho `createOrder`. Nếu tạo thanh toán lỗi thì đơn và số hàng đã giữ cũng bị hủy.

### Luồng B. Xác nhận và chuẩn bị

```
POST /api/admin/orders  {"orderId":1,"target":"CONFIRMED","reason":"..."}
└─ AdminOrderServlet.doPost                   :40
   └─ OrderService.transition                 :67    mở giao dịch
      ├─ OrderDAO.findByIdForUpdate           :73    khóa đơn
      ├─ PaymentDAO.findByOrder               :75    chặn VNPay chưa trả tiền
      ├─ Order.confirm()                      :84    model kiểm tra
      ├─ change(...)                          :92    UPDATE orders, INSERT lịch sử
      ├─ EmailOutboxDAO.enqueue               :94    chỉ khi CONFIRMED
      └─ COMMIT
```

Gửi tiếp `"target":"PROCESSING"` để bắt đầu chuẩn bị. Kho không đổi ở hai bước này.

### Luồng C. Tạo vận đơn

```
POST /api/admin/shipments  {"action":"create","orderId":1,"carrier":"GHN","trackingNumber":"GHN001"}
└─ AdminShipmentServlet.doPost                :34
   └─ ShipmentService.create                  :47
      ├─ kiểm tra carrier, tracking           :49
      ├─ khóa đơn, đòi PROCESSING             :55
      ├─ chưa có vận đơn                      :61
      ├─ ShipmentDAO.insert                   :66    PENDING
      └─ COMMIT
```

### ⭐ Luồng D. Xuất kho

```mermaid
sequenceDiagram
    actor NV as Nhân viên
    participant JS as order-admin.js
    participant F as 4 filter
    participant C as AdminShipmentServlet
    participant S as ShipmentService
    participant T as TransactionManager
    participant I as InventoryService
    participant DB as PostgreSQL
    NV->>JS: bấm "Xuất kho / gửi hàng"
    JS->>F: POST action=transition, target=SHIPPED, X-CSRF-Token
    F->>C: đã đăng nhập, đúng vai trò, đúng CSRF
    C->>S: transition(shipmentId, SHIPPED, staffId, reason)
    S->>T: inTransaction(c -> ...)
    T->>DB: setAutoCommit(false)
    S->>DB: SELECT shipments WHERE id
    S->>DB: SELECT orders ... FOR UPDATE
    Note over S: Shipment.changeStatus kiểm tra PENDING -> SHIPPED
    S->>DB: UPDATE shipments ... AND status='PENDING'
    S->>DB: UPDATE orders ... AND status='PROCESSING'
    loop từng SKU theo STOCK_LOCK_ORDER
        S->>I: deduct(c, variantId, quantity)
        I->>DB: UPDATE inventory_items ... AND on_hand>=? AND reserved>=?
    end
    S->>DB: INSERT order_status_history
    S->>DB: INSERT email_outbox
    T->>DB: COMMIT
    C-->>JS: 200, vận đơn mới
    JS->>NV: tải lại chi tiết đơn
```

Chuỗi gọi hàm để lần theo trong IDE:

```
AdminShipmentServlet.doPost                   :34
└─ ShipmentService.transition                 :80
   ├─ ShipmentDAO.findById                    :86
   ├─ requireOrder -> OrderDAO.findByIdForUpdate   :90
   ├─ Shipment.changeStatus                   :95
   └─ dispatch                                :102 -> :119
      ├─ ShipmentDAO.transition               :123
      ├─ Order.markShipped                    :126
      ├─ OrderDAO.transition                  :130
      ├─ InventoryService.deduct              :138
      │  └─ mutate -> InventoryItem.deduct -> InventoryItemDAO.deduct
      ├─ OrderStatusHistoryDAO.append         :141
      └─ EmailOutboxDAO.enqueue               :142
```

> **Nói:** Em đi theo một lần bấm nút. JavaScript gửi POST kèm mã CSRF. Qua bốn filter thì tới servlet. Servlet gọi transition. Service mở giao dịch, khóa dòng đơn hàng, hỏi model xem được phép chuyển không, rồi vào dispatch. Dispatch ghi năm bảng: vận đơn, đơn hàng, tồn kho, lịch sử, thư chờ gửi. Xong hết mới commit một lần. Tồn từ 10 còn 8, số giữ từ 2 về 0.

### Luồng E. Giao thành công

`ShipmentService.transition` dòng 104, rồi `deliver` dòng 146. Đổi `shipments` và `orders`, ghi lịch sử. Kho và thanh toán không đổi.

### Luồng F. Giao thất bại rồi giao lại

`SHIPPED → FAILED → IN_TRANSIT → DELIVERED`. Hai bước đầu vào nhánh `else` dòng 108, chỉ gọi `changeShipment`. Kho không bị trừ lần hai, vì điều kiện dòng 100 đòi trạng thái cũ là `PENDING`.

### Luồng G. Hủy đơn

```
POST /api/admin/orders  {"orderId":1,"target":"CANCELLED","reason":"Khách đổi ý"}
└─ OrderService.transition                    :67
   ├─ khóa đơn                                :73
   └─ cancel                                  :80 -> :101
      ├─ vận đơn chưa xuất                    :106
      ├─ Order.cancel                         :112
      ├─ PaymentService.cancelPending         :117
      ├─ change -> CANCELLED, lịch sử         :120
      ├─ hủy vận đơn PENDING                  :124
      ├─ InventoryService.release từng SKU    :132   reserved - 2
      └─ COMMIT
```

Từ trạng thái 10/2, sau khi hủy còn 10/0. Khách khác mua lại được cả 10.

---

## 9. Hai người thao tác cùng lúc

### ⭐ 9.1. Hai nhân viên cùng bấm Xuất kho

| Thời điểm | Nhân viên A | Nhân viên B |
|---|---|---|
| 1 | Đọc vận đơn: `PENDING` | Đọc vận đơn: `PENDING` |
| 2 | `FOR UPDATE` khóa được đơn | `FOR UPDATE` phải chờ |
| 3 | Đổi trạng thái, trừ kho, commit | Vẫn chờ |
| 4 | Nhận 200 | Được khóa đơn |
| 5 | | Biến `current` vẫn là `PENDING` vì đọc từ trước |
| 6 | | `UPDATE ... AND status='PENDING'` cập nhật 0 dòng |
| 7 | | Ném `ConflictException`, rollback, nhận 409 |

Bước 5 cho thấy vì sao chỉ khóa là chưa đủ. Điều kiện `status` trong câu `UPDATE` là chỗ chặn lần xuất thứ hai.

> **Nói:** Hai người cùng bấm thì cả hai có thể cùng đọc thấy vận đơn đang chờ. Nhưng chỉ một người khóa được đơn, người kia phải đợi. Khi tới lượt, câu UPDATE của người thứ hai có điều kiện status bằng PENDING. Trong DB lúc này đã là SHIPPED, nên cập nhật 0 dòng, em ném lỗi 409. Kho chỉ bị trừ một lần.

### 9.2. Một người hủy, một người xuất

Cả `OrderService.transition` và `ShipmentService.transition` đều khóa **cùng một dòng `orders`** trước khi ghi. Ai khóa trước thì xong trước.

- Xuất trước: người hủy thấy vận đơn đã `SHIPPED`, nhận 409.
- Hủy trước: vận đơn đã `CANCELLED`, người xuất nhận 409.

### 9.3. Hai khách mua món cuối cùng

`UPDATE ... WHERE on_hand-reserved>=?`. PostgreSQL khóa dòng khi cập nhật. Khách thứ hai chờ, sau đó điều kiện được kiểm tra lại trên số mới. Không đủ thì 0 dòng, trả lỗi.

### 9.4. Tránh deadlock

Đơn 1 mua A rồi B, đơn 2 mua B rồi A. Nếu mỗi đơn khóa theo thứ tự của mình thì hai bên có thể chờ nhau mãi. Code luôn sắp theo SKU rồi `variantId` khi giữ, nhả và trừ. Hai đơn cùng khóa A trước nên chỉ phải xếp hàng.

---

## 10. Lỗi đi từ DB ra trình duyệt

```
UPDATE cập nhật 0 dòng
└─ DAO trả false
   └─ Service ném ConflictException (409)
      └─ TransactionManager rollback, ném lại lỗi
         └─ ErrorHandlingFilter trả {"error":"..."} mã 409
            └─ order-admin.js báo "Trạng thái đã thay đổi... Hãy tải lại."
```

| Exception | Mã | Ví dụ |
|---|---|---|
| `ValidationException` | 400 | Thiếu trạng thái đích, số lượng âm |
| `JacksonException`, `IllegalArgumentException` | 400 | JSON sai, enum không tồn tại |
| `ForbiddenException` | 403 | Không có phiên nhân viên |
| `NotFoundException` | 404 | Không có đơn |
| `ConflictException` | 409 | Hết hàng, trạng thái đã đổi |
| Còn lại | 500 | Lỗi SQL. Chi tiết chỉ ghi vào log |

Các lớp lỗi nghiệp vụ kế thừa `BusinessException`, là `RuntimeException` có thêm mã HTTP.

---

## 11. Kiểm thử

Test của Tân: `src/test/java/com/fashionstore/config/StaffOrderChecks.java`, chạy trên PostgreSQL thật. Lần chạy 27/12/2026: 33/33 unit, 40/40 tích hợp của cả dự án đều đạt.

| Test | Chứng minh |
|---|---|
| `fullLifecycleKeepsStockAndHistory` | Bảng số ở mục 8 đúng |
| `concurrentDoubleDispatchDeductsOnce` | Hai luồng cùng xuất, chỉ trừ một lần, lặp 5 vòng |
| `dispatchRollsBackWhenSecondSkuFails` | SKU thứ hai lỗi thì hoàn tác SKU đầu |
| `failedDeliveryRetryDeductsOnce` | Giao lại không trừ kho thêm |
| `cancelProcessingReleasesEverything` | Hủy thì nhả hết hàng đã giữ |
| `cancelAfterDispatchRejected` | Đã xuất thì không hủy được |
| `concurrentSameRequestAdjustsOnce` | Gửi trùng `requestId` chỉ cộng một lần |

Trường hợp hủy và xuất cùng lúc có `concurrentCancelAndDispatch` trong `CheckoutChecks.java`.

```java
// config/StaffOrderChecks.java
236  void dashboardFollowsOrder() {
237      StaffDashboardService dashboard = new StaffDashboardService(tx);
238      SKU sku = sku(tx, 7);
239      var before = dashboard.summary();
240      long id = place(2, sku); // còn bán được 5, đúng ngưỡng sắp hết
241      var placed = dashboard.summary();
242      assertEquals(before.pendingOrders() + 1, placed.pendingOrders());
243      assertEquals(before.lowStock() + 1, placed.lowStock());
244      orders.transition(id, OrderStatus.CONFIRMED, staff, "Confirm");
245      assertEquals(before.confirmedOrders() + 1, dashboard.summary().confirmedOrders());
246      orders.transition(id, OrderStatus.PROCESSING, staff, "Prepare");
247      assertEquals(before.ordersToShip() + 1, dashboard.summary().ordersToShip());
```


**Đọc test này:** tồn 10, hai đơn mỗi đơn giữ 2. `race` cho hai luồng cùng chạy và trả số luồng thành công. Kết quả phải là 1, tồn 8, giữ 2 của đơn còn lại, đúng một dòng lịch sử và một email.

---

## 12. Câu hỏi vấn đáp

**1. Vì sao cần lớp Service, sao không viết trong servlet?**
Một thao tác ghi nhiều bảng cần chung một giao dịch. `cancel` của `OrderService` còn được luồng VNPay gọi lại. Viết trong servlet thì không dùng lại được.

**2. Vì sao DAO nhận `Connection` thay vì tự mở?**
Giao dịch gắn với một kết nối. Mỗi DAO tự mở thì mỗi cái một giao dịch riêng, không rollback chung được.

**3. `synchronized` trong Java có thay được `FOR UPDATE` không?**
Không nên. `synchronized` chỉ có tác dụng trong một JVM. Chạy hai máy Tomcat, hoặc có chương trình khác ghi vào DB, thì không còn an toàn.

**4. Đã có `FOR UPDATE`, sao còn cần `AND status=?`?**
Vận đơn được đọc trước khi khóa đơn, nên trạng thái có thể đã cũ. Xem mục 9.1, bước 5.

**5. Mức isolation là gì?**
Code không đặt riêng nên dùng mặc định của PostgreSQL là Read Committed. Ở mức này, `UPDATE` phải chờ khóa sẽ kiểm tra lại điều kiện `WHERE` trên dữ liệu mới.

**6. Gửi email lỗi thì có hủy xuất kho không?**
Không. `enqueue` chỉ ghi một dòng vào `email_outbox` trong cùng giao dịch. Luồng nền gửi sau khi commit. Nhưng nếu chính câu INSERT này lỗi thì cả giao dịch rollback.

**7. Vì sao không có số tồn bán được trong DB?**
Nó tính được từ hai cột kia. Lưu thêm thì có nguy cơ lệch.

**8. DB có tự bảo vệ không?**
Có. `inventory_items` có `CHECK (reserved >= 0 AND reserved <= on_hand)`. `orders` có `CHECK (total = subtotal - discount + shipping_fee)`. `shipments.order_id` là `UNIQUE`.

**9. Vì sao dùng `record` cho `Transition`, `Command`?**
Chúng chỉ chở dữ liệu từ JSON. `record` tự sinh constructor và hàm đọc, và không sửa được sau khi tạo.

**10. `Order` có cả `getStatus()` và `status()`, để làm gì?**
JSP và Jackson cần dạng `getX()`. Code Java dùng dạng ngắn cho dễ đọc.

**11. Giá sản phẩm đổi sau khi khách đặt thì sao?**
Đơn cũ không đổi, vì `order_items` đã lưu giá lúc mua.

**12. Nếu server tắt đột ngột giữa lúc xuất kho?**
Giao dịch chưa commit thì PostgreSQL tự hủy. Dữ liệu trở về như trước khi bấm.

**13. Nhân viên có thể gửi thẳng `target=SHIPPED` vào API đơn hàng để bỏ qua vận đơn không?**
Không. `OrderService.transition` dòng 86 từ chối mọi trạng thái ngoài `CONFIRMED`, `PROCESSING` và `CANCELLED`.

---

## 13. Giới hạn, nói thẳng khi được hỏi

- **Hàng hoàn về:** giao thất bại không tự cộng lại tồn. `InventoryItem.restock` đã có nhưng luồng này chưa dùng. Hiện nhân viên kho phải dùng chức năng điều chỉnh tồn.
- **Tìm kiếm:** dùng `strpos` trên cả bảng, đủ cho cửa hàng nhỏ. Dữ liệu lớn thì cần chỉ mục toàn văn.
- **Một kho:** mã kho đang cố định là 1 khi tạo dòng tồn.
