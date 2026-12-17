# Hướng dẫn Auth / Customer / Staff (Task 4)

## Prerequisite và triển khai

- Áp dụng các migration đến V006 (docs/database-setup.md và database/migrations/README.md); preflight email trùng/subtype sai phải giải quyết cùng nhóm trước khi migration.
- Thiết lập DB_* bằng env như Task 2; không commit .env thật. Dùng JDK 17+, Maven, Tomcat 10.1, HTTPS (cookie Secure; HTTP localhost không gửi cookie an toàn theo cách triển khai này).
- Chạy mvn test, mvn verify trên test database riêng, mvn package; deploy WAR và restart Tomcat. Session phiên bản cũ không dùng được sau V006; đăng nhập lại.

## Cấp ADMIN đầu tiên (chỉ khi DB chưa có ADMIN)

Không có username/password mặc định, không có route HTTP bootstrap. Người phụ trách DB chạy tại terminal tin cậy trên **branch dev/test đã xác nhận**, với DB_* đã cấu hình. Lệnh từ thư mục project:

```sh
mvn -DskipTests package dependency:build-classpath -Dmdep.outputFile=target/runtime-classpath.txt
java -cp "target/classes:$(cat target/runtime-classpath.txt)" com.fashionstore.cli.AdminBootstrap
```

PowerShell:
```powershell
mvn -DskipTests package dependency:build-classpath "-Dmdep.outputFile=target/runtime-classpath.txt"
$cp = (Get-Content target/runtime-classpath.txt -Raw).Trim()
java -cp "target/classes;$cp" com.fashionstore.cli.AdminBootstrap
```

CLI hỏi email và mật khẩu 15–128 ký tự (ẩn khi gõ) và xác nhận; không nhận mật khẩu qua args. Chỉ tạo một Staff ADMIN khi chưa có bất kỳ ADMIN nào (kể cả inactive), dưới transaction lock; sẽ từ chối chạy lại. Nếu đã có admin nhưng mất quyền/mật khẩu, dùng quy trình khôi phục do nhóm/DB owner phê duyệt; không xóa admin hoặc bỏ filter để chạy bootstrap. Không chạy trên production nếu chưa được nhóm ủy quyền.

## Luồng sử dụng qua trình duyệt

1. /fashion-ecommerce/store/catalog → Đăng ký → đăng nhập Customer; đăng ký công khai luôn tạo Customer, không chọn vai trò Staff.
2. /customer/profile → cập nhật họ tên/điện thoại (email chỉ đọc). /customer/address → thêm/sửa/xóa/đặt mặc định. Địa chỉ đầu tiên mặc định; cho phép không có default sau khi xóa hoặc bỏ chọn, tối đa một default.
3. /auth/change-password → xác nhận mật khẩu hiện tại và mật khẩu mới; đổi xong đăng nhập lại. Đăng xuất bằng POST + CSRF.
4. Đăng nhập Staff/ADMIN → /api/admin/home; hiển thị đường dẫn theo role. ADMIN mở /api/admin/accounts/view để tạo staff, đổi role, khóa/mở khóa staff/customer; không thể tự đổi role hoặc khóa chính mình.
5. ADMIN quản trị catalog; ADMIN/INVENTORY_STAFF quản lý tồn; ADMIN/SALES_STAFF quản lý order; ba Staff role được truy cập shipment. Order/shipment vẫn API cho đến Task 6.

## Giao diện và API

| Route | GET | POST |
|---|---|---|
| /auth/login | JSP hoặc format=token | email,password,csrfToken; view=1 cho redirect |
| /auth/register | JSP hoặc format=token | email,password,fullName,phone,(confirmPassword khi view=1),csrfToken |
| /auth/change-password | JSP | oldPassword,newPassword,(confirmPassword khi view=1),csrfToken |
| /auth/logout | không hỗ trợ | csrfToken; view=1 redirect |
| /customer/profile | JSP hoặc format=text | fullName,phone,csrfToken |
| /customer/address | JSP; new=1,edit=ID hoặc format=text | action add/update/delete/setDefault; id khi cần; street,ward,district,city,isDefault=true khi lưu; CSRF |
| /api/admin/home | Staff portal | — |
| /api/admin/accounts/view | Quản trị account ADMIN | — |
| /api/admin/staff | JSON list limit/offset (hoặc staffId text) | action=create/updateRole/activate/deactivate; form-urlencoded; X-CSRF-Token |
| /api/admin/customers | JSON list limit/offset | action activate/deactivate,customerId; form-urlencoded; X-CSRF-Token |

Client cũ lấy token từ GET /auth/login?format=token, không cho token vào URL; POST với token hoặc header. Login thay session/token; lấy token mới sau login. HTML form view=1 thành công redirect 303; POST không view giữ plain text trước đây. API admin bắt buộc header X-CSRF-Token.

## Quyết định và giới hạn MVP

- PasswordUtil giữ PBKDF2/hash cũ, mã nguồn không lưu mật khẩu plaintext. Validate email/địa chỉ/họ tên/phone/độ dài ở server. Password whitespace không được trim; reject toàn blank; 15–128 ký tự khi tạo/đổi.
- Session mới sau login, timeout 30 phút, secure/HttpOnly cookie, CSRF token; Auth version kiểm tra DB ở request protected tiếp theo (không hủy retroactive request đang thực thi). UI catalog là công khai, chỉ hiển thị account hint theo session; không được coi hint là cấp quyền.
- Login: 10 attempts/5 phút/IP, register 5/5 phút/IP, change password 10/5 phút/user; bounded in-memory trên một instance. Dựa vào getRemoteAddr, không tự tin header X-Forwarded-For. Nếu reverse proxy/multi-node, cần cấu hình proxy tin cậy, shared limiter và test trước triển khai. Đây không phải cam kết chống mọi tấn công.
- Không làm guest cart, reset password/email verification/OTP, checkout, payment hoặc role mới trong Task 4. Chưa có thu hồi email hoặc password reset production; cần thêm theo yêu cầu và kiểm tra bảo mật.
- Tất cả data IT synthetic, cấp riêng schema test; không chạy trên production.

## Nghiệm thu

```sh
sh scripts/task4-smoke.sh
mvn test
# cấu hình RUN_DB_TESTS=true và TEST_DB_* riêng trước:
mvn verify
```

DatabaseFoundationIT bổ sung AccountChecks: first ADMIN, duplicate email, non-admin staff forbidden, đổi role rồi đổi lại không phục hồi phiên cũ, lock/unlock, change password, customer profile, địa chỉ khác chủ, cập nhật default đồng thời. Test trình duyệt thêm đăng nhập/register sai, thiếu CSRF, logout, route role, form XSS escaped, refresh sau submit; xem docs/task-4-review.md.
