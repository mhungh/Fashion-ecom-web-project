# Kiến trúc — sau Task 4

## Hiện trạng

Maven đóng gói WAR Java 17 cho Tomcat 10.1/Jakarta Servlet 6. Các servlet dùng annotation mapping, filters/listener đăng ký trong web.xml; một số backend auth/customer/cart/admin/order/inventory/shipment đã tồn tại. Catalog và cart access đã triển khai từ Task 3; checkout/payment/coupon và giao diện hoàn chỉnh vẫn chưa có.

Luồng phụ thuộc: Servlet/Filter → Service → TransactionManager → DAO → PostgreSQL. Tomcat quản lý DataSource jdbc/fashionstore. AppContextListener dùng ConnectionPool.getInstance() để khởi tạo TransactionManager. Mỗi giao dịch dùng kết nối riêng. Mỗi nghiệp vụ gọi inTransaction để lấy/đóng Connection riêng; DAO chỉ đóng ResultSet/Statement của mình. Mọi cấu hình database lấy từ env, không nhúng secret. Chạy migration ngoài ứng dụng, không DDL khi startup.

## Hợp đồng transaction và các rule nghiệp vụ cần hoàn thiện

- Service điều phối transaction mở **một `java.sql.Connection`**, tắt auto-commit và truyền đúng Connection đó xuyên suốt các DAO tham gia.
- `reserve`, `release`, `deduct` và điều chỉnh/restock phải là cập nhật có điều kiện, nguyên tử; kiểm tra affected-row để chống tồn âm/oversell.
- Chuyển trạng thái order/shipment phải kiểm tra trạng thái nguồn bằng conditional update. Cập nhật tồn, order, shipment và append `OrderStatusHistory` phải commit/rollback trong cùng transaction.
- Xuất hàng mới `deduct` phần đã giữ theo rule đã chốt. Hủy hợp lệ có thể `release` trong cùng transaction. **Shipment FAILED không tự động restock**; cần quyết định/luồng hoàn hàng riêng đã được duyệt.
- Payment có state machine và idempotency riêng, không suy diễn trực tiếp từ shipment/order; cập nhật liên bảng chỉ khi business rule cho phép và vẫn trong cùng transaction.
- History chỉ append; không sửa/xóa theo luồng thông thường. Các transition cạnh tranh hoặc affected-row = 0 phải rollback và trả lỗi conflict an toàn.

Một phần DAO/service và transition đã tồn tại; các quyết định nghiệp vụ ở Task 1 và tích hợp checkout, payment/coupon vẫn cần nhóm review và test thực tế.


## Catalog/Inventory (Task 3)

Category -> Product -> ProductVariant; Product -> ProductImage. Product/variant/category không xóa cứng. SKU nằm ở variant, on_hand/reserved ở inventory_items. ProductService tạo variant và stock zero trong cùng transaction. CatalogService nối vào CartService.CatalogAccess, chỉ add/update khi variant và product active và đủ khả dụng tại thời điểm kiểm tra. Cart không giữ tồn. InventoryService.reserve khóa parent và variant đang bán, sau đó conditional UPDATE stock; các giao dịch checkout nhiều SKU phải dùng thứ tự ổn định, revalidate giá và tồn trong cùng transaction (Task 5).


## Auth / account (Task 4)

AuthServletSupport tạo đúng một CustomerSession hoặc SessionUser sau login, invalidate session cũ và tạo CSRF token mới. AuthenticationFilter dùng chung xác minh role/active/auth_version từ DB trên /customer/*, /api/admin/* và /auth/change-password. Auth version tăng bởi trigger V006 khi đổi password, role, trạng thái; session cũ không hợp lệ ở request được bảo vệ kế tiếp. AuthorizationFilter deny-by-default các endpoint admin chưa được liệt kê. Customer ID lấy từ session; địa chỉ DAO luôn WHERE id AND customer_id; mutation khóa customer và giữ unique default. Staff management chỉ ADMIN, serialize lifecycle bằng advisory transaction lock, không tự đổi role/active. AdminBootstrap chỉ CLI offline chạy khi chưa có row ADMIN.
