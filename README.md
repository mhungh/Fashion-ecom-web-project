# Fashion E-commerce

[Phân chia module, try-with-resources, email và VNPay Sandbox](docs/phan-chia-module.md) · Chạy V009, V010, V011, V012, V013 sau V008 trước khi khởi động WAR.

[Mô hình MVC](docs/mvc-kho-don-van-chuyen.md) · [Review phần dùng chung](docs/review-code-chung.md)

Maven WAR, Java 17/Jakarta Servlet 6/JSP/JSTL, Tomcat 10.1, PostgreSQL (NeonDB), JDBC qua [Tomcat JNDI](docs/database-setup.md#tomcat-jndi). Bản dự án tiếp nối Task 1 (business rules đề xuất) và tích hợp nền tảng hiện có của cả nhóm.

## Trạng thái

- Đã có một phần backend auth/customer/cart, admin inventory/order/shipment và UI catalog/kho; không phải sản phẩm bán hàng hoàn chỉnh.
- Task 2 chuẩn hóa cấu hình PostgreSQL, TLS, transaction chung, migration FK giữa module user và order, kiểm thử và gia cố auth hiện có.
- Task 3 bổ sung schema, DAO/service, catalog JSP, quản trị danh mục/product/variant/ảnh, liên kết thực với cart và inventory.
- Task 4 hoàn thiện auth/profile/address/staff, giao diện JSP, session version và first ADMIN CLI. Các rule nghiệp vụ mở của Task 1 cần chốt.
- Task 5 tích hợp Cart JSP, Coupon, Checkout COD, Payment, chống submit trùng và tạo đơn/giữ tồn trong cùng transaction. Order history, tracking, xử lý giao thất bại/hoàn tiền và nghiệm thu E2E còn ở Task 6+.

## Build và test

Yêu cầu JDK 17+ và Maven 3.9+.

```bash
mvn test                 # Unit test, không cần DB
mvn package              # Build WAR, unit test
mvn verify               # Unit + Failsafe; IT database chỉ chạy khi opt-in
sh scripts/task2-smoke.sh  # Kiểm tra lõi không Maven/DB (Unix)
sh scripts/task3-smoke.sh  # Compile và kiểm tra catalog Java thuần
sh scripts/task4-smoke.sh  # Compile và kiểm tra account/session Java thuần
sh scripts/task5-smoke.sh  # Kiểm tra coupon Java thuần
```

Artifact: `target/fashion-ecommerce.war`. Tạo database đúng schema, cấu hình biến môi trường, chép WAR vào Tomcat 10.1 `webapps/`, và dùng HTTPS để thử đăng nhập (cookie Secure). Không hard-code secret. Java không tự đọc `.env`.

Hướng dẫn chi tiết: [NeonDB và test riêng](docs/database-setup.md), [migration](database/migrations/README.md), [kết quả Task 2](docs/task-2-review.md), [nhật ký](log_task_2.md). Xem [architecture](docs/architecture.md), [endpoints](docs/endpoints.md), [phân công](docs/work-assignment.md) và [rule Task 1](docs/business-rules.md).

**Task 3:** [hướng dẫn sử dụng catalog](docs/catalog.md), [nghiệm thu](docs/task-3-review.md), [nhật ký](log_task_3.md).

**Task 4:** [hướng dẫn Auth/Staff](docs/auth-account.md), [nghiệm thu](docs/task-4-review.md), [nhật ký](log_task_4.md). Áp dụng migration V006 trước khi khởi động WAR Task 4.

**Task 5:** [hướng dẫn Checkout COD](docs/checkout-cod.md), [nghiệm thu](docs/task-5-review.md), [nhật ký](log_task_5.md). Áp dụng V007, kiểm tra 03_checkout_preflight và V008 trước khi khởi động WAR Task 5.
