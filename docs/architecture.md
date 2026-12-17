# Kiến trúc — sau Task 2

## Hiện trạng

Maven đóng gói WAR Java 17 cho Tomcat 10.1/Jakarta Servlet 6. Các servlet dùng annotation mapping, filters/listener đăng ký trong web.xml; một số backend auth/customer/cart/admin/order/inventory/shipment đã tồn tại. Catalog/checkout/payment/coupon và giao diện hoàn chỉnh vẫn chưa có.

Luồng phụ thuộc: Servlet/Filter → Service → TransactionManager → DAO → PostgreSQL. AppContextListener tạo một HikariDataSource và một TransactionManager dùng chung toàn ứng dụng (không phải Connection dùng chung). Mỗi nghiệp vụ gọi inTransaction để lấy/đóng Connection riêng; DAO chỉ đóng ResultSet/Statement của mình. Mọi cấu hình database lấy từ env, không nhúng secret. Chạy migration ngoài ứng dụng, không DDL khi startup.

## Hợp đồng transaction và các rule nghiệp vụ cần hoàn thiện

- Service điều phối transaction mở **một `java.sql.Connection`**, tắt auto-commit và truyền đúng Connection đó xuyên suốt các DAO tham gia.
- `reserve`, `release`, `deduct` và điều chỉnh/restock phải là cập nhật có điều kiện, nguyên tử; kiểm tra affected-row để chống tồn âm/oversell.
- Chuyển trạng thái order/shipment phải kiểm tra trạng thái nguồn bằng conditional update. Cập nhật tồn, order, shipment và append `OrderStatusHistory` phải commit/rollback trong cùng transaction.
- Xuất hàng mới `deduct` phần đã giữ theo rule đã chốt. Hủy hợp lệ có thể `release` trong cùng transaction. **Shipment FAILED không tự động restock**; cần quyết định/luồng hoàn hàng riêng đã được duyệt.
- Payment có state machine và idempotency riêng, không suy diễn trực tiếp từ shipment/order; cập nhật liên bảng chỉ khi business rule cho phép và vẫn trong cùng transaction.
- History chỉ append; không sửa/xóa theo luồng thông thường. Các transition cạnh tranh hoặc affected-row = 0 phải rollback và trả lỗi conflict an toàn.

Một phần DAO/service và transition đã tồn tại; các quyết định nghiệp vụ ở Task 1 và tích hợp checkout, catalog, payment/coupon vẫn cần nhóm review và test thực tế.
