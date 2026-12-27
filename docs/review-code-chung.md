# Review: phần dùng chung và phần riêng

Điều bạn muốn diễn đạt gọi là **tách phần dùng chung** (nguyên tắc DRY, "Don't Repeat Yourself") và **phân rõ trách nhiệm** từng lớp. Câu để nói với nhóm:

> Đoạn code nào từ hai người trở lên cùng cần, và ý nghĩa giống hệt nhau, thì đưa vào lớp dùng chung. Quy tắc chỉ thuộc một nghiệp vụ thì ở lại service của người phụ trách.

## Quy ước theo lớp

| Lớp | Được làm | Không làm |
|---|---|---|
| Servlet | Đọc tham số, gọi một service, chọn JSP hoặc JSON | Viết SQL, tính tiền, tự quyết trạng thái |
| Service | Quy tắc nghiệp vụ, mở giao dịch | Dùng `HttpServletRequest` |
| Model | Tự bảo vệ dữ liệu, ví dụ `Order.confirm()` | Truy cập DB |
| DAO | Một câu SQL cho mỗi hàm, nhận `Connection` | Commit, rollback, đóng `Connection` |
| JSP | Hiển thị, `<c:out>` | Gọi service hoặc DAO |

## Đã gom trong phần của Tân

| Lặp ở đâu | Nay dùng |
|---|---|
| Ghép DAO vào service tại 4 servlet và `VnPayService` | `StaffServices.inventory/orders/shipments(tx)` |
| Chuỗi bắt buộc, lý do, tiền, ID, kiểm tra giao dịch trong 3 service | `CommonValidation` |
| Gắn vai trò, CSRF, `no-store` rồi forward | `AdminApiSupport.view(...)` |
| Đọc JSON, có chặn body `null` | `AdminApiSupport.body(...)` |
| Đọc `id`, `limit` từ URL | `CatalogHttp.optionalId`, `CatalogHttp.integer` |
| Thứ tự khóa SKU khi hủy và khi xuất | `OrderItem.STOCK_LOCK_ORDER` |

## Đề nghị các bạn khác chuyển theo

| Người | Chỗ lặp | Cách làm |
|---|---|---|
| Hưng | `StaffHomeServlet`, `AdminAccountsViewServlet`, `AdminCatalogViewServlet` tự gắn CSRF và forward | Gọi `AdminApiSupport.view` |
| Hưng | `CheckoutService` tự ghép `OrderService` | Gọi `StaffServices.orders(tx)` |
| Hưng | `AdminCustomerServlet` còn kiểm tra CSRF lần hai và trả text | Sửa như `AdminStaffServlet` |
| Huy, Hưng | Các servlet `/customer/*` tự kiểm tra đăng nhập và CSRF | Filter đã kiểm tra đăng nhập. Có thể mở rộng `CsrfFilter` cho `/customer/*` |
| Bình, Huy | `AccountValidation` và `CatalogValidation` cùng có `required`, `optional` | Thống nhất một lớp và một loại ngoại lệ, xem bên dưới |
| Cả nhóm | Phần Huy ném `IllegalArgumentException`, `SecurityException`. Phần còn lại ném `BusinessException` | Dùng `BusinessException`. `ErrorHandlingFilter` khi đó giữ được lý do lỗi |
| Cả nhóm | Kiểu viết: có file dồn nhiều lệnh một dòng, có file chú thích gần như từng dòng | Mỗi lệnh một dòng. Chú thích lý do, không chú thích điều code đã nói |

**Không nên gom:** `Order.confirm()` và `Shipment.changeStatus()` nhìn giống nhau nhưng là hai quy trình riêng. Các hàm `map(ResultSet)` của DAO cũng để riêng vì mỗi bảng có cột khác nhau.

## Trả lời bảng Code Review Tracker

Kiểm chứng ngày 27/12/2026 trên Tomcat 10.1 và PostgreSQL 16 ở máy, nhánh `integration/tan-moc`. Chưa commit nên cột Commit để trống.

| STT | Nội dung ghi vào "Kết quả xử lý thực tế" | Trạng thái đề nghị |
|---|---|---|
| 1 | Thêm `requestId` và bảng `inventory_adjustment_requests` (V011), ghi cùng transaction với tồn. Gửi lại: tồn giữ 10. Hai yêu cầu cùng mã đồng thời: chỉ cộng một lần. *(Nội dung cũ trong ô này nói về discount, thuộc CHK-05, cần xóa.)* | Chờ kiểm tra lại |
| 2 | `?edit=abc` trả 400, `?edit=999` trả 404, đều hiện trên `coupons.jsp`. POST id không tồn tại cũng trả HTML | Chờ kiểm tra lại |
| 3 | Id sai, thiếu, không tồn tại hoặc của khách khác đều hiện `error.jsp` (400 hoặc 404) | Chờ kiểm tra lại |
| 4 | Bỏ kiểm tra CSRF lặp. Danh sách, chi tiết, kết quả và lỗi đều là JSON | Chờ kiểm tra lại |
| 5 | DB cho phép trường hợp này, nhưng code đăng ký tạo `users` và `customers` hoặc `staff` trong một transaction nên không gây ra. Ghi nhận giới hạn, chạy `database/checks/01_preflight.sql` khi import | Không cần sửa |
| 6 | Không tái hiện được: khóa ngoại `fk_cart_variant` chặn xóa variant đang có trong giỏ. Variant ngừng bán đã có thông báo và nút Xóa trên `cart.jsp` | Không cần sửa |
| 7 | Hết lỗi 500. Nhánh `feature/moc-integration` còn thừa dấu `<` trước `<c:if>` nên ô mặc định không được tick. Bản tích hợp đã đúng | Chờ kiểm tra lại |
