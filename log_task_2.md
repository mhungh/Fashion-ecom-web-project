# Nhật ký tác vụ 2 — nền tảng NeonDB / PostgreSQL / xác thực

## 01 — Đã hoàn thành: khôi phục nguồn
- Giải nén bản bàn giao Task 1 vào thư mục riêng; giữ nguyên ZIP nguồn và log_task_1.md.
- Phạm vi theo Gap Analysis v2 mục 8: pom.xml, env/TLS, schema/migration PostgreSQL, test database riêng, transaction chung, auth hiện có. Không triển khai module sản phẩm/checkout ở Task 2, không tự áp dụng quyết định nghiệp vụ Task 1 chưa được duyệt.

## 02 — Đã hoàn thành: Maven, cấu hình môi trường và TLS
- Giữ dependency Jakarta Servlet 6/JSTL, pgJDBC, HikariCP, Jackson và JUnit hiện có; thêm Failsafe 3.5.2 để phân tách test tích hợp (*IT) khỏi unit test.
- AppConfig xác thực JDBC URL PostgreSQL, mặc định verify-full, không cho ghi credential/factory trong URL, chỉ cho sslmode=disable tại loopback khi APP_ENV=local/test; sửa pool size rỗng và che thông tin nhạy cảm trong toString.
- DataSourceProvider dùng truststore Java, pool nhỏ, fail-fast; cập nhật .env.example và .gitignore. Giữ bí mật ở biến môi trường; không kết nối Neon thật tại bước này.

## 03 — Đã hoàn thành: transaction chung
- TransactionManager dùng chung cho mọi servlet từ AppContextListener; giữ API inTransaction và DAO dùng Connection do service truyền vào.
- Sửa rollback khi gặp lỗi dạng Error hoặc Exception; không tự bật auto-commit sau khi rollback thất bại, thử abort kết nối lỗi, luôn đóng connection. Không tự retry khi kết quả commit chưa rõ.
- AppContextListener kiểm tra kết nối khi khởi động, đóng pool khi thất bại/dừng ứng dụng. Bỏ tạo transaction manager rời tại servlet admin, không thay đổi logic order/shipment.

## 04 — Đã hoàn thành: schema và migration an toàn
- Giữ nguyên hai baseline đã tồn tại của các thành viên; bổ sung V003 thực thi 2 FK đã đủ bảng đích (orders.customer_id và order_status_history.changed_by_staff_id), actor NULL vẫn hợp lệ.
- Thêm preflight chỉ đọc: đếm orphan, user chưa có hoặc có 2 subtype, email không chuẩn/đụng nhau; không tự thay đổi dữ liệu. Tài liệu migration ghi thứ tự áp dụng, transaction và rollback.
- Chưa đưa Product/Coupon/Payment hoặc thay đổi quan hệ nghiệp vụ Task 1 vào schema. Không chạy DDL trên database của nhóm.

## 05 — Đã hoàn thành: rà soát và gia cố auth hiện có
- Giữ AuthService, UserDAO, PBKDF2, session Customer/Staff và servlet login/register/logout/change-password, profile/address/cart; không tạo AuthService hoặc PasswordUtil thứ hai.
- AuthorizationFilter giới hạn chính xác endpoint admin hiện có (gồm cả /api/admin/inventory/view), mặc định từ chối endpoint chưa cấp quyền; actor admin lấy principal do AuthenticationFilter đã xác thực, không đọc session lần nữa.
- Dùng chung kiểm tra Origin cho form và API admin nếu request có Origin; token CSRF vẫn bắt buộc cho thao tác ghi. Bảo toàn cookie HTTPS/HttpOnly, không thêm trang login trong Task 2.
- Rate limit, thu hồi các session khác sau đổi mật khẩu, giao diện và E2E trình duyệt là việc cần theo dõi; chưa tuyên bố hệ thống đạt chuẩn bảo mật triển khai thực tế.

## 06 — Đã hoàn thành: kiểm thử đơn vị và PostgreSQL riêng
- Thêm Task2SmokeTest (config/secret/TLS, commit/rollback/abort, PBKDF2), AuthorizationFilterTest, AuthServletSupportTest; giữ nguyên test OrderService/ShipmentService.
- Thêm DatabaseFoundationIT chạy theo Failsafe khi RUN_DB_TESTS=true: bắt buộc TEST_DB_* và DB kết thúc _test; không dùng fallback DB runtime, từ chối trùng DB/role nếu có cấu hình runtime. Dùng schema ngẫu nhiên cho từng lần chạy, chỉ dọn schema tự tạo.
- IT cài cả baseline + migration, kiểm thử FK/order/history, đăng ký/đăng nhập, đổi mật khẩu, inactive, role staff và rollback PostgreSQL thật. Việc chạy IT chờ Neon test riêng và công cụ Maven; không đánh dấu kết quả chưa chạy là pass.

## 07 — Đã hoàn thành: tài liệu setup và đối chiếu route
- Cập nhật README, architecture, endpoints theo mã thật; tài liệu database-setup.md hướng dẫn branch/role riêng, JDBC/TLS, thứ tự psql/migration, test opt-in, deploy HTTPS và cách dùng transaction.
- Kiểm tra lại route auth/admin; nhất quán principal request đã xác thực cho admin customer/staff và no-store cho admin + auth. IT yêu cầu direct endpoint để schema isolation ổn định.
- Giữ log_task_1.md và các artifact business diagram Task 1 nguyên trạng.

## 08 — Đã hoàn thành: kiểm chứng tại workspace
- Chạy smoke bằng compiler module của JRE 21 (source/target 17): PASS config, transaction commit/rollback/abort, password hashing; parse cú pháp 79 file Java không lỗi.
- Compile AppConfig và AuthService/CustomerService/AddressService/CartService/StaffService với các dependency Java thuần: thành công. Parse XML pom.xml và web.xml: thành công.
- Không có Maven/psql/credential Neon; compile toàn bộ thiếu thư viện ngoài (Jackson/Servlet/Hikari/JUnit). Chưa chạy Maven test/verify, WAR, migration hay IT trên PostgreSQL thật. Tài liệu task-2-review.md ghi riêng phần hoàn thành code và phần cần nghiệm thu.

## 09 — Đã hoàn thành: chuẩn bị bàn giao Task 2
- So sánh với ZIP Task 1: không xóa file, log Task 1 và tài liệu business diagram giữ nguyên. Bản bàn giao là source ZIP tiếp nối, không phải WAR production.
- Bản log độc lập được lấy nguyên văn từ thư mục dự án; kèm docs/task-2-review.md. Nghiệm thu DB/Maven/Tomcat vẫn cần nhóm thực hiện theo hướng dẫn.
