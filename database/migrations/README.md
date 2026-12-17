# Lịch migration PostgreSQL

| Thứ tự | Script | Vai trò |
|---|---|---|
| 001 | `database/01_schema.sql` | Baseline inventory/order/shipment |
| 002 | `database/02_user_cart_schema.sql` | Baseline user/customer/staff/address/cart |
| Kiểm tra | `database/checks/01_preflight.sql` | Read-only, tìm dữ liệu cần chỉnh trước khi tích hợp |
| 003 | `database/migrations/V003__order_user_references.sql` | FK customer của order, staff của history (nullable) |

Chạy theo thứ tự trên branch mới; đối với branch đã có 001/002, xác nhận đúng cấu trúc rồi chạy preflight và 003. Mỗi script cập nhật chạy trong transaction riêng với `psql -X -v ON_ERROR_STOP=1 --single-transaction`. Không dùng `DROP`, `TRUNCATE` hoặc reset DB dùng chung. 003 có thể chạy lại trên chính schema đã áp dụng; nếu có bản ghi mồ côi, toàn bộ 003 phải rollback. Không sửa lịch sử hoặc tạo user giả để làm constraint pass.

Mỗi module tiếp theo thêm migration mới theo số thứ tự sau khi thống nhất schema. Ghi việc áp dụng vào hồ sơ deploy của nhóm; chưa tích hợp Flyway/Liquibase và chưa tự chạy DDL khi Tomcat khởi động. Giữ file baseline để tránh xung đột giữa thành viên.

Chưa thêm bảng catalog, coupon, payment cũng như FK tương ứng; không quyết định thay nhóm về guest cart, số coupon, actor history hay các liên kết thanh toán cũ.
