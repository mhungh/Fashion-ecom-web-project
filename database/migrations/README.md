# Lịch migration PostgreSQL

| Thứ tự | Script | Vai trò |
|---|---|---|
| 001 | `database/01_schema.sql` | Baseline inventory/order/shipment |
| 002 | `database/02_user_cart_schema.sql` | Baseline user/customer/staff/address/cart |
| Kiểm tra | `database/checks/01_preflight.sql` | Read-only, tìm dữ liệu cần chỉnh trước khi tích hợp |
| 003 | `database/migrations/V003__order_user_references.sql` | FK customer của order, staff của history (nullable) |
| 004 | `database/migrations/V004__catalog_schema.sql` | Category/Product/Variant/Image và unique/check/index |
| Kiểm tra | `database/checks/02_catalog_preflight.sql` | Read-only: đếm variant/SKU thiếu hoặc sai |
| 005 | `database/migrations/V005__catalog_references.sql` | FK inventory/cart/order -> variant, bổ sung stock 0 cho variant còn thiếu |
| 006 | `database/migrations/V006__auth_session_version.sql` | Unique email chuẩn hóa; auth_version và trigger cho password/active/role |
| 007 | `database/migrations/V007__checkout_schema.sql` | Coupon, Payment COD và idempotency |
| Kiểm tra | `database/checks/03_checkout_preflight.sql` | Kiểm tra ID Coupon/Payment và liên kết chính |
| 008 | `database/migrations/V008__checkout_references.sql` | FK order_coupons, order_payments và payment chính của order |
| 009 | `database/migrations/V009__email_outbox.sql` | Outbox thông báo email, unique theo đơn/sự kiện |
| 010 | `database/migrations/V010__vnpay_sandbox.sql` | Cho phép phương thức VNPAY, lưu mã giao dịch của cổng |
| 011 | `database/migrations/V011__inventory_adjustment_requests.sql` | Chống xử lý lặp khi điều chỉnh tồn |
| 012 | `database/migrations/V012__inventory_adjustment_audit.sql` | Lưu người điều chỉnh tồn và lý do |
| 013 | `database/migrations/V013__email_payment_event.sql` | Thư báo đã thanh toán (PAID) |
| 014 | `database/migrations/V014__email_cancel_event.sql` | Thư báo đơn đã hủy (CANCELLED) |
| 015 | `database/migrations/V015__email_refund_event.sql` | Thư báo đã hoàn tiền (REFUNDED) |

Chạy theo thứ tự trên branch mới; đối với branch đã có 001/002, xác nhận đúng cấu trúc rồi chạy preflight và 003. Mỗi script cập nhật chạy trong transaction riêng với `psql -X -v ON_ERROR_STOP=1 --single-transaction`. Không dùng `DROP`, `TRUNCATE` hoặc reset DB dùng chung. 003 có thể chạy lại trên chính schema đã áp dụng; nếu có bản ghi mồ côi, toàn bộ 003 phải rollback. Không sửa lịch sử hoặc tạo user giả để làm constraint pass.

Mỗi module tiếp theo thêm migration mới theo số thứ tự sau khi thống nhất schema. Ghi việc áp dụng vào hồ sơ deploy của nhóm; chưa tích hợp Flyway/Liquibase và chưa tự chạy DDL khi Tomcat khởi động. Giữ file baseline để tránh xung đột giữa thành viên.

Task 5 bổ sung Coupon/Payment; không tự thay đổi các liên kết lịch sử hay bội số chưa được nhóm chốt.


## Checkout trên database đã có dữ liệu cũ

Chạy V007 trên branch test rồi 03_checkout_preflight; chỉ chạy V008 nếu tất cả count = 0. Nếu chưa có dữ liệu coupon/payment thật tương ứng, dừng và nhập mapping thật theo ID gốc (đồng bộ identity sequence sau import). Không lấp ID bằng dữ liệu giả, không xóa order. Giữ khóa chính order_payments(payment_id); orders.payment_id chỉ là payment chính và được FK ghép bảo đảm cùng đơn. Không áp UNIQUE(order_id) lên các liên kết cũ. Bản MVP mới chỉ tạo một coupon (tùy chọn) và một payment COD mỗi đơn; đọc Payment qua primary pointer, đơn legacy thiếu primary pointer cần đối soát, không tự gán.

## Catalog trên database đã có dữ liệu cũ

Chạy 004 trước, **dừng ở preflight** nếu có inventory/cart/order_item trỏ đến variant chưa tồn tại hoặc SKU không khớp. Nhóm cần nhập catalog thật và giữ đúng ID/SKU theo nguồn dữ liệu, đồng bộ identity sequence nếu nhập ID thủ công (DB owner kiểm tra, không reset về giá trị nhỏ hơn max ID). Chỉ chạy 005 khi preflight bằng 0. 005 validate FK và tạo stock 0 cho variant chưa có inventory row; không cập nhật/xóa dữ liệu tồn hiện có. Mỗi bước trong transaction riêng; không deactive/tạo dữ liệu giả để qua constraint. Không chạy migration trực tiếp production khi chưa backup, review và test branch.

Ứng dụng tạo variant và stock trong cùng transaction; unique/FK chặn stock trùng hoặc ghép sai SKU. Insert trực tiếp vào catalog bên ngoài ứng dụng có thể thiếu stock; hạn chế quyền DML và dùng service hoặc migration đã duyệt. Không tạo Warehouse.


## Auth version (Task 4)

Trước V006, kiểm tra lại 01_preflight (đặc biệt email trùng không phân biệt hoa thường và user không có đúng một subtype). Không merge/xóa tài khoản hoặc đổi hash tự động. Unique index trên lower(btrim(email)) chặn trùng; nếu có duplicate migration rollback. V006 thêm version 1 cho tài khoản cũ và trigger tăng khi đổi password_hash, is_active hoặc role Staff. Triển khai cùng bản WAR Task 4 sau test branch và backup; session Task 3/version 0 không còn hợp lệ. Restart Tomcat, đăng nhập lại. Giữ nguyên các tài khoản và dữ liệu nghiệp vụ.
