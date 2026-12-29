# Kiểm thử, lỗi đã sửa, hàng chờ và chịu tải

Cập nhật 29/12/2026. Mọi test chạy trên máy (Apple M2, 8 nhân) với PostgreSQL 16 tạm. Không chạy trên Neon hay Render.

## 1. Trang chi tiết đơn hiện trạng thái lệch khi đang huỷ

- **Hiện tượng:** khách có thể thấy đơn "Chờ xác nhận" kèm thanh toán "Đã huỷ", vẫn còn nút huỷ.
- **Nguyên nhân:** `CheckoutService.receipt()` đọc đơn và thanh toán bằng hai truy vấn. Ở mức cô lập READ COMMITTED, giao dịch huỷ có thể hoàn tất ở giữa.
- **Hậu quả:** chỉ sai hiển thị. Bấm huỷ thì máy chủ từ chối vì luồng huỷ khoá đơn và kiểm tra lại.
- **Sửa:** `receipt()` dùng `findByIdForUpdate`, khoá dòng đơn đến khi đọc xong. Huỷ cũng khoá đơn trước, nên hai việc xếp hàng và không sinh khoá chéo.
- **Chưa có:** test tự động tái hiện đúng thời điểm chen ngang.

## 2. Lỗi khác đã sửa (Codex soát, kiểm lại trong code)

| Mức | Lỗi | Sửa |
|---|---|---|
| P1 | Đơn VNPay bỏ dở giữ hàng mãi | `OrderExpiryWorker` chạy 5 phút một lần, huỷ đơn VNPay chưa trả quá 30 phút. Tiền về trễ thì vào luồng "trả tiền sau khi huỷ" đã có |
| P2 | Địa chỉ hợp lệ từng ô nhưng ghép lại quá 500 ký tự nên không đặt hàng được | Chặn ngay khi lưu địa chỉ |
| P2 | Đăng nhập đúng cũng bị tính vào giới hạn 10 lần / 5 phút theo IP | Đăng nhập thành công thì trả lại lượt |
| P2 | Trang kho mở qua HTTP bằng IP nội bộ không lưu được | Có cách sinh mã thay `crypto.randomUUID` |
| P3 | Nút "Ghi nhận đã thu COD" hiện cả khi đơn chưa giao | Chỉ hiện khi đơn đã giao |

Test tự động mới chỉ phủ lỗi P1 (và luồng khách tự huỷ). Các lỗi P2, P3 ở bảng trên chưa có test riêng, trang thu COD chưa mở thử.

## 3. Lỗi còn lại, chưa sửa

- **Mail có thể gửi trùng:** nếu worker tắt sau khi gửi nhưng trước khi ghi `SENT`, 5 phút sau thư được gửi lại.
- **Giá trên 9.007.199.254.740.991 đ** bị trình duyệt làm tròn khi quản trị sửa biến thể.

## 4. Hàng chờ

- Hàng chờ duy nhất là bảng `email_outbox`. Thư được ghi cùng giao dịch với đơn, worker lấy bằng `FOR UPDATE SKIP LOCKED`, giữ 5 phút, thử tối đa 5 lần.
- Checkout **không** có hàng chờ. Tranh mua được xử lý bằng khoá dòng và UPDATE có điều kiện trên tồn kho.

## 5. Chịu tải

Nhiều khách cùng mua một biến thể còn 20 cái (đo ở tầng service):

| Số khách | Đặt được | Bị từ chối | Đang giữ | Chậm nhất |
|---|---|---|---|---|
| 10 | 10 | 0 | 10 | 118 ms |
| 50 | 20 | 30 | 20 | 111 ms |
| 80 | 20 | 60 | 20 | 147 ms |

Xem trang danh mục bằng k6, mỗi mức 20 giây, Tomcat 10.1, `DB_POOL_SIZE=5`:

| Người đồng thời | Request/giây | p95 | Lỗi |
|---|---|---|---|
| 10 | 3.987 | 6,6 ms | 0 |
| 50 | 7.108 | 12,4 ms | 0 |
| 200 | 7.217 | 52,7 ms | 0 |
| 500 | 7.056 | 100,9 ms | 0 |

**Giới hạn của phép đo:** k6, Tomcat và database cùng một máy, dữ liệu vài chục sản phẩm, chỉ đo một trang đọc, mỗi mức ngắn. Gói miễn phí của Render yếu hơn nhiều và Neon ở xa, nên **không được coi là sức chịu tải khi deploy**.

## 6. Công cụ kiểm thử

| Mục đích | Công cụ | Trạng thái |
|---|---|---|
| Unit và database | JUnit (`mvn test`, `mvn verify`) | Đang dùng |
| JavaScript | `node --test` | Đang dùng |
| Tải | k6 (hoặc JMeter) | k6 đã dùng ở mục 5 |
| API | Postman / Newman | Chưa dùng |
| Bấm giao diện tự động | Selenium / Playwright | Chưa dùng trong repo |

## 7. Kết quả chạy lần cuối

Test database 43/43 pass, test JavaScript 7/7 pass, `mvn test` không lỗi. Khách tự huỷ đã thử trên Tomcat ở máy.

## 8. Thư báo huỷ đơn (thêm sau)

- Huỷ đơn (khách, nhân viên hoặc quá hạn VNPay) thì xếp thư `CANCELLED` vào `email_outbox` trong cùng giao dịch.
- **Bắt buộc chạy `database/migrations/V014__email_cancel_event.sql`** trên database trước khi chạy bản này, nếu không ứng dụng dừng lúc khởi động.
- Test database 43/43 pass, có kiểm tra thư `CANCELLED` được xếp hàng. Chưa gửi thử qua mail thật.

## 9. Địa chỉ chọn theo tỉnh/thành, phường/xã

- Từ 01/07/2025 chỉ còn 2 cấp (tỉnh/thành, phường/xã), nên form bỏ ô quận/huyện. Cột `district` vẫn giữ cho địa chỉ cũ.
- Dữ liệu: `assets/data/vn-units.json` (34 tỉnh/thành, 3.321 phường/xã), rút từ https://github.com/ThangLeQuoc/vietnamese-provinces-database (commit 8b78ba5, giấy phép MIT).
- Máy chủ kiểm tra phường thuộc đúng tỉnh (`VietnamUnits`). Địa chỉ cũ vẫn đặt hàng được, khi sửa thì phải chọn lại.
- Khi địa giới thay đổi, cần cập nhật file này.

## 10. Chạy trên Neon test (29/12)

Đã chạy `V014`. Đăng ký, thêm địa chỉ, đặt hàng, khách huỷ đơn chạy đúng (đơn #17); thư `PENDING` và `CANCELLED` được xếp hàng. Mail tắt khi test nên chưa gửi.
