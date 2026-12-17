# Task 1 — phiếu duyệt Business Rules

Task 1 được hiểu là bước đầu trong checklist mục 8 của Gap Analysis v2: chốt Guest Cart, Coupon, actor History và sửa các quan hệ bất nhất. Đây là bản đề xuất, chưa có xác nhận tập thể của nhóm.

## Quyết định cần duyệt

| Mục | Đề xuất | Evidence từ project v1 | Người review |
|---|---|---|---|
| Guest Cart | Không hỗ trợ; yêu cầu đăng nhập trước khi thêm giỏ | database/02_user_cart_schema.sql: carts.customer_id NOT NULL UNIQUE; CartService.getOrCreateCart yêu cầu Customer active | Huy / catalog |
| Coupon | Tối đa một mã mỗi Order | database/01_schema.sql: order_coupons hiện có PK(order_id,coupon_id), chưa unique order_id | checkout/payment / Tân |
| History actor | User 0..1; hệ thống null và reason; Staff/Customer dùng id User nếu được phép | OrderService.createOrder gọi history.append(..., null, "Created by checkout"); OrderStatusHistoryDAO hiện ghi changed_by_staff_id | Tân / Huy |

- [ ] Nhóm duyệt BR-01: không Guest Cart.
- [ ] Nhóm duyệt BR-02: một Coupon mỗi Order.
- [ ] Nhóm duyệt BR-03: User actor nullable; quyết định migration staff-only sang user.
- [ ] Nhóm duyệt Composition và bội số đã đề xuất trong diagram.
- [ ] Nhóm thống nhất Product/SKU, giá, snapshot, Payment status và hợp đồng tích hợp.
- [ ] Sau duyệt, bổ sung migration + test tương ứng, không chạy script phá dữ liệu.

## Tiêu chí kỹ thuật đã kiểm tra
- [x] Đọc source và SQL liên quan.
- [x] Tài liệu chứa các quyết định, rủi ro và bước tiếp theo.
- [x] JSON đề xuất đủ 18 class, 19 đường nối, không còn endpoint trống.
- [x] Không sửa file code/SQL gốc khi các rule chưa được duyệt.
- [ ] Import/render sơ đồ bằng công cụ nhóm đang dùng.
- [ ] Build/test app sau khi các module tương ứng được triển khai. Task này không thay đổi runtime.

Các bước triển khai Task 2 trở đi chỉ thực hiện sau khi nhóm xác nhận. Nếu nhóm muốn Guest Cart hoặc cộng dồn Coupon thì giữ rule khác và cập nhật cả schema lẫn code; không chỉ đổi đường UML.
