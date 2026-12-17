# Fashion E-commerce — Task 2

Maven WAR, Java 17/Jakarta Servlet 6/JSP/JSTL, Tomcat 10.1, PostgreSQL (NeonDB), JDBC/HikariCP. Bản dự án tiếp nối Task 1 (business rules đề xuất) và tích hợp nền tảng hiện có của cả nhóm.

## Trạng thái

- Đã có một phần backend auth/customer/cart, admin inventory/order/shipment và preview/UI kho; không phải sản phẩm bán hàng hoàn chỉnh.
- Task 2 chuẩn hóa cấu hình PostgreSQL, TLS, transaction chung, migration FK giữa module user và order, kiểm thử và gia cố auth hiện có.
- Chưa triển khai catalog/product variant hoàn chỉnh, checkout/payment/coupon; chưa chốt các rule nghiệp vụ trong Task 1.

## Build và test

Yêu cầu JDK 17+ và Maven 3.9+.

```bash
mvn test                 # Unit test, không cần DB
mvn package              # Build WAR, unit test
mvn verify               # Unit + Failsafe; IT database chỉ chạy khi opt-in
sh scripts/task2-smoke.sh  # Kiểm tra lõi không Maven/DB (Unix)
```

Artifact: `target/fashion-ecommerce.war`. Tạo database đúng schema, cấu hình biến môi trường, chép WAR vào Tomcat 10.1 `webapps/`, và dùng HTTPS để thử đăng nhập (cookie Secure). Không hard-code secret. Java không tự đọc `.env`.

Hướng dẫn chi tiết: [NeonDB và test riêng](docs/database-setup.md), [migration](database/migrations/README.md), [kết quả Task 2](docs/task-2-review.md), [nhật ký](log_task_2.md). Xem [architecture](docs/architecture.md), [endpoints](docs/endpoints.md), [phân công](docs/work-assignment.md) và [rule Task 1](docs/business-rules.md).
