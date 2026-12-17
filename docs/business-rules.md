# Business rules — đề xuất thống nhất cho phiên bản MVP

Nguồn: Business Diagram JSON của nhóm, Gap Analysis v2 và source tổng hợp v1. Các quyết định cần được cả nhóm xác nhận trước khi thay đổi schema production.

## Các quyết định cần chốt

| Mã | Quy tắc đề xuất | Căn cứ/ảnh hưởng |
|---|---|---|
| BR-01 | Người chưa đăng nhập được xem catalog; phải đăng nhập với Customer để có giỏ hoặc checkout. Mỗi Customer tối đa một Cart, mỗi Cart thuộc đúng một Customer. | Schema carts.customer_id NOT NULL UNIQUE và CartService hiện tại; không làm Guest Cart/merge giỏ. |
| BR-02 | Một Order dùng tối đa một Coupon, mỗi Coupon có thể áp dụng cho nhiều Order. | Gap v2 chọn MVP đơn giản. Hiện SQL order_coupons cho phép nhiều mã; cần ràng buộc UNIQUE(order_id) sau kiểm tra dữ liệu và ý kiến nhóm. |
| BR-03 | Mỗi OrderStatusHistory thuộc đúng một Order; actor User có thể null cho thao tác hệ thống. | Hiện append lịch sử khi tạo order có actor null; cột changed_by_staff_id chưa hỗ trợ Customer. Giữ hợp đồng code hiện tại tới khi nhóm thống nhất migration actor. |
| BR-04 | Không quản lý Warehouse; chỉ một Inventory trung tâm, một InventoryItem trên mỗi ProductVariant. | Schema inventories.id=1, stock theo variant, không thêm quantity vào ProductVariant. |
| BR-05 | User.id kế thừa ở Customer/Staff; dùng isActive boolean, email chuẩn hóa duy nhất; Admin là StaffRole.ADMIN, không thêm class Admin. | Model User/Staff và schema users hiện có. |

## Nghiệp vụ tài khoản
- Đăng ký chỉ tạo Customer, email chuẩn hóa; password chỉ lưu hash. Staff do Admin tạo; kiểm tra role tại backend.
- Customer chỉ được xem/sửa hồ sơ, địa chỉ và đơn của mình. Mỗi địa chỉ thuộc đúng một Customer, tối đa một địa chỉ mặc định; được phép chưa có địa chỉ hoặc địa chỉ mặc định.
- Tài khoản inactive không được thao tác. Không truyền passwordHash tới giao diện. Các thao tác thay đổi dữ liệu yêu cầu CSRF.

## Sản phẩm, giỏ và tồn kho
- Mỗi Product đang bán có tối thiểu một ProductVariant, SKU unique theo quyết định catalog được ghi trong work-assignment.md. Mỗi variant thuộc đúng một Product.
- Mỗi CartItem tham chiếu đúng một variant; một variant xuất hiện ở nhiều giỏ; quantity > 0, duy nhất (cart_id, variant_id). Giỏ rỗng hợp lệ, checkout rỗng không hợp lệ.
- Không ghi số lượng tồn ở ProductVariant. Available = onHand - reserved; 0 <= reserved <= onHand.
- Giữ hàng tại checkout, không giữ khi chỉ thêm vào giỏ. Hủy đơn trước xuất nhả reserved; khi xuất hàng giảm cả onHand và reserved. Không cộng tồn chỉ vì Shipment FAILED; chỉ nhập lại khi hàng thực sự được xác nhận hoàn về.
- Các thao tác nhiều bảng dùng cùng Connection; conditional update chống oversell và lặp trạng thái.

## Đơn hàng, thanh toán, vận chuyển
- Order có ít nhất một OrderItem, lưu snapshot đơn giá, tên, SKU, màu/size, địa chỉ/tên và điện thoại người nhận.
- Tiền dùng BigDecimal/NUMERIC; thống nhất scale và rounding. Total = subtotal - discount + shippingFee; giảm giá không vượt subtotal. Giá lấy từ server.
- Coupon cần discountValue, CouponType và thời hạn; kiểm tra điều kiện tại checkout. Giới hạn lượt dùng chỉ khi business rule được duyệt.
- COD là phương thức ưu tiên; Payment vẫn là đối tượng nghiệp vụ, trạng thái PENDING khi chưa thu, PAID khi thực thu; hoàn tiền nếu đã thu và hủy theo quy tắc. Không đồng nhất trạng thái Payment với Shipment.
- Mỗi Order tối đa một Shipment; Order PENDING -> CONFIRMED -> PROCESSING -> SHIPPED -> DELIVERED. Chỉ hủy trước xuất và theo rule của service. Staff chịu trách nhiệm xác nhận và xuất hàng theo role.
- Ghi History khi tạo đơn và chuyển OrderStatus; không sửa/xóa bản ghi lịch sử thông thường. Khi actor tự động thì null và lý do phải rõ ràng.
- Luồng checkout phải commit/rollback việc giữ tồn, Order + OrderItem, Coupon, Payment, History và thay đổi Cart cùng transaction. Không ghi nhận thu tiền khi mới tạo COD.

## Nghiệm thu và phạm vi
- Quên mật khẩu/email, thanh toán online, dashboard/report, chia vận đơn và nhiều kho không nằm trong MVP bắt buộc theo Gap Analysis v2.
- Các điều khoản/đổi trả thực tế phải chốt nếu đưa vào kinh doanh. Test quyền sở hữu, rollback, cạnh tranh tồn, giá/địa chỉ snapshot, hủy và xuất hàng.
