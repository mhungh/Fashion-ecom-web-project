# Endpoints — snapshot sau Task 2

Các đường dẫn bên dưới là mapping servlet hiện có, tương đối với context path `/fashion-ecommerce`. Chưa phải API contract cuối cùng; chưa kiểm thử trên Tomcat thật.

| Mapping | Method hiện có | Auth/phân quyền |
|---|---|---|
| /auth/login | GET token, POST login | Public; POST CSRF |
| /auth/register | GET token, POST register | Public; POST CSRF |
| /auth/logout | POST | Customer/Staff session, CSRF |
| /auth/change-password | POST | Customer/Staff session, CSRF |
| /customer/profile | GET, POST | Customer; kiểm tra active; ghi cần CSRF |
| /customer/address | GET, POST | Customer; kiểm tra ownership/active; ghi cần CSRF |
| /customer/cart | GET, POST | Customer; active; ghi cần CSRF, catalog chưa hoàn chỉnh |
| /api/admin/inventory | GET, POST | ADMIN, INVENTORY_STAFF |
| /api/admin/inventory/view | GET | ADMIN, INVENTORY_STAFF |
| /api/admin/orders | GET, POST | ADMIN, SALES_STAFF |
| /api/admin/shipments | GET, POST | ADMIN, SALES_STAFF, INVENTORY_STAFF |
| /api/admin/customers | GET, POST | ADMIN |
| /api/admin/staff | GET, POST | ADMIN |

Admin: AuthenticationFilter kiểm tra lại active/role thông qua DB, AuthorizationFilter dùng allowlist chính xác mapping, CsrfFilter bắt buộc header cho ghi. Endpoint admin mới phải cập nhật allowlist có chủ đích. Chưa có endpoint catalog/checkout/coupon/payment hoàn chỉnh. Task 4 phụ trách hoàn thiện giao diện auth/profile/address và hợp đồng HTTP.
