# Endpoints — snapshot sau Task 4

Các đường dẫn bên dưới là mapping servlet hiện có, tương đối với context path `/fashion-ecommerce`. Chưa phải API contract cuối cùng; chưa kiểm thử trên Tomcat thật.

| Mapping | Method hiện có | Auth/phân quyền |
|---|---|---|
| /auth/login | GET JSP (format=token cho API), POST login | Public; POST CSRF |
| /auth/register | GET JSP (format=token cho API), POST register | Public; POST CSRF |
| /auth/logout | POST | Customer/Staff session, CSRF |
| /auth/change-password | POST | Customer/Staff session, CSRF |
| /customer/profile | GET, POST | Customer; kiểm tra active; ghi cần CSRF |
| /customer/address | GET, POST | Customer; kiểm tra ownership/active; ghi cần CSRF |
| /customer/cart | GET, POST | Customer; active; ghi cần CSRF, đã nối catalog, chưa có checkout |
| /api/admin/inventory | GET, POST | ADMIN, INVENTORY_STAFF |
| /api/admin/inventory/view | GET | ADMIN, INVENTORY_STAFF |
| /api/admin/orders | GET, POST | ADMIN, SALES_STAFF |
| /api/admin/shipments | GET, POST | ADMIN, SALES_STAFF, INVENTORY_STAFF |
| /api/admin/customers | GET, POST | ADMIN |
| /api/admin/staff | GET, POST | ADMIN |

Admin: AuthenticationFilter kiểm tra lại active/role thông qua DB, AuthorizationFilter dùng allowlist chính xác mapping, CsrfFilter bắt buộc header cho ghi. Endpoint admin mới phải cập nhật allowlist có chủ đích. Chưa có endpoint checkout/coupon/payment hoàn chỉnh. Task 4 hoàn thiện JSP auth/profile/address và portal Staff; xác thực session version ở DB.


| Mapping mới | Method | Quyền |
|---|---|---|
| /store/catalog | GET q, category, page | Công khai |
| /store/product?id=… | GET | Công khai; form thêm cart chỉ Customer |
| /api/admin/catalog/view | GET | ADMIN, JSP |
| /api/admin/categories | GET, POST | ADMIN |
| /api/admin/products | GET id/page/size, POST | ADMIN |
| /api/admin/variants | GET productId, POST | ADMIN |
| /api/admin/product-images | GET productId, POST save/delete | ADMIN |

Xem docs/catalog.md cho JSON body và hướng dẫn demo. Giữ nguyên /api/admin/inventory và view, thêm form điều chỉnh tồn kho.


Task 4:
- GET /auth/change-password: JSP (Customer/Staff); POST đổi theo ID session và CSRF.
- GET /customer/profile, /customer/address: JSP; format=text giữ dạng cũ. GET /customer/address?new=1 hoặc ?edit=ID: form.
- GET /api/admin/home: mọi Staff active có đúng role/version.
- GET /api/admin/accounts/view: ADMIN; dùng API /api/admin/staff và /api/admin/customers hiện có.
- Form HTML POST thêm view=1, trả 303 redirect khi thành công. Client API giữ POST không view=1 và plain text. Sau login token được rotate, gọi GET /auth/login?format=token nếu cần token cho client.
