# Nghiệm thu Task 3 — Catalog / Inventory

Phạm vi Gap Analysis v2 mục 8: TV2 hoàn thiện quản trị category/product/variant/image, catalog, liên kết inventory trung tâm và không oversell. Tiếp nối Task 2.

| Hạng mục | Kết quả mã nguồn | Kiểm chứng |
|---|---|---|
| Category | CRUD tạo/sửa/ẩn, tên unique, danh mục active làm bộ lọc | Java core compile, test DB đã viết |
| Product | tạo/sửa/ẩn/nháp, tìm kiếm/lọc/phân trang, không xóa cứng | Java core compile, test DB đã viết |
| Variant | SKU, size/màu, BigDecimal giá, stock 0 cùng transaction, soft-disable | Smoke validate PASS; IT chờ DB |
| Image | metadata URL HTTPS, primary duy nhất, sort, xóa, rollback | Smoke validate PASS; IT chờ DB |
| Schema | V004 tạo bảng, preflight, V005 FK inventory/cart/order | Chưa thực thi PostgreSQL |
| Storefront | JSP catalog/detail, gallery, chọn biến thể và add cart | Syntax và asset references PASS; Tomcat E2E chờ |
| Admin | 4 JSON API và JSP quản trị, CSRF/ADMIN allowlist | Syntax route PASS; JUnit/HTTP chờ |
| Cart | adapter catalog thực, giá/tồn từ DB, đọc/hủy item tắt | Java core compile; IT chờ |
| Inventory | central stock, reserve conditional, lock sellable, không vượt reserved, release/deduct | Java core compile; concurrency IT chờ |
| Test | Mở rộng fixture PostgreSQL cô lập, smoke + JUnit | Smoke Task 2/3 PASS; Maven verify chưa chạy |

## Thành phần mới

- Database: V004__catalog_schema.sql, V005__catalog_references.sql, 02_catalog_preflight.sql.
- DAO: CategoryDAO, ProductDAO, ProductVariantDAO, ProductImageDAO.
- DTO: CatalogProduct, VariantStock.
- Service: CategoryService, ProductService, CatalogService, CatalogValidation.
- Controller: CatalogHttp, AdminCategoryServlet, AdminProductServlet, AdminProductVariantServlet, AdminProductImageServlet, AdminCatalogViewServlet, CatalogServlet, ProductDetailServlet.
- View: admin/catalog.jsp, store/catalog.jsp, store/product-detail.jsp; CSS catalog và catalog-admin; JS catalog/admin/inventory. Tái dùng inventory.jsp.
- Test: Task3Smoke, Task3SmokeTest, CatalogInventoryChecks, scripts/task3-smoke.sh. Mở rộng DatabaseFoundationIT và AuthorizationFilterTest đã có.
- Tài liệu: docs/catalog.md, docs/task-3-review.md, log_task_3.md.

## Quyết định MVP và giới hạn

- Metadata ảnh URL HTTPS (không upload/file storage; nếu nhóm yêu cầu tải file, bổ sung sau). Category inactive chỉ ẩn menu, không ẩn sản phẩm; product/variant inactive từ chối reserve và add mới. SKU bất biến; không tạo Warehouse hoặc quantity ở variant. Image được xóa metadata, product/variant/category không xóa vật lý.
- Migrations phân tách để bảo toàn legacy references: nhóm phải import catalog thật nếu có orphan, sau đó mới validate FK. Không tạo dữ liệu giả, không xóa đơn cũ.
- Kiểm tra tồn giỏ hàng chỉ là snapshot, không giữ tồn; checkout Task 5 cần lấy giá/variant dưới khóa trong cùng transaction, reserve theo SKU ổn định, rollback toàn bộ, test retry/deadlock/idempotency. Tác vụ 3 đã chuẩn bị guard/IT cạnh tranh reserve, không tuyên bố E2E checkout/oversell đã nghiệm thu.
- Không tạo tài khoản mặc định, cần ADMIN/Customer hợp lệ theo module auth, UI auth/role bootstrap dành cho Tác vụ 4.
- Giữ nguyên các quy tắc nghiệp vụ còn mở Task 1. Không đổi business diagram đã bàn giao.

## Kết quả thực tế tại workspace

- Task 3 smoke PASS (price precision/overflow, SKU, HTTPS URL, text, sort, pagination) và compile Java core catalog/cart/inventory qua compiler module JRE 21, source/target 17.
- Task 2 smoke PASS (cấu hình, transaction, password).
- Java syntax parse 100 file không lỗi; node --check 3 JS PASS; pom.xml/web.xml well-formed; kiểm tra route không trùng, admin allowlist và đường dẫn JSP/assets tồn tại.
- Chưa có Maven, psql, credential Neon hay Tomcat runtime; chưa chạy JUnit, JSP compile thực, WAR, SQL, PostgreSQL IT, browser E2E. Không có truy cập hoặc thay đổi NeonDB thật. Cần nhóm chạy mvn verify trên DB test riêng và thử các màn hình qua HTTPS trước nghiệm thu.
