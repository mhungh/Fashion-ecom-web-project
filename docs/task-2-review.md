# Nghiệm thu Task 2 — Gap Analysis v2, mục 8

Phạm vi TV1/TV2: nền tảng trước khi phát triển catalog, xác thực giao diện và checkout. Tiếp nối toàn bộ Task 1, không xóa file cũ.

| Hạng mục | Thay đổi | Trạng thái |
|---|---|---|
| Maven WAR | Giữ Java 17/Servlet 6, dependencies sẵn có; thêm Maven Failsafe | Đã chỉnh; build Maven chưa chạy |
| Biến môi trường | AppConfig, .env.example, .gitignore; default pool, không secret trong URL/toString | Smoke PASS |
| Neon TLS | verify-full mặc định/bắt buộc remote, truststore Java; local loopback opt-in | Smoke PASS; kết nối thật chưa kiểm tra |
| Transaction chung | Shared manager, rollback cả Error và Exception, không bật auto-commit khi rollback fail, đóng pool | Smoke PASS (JDBC mock); PostgreSQL IT chưa chạy |
| Migration | Giữ 001/002, preflight, thêm V003 với hai khóa ngoại đầy đủ bảng đích | Đã tạo; chưa thực thi trên DB |
| Test DB riêng | Opt-in, TEST_DB_* độc lập, schema UUID, fixture và cleanup; cấm DB/profile runtime trùng đã biết | Đã tạo IT; cần nhóm cung cấp môi trường riêng |
| Auth hiện có | Rà soát hashing/session/customer/staff, allowlist admin, principal đã xác thực, CSRF Origin/no-store | Hashing smoke PASS; test filter/servlet và E2E chưa chạy |
| Tài liệu | README, database setup, architecture, endpoints, nhật ký | Đã cập nhật |

## File mới

- `database/checks/01_preflight.sql`: báo cáo count orphan, user subtype/email; chỉ đọc.
- `database/migrations/V003__order_user_references.sql`: constraint FK order/customer, history/staff, validate trong transaction.
- `database/migrations/README.md`: thứ tự migration và lưu ý dữ liệu.
- `docs/database-setup.md`: setup Neon, test DB, psql, TLS và Tomcat.
- `src/test/java/com/fashionstore/smoke/Task2Smoke.java`, `Task2SmokeTest.java`: kiểm tra bằng JDBC proxy và Java thuần, có JUnit wrapper.
- `src/test/java/com/fashionstore/config/DatabaseFoundationIT.java`: test PostgreSQL thật khi opt-in.
- `src/test/java/com/fashionstore/controller/auth/AuthServletSupportTest.java`, `filter/AuthorizationFilterTest.java`: test CSRF và phân quyền.
- `scripts/task2-smoke.sh`: chạy test không cần dependency Maven.
- `docs/task-2-review.md`, `log_task_2.md`: nghiệm thu và diễn biến.

Các file config/TransactionManager, controller admin/auth, filter, README/architecture/endpoints, pom và env được chỉnh trực tiếp thay vì tạo bản sao lớp Java.

## Những việc còn lại trước khi đánh dấu checklist là nghiệm thu hoàn toàn

1. Tạo Neon development/test branch/database/role riêng, lấy env đúng (không đưa secret lên Git).
2. Chạy preflight và migration V003 trên DB phù hợp. Nếu có orphan, nhóm xử lý mapping hợp lệ trước khi migrate.
3. Chạy `mvn test`, rồi `mvn verify` với RUN_DB_TESTS=true và DB test riêng; kiểm tra surefire/failsafe reports. Kiểm tra WAR/Tomcat đúng JDK 17/HTTPS và các request auth/admin.
4. Chốt những quyết định vẫn mở từ Task 1 (guest cart, coupon, actor/history). Không biến đề xuất thành schema trong Task 2.
5. Tiếp tục Task 3: catalog/product/variant/image/category, FK variant và kết nối inventory; sau đó thực hiện các task còn lại theo gap v2. Production còn cần rate limit/auth/session revocation phù hợp, kiểm thử đầy đủ và rà soát dependencies trước deploy.

**Quyết định kỹ thuật Task 2:** remote TLS bắt buộc verify-full (mẫu Neon sslmode=require cần chỉnh), chỉ dùng local disable theo opt-in; migration thêm đúng FK đã có bảng đích nhưng không tự sửa dữ liệu; endpoint admin mới phải thêm vào allowlist. Không cài Flyway, không tạo warehouse, không thêm module hoặc lớp trùng lặp.

## Kết quả kiểm chứng tại workspace

- `sh scripts/task2-smoke.sh`: PASS cho nhóm config, transaction (commit, checked/runtime/Error rollback, rollback fail/abort, commit fail), hash mật khẩu.
- Java compiler module: cú pháp 79 file Java không lỗi; compile được AppConfig và 5 service Auth/Customer/Address/Cart/Staff cùng dependency Java thuần. Compiler chạy source/target 17 trên JRE 21; không thay thế kiểm tra toàn bộ API tương thích bằng JDK 17 + Maven.
- XML pom.xml và web.xml parse thành công (well-formed, không phải validation đầy đủ XSD).
- Không có Maven/psql và không có credential Neon; compile đầy đủ vướng dependency Jackson/Servlet/Hikari/JUnit chưa cài. Chưa chạy Maven JUnit, build WAR, PostgreSQL DDL/IT hay Tomcat runtime. Không tự tạo branch/DB từ tài khoản nhóm.
