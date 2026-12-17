# Task 1 — ghi chú sửa quan hệ và đồng bộ schema

## Tài liệu
- `business-class-task1-proposed.json`: bản JSON sao từ diagram người dùng và chỉnh các đường quan hệ; giữ nguyên các thuộc tính/phương thức gốc.
- `business-class.puml`: bản xem nhanh 18 class / 19 quan hệ của cùng đề xuất; không lặp thuộc tính để tránh lệch nguồn.
- `../business-rules.md`: quy tắc và quyết định đang chờ nhóm duyệt.

## Quan hệ đã điều chỉnh trong bản đề xuất

| Quan hệ | Trước | Sau |
|---|---|---|
| Inventory – InventoryItem | Association 1–0..* | Composition 1–0..* |
| Order – OrderItem | Composition N phía OrderItem | Composition 1–1..* |
| Product – ProductVariant | Composition N phía ProductVariant | Composition 1–1..* (giả định Product đã bán) |
| Order – OrderStatusHistory | Composition thiếu bội số phía Order | Composition 1–1..* (tạo History cùng Order) |
| Category – Product | 1–N | 1–0..* |
| OrderStatusHistory – User | endpoint2 không gắn class | nối User, History 0..*, User 0..1 |
| ProductVariant – CartItem | 0..*–1 | 1–0..* |
| Cart – CartItem | thiếu bội số phía Cart | 1–0..* |
| Product – ProductImage | N phía Image | 1–0..* |
| Customer – Cart | 0..1–0..1 | 1–0..1 |
| Order – Coupon | 0..*–0..* | 0..*–0..1 |

Còn 8 quan hệ giữ nguyên. Bản JSON chưa được mở thử bằng Lucidchart; dữ liệu được kiểm tra cấu trúc và đầu nối bằng script.

## Việc cần làm sau khi cả nhóm chốt quyết định

| Hạng mục | Việc thực hiện | Phụ trách đề xuất |
|---|---|---|
| Coupon | Bổ sung Coupon/Payment schema và backend; kiểm tra đơn trùng mã trước khi tạo UNIQUE(order_id) nếu chỉ cho một mã | checkout/payment + DB |
| Actor | Thống nhất giữ nullable Staff hay chuyển sang User; nếu chuyển, migration mới chuyển changed_by_staff_id sang changed_by_user_id, FK users(id), sửa model/DAO/service/test và caller không làm mất dữ liệu | order + user |
| Cart | Giữ customer_id NOT NULL UNIQUE, cart_items PK cart_id/variant_id; kiểm tra FK variant sau khi catalog tạo schema | cart + catalog |
| Snapshot | Schema Order/OrderItem đã có unit_price, recipient, shipping_address, subtotal, discount, shipping_fee,total; kiểm tra checkout tạo đúng, bổ sung attribute vào sơ đồ khi chốt | order + checkout |
| Coupon value | Bổ sung discountValue, kiểu/miền giá trị và hiệu lực | checkout/payment |
| Product SKU/price | Work-assignment.md đã chọn SKU ở ProductVariant, BigDecimal NUMERIC. Đồng bộ Business Class Diagram và schema của catalog | catalog |
| Payment | Định nghĩa trạng thái PENDING/PAID/REFUNDED/FAILED theo rule; chọn quan hệ nguồn sự thật cho Order–Payment, không vừa lưu payment_id vừa liên kết gây lệch | payment + order |

Không chạy migration trên Neon production ở Task 1. Không tự thay đổi source module khác trước khi chốt các hợp đồng trên.
