# Nghiệm thu Task 4 — Auth, Profile, Address, Staff

Phạm vi Gap Analysis v2 mục 8, task TV1. Giữ mã nguồn tích lũy từ Task 1–3.

| Hạng mục | Kết quả mã nguồn | Kiểm chứng |
|---|---|---|
| Login/register | JSP, validate, session rotation, role redirect, rate limit | Service Java core compile; Tomcat E2E chờ |
| Logout/change-password | POST CSRF, ID session, kiểm tra mật khẩu cũ, invalidate | Smoke session PASS; DB IT chờ |
| Profile | Customer ID session, email read-only, lock active row | Core compile; IT chờ |
| Address | list/form/add/update/delete/default, ownership, transaction | Core compile; IT concurrency chờ |
| Staff role | Staff home, reuse admin API, create/role/activate/deactivate | Code + mapping check; IT/HTTP chờ |
| Customer management | Admin account page khóa/mở khóa Customer | Code + JS syntax PASS |
| Session revocation | Migration V006 + auth version + filter chung | Pure Java smoke PASS; trigger/DB IT chờ |
| Admin bootstrap | CLI terminal, no default password, one-time | Code; DB IT chờ |
| Tests | Task4Smoke, JUnit wrapper, extend existing IT | Task 2/3/4 smoke PASS, Maven/JUnit chờ |

## File bổ sung chính

- V006__auth_session_version.sql: unique email, version, triggers.
- AccountValidation, SessionSecurity, AttemptLimiter: validation, check phiên, giới hạn thử.
- AdminBootstrap: bootstrap offline.
- StaffHomeServlet, AdminAccountsViewServlet: portal và giao diện account.
- JSP auth/login,register,change-password; customer/profile,addresses,address-form; admin/home,accounts; fragments.
- account.css, account.js, accounts-admin.js.
- AccountChecks, Task4Smoke, Task4SmokeTest, scripts/task4-smoke.sh.
- docs/auth-account.md, docs/task-4-review.md, log_task_4.md.

Các Auth/Profile/Address/Staff/Customer servlet và service, DAO, DTO, filter được chỉnh trực tiếp thay vì bản sao.

## Quyết định cần nhóm biết

Unique email không phân biệt hoa thường, phone quốc tế tổng 7–15 số nếu có; auth_version cần migration V006 và login lại. Rate limiter in-memory là mức MVP; chưa có distributed limit/MFA/reset email. Không tạo admin mặc định hoặc bypass auth. Default address giữ bội số 0..1, địa chỉ đầu tiên mặc định; không tự đổi quyết định Task 1. Các trang có form thực tế, JSP không chạy trực tiếp ngoài container.

## Kết quả kiểm thử thực tế

- PASS scripts/task2-smoke.sh, scripts/task3-smoke.sh, scripts/task4-smoke.sh; compile Java core bằng compiler module JRE 21 (source/target 17), không thay thế Maven/JDK17 compatibility.
- Parse syntax 109 Java files không lỗi; node --check 5 JS files; XML pom/web well-formed; kiểm tra mapping unique, allowlist admin, JSP/fragment/asset references tồn tại.
- Không có Maven/psql/Neon credential/Tomcat runtime, chưa compile toàn WAR/JSP bằng Maven, chưa run JUnit/DB IT, chưa chạy browser E2E. Không truy cập hoặc sửa NeonDB thật.
- Cần thực thi migration V006 trên test branch, mvn verify, thử JSP/role/CSRF/IDOR session invalidation, kiểm tra rate-limit và auth trong môi trường triển khai. Chỉ đánh dấu nghiệm thu sau các bước này.
