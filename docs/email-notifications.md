# Email thông báo đơn hàng (Murach Chapter 14)

## Phạm vi

- PENDING: tiếp nhận đơn, chưa xác nhận.
- CONFIRMED: nhân viên xác nhận.
- SHIPPED: xuất kho, thông tin vận chuyển.
- Chưa gửi email khi đăng ký, quên mật khẩu, hủy đơn hoặc giao thành công.

Giữ Servlet/JSP, JDBC, DAO, Service và TransactionManager. Jakarta Mail (Eclipse Angus) được đóng gói trong WAR, không cần cài JAR thủ công vào Tomcat.

## Dữ liệu và transaction

Áp dụng V009__email_outbox.sql **sau V008** trên database đã review, trong transaction. Không sửa 001–008; không tự chạy SQL khi Tomcat khởi động. WAR mới cần bảng email_outbox kể cả khi MAIL_ENABLED=false. Cấp role runtime quyền SELECT/INSERT/UPDATE trên bảng và USAGE trên identity sequence theo chính sách nhóm.

OrderService và ShipmentService chèn outbox cùng connection/transaction với order, history, tồn kho và payment liên quan. Unique (order_id,event_type) chặn tạo message trùng do replay. Snapshot nội dung và email lấy từ DB, không tin dữ liệu giá/địa chỉ nhận do client tự gửi. V009 không backfill các đơn cũ.

EmailWorker chỉ chạy khi bật MAIL_ENABLED, cứ 10 giây xử lý tối đa 10 mail, claim bằng row lock SKIP LOCKED và token/lease. SMTP chạy ngoài transaction; lỗi SMTP không rollback order. Mail gửi lỗi được thử lại theo backoff (30, 60, 120, 240 giây), tối đa 5 lần, rồi FAILED. Các event cùng đơn được claim theo thứ tự (event trước FAILED không chặn event sau). Claim SENDING hết lease được lấy lại; mỗi worker cập nhật đúng token của mình.

**Giới hạn:** unique bảo đảm một bản ghi email cho mỗi sự kiện, không phải SMTP exactly-once. Nếu SMTP đã nhận thư nhưng process/DB lỗi trước markSent, gửi lại có thể tạo thư trùng. SENT nghĩa SMTP đã chấp nhận gửi, không chứng minh người nhận đã đọc/nhận inbox. Chỉ log lỗi tổng quát, không log nội dung email hay credentials.

Mail được lưu trong DB ngay cả khi tắt worker. Khi bật, worker xử lý cả backlog. Với DB development dùng chung, chỉ định một máy chạy worker và một hộp thư của nhóm; không dùng nhiều máy bật mail với redirect khác nhau. Không bật remote SMTP trực tiếp vào email khách thật trên development.

## Cấu hình

Mặc định MAIL_ENABLED=false. Đặt biến môi trường của **Tomcat** (không phải chỉ terminal khác); xem .env.example. Để kiểm tra với máy chủ bắt email local đang chạy trên port 1025:

```powershell
$env:MAIL_ENABLED = "true"
$env:MAIL_HOST = "127.0.0.1"
$env:MAIL_PORT = "1025"
$env:MAIL_SECURITY = "none"
$env:MAIL_FROM = "store@example.invalid"
$env:MAIL_USERNAME = ""
$env:MAIL_PASSWORD = ""
$env:MAIL_REDIRECT_TO = ""
```

Địa chỉ .invalid là giả lập, chỉ phù hợp server thu thư local hoặc redirect. Với server SMTP remote, dùng thông số của nhà cung cấp, xác thực và STARTTLS/SSL; development bắt buộc MAIL_REDIRECT_TO là mailbox bạn sở hữu. Không dùng mật khẩu thật trong code/Git; không tắt kiểm tra chứng chỉ.

## Kiểm thử trước deploy

```powershell
mvn "-Dtest=MailConfigTest,OrderServiceTest,ShipmentServiceTest" "-Dit.test=DatabaseFoundationIT#emailOutboxLifecycleAndRetry+checkoutCommitReplayCancel+checkoutStaleReviewRollback" verify
```

IT áp dụng V009 trong schema riêng của fashion_test. Không bật MAIL_ENABLED trong IT: sender giả lập được inject, không gửi thư thật. Kiểm tra thêm dự án bằng mvn verify với các test hợp lệ khác. Không chạy IT trên fashion_dev.

Sau khi test pass, kiểm tra migration trên branch test, thống nhất với nhóm rồi áp dụng V009 lên development **trước** khi deploy WAR. Khởi động Tomcat với MAIL_ENABLED=false trước để kiểm tra checkout; sau đó bật SMTP test, restart Tomcat, đăng nhập customer, checkout, xác nhận và xuất hàng. Xem trạng thái trên Neon (read-only):

```sql
SELECT order_id, event_type, status, attempts, created_at, sent_at, last_error
FROM email_outbox ORDER BY id DESC LIMIT 30;
```

Các account demo hiện có trong Neon có domain .invalid: không gửi được lên Internet nếu không redirect. Trong production cần chính sách lưu/giới hạn truy cập dữ liệu email, giám sát FAILED và quy trình xử lý lỗi; không tự xóa order/đổi tồn kho để sửa email.
