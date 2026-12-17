# Nhật ký tác vụ 4 — Auth, Profile, Address và quản lý Staff

## 01 — Khôi phục source và xác định phạm vi
- Giải nén nguyên bản Task 3 sang thư mục riêng. Giữ log Task 1–3. Theo Gap Analysis v2 mục 8, hoàn thiện chức năng Auth, Profile, Address, quản lý Staff và giao diện; không làm checkout/Coupon/Payment ở bước này.

## 02 — Rà soát dịch vụ và schema xác thực
- Giữ AuthService/PasswordUtil/CustomerService/AddressService/StaffService và DAO/DTO sẵn có. V006 thêm auth_version (không đổi hash/email), trigger tăng version khi đổi password, role hoặc active; session cũ phải đăng nhập lại.
- Bổ sung SessionSecurity kiểm tra ID, loại, role/active và version; các DTO phiên cũ vẫn tương thích mã nguồn nhưng version 0 không được chấp nhận.
- Đổi password theo ID lấy từ session, giữ overload cũ; kiểm tra dummy hash cho email không tồn tại. Profile lock active customer trước ghi.
- StaffService serialize các thao tác quản trị staff/first-admin; yêu cầu admin hiện tại trong DB, chặn tự đổi role/active. Bootstrap chỉ có thể dùng offline, từ chối nếu đã có bất kỳ ADMIN (kể cả inactive).

## 03 — Vòng đời session, role và bootstrap
- Dùng chung AuthenticationFilter cho /api/admin/*, /customer/* và /auth/change-password; xác minh DB version, role, active trên từng request; khách truy cập trang riêng được chuyển login, API POST thiếu session trả 401. Khóa quyền sai role.
- Session login đổi ID, CSRF token mới, timeout 30 phút; giữ 2 kiểu principal cũ nhưng tuyệt đối không cho cả hai cùng tồn tại. Không nhận ID/role từ request.
- Thêm CLI AdminBootstrap nhập mật khẩu ẩn trong terminal, không seed mật khẩu/admin mặc định hoặc HTTP bootstrap. Thêm AttemptLimiter bounded per IP để hạn chế login/register thử nhiều lần.

## 04 — Servlet và trang được bảo vệ
- GET login/register/profile/address đổi từ text sang JSP; giữ GET ?format=token (auth), ?format=text (profile/address) và POST plain text cho client cũ; form view=1 redirect 303 để tránh submit lại.
- Login/register/change-password có validate, CSRF, limiter; logout POST. Change-password không lấy user ID/email tùy ý, invalidate session. Lỗi form không echo password.
- Profile và sổ địa chỉ dùng Customer ID từ session, hỗ trợ thêm/sửa/xóa/đặt mặc định, không chọn customerId từ form. Giữ quy tắc tối đa một default (cho phép chưa có default).
- Thêm StaffHomeServlet (role portal) và AdminAccountsViewServlet; tái dùng 2 API admin Staff/Customer hiện có, không tạo API trùng.

## 05 — Giao diện Customer/Auth JSP
- Tạo login/register/change-password, profile, address list/form, fragment nav/menu/messages dùng lại; responsive CSS cùng style Task 3.
- Form đủ label, autocomplete, CSRF; c:out dữ liệu, không echo mật khẩu; POST/redirect/GET. Tích hợp menu với catalog/detail và link đăng nhập khi chưa có Customer.

## 06 — Admin UI và role portal
- StaffHome JSP hiển thị link theo quyền đã có; order/shipment còn API (UI nghiệp vụ Task 6). Admin accounts JSP dùng API Staff/Customer hiện có và JS form urlencoded + X-CSRF-Token.
- Hỗ trợ tạo Staff, đổi role, khóa/mở khóa Staff và Customer, pagination; chặn thao tác với chính ADMIN đang đăng nhập cả UI/service. DOM dùng textContent; mật khẩu không lưu/truyền URL và reset form sau submit.
- Thêm link quay về role portal từ màn hình kho/catalog.

## 07 — Validation và kiểm thử
- Dùng AccountValidation chung cho profile/register/address (trim, giới hạn, control char và số điện thoại tùy chọn), unique email không phân biệt hoa thường; preflight trước migration nếu dữ liệu legacy trùng.
- Unit smoke: session version/role, limiter per IP, validation; mở rộng allowlist tests. DatabaseFoundationIT tái dùng schema riêng, áp dụng V006 và bootstrap initial admin, kiểm tra tạo staff, role/active/password revocation, email trùng, quyền sở hữu address và hai request đồng thời đổi default.

## 08 — Kiểm tra và tài liệu
- Task 2/3/4 smoke PASS; 109 Java parse syntax không lỗi (Java core auth/session/customer/address/staff compile), 5 JS node --check PASS; XML parse, mapping unique, admin allowlist, JSP/fragment/asset refs PASS.
- Chỉnh form create Staff dùng method POST kể cả khi JS không tải, không đưa mật khẩu vào URL. Thêm test principal hỗn hợp fail-closed.
- Cập nhật README, database-setup, migrations, endpoints, architecture, catalog; thêm docs/auth-account.md (bootstrap CLI, API/forms, quyền và migration), docs/task-4-review.md.
- Chưa chạy Maven, PostgreSQL migration/IT, JSP/Tomcat runtime vì môi trường thiếu tool/credential. Không thay đổi NeonDB thật, không đồng nhất smoke PASS với E2E.

## 09 — Bàn giao
- Mở rộng ErrorHandlingFilter cho auth/customer, Retry-After cho 429, cả service lẫn controller chặn password mới trùng cũ; chạy lại Task 4 smoke/XML PASS.
- ZIP tích lũy từ Task 3, giữ nguyên nhật ký Task 1–3; log Task 4 độc lập trùng bản trong ZIP. Hướng dẫn first ADMIN, test và V006 tại docs/auth-account.md. Không phải WAR đã deploy.
