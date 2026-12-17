# Nhật ký tác vụ 3 — Catalog và Inventory

## 01 — Khôi phục mã nguồn
- Đã giải nén bản Task 2 vào thư mục riêng, giữ nguyên log Task 1/2. Phạm vi theo Gap Analysis v2 mục 8: quản trị product/variant/image/category, catalog khách hàng và liên kết tồn kho trung tâm, chống oversell. Không triển khai checkout/payment/coupon.

## 02 — Schema PostgreSQL và tích hợp khóa ngoại
- Đã tạo V004/V005: categories, products, product_variants, product_images; SKU duy nhất, size/màu duy nhất trong sản phẩm, giá chính xác NUMERIC, tối đa một ảnh chính.
- Liên kết inventory theo cặp variant_id/SKU, cart_items và order_items theo variant. Không xóa dữ liệu cũ; lỗi orphan làm rollback toàn bộ migration. Sản phẩm nháp có thể chưa có biến thể, còn danh sách bán chỉ nhận sản phẩm/variant active.
- Chỉ một kho trung tâm, không lưu số lượng trùng tại variant.

## 03 — DAO và truy vấn catalog
- Thêm bốn DAO cho category/product/variant/image và DTO CatalogProduct/VariantStock; tất cả parameter do người dùng nhập được bind bằng PreparedStatement.
- Catalog tìm theo tên/mô tả, lọc category, phân trang ổn định, chỉ hiện sản phẩm active có variant active; giá thấp nhất và ảnh đại diện được tính từ DB. Variant/SKU gắn với tồn duy nhất; không xóa cứng product/variant/category.

## 04 — Service và tồn kho / giỏ hàng
- Thêm CategoryService, ProductService, CatalogService và CatalogValidation. Tạo variant + tồn zero cùng transaction; SKU không sửa; soft-disable product/variant/category; phân quyền ở servlet. Giá bắt buộc đúng NUMERIC(19,2); URL ảnh HTTPS, không fetch server, không upload.
- Cập nhật ảnh chính dưới khóa product và unique index, hỗ trợ sắp xếp/xóa metadata; rollback giữ ảnh chính nếu update lỗi.
- CatalogService triển khai CartService.CatalogAccess và được đăng ký tại AppContextListener; giỏ hiện có đọc variant thực và kiểm tra stock, không reserve khi add cart.
- InventoryDAO giữ cập nhật reserve nguyên tử, khóa parent/variant đang bán trước reserve; release/deduct vẫn cho SKU đã tắt. Điều chỉnh tồn tránh overflow và không giảm dưới reserved.

## 05 — Servlet/API và phân quyền
- Thêm 4 API admin danh mục, sản phẩm, variant, ảnh; GET đọc, POST tạo/cập nhật (ảnh có xóa metadata); thêm view admin catalog. Chỉ ADMIN theo allowlist, tái dùng AuthenticationFilter/CSRF/ErrorHandlingFilter.
- Thêm CatalogServlet và ProductDetailServlet công khai, kiểm tra query/id, pagination; detail hỗ trợ form add-to-cart cho session Customer. Welcome chuyển đến catalog (preview cũ không có file trong ZIP).

## 06 — Giao diện JSP / JavaScript
- Catalog responsive tìm kiếm, lọc, phân trang; chi tiết sản phẩm có gallery, chọn color/size, giá và tồn theo variant, gửi add vào cart hiện hữu với CSRF.
- Admin catalog JSP gom form danh mục/product/variant/image; tạo/sửa/ẩn, ảnh đại diện, sort và xóa metadata. Tất cả mutation dùng JSON API + X-CSRF-Token, hiển thị dữ liệu bằng textContent/c:out.
- Tái sử dụng màn hình inventory.jsp, bổ sung form điều chỉnh tồn cho ADMIN/INVENTORY_STAFF, không tạo trang kho thứ hai. Giao diện đăng nhập và checkout dành cho task sau.

## 07 — Kiểm thử
- Thêm smoke validate tiền/SKU/URL ảnh/phân trang, compile Java core catalog/cart/inventory; thêm JUnit wrapper. Cập nhật kiểm thử allowlist Task 2.
- Tái dùng DatabaseFoundationIT (test DB cô lập) thay vì thêm cấu hình DB trùng; mở rộng chạy V004/V005 và CatalogInventoryChecks: CRUD/primary rollback, filter/ẩn, cart thực, hai transaction cùng reserve SKU cuối, release/deduct/adjust/overflow.
- Tách DDL V004 khỏi FK V005 để DB có dữ liệu cũ có điểm dừng nhập catalog thật; bổ sung 02_catalog_preflight.sql chỉ đọc. Chưa chạy IT nếu không có môi trường test.

## 08 — Tài liệu và rà soát
- Cập nhật README, migration, database-setup, architecture, endpoints; thêm docs/catalog.md với route, JSON API, hướng dẫn tạo SKU/tồn/ảnh, test và quy tắc bảo toàn đơn cũ.
- Bổ sung guard transaction cho reserve/release/deduct; test inactive khi còn tồn, tràn integer. Kho vẫn dùng API/role có sẵn.
- Giữ quyết định MVP URL HTTPS (không upload) và soft-disable; chưa tạo tài khoản mặc định, auth UI/checkout thuộc task tiếp theo.

## 09 — Kết quả kiểm chứng tại workspace
- PASS: scripts/task3-smoke.sh (compile Java core catalog/cart/inventory + validate giá/SKU/URL/phan trang); scripts/task2-smoke.sh vẫn PASS.
- 100 file Java parse cú pháp không lỗi; node --check 3 file JS; XML pom/web parse; kiểm tra route không trùng, admin allowlist và JSP/asset tồn tại.
- Thêm assertion FK orphan inventory/cart cho IT; chưa chạy JUnit/Maven/SQL/IT/compile JSP/Tomcat vì môi trường không có Maven, psql, credential DB. Không tự truy cập/đổi DB thật. Nghiệm thu cần chạy trên dự án và Neon test của nhóm.
- Tạo docs/task-3-review.md đánh dấu tách biệt code hoàn thành với những test còn chờ.

## 10 — Bàn giao
- Chuẩn bị ZIP nguồn tiếp nối Task 2, giữ nguyên log Task 1/2, không xóa file từ bản trước. Log Task 3 được copy độc lập trùng nội dung bên trong ZIP.
- Hướng dẫn chạy thử nằm trong docs/catalog.md, bảng nghiệm thu trong docs/task-3-review.md. Không phải WAR đã deploy; phải kiểm thử DB/Tomcat trước demo.
