# Luồng Checkout COD — Task 5

## Chạy trên branch Neon test
1. Cài JDK 17, Maven và Tomcat 10.1. Cấu hình DB qua environment theo [database-setup](database-setup.md). Không commit secret.
2. Với database mới, chạy 001–006 theo tài liệu rồi V007 → 03_checkout_preflight (tất cả count phải bằng 0) → V008. Với database hiện có Task 4, chạy riêng các bước mới sau backup/review. Không chạy V008 nếu thiếu bản ghi payment/coupon thật.
3. Build `mvn clean verify` (DB IT chỉ opt-in); deploy WAR. Dùng HTTPS để giữ cookie Secure.

## Cách sử dụng
- ADMIN tạo danh mục, sản phẩm, SKU và nhập tồn; tại Staff Home → Mã giảm giá, tạo mã ví dụ SAVE10, loại phần trăm 10, đơn tối thiểu 0, thời gian ISO-8601 có múi giờ, active=true.
- Customer đăng nhập, thêm SKU vào giỏ; cập nhật số lượng hoặc bỏ sản phẩm; nếu không đủ tồn, không checkout được. Thêm địa chỉ trong tài khoản.
- Chọn địa chỉ, điền tên, điện thoại, mã coupon (có thể để trống) và chọn kiểm tra đơn. Server tính lại giá. Kiểm tra tổng COD và ấn Đặt hàng COD.
- Kết quả xác nhận gồm mã Order, trạng thái, địa chỉ và giá snapshot, Payment COD PENDING. Lưu URL/mã đơn để tra lại; trang lịch sử đơn thuộc Task 6.
- ADMIN/SALES_STAFF xem chi tiết order qua API admin/orders?id=..., xem Payment qua Staff Home → Thanh toán COD. Sau khi luồng shipment xác nhận giao thành công và nhân viên xác minh tiền đã thu, mới ghi nhận PAID. Ghi nhận lần hai không tạo Payment mới; mã giao dịch & actor giữ nguyên. Không thu tiền tự động chỉ vì trạng thái DELIVERED.

## Transaction
```mermaid
flowchart TD
    A[POST place: session + CSRF + UUID + review hash] --> B[BEGIN; lock active customer and cart]
    B --> C{UUID đã hoàn thành?}
    C -->|Đúng hash| R[Trả order ID cũ]
    C -->|Hash khác| X[409 / rollback]
    C -->|Chưa| D[Đọc address và cart, khóa catalog, tính giá, khóa coupon]
    D --> E{Review còn khớp?}
    E -->|Không| X
    E -->|Có| F[Reserve tồn theo SKU — conditional UPDATE]
    F --> G[Tạo Order + OrderItem + History PENDING]
    G --> H[Tạo COD Payment PENDING; link payment và coupon]
    H --> I[Clear cart; lưu UUID → order ID]
    I --> J[COMMIT]
    J --> K[303 tới checkout-result thuộc customer]
    R --> K
    F -. lỗi .-> X
    H -. lỗi .-> X
    I -. lỗi .-> X
```

- Preview chỉ kiểm tra, không ghi order/payment/coupon usage/reserved. Cả preview và place khóa customer/cart cùng thứ tự với CartService; sản phẩm/variant lock SHARE khi place để giữ snapshot giá. Reserve tồn nguyên tử chống oversell. Lượt dùng coupon là số order_coupons, được serialize dưới row lock Coupon; không có counter trùng dữ liệu.
- Token UUID theo customer nằm trong checkout_requests với unique order_id, ghi cuối transaction. Cùng key/hash trả đơn cũ ngay cả giỏ đã trống; key đã dùng với hash khác bị chặn. Không đổi key hoặc gửi đơn mới khi kết quả không rõ; thử lại request xác nhận cũ, hoặc tra cứu đơn qua staff.
- Hash chỉ là stale-review guard, không dùng để phân quyền; giá, số lượng, tên/địa chỉ/snapshot & discount lấy/kiểm tra tại server. Customer ID từ session; address phải thuộc khách, receipt kiểm tra owner. Nếu dữ liệu đã đổi, yêu cầu preview lại. Không giữ tồn ở giỏ.
- Payment PENDING -> PAID chỉ khi order DELIVERED, đúng amount và actor Staff xác minh đã nhận tiền. Order cancellation trước xuất hàng: PENDING -> CANCELLED + release reserved cùng transaction; không tự động hoàn coupon. Tách Payment khỏi Order/Shipment status.

## Quyết định MVP cần nhóm xác nhận
1. Không guest checkout; một mã giảm giá mỗi đơn mới; giữ lịch sử nhiều link nếu đã có, không ép UNIQUE(order_id).
2. Coupon bắt đầu inclusive, kết thúc exclusive; giới hạn global theo số đơn đã dùng thành công; đơn hủy **không hoàn lượt** cho tới khi chốt chính sách. Mã đã được dùng không đổi code, có thể disable. Không hard delete.
3. Giá trị tiền dùng BigDecimal, 2 chữ số thập phân, HALF_UP, giảm tối đa subtotal. Phí giao hàng MVP = 0, chưa có bảng phí vận chuyển, không chấp nhận phí/tổng tiền từ client.
4. COD-only, không thông tin thẻ, gateway, callback, expiry job. Một payment mới/đơn; trạng thái FAILED/REFUNDED để dành cho rule giao thất bại/hoàn tiền. Không tự động hoàn tiền thật; Task 6 cần chốt chính sách hoàn tiền và return/restock sau dispatch trước khi mở thao tác.
5. Audit người thu tiền qua Staff ID và collected_at, actor lấy từ session. Hành động hủy đơn Customer, lịch sử và vận chuyển chi tiết thuộc Task 6. Các rule Task 1 vẫn là đề xuất cần nhóm xác nhận.

## Test
- `sh scripts/task5-smoke.sh` kiểm tra rule coupon không cần DB.
- `mvn test` unit tests; `mvn verify` và cấu hình TEST_DB_* theo tài liệu để chạy DatabaseFoundationIT.CheckoutChecks (schema test ngẫu nhiên).
- Test commit và replay đồng thời, owner receipt/address, tổng giá, history/link, clear cart, reserve, cancel payment, review cũ, lỗi cố tình ở ghi cuối và rollback, tranh chấp SKU/coupon, ghi nhận COD sau DELIVERED idempotent.
