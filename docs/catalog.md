# Hướng dẫn catalog và inventory — Task 3

## Chạy thử

1. Thực hiện migration 001, 002, 003, 004, preflight catalog, 005 như docs/database-setup.md (dùng branch dev/test).
2. Cấu hình env Neon theo Task 2, chạy mvn test, mvn verify trên test DB riêng, mvn package; deploy WAR lên Tomcat 10.1/HTTPS.
3. Truy cập `/fashion-ecommerce/store/catalog` (điều chỉnh context path theo WAR). Dùng tài khoản ADMIN đã được nhóm cấp và session đăng nhập hiện có để mở `/fashion-ecommerce/api/admin/catalog/view`.
4. Tạo category → tạo product (active hoặc nháp) → tạo SKU màu/size/giá → nhập tồn tại `/api/admin/inventory/view` → thêm URL ảnh HTTPS. Nếu sản phẩm đang ẩn, bật active khi sẵn sàng.
5. Mở catalog, tìm theo tên/mô tả, lọc category, chọn sản phẩm và biến thể; đăng nhập Customer để thêm cart. Hiện cart trả text như module Task 2. Giao diện auth/session đầy đủ và bootstrap ADMIN đầu tiên thuộc tác vụ 4; bản này không tạo mật khẩu hoặc tài khoản mặc định. Nếu chưa có ADMIN, nhóm cần cấp tài khoản hợp lệ bằng quy trình quản trị, không bỏ qua filter.

### Quy tắc đã áp dụng

- Category inactive chỉ ẩn khỏi bộ lọc (giữ rule từ model cũ); product inactive ẩn catalog và không nhận reserve mới. Product chưa có variant active không hiển thị.
- Variant tắt không thêm mới vào giỏ/reserve; đơn cũ có thể đọc và release/deduct. SKU bất biến sau tạo; giá, size/màu, tên và active có thể sửa. Cặp size/màu không phân biệt hoa thường trong một product; SKU unique chính xác.
- Product/Category/Variant chỉ tạo/sửa/vô hiệu hóa; không xóa cứng. Image là metadata cho phép xóa, đổi primary và thứ tự; primary tối đa 1. Không upload, không fetch server và không mặc định tích hợp dịch vụ lưu ảnh. Chỉ URL HTTPS không credential/fragment; admin nên chọn host/CDN ảnh đã được nhóm phê duyệt (trình duyệt khách sẽ truy cập URL đó).
- Một inventory trung tâm id=1, một stock cho mỗi variant. SKU mới stock=0. available=on_hand-reserved. Admin/Inventory Staff điều chỉnh delta nguyên (bao gồm restock dương) nhưng không giảm dưới reserved hoặc overflow. Vẫn release/deduct được tồn giữ của SKU tắt. Cart không bảo đảm tồn; checkout phải reserve nguyên tử và revalidate giá, product/variant trong cùng transaction theo Task 5.
- Test migration không xóa dữ liệu, IT sử dụng schema riêng. Không tự gọi migration khi Tomcat startup.

## Hợp đồng JSON API admin

Tất cả GET cần session ADMIN; POST cần thêm header X-CSRF-Token từ session hiện tại, Content-Type: application/json. Status 201 create, 200 update, 204 delete ảnh; 400 validation, 401/403 auth, 404 missing, 409 conflict.

| API | GET | POST body |
|---|---|---|
| categories | danh sách | id (null tạo), name, active |
| products | id hoặc page/size | id (null tạo), categoryId, name, description, active |
| variants | productId | id (null tạo), productId, sku, variantName, size, color, price, active |
| product-images | productId | action = save, id (null tạo), productId, imageUrl, primary, sortOrder; hoặc action=delete, id, productId |
| inventory (cũ) | tất cả stock | variantId, delta |

Ví dụ body tạo biến thể (productId thay bằng ID thật):
```json
{"id":null,"productId":1,"sku":"TSHIRT-BLACK-M","variantName":"Đen / M","size":"M","color":"Đen","price":"199000.00","active":true}
```
Giá server dùng BigDecimal/NUMERIC(19,2), không tin giá do khách hàng gửi khi thêm giỏ. View admin dùng các form nên không phải gọi API thủ công. Inventory API được giữ nguyên role ADMIN/INVENTORY_STAFF, màn hình inventory cho phép điều chỉnh.

## Kiểm thử

```sh
sh scripts/task3-smoke.sh
mvn test
# Cấu hình RUN_DB_TESTS=true và TEST_DB_* trên branch test riêng trước bước sau:
mvn verify
```

DatabaseFoundationIT mở rộng kiểm thử catalog, image primary, FK, cart, cạnh tranh SKU cuối cùng, release/deduct và guard số lượng. Không chạy DB IT trên production. JSP/JS cần kiểm tra E2E trên Tomcat có session/DB thật.
