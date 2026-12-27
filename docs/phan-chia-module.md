# Đọc code Fashion Store từ dùng chung tới từng chức năng

Đường dẫn Java bên dưới tính từ [com/fashionstore](../src/main/java/com/fashionstore). Cùng nằm trong package service hoặc dao không có nghĩa là mọi tính năng đều phải gọi lớp đó.

## Phần dùng chung

| Khi cần | Lớp hoặc tệp | Nhiệm vụ |
|---|---|---|
| Khởi động | config/AppConfig, AppContextListener | Kiểm tra cấu hình và đăng ký TransactionManager. Tomcat tạo và đóng pool theo [context.xml](../src/main/webapp/META-INF/context.xml) |
| Mượn kết nối | [util/ConnectionPool.java](../src/main/java/com/fashionstore/util/ConnectionPool.java) | getInstance() dùng JNDI để lấy DataSource. getConnection() mượn kết nối. Khi kết thúc try-with-resources, Java gọi close() để trả kết nối về pool |
| Dọn tài nguyên | [InventoryDAO](../src/main/java/com/fashionstore/dao/InventoryDAO.java) | DAO dùng try-with-resources để đóng ResultSet rồi PreparedStatement, kể cả khi return sớm hoặc có lỗi. Connection do bên gọi quản lý |
| Giao dịch | util/TransactionManager | Mượn Connection qua ConnectionPool, tắt auto-commit, commit hoặc rollback rồi tự trả kết nối bằng try-with-resources |
| Chạy ngoài Tomcat | config/DataSourceProvider | Tạo PGSimpleDataSource riêng cho CLI và kiểm thử PostgreSQL |
| Xử lý HTTP | controller/ServletSupport, filter, exception, WEB-INF/web.xml | Đọc tham số, chuyển hướng, xác thực, phân quyền, xử lý lỗi theo URL được cấu hình |
| Phiên và quyền | dto/CustomerSession, dto/SessionUser, controller/auth/AuthServletSupport, controller/admin/AdminApiSupport | Nhận diện khách hoặc nhân viên. AdminApiSupport chỉ dùng trong khu vực quản trị |
| Giao diện | WEB-INF/views/fragments, assets/css | Dùng lại thanh điều hướng, menu, thông báo và kiểu hiển thị |

Ví dụ trong service, biến tx lấy từ constructor. DAO nhận c làm đối số.

```java
return tx.inTransaction(c -> orders.findById(c, orderId));
```

Khi nhiều DAO cùng xử lý một đơn, truyền cùng c cho tất cả. DAO đóng PreparedStatement và ResultSet. TransactionManager đóng Connection. Nếu mỗi DAO tự mượn kết nối khác, lỗi ở bước sau có thể không hoàn tác được các bước trước.

## Phần riêng và điểm giao giữa các tính năng

| Tính năng | Luồng chính | Điểm nối |
|---|---|---|
| Catalog | ProductService → ProductVariantDAO | Tạo biến thể gọi InventoryItemDAO.create cùng giao dịch |
| Tài khoản | AuthService, CustomerService, AddressService | Cung cấp danh tính và địa chỉ thuộc khách |
| Giỏ hàng | CartServlet → CartService → CartItemDAO | CatalogService triển khai CartService.CatalogAccess để kiểm tra biến thể và tồn |
| Kho | AdminInventoryServlet → InventoryService → InventoryItemDAO | Checkout giữ hàng, hủy đơn nhả hàng, xuất hàng trừ tồn |
| Đơn | AdminOrderServlet → OrderService → OrderDAO, OrderItemDAO, OrderStatusHistoryDAO | Checkout gọi createOrder, nhân viên gọi transition |
| Vận chuyển | AdminShipmentServlet → ShipmentService → ShipmentDAO | Khi xuất và giao thành công, cập nhật cả trạng thái đơn |
| Thanh toán | PaymentService → PaymentDAO | COD thu sau khi giao, VNPay xác nhận bằng IPN |
| Thư thông báo | EmailOutboxDAO, EmailWorker | Đơn và vận đơn ghi thư vào outbox cùng giao dịch, luồng nền gửi sau |

## Theo một lần bấm Đặt hàng

1. checkout.jsp gửi preview. CheckoutService đọc lại giỏ, địa chỉ, giá, mã giảm và đưa phương thức thanh toán vào mã băm của bản xem lại.
2. checkout-review.jsp gửi place với requestKey và reviewHash. [CheckoutServlet](../src/main/java/com/fashionstore/controller/customer/CheckoutServlet.java) xác thực phiên, mã CSRF và phương thức.
3. [CheckoutService](../src/main/java/com/fashionstore/service/CheckoutService.java) kiểm tra khóa chống đặt trùng. Trong cùng giao dịch, tạo đơn, giữ kho, tạo khoản PENDING, gắn coupon, xóa giỏ và lưu khóa.
4. Thư tiếp nhận đơn được xếp vào email_outbox trong cùng giao dịch. EmailWorker gửi sau commit nếu MAIL_ENABLED=true, xem [email-notifications](email-notifications.md).
5. COD chuyển về trang kết quả. VNPay chuyển tới Sandbox qua URL ký HMAC-SHA512, lấy tiền từ DB theo đơn vị VND nhân 100.
6. /payment/vnpay/return chỉ kiểm tra chữ ký và chuyển khách tới trang kết quả có xác thực chủ đơn. /payment/vnpay/ipn nhận GET từ VNPay, không cần phiên khách. VnPayService kiểm tra chữ ký, mã website, mã tham chiếu, số tiền và trạng thái dưới khóa DB. IPN thành công ghi PAID. IPN thất bại cuối cùng với trạng thái 02 và mã phản hồi khác 00 hủy đơn, hủy khoản thu và nhả tồn.
7. Khi khách đóng trình duyệt hoặc thiếu IPN, đơn có thể vẫn PENDING dù URL đã hết hạn sau 15 phút. Kiểm tra trên cổng trước khi hủy thủ công. Chưa có tác vụ đối soát tự động hoặc hoàn tiền VNPay.

## Bật thử trên máy của nhóm

- Nếu DB đã đến V009, chạy [V010](../database/migrations/V010__vnpay_sandbox.sql) và [V011](../database/migrations/V011__inventory_adjustment_requests.sql), [V012](../database/migrations/V012__inventory_adjustment_audit.sql), mỗi tệp một giao dịch, trên DB thử. Với DB mới, làm theo [hướng dẫn DB](database-setup.md).
- Đặt các biến trong [.env.example](../.env.example) vào môi trường chạy Tomcat hoặc cấu hình Run của IDE. Java không tự đọc .env. Không đưa mật khẩu hay khóa ký vào Git.
- Gửi thư: đặt các biến MAIL_* theo [email-notifications](email-notifications.md).
- Dùng mã website và khóa ký Sandbox cho VNP_TMN_CODE và VNP_HASH_SECRET. Ví dụ nếu triển khai WAR tại https://demo.example.org/fashion-ecommerce, đặt VNP_RETURN_URL=https://demo.example.org/fashion-ecommerce/payment/vnpay/return và đăng ký IPN https://demo.example.org/fashion-ecommerce/payment/vnpay/ipn với VNPay. Thay tên miền ví dụ bằng HTTPS công khai mà cổng gọi được. Không cấu hình thì giao diện chỉ cho COD.
- Chạy mvn clean verify rồi triển khai lại target/fashion-ecommerce.war. DB IT yêu cầu RUN_DB_TESTS=true và TEST_DB_* riêng như hướng dẫn DB.
- Đọc [đặc tả VNPay 2.1.0](https://sandbox.vnpayment.vn/apis/files/VNPAY%20Payment%20Gateway_Techspec%202.1.0-VN.pdf) để đối chiếu tham số thanh toán.
