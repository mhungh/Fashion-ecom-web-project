# Nhật ký tác vụ 5 — Cart, Coupon, Checkout COD và Payment

## 01 — Khôi phục source
- Giải nén bản Task 4 vào thư mục riêng, giữ nguyên Task 1–4 và nhật ký. Phạm vi mục 8 Gap Analysis v2: TV3 hoàn thiện Coupon + Payment + Checkout COD; giá từ server, giữ tồn và Order/OrderItem/Payment/History trong cùng transaction, chống submit trùng. Tích hợp Cart UI hiện có; không làm thanh toán online hay luồng vận chuyển Task 6.

## 02 — Schema commerce và model
- Thêm V007 (Coupon, Payment, CheckoutRequest idempotency), 03_checkout_preflight, V008 (FK liên kết thật); giữ baseline và lịch sử. Không tạo dữ liệu giả khi có ID mồ côi.
- Thêm CouponType, PaymentMethod COD, PaymentStatus, Coupon/Payment và DTO CheckoutRequest/CouponResult. Không thêm gateway, Warehouse, API callback.

## 03 — Coupon
- CouponDAO dùng PreparedStatement, quản lý tạo/sửa/vô hiệu, đếm số đơn đã áp dụng qua order_coupons.
- CouponService kiểm tra mã chuẩn hóa, hiệu lực, đơn tối thiểu, phần trăm/số tiền cố định, giới hạn lượt, mức giảm tối đa; làm tròn hai chữ số, không vượt subtotal.
- Checkout khóa coupon khi xác nhận; lượt sử dụng ghi bằng liên kết order_coupons trong transaction, không tăng ở preview. MVP dùng một mã/đơn, đơn hủy chưa trả lượt (chờ nhóm chốt).

## 04 — Payment COD
- PaymentDAO/Service tạo payment PENDING với amount bằng tổng đơn và mã COD duy nhất, liên kết order_payments + orders.payment_id nhất quán. Ghi nhận tiền đã thu chỉ với Order DELIVERED và trạng thái PENDING; gọi lại nếu PAID không thu lần hai.
- Gắn hủy Payment PENDING vào OrderService.cancel: cùng transaction hủy đơn và release tồn, nếu đã thu tiền thì chặn hủy mù; đơn cũ không có Payment vẫn tương thích. Refund/return chưa mở vì chưa chốt nghiệp vụ Task 6.
- CheckoutRequestDAO lưu khóa UUID theo customer và review hash, mapping tới duy nhất một đơn.
- CartService khóa customer trước cart nhất quán với Checkout/Address.

## 05 — Checkout transaction
- CheckoutService dựng FormData, Review và Receipt; chọn Address thuộc khách, kiểm tra active, snapshot người nhận/phone/địa chỉ/SKU/size/màu/giá, số lượng và tồn; phí giao hàng MVP = 0.
- Preview không giữ tồn, không dùng coupon. Review SHA-256 từ dữ liệu server (bao gồm cart.updated_at); POST place tính lại, chặn giá/giỏ/địa chỉ/coupon bị thay đổi.
- place khóa customer và giỏ; tra khóa UUID đã hoàn thành trước kiểm tra giỏ trống; tạo đơn qua OrderService hiện có (giữ tồn nguyên tử), tạo Payment, liên kết coupon, clear cart, lưu idempotency cùng một Connection. Bất kỳ lỗi nào rollback toàn bộ; replay trả đúng order ID.
- CheckoutCatalogDAO khóa parent/variant khi xác nhận. OrderService giữ tồn theo thứ tự SKU ổn định; không dùng giá/tổng tiền từ client.

## 06 — Servlet/JSP và phân quyền
- CartServlet mặc định render cart.jsp, giữ GET format=text / POST text cho client cũ; trạng thái SKU, số lượng, tạm tính, update/remove/clear và checkout link.
- CheckoutServlet hai bước: chọn địa chỉ + người nhận + coupon, xem tổng server, xác nhận POST COD/CSRF/review hash/UUID; PRG sang CheckoutResultServlet chỉ xem đơn sở hữu. JS chống bấm lặp chỉ là hỗ trợ, DB vẫn là cơ chế chính.
- AdminCouponServlet (ADMIN) và AdminPaymentServlet (ADMIN/SALES_STAFF), JSP quản lý coupon và ghi nhận COD; lưu actor Staff và thời điểm thu tiền. Thêm Payment vào chi tiết AdminOrder hiện có. Không mở thao tác paid từ Customer.
- Bổ sung whitelist, form CSRF chỉ cho hai route commerce, giữ header-only các admin API khác; nối navigation/staff dashboard, CSS/JS.

## 07 — Kiểm thử nghiệp vụ và hồi quy
- Thêm Task5Smoke/Task5SmokeTest (discount %, fixed, min/max, hiệu lực, usage limit, rounding, normalize), script task5-smoke.
- Thêm CheckoutChecks vào PostgreSQL DatabaseFoundationIT (apply 007/008, mỗi run schema test độc lập): commit/replay đồng thời, ownership, Payment amount/trạng thái, history, clear giỏ, cancel, stale review, ép lỗi SQL cuối transaction kiểm tra rollback toàn bộ, tranh chấp SKU/coupon, thu COD đúng 1 lần.
- Thêm assertion allowlist coupon/payment. Smoke Task 2, 3, 4, 5 đã PASS bằng compiler module source/target 17. Compile toàn bộ DAO/model/service/dto/enums/util/exception với stub annotation JsonIgnore tạm bên ngoài project: không lỗi; chưa phải full Maven compile.
- DB IT, Maven và Tomcat chưa chạy do môi trường thiếu Maven/driver/runtime PostgreSQL và credentials test; không tác động NeonDB thật.

## 08 — Tài liệu và bàn giao
- Cập nhật README, migration order, database setup, endpoints; thêm docs/checkout-cod.md và docs/task-5-review.md. Nêu quyết định MVP và phạm vi giữ/gộp/hoãn theo Gap v2.

## 09 — Kiểm tra cuối
- Java syntax parse: 130 file, 0 lỗi; XML pom/web.xml đọc được; node --check toàn bộ JavaScript pass; 26 @WebServlet route không trùng, URL JSP commerce/assets/include/dispatcher tồn tại, tất cả HTML form ghi có token CSRF.
- Bổ sung test stale price, old request replay không xóa giỏ mới và cùng UUID/hash khác bị chặn (DB IT chưa chạy). Chặn edit coupon ID không tồn tại, thêm no-store cho cart POST.
- Kiểm tra compile Java core lần cuối với annotation stub tạm: PASS. Không thay đổi rule đã thống nhất của các task trước; không bao gồm thư mục build/secret.

## 10 — Đóng gói tích lũy
- Xác nhận giữ đủ 168 file từ ZIP Task 4 và log_task_1…4 giống byte-for-byte. Bản Task 5 thêm 37 file, tổng 205 file, kèm nhật ký này; không có .env thật hoặc target.
