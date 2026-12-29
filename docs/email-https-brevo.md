# Email qua HTTPS (Brevo) cho Render

Bổ sung transport Brevo qua API HTTPS, giữ SMTP mặc định và toàn bộ Email Outbox,
mẫu HTML, worker, retry và migration V009. Không cần migration mới.
API sử dụng POST https://api.brevo.com/v3/smtp/email, JSON UTF-8, api-key.
HTTP 201 nghĩa là nhà cung cấp chấp nhận yêu cầu, không đảm bảo thư đã vào inbox.
Lỗi gửi được chuyển thành MessagingException để outbox xử lý retry như trước.

## Cấu hình

Đăng ký Brevo, xác minh sender/domain theo yêu cầu của dịch vụ, tạo API key cho
transactional email. Không dùng Gmail App Password làm API key.
Tên người gửi hiển thị có thể bị nhà cung cấp thay đổi nếu dùng domain miễn phí.

```dotenv
APP_ENV=development
MAIL_ENABLED=true
MAIL_TRANSPORT=brevo
MAIL_API_KEY=
MAIL_FROM=
MAIL_REDIRECT_TO=
```

Điền key, sender đã được xác minh và mailbox thử nghiệm của chính mình trong
environment của Tomcat hoặc Render. Không commit secret. SMTP settings không cần
cho Brevo. Mặc định ngoài production phải dùng MAIL_REDIRECT_TO.
Chỉ dùng DB riêng có dữ liệu tổng hợp, không bật gửi thật cho outbox cũ chưa kiểm tra.

### Gửi đúng email khách hàng trong môi trường demo

Khi được phép gửi đến địa chỉ khách hàng, có thể giữ APP_ENV=development và đặt:

```dotenv
MAIL_ALLOW_CUSTOMER_EMAIL=true
```

Xóa MAIL_REDIRECT_TO trong cùng lần cập nhật cấu hình. Không bật đồng thời hai chế độ.
MAIL_ALLOW_CUSTOMER_EMAIL mặc định false, chỉ áp dụng cho Brevo;
không cho phép bật trong APP_ENV=local hoặc test. Production vẫn giữ chính sách cũ.
Trước khi bật, kiểm tra các hàng PENDING/SENDING trong email_outbox và xác nhận
mọi địa chỉ đích đều được phép nhận mail. Tránh gửi thông báo cho dữ liệu cũ.
Để trở lại chế độ test, đặt MAIL_ALLOW_CUSTOMER_EMAIL=false và thiết lập lại
MAIL_REDIRECT_TO đến hộp thư thử nghiệm. Không cần đổi sender, API key hay schema.
SMTP local vẫn dùng MAIL_TRANSPORT=smtp và các cấu hình SMTP hiện có.

## Kiểm thử

```powershell
mvn "-Dtest=MailConfigTest,BrevoMailClientTest,OrderEmailTemplateTest" test
mvn clean package
```

Các test HTTP giả lập localhost không cần API key thật, không gửi mail thật.
Tiếp theo dùng database test riêng, đặt một đơn và kiểm tra email_outbox:
```sql
SELECT order_id, event_type, status, attempts, sent_at
FROM email_outbox
ORDER BY id DESC LIMIT 10;
```
Kiểm tra thư thực tế tại mailbox thử nghiệm và log của Brevo. Render Free có thể
sleep, do đó EmailWorker không chạy liên tục khi service ngủ; trạng thái outbox
không tự thay đổi cho tới khi worker hoạt động lại. Giữ nguyên cơ chế retry hiện
hữu (có thể gửi lặp khi provider đã chấp nhận nhưng DB chưa ghi SENT).

Tài liệu API: https://developers.brevo.com/docs/send-a-transactional-email
