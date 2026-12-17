# Nghiệm thu Task 5

Cơ sở: Gap Analysis v2 mục 8, TV3. Tích hợp bản Task 4, giữ nguyên lịch sử Task 1–4.

| Hạng mục | Trạng thái source | File chính |
|---|---|---|
| Coupon model / type / kết quả | Đã bổ sung | model/Coupon, enums/CouponType, dto/CouponResult |
| Coupon persistence / validate / admin | Đã bổ sung | CouponDAO, CouponService, AdminCouponServlet, admin/commerce/coupons.jsp + form |
| Payment COD / trạng thái / audit | Đã bổ sung | PaymentDAO, PaymentService, Payment, PaymentMethod/Status, AdminPaymentServlet |
| Checkout / giá / idempotency | Đã bổ sung | CheckoutService, CheckoutCatalogDAO, CheckoutRequestDAO, CheckoutRequest, CheckoutServlet |
| Tích hợp OrderService/Inventory/Cart | Đã sửa | OrderService, CartService; tái sử dụng InventoryService.reserve/release |
| Cart JSP / xác nhận / kết quả | Đã bổ sung | customer/cart.jsp, checkout.jsp, checkout-review.jsp, checkout-result.jsp |
| Payment read-only customer | Gộp | CheckoutResultServlet + checkout-result.jsp; không PaymentServlet riêng |
| Admin payment | Gộp chi tiết order + trang tra cứu/collect | AdminOrder detail có payment, admin/commerce/payment.jsp |
| Schema | Đã bổ sung (chưa áp dụng Neon) | V007/V008, 03_checkout_preflight |
| Test | Smoke đã chạy; DB IT đã viết, chưa chạy | Task5Smoke/Task5SmokeTest, CheckoutChecks, DatabaseFoundationIT |
| Gateway, callback, expiry jobs | Hoãn / không tạo file dư | COD-only |
| Sau xuất hàng / refund / tracking / history list | Task 6 | Quy tắc refund, return, restock phải được nhóm duyệt |

File CSS commerce dùng chung, JS checkout chỉ chặn thao tác lặp phía giao diện; toàn bộ tính tiền và idempotency ở backend. Không tạo controller coupon riêng phía Customer: preview checkout là nơi áp mã. Không có bảng kho khác.

## Kết quả kiểm tra tại môi trường giao bàn

- PASS: task2-smoke, task3-smoke, task4-smoke, task5-smoke (JRE 21 compiler module source/target 17).
- PASS: compile core DAO/model/service/DTO/enum/exception/util với placeholder annotation Jackson JsonIgnore tạm bên ngoài project (không kiểm chứng tích hợp Jackson).
- PASS: parse 130 Java files, XML Maven/web.xml, JS syntax, kiểm tra route JSP/include/assets/CSRF form.
- Chưa chạy: Maven test/package/verify, PostgreSQL DDL và DB IT, Tomcat JSP render/HTTP E2E. Cần kiểm thử trên branch Neon test trước demo/deploy.
