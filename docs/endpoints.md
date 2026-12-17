# Endpoints — snapshot sau Task 3

Các đường dẫn bên dưới là mapping servlet hiện có, tương đối với context path `/fashion-ecommerce`. Chưa phải API contract cuối cùng; chưa kiểm thử trên Tomcat thật.

| Mapping | Method hiện có | Auth/phân quyền |
|---|---|---|
| /auth/login | GET token, POST login | Public; POST CSRF |
| /auth/register | GET token, POST register | Public; POST CSRF |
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

Admin: AuthenticationFilter kiểm tra lại active/role thông qua DB, AuthorizationFilter dùng allowlist chính xác mapping, CsrfFilter bắt buộc header cho ghi. Endpoint admin mới phải cập nhật allowlist có chủ đích. Chưa có endpoint checkout/coupon/payment hoàn chỉnh. Task 4 phụ trách hoàn thiện giao diện auth/profile/address và hợp đồng HTTP.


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
