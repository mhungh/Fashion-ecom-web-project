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
| /customer/cart | GET, POST | Customer; active; GET JSP (format=text giữ client cũ); POST add/update/remove/clear, CSRF |
| /api/admin/inventory | GET, POST | ADMIN, INVENTORY_STAFF |
| /api/admin/inventory/view | GET | ADMIN, INVENTORY_STAFF |
| /api/admin/orders | GET (id; limit; hoặc page, q, status, todo), POST | ADMIN, SALES_STAFF |
| /api/admin/shipments | GET, POST | ADMIN, SALES_STAFF, INVENTORY_STAFF |
| /api/admin/shipments/view | GET, tùy chọn id, q, status, page | ADMIN, SALES_STAFF, INVENTORY_STAFF, JSP |
| /api/admin/customers | GET, POST | ADMIN |
| /api/admin/staff | GET, POST | ADMIN |

Admin: AuthenticationFilter kiểm tra lại active/role thông qua DB, AuthorizationFilter dùng allowlist chính xác mapping, CsrfFilter bắt buộc header cho ghi API; chỉ /api/admin/coupons và /api/admin/payments chấp nhận token form POST urlencoded. Endpoint admin mới phải cập nhật allowlist có chủ đích. Task 5 có các endpoint commerce dưới đây. Task 4 hoàn thiện JSP auth/profile/address và portal Staff; xác thực session version ở DB.


| Mapping mới | Method | Quyền |
|---|---|---|
| /store/catalog | GET q, category, page | Công khai |
| /store/product?id=… | GET | Công khai; form thêm cart chỉ Customer |
| /api/admin/catalog/view | GET | ADMIN, JSP |
| /api/admin/categories | GET, POST | ADMIN |
| /api/admin/products | GET id/page/size, thêm q để tìm kiếm, POST | ADMIN |
| /api/admin/variants | GET productId, POST | ADMIN |
| /api/admin/product-images | GET productId, POST save/delete | ADMIN |

Xem docs/catalog.md cho JSON body và hướng dẫn demo. Giữ nguyên /api/admin/inventory và view, thêm form điều chỉnh tồn kho.


Task 4:
- GET /auth/change-password: JSP (Customer/Staff); POST đổi theo ID session và CSRF.
- GET /customer/profile, /customer/address: JSP; format=text giữ dạng cũ. GET /customer/address?new=1 hoặc ?edit=ID: form.
- GET /api/admin/home: mọi Staff active có đúng role/version.
- GET /api/admin/accounts/view: ADMIN; dùng API /api/admin/staff và /api/admin/customers hiện có.
- Form HTML POST thêm view=1, trả 303 redirect khi thành công. Client API giữ POST không view=1 và plain text. Sau login token được rotate, gọi GET /auth/login?format=token nếu cần token cho client.


## Task 5 — Commerce

| Route | Method | Chức năng / quyền |
|---|---|---|
| /customer/checkout | GET | Customer: chọn địa chỉ, người nhận, coupon |
| /customer/checkout | POST | Customer + CSRF: action=preview hoặc place, method=COD; place yêu cầu requestKey UUID và reviewHash |
| /customer/checkout-result?id=... | GET | Customer: chỉ đơn thuộc customer đăng nhập, thông tin Payment từ DB |
| /api/admin/coupons | GET, POST | ADMIN; xem danh sách/edit, tạo/sửa/bật/tắt; không hard delete |
| /api/admin/payments?orderId=... | GET | ADMIN / SALES_STAFF; tra cứu payment chính |
| /api/admin/payments | POST | ADMIN / SALES_STAFF; action=collect, orderId, CSRF; chỉ Order DELIVERED, xác minh thực thu |
| /api/admin/orders?id=... | GET | ADMIN / SALES_STAFF; chi tiết chứa payment chính (nullable với legacy) |

Không có PaymentCallbackServlet, gateway, webhook hay PaymentServlet riêng cho Customer.
