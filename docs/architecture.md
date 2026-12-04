# Kiến trúc — Phase 1

## Hiện trạng

Maven đóng gói WAR Java 17 cho Tomcat 10.1/Jakarta Servlet 6. `web.xml` hợp lệ và chưa khai báo servlet hoặc filter. Commit nền tảng này chưa có giao diện, MVC, DataSource, repository, service, auth, API hoặc database.

## Hợp đồng đề xuất cho giai đoạn backend (chưa triển khai)

- Service điều phối transaction mở **một `java.sql.Connection`**, tắt auto-commit và truyền đúng Connection đó xuyên suốt các DAO tham gia.
- `reserve`, `release`, `deduct` và điều chỉnh/restock phải là cập nhật có điều kiện, nguyên tử; kiểm tra affected-row để chống tồn âm/oversell.
- Chuyển trạng thái order/shipment phải kiểm tra trạng thái nguồn bằng conditional update. Cập nhật tồn, order, shipment và append `OrderStatusHistory` phải commit/rollback trong cùng transaction.
- Xuất hàng mới `deduct` phần đã giữ theo rule đã chốt. Hủy hợp lệ có thể `release` trong cùng transaction. **Shipment FAILED không tự động restock**; cần quyết định/luồng hoàn hàng riêng đã được duyệt.
- Payment có state machine và idempotency riêng, không suy diễn trực tiếp từ shipment/order; cập nhật liên bảng chỉ khi business rule cho phép và vẫn trong cùng transaction.
- History chỉ append; không sửa/xóa theo luồng thông thường. Các transition cạnh tranh hoặc affected-row = 0 phải rollback và trả lỗi conflict an toàn.

Các chữ ký DAO/service, ma trận transition và thời điểm reserve/release/deduct còn là đề xuất cần cả nhóm review trước khi code.
