# Thiết lập NeonDB và PostgreSQL — Task 2

## 1. Tách môi trường

Tạo các Neon branch/database/role độc lập (không dùng dữ liệu thật cho test):

| Môi trường | Database ví dụ | Role ví dụ | Biến môi trường |
|---|---|---|---|
| Development | fashion_dev | fashion_dev_role | DB_* |
| Integration test | fashion_test | fashion_test_role | TEST_DB_* |
| Production | fashion_prod | fashion_app_role | DB_* ở server triển khai |

Ví dụ chỉ minh họa, không phải thông tin đăng nhập. Ưu tiên direct endpoint (không phải hostname -pooler) khi chạy migration và IT; giữ pool Tomcat nhỏ. Role migration/test cần quyền DDL phù hợp; role runtime chỉ cấp quyền truy cập dữ liệu cần thiết, không nên là owner/superuser trong production.

## 2. JDBC và TLS

Dùng thông tin kết nối từ Neon Console. Tách username/password vào các biến môi trường, không dán URL chứa credential.

```dotenv
APP_ENV=development
DB_URL="jdbc:postgresql://YOUR-DEV-HOST.neon.tech/fashion_dev?sslmode=verify-full&channelBinding=require"
DB_USERNAME=
DB_PASSWORD=
DB_POOL_SIZE=5
```

Với Tomcat, DB_URL phải ghi rõ `sslmode=verify-full` khi kết nối Neon. URL mẫu Neon có `sslmode=require` cần sửa thành `verify-full`: require mã hóa nhưng không xác minh đầy đủ danh tính máy chủ. Code dùng `DefaultJavaSSLFactory` với truststore Java và hostname verification của driver. Nếu thiếu CA, kiểm tra/cập nhật JDK/truststore theo quy trình quản trị; không tắt TLS để xử lý lỗi kết nối. Local PostgreSQL trên chính máy mới được dùng `sslmode=disable` và `APP_ENV=local` (hoặc test); remote vẫn bắt buộc verify-full.

Đặt biến môi trường của chạy Maven/Tomcat/IDE; Java không tự đọc file `.env`. Không gửi ảnh chụp secret, không commit file cấu hình thật. `.env.example` chỉ là mẫu. Tạo branch/role và đặt credential bằng chính tài khoản Neon của nhóm.

## 3. Áp dụng schema (không reset)

Cài PostgreSQL client (psql). Trên branch development hoặc branch test mới, cấu hình PSQL bằng các biến môi trường PGHOST, PGPORT, PGDATABASE, PGUSER, PGSSLMODE=verify-full và PGSSLROOTCERT (đường dẫn tới CA bundle tin cậy tương ứng với phiên bản libpq); nhập mật khẩu khi psql hỏi. Kiểm tra branch/host/database trước khi thực thi. Không dán DSN bí mật vào terminal history. Chạy từ thư mục gốc:

```bash
psql -X -W -v ON_ERROR_STOP=1 --single-transaction -f database/01_schema.sql
psql -X -W -v ON_ERROR_STOP=1 --single-transaction -f database/02_user_cart_schema.sql
psql -X -W -v ON_ERROR_STOP=1 -f database/checks/01_preflight.sql
# Sau khi kiểm tra các đếm vấn đề và phối hợp xử lý dữ liệu cũ:
psql -X -W -v ON_ERROR_STOP=1 --single-transaction -f database/migrations/V003__order_user_references.sql
psql -X -W -v ON_ERROR_STOP=1 --single-transaction -f database/migrations/V004__catalog_schema.sql
psql -X -W -v ON_ERROR_STOP=1 -f database/checks/02_catalog_preflight.sql
# Chỉ tiếp tục khi preflight = 0, đã đối chiếu dữ liệu catalog thật:
psql -X -W -v ON_ERROR_STOP=1 --single-transaction -f database/migrations/V005__catalog_references.sql
# Kiểm tra lại 01_preflight; xử lý email/subtype dữ liệu cũ trước V006:
psql -X -W -v ON_ERROR_STOP=1 -f database/checks/01_preflight.sql
psql -X -W -v ON_ERROR_STOP=1 --single-transaction -f database/migrations/V006__auth_session_version.sql
psql -X -W -v ON_ERROR_STOP=1 --single-transaction -f database/migrations/V007__checkout_schema.sql
psql -X -W -v ON_ERROR_STOP=1 -f database/checks/03_checkout_preflight.sql
# DỪNG nếu bất kỳ count > 0; chỉ chạy V008 khi đã đối soát mapping thật.
psql -X -W -v ON_ERROR_STOP=1 --single-transaction -f database/migrations/V008__checkout_references.sql
psql -X -W -v ON_ERROR_STOP=1 --single-transaction -f database/migrations/V009__email_outbox.sql
psql -X -W -v ON_ERROR_STOP=1 --single-transaction -f database/migrations/V010__vnpay_sandbox.sql
psql -X -W -v ON_ERROR_STOP=1 --single-transaction -f database/migrations/V011__inventory_adjustment_requests.sql
psql -X -W -v ON_ERROR_STOP=1 --single-transaction -f database/migrations/V012__inventory_adjustment_audit.sql
psql -X -W -v ON_ERROR_STOP=1 --single-transaction -f database/migrations/V013__email_payment_event.sql
psql -X -W -v ON_ERROR_STOP=1 --single-transaction -f database/migrations/V014__email_cancel_event.sql
psql -X -W -v ON_ERROR_STOP=1 --single-transaction -f database/migrations/V015__email_refund_event.sql
```

Branch đã có schema 001/002: kiểm tra phiên bản và cấu trúc thật trước, chạy preflight rồi migration 003; không chạy lại baseline một cách mù quáng (baseline có đoạn import payment cũ). Nếu tìm thấy orphan/mismatch, dừng lại và xác minh mapping với người phụ trách; không xóa khách hàng/order/history để ép constraint thành công. Nếu validation fail, 003 rollback toàn bộ; không tự sửa dữ liệu.

Tomcat kiểm tra kết nối khi khởi động nhưng không tự áp dụng SQL migration. Nhóm quản lý lịch sử migration theo [README](../database/migrations/README.md). Chưa có seed tài khoản mặc định.

## 4. Test DB riêng

Tạo database riêng kết thúc bằng `_test`, ưu tiên trên Neon branch cô lập, dùng role test riêng có CREATE SCHEMA (không dùng production role). Cấu hình các biến:

```dotenv
RUN_DB_TESTS=true
TEST_DB_URL="jdbc:postgresql://YOUR-TEST-HOST.neon.tech/fashion_test?sslmode=verify-full&channelBinding=require"
TEST_DB_USERNAME=
TEST_DB_PASSWORD=
```

Chạy tại thư mục gốc:

```bash
mvn test
mvn verify
```

Không có `RUN_DB_TESTS=true`: Failsafe đánh dấu DB IT là skipped, không kết nối DB thật. Khi bật cờ, thiếu TEST_DB_* hoặc trùng endpoint/database/role đã cấu hình thì test fail an toàn. IT không đọc DB_PASSWORD; tạo một schema `it_fashion_<UUID>` và xác minh current_schema trước DDL; chạy baseline/migration và fixtures rồi dọn **chính schema tạo trong lần chạy**. Tắt cờ sau khi test hoàn tất. Nếu test bị ngắt đột ngột, kiểm tra schema IT còn sót trên test DB và dọn thủ công chỉ sau khi xác minh đúng schema.

Đối với local PostgreSQL, sử dụng database/role riêng kết thúc _test, JDBC loopback có sslmode=disable. Không dùng production hoặc dữ liệu khách hàng thật.

## 5. Deploy và auth

- Dùng Tomcat 10.1, JDK 17+, HTTPS, cookie Secure/HttpOnly và UTF-8; lấy CSRF token cho API từ GET /auth/login?format=token rồi gửi trong header X-CSRF-Token hoặc trường form (không gửi trong URL).
- Login tạo session mới và CSRF token mới; sau login lấy token mới. Admin API chỉ chấp nhận token ở header. Các request có Origin phải đúng origin ứng dụng; nếu có reverse proxy, cấu hình Tomcat scheme/host/port đúng và chỉ tin proxy được quản trị.
- Catalog/cart đã nối dữ liệu thật từ Task 3; Task 4 đã có JSP auth/profile/address/admin accounts. Checkout, payment, coupon và giao diện cart đầy đủ thuộc tác vụ sau.
- Dùng `ServletSupport.transactionManager(getServletContext())` tại servlet; service gọi `inTransaction(c -> ...)`, truyền cùng c cho mọi DAO trong nghiệp vụ. Không gọi inTransaction lồng nhau hoặc commit/rollback/close từ DAO; tránh retry mù khi commit/connection lỗi.

Tham khảo kỹ thuật:
- pgJDBC TLS: https://jdbc.postgresql.org/documentation/ssl/
- Failsafe: https://maven.apache.org/surefire/maven-failsafe-plugin/

Task 3 bổ sung kiểm thử catalog/cart và hai transaction cạnh tranh SKU cuối vào DatabaseFoundationIT, dùng cùng cấu hình TEST_DB_*.

Task 4: chạy V006 trước khi khởi động WAR; xem docs/auth-account.md để cấp ADMIN đầu tiên bằng CLI offline (không tạo tài khoản/mật khẩu mặc định). DB IT bổ sung bootstrap, session version, role/active và address ownership.

Task 5: V007 và V008 phải có trước khi chạy WAR; tạo Coupon/Payment/CheckoutRequest và FK. Cập nhật quyền runtime tối thiểu trên bảng và identity sequence mới theo cách nhóm đang cấp quyền. IT áp dụng đầy đủ migration trong schema test cô lập; có kịch bản song song và lỗi SQL cuối transaction. Xem [checkout](checkout-cod.md).

## Tomcat JNDI

1. Chạy `mvn clean verify` với JDK 17 trở lên. Dùng Tomcat 10.1. Đặt driver PostgreSQL vào thư mục lib dùng chung của Tomcat để server có thể tạo DataSource trước khi nạp ứng dụng. Nếu chưa có driver, trên macOS chạy hai lệnh sau khi đặt CATALINA_BASE đúng thư mục máy chủ.

```sh
mkdir -p "$CATALINA_BASE/lib"
cp "$HOME/.m2/repository/org/postgresql/postgresql/42.7.5/postgresql-42.7.5.jar" "$CATALINA_BASE/lib/"
```

2. Trong IntelliJ, mở Run → Edit Configurations → Tomcat Server → Server → VM options và thêm dòng sau để Tomcat đọc biến môi trường trong context.xml.

```text
-Dorg.apache.tomcat.util.digester.PROPERTY_SOURCE=org.apache.tomcat.util.digester.EnvironmentPropertySource
```

Nếu chạy bằng catalina.sh, thêm tùy chọn này vào CATALINA_OPTS trong bin/setenv.sh của CATALINA_BASE.

3. Đặt APP_ENV, DB_URL, DB_USERNAME, DB_PASSWORD và DB_POOL_SIZE=5 trong môi trường của Tomcat theo mẫu ở trên. Không đưa mật khẩu vào WAR. Triển khai target/fashion-ecommerce.war và khởi động lại Tomcat. Nếu IDE dùng context riêng, bảo đảm Resource trong META-INF/context.xml cũng có trong context được triển khai.
4. Tomcat cấp Resource jdbc/fashionstore. ConnectionPool tra java:comp/env/jdbc/fashionstore qua JNDI. Listener kiểm tra kết nối bằng isValid(5) trước khi mở ứng dụng. Nếu thiếu tên JNDI, kiểm tra Resource. Nếu thiếu org.postgresql.Driver, kiểm tra lib của server.
5. Khi chạy CLI hoặc kiểm thử ngoài Tomcat, DataSourceProvider dùng PGSimpleDataSource trực tiếp. Không cần máy chủ JNDI để chạy Maven. Với checkout VNPay, áp dụng V010 sau V009 trên DB thử.
