# Phân công và ranh giới Phase 1

## Nguồn ưu tiên

Phân công trong `phan.docx` được **Tân xác nhận ưu tiên cho bản làm việc này** khi khác bảng TV1–TV4 trong `cau truc.md`; các hợp đồng tích hợp vẫn cần cả nhóm chốt:

- **Tân:** `Inventory`, `InventoryItem`, `Order`, `OrderItem`, `OrderStatusHistory`; workflow staff về kho/đơn/vận chuyển và đồng bộ trạng thái shipment–order.
- **Bình:** Product, ProductVariant, ProductImage, Category, catalog/home/product UI.
- **Huy:** User, Staff, Customer, Address, Cart/CartItem; staff UI, payment UI và status UI.

Các file UI/UX không nằm trong commit nền tảng này. Phần nghiệp vụ của Bình/Huy sẽ do các bạn thực hiện riêng.

## Trạng thái bàn giao

- Commit chỉ có Maven WAR, `web.xml`, mẫu biến môi trường và tài liệu nền tảng.
- Các file Java/model/DAO/service/controller/test, JSP và SQL chưa được đưa vào commit này.
- UI/UX và dữ liệu build không thuộc phạm vi commit.
- Không có auth thật, auth giả, endpoint backend hay truy cập Neon.

Thành viên chỉ điền file mình sở hữu sau khi chốt hợp đồng trong `docs/architecture.md`.


## Bình — Product / Variant / Image / Category

### Đã chốt (Bình quyết định)
- Package `com.fashionstore`, Java 17, `jakarta.servlet` (Tomcat 10.1).
- Khóa chính và khóa ngoại kiểu `long`.
- Product và ProductVariant có `active` kiểu boolean. Category cũng có `active`.
- SKU nằm ở ProductVariant, không nằm ở Product. SKU unique toàn hệ thống.
- Giá: `BigDecimal`, `NUMERIC(12,2)`, làm tròn HALF_UP scale 2, không âm.
- Biến thể trùng (product, size, color) bị chặn.
- Ảnh: upload đi qua `AdminProductImageServlet` (multipart), lưu ngoài WAR với tên do server sinh. Chỉ nhận JPG/PNG/WEBP, tối đa 5 MB, kiểm tra magic bytes. Ghi DB lỗi thì xóa file.
- Ảnh đầu tiên tự là primary. Có partial unique index: tối đa một primary mỗi sản phẩm. Đổi thứ tự ảnh dùng giá trị tạm -1.
- Vô hiệu hóa thay vì xóa cứng. Sản phẩm, biến thể, danh mục đều có `active`.
- Servlet dùng annotation `@WebServlet` (không khai báo trong `web.xml`).
- Service nhận `TxRunner` qua constructor; production dùng `DataSourceTxRunner` (một Connection, commit/rollback).

### Hợp đồng tạm với Inventory (chờ Tân chốt)
- `InventoryStockPort.createStockForVariant(Connection, variantId)`: tạo dòng tồn khi tạo SKU.
- `InventoryStockPort.availableQuantity(Connection, variantId)`: trả về `onHand - reserved`, dùng cho trang chi tiết.
- Tân xác nhận hoặc sửa chữ ký. Đến lúc đó Bình đổi interface.


### File phụ trách
- model: Category, Product, ProductVariant, ProductImage
- dao: CategoryDAO, ProductDAO, ProductVariantDAO, ProductImageDAO
- dto: ProductFilter, ProductForm, VariantForm, ProductDetailView, PageResult (bản tạm)
- service: CategoryService, ProductService, ImageStorageService, TxRunner, DataSourceTxRunner, InventoryStockPort (tạm)
- controller: ProductParams; admin/AdminProductServlet, AdminVariantServlet, AdminProductImageServlet, AdminCategoryServlet; store/HomeServlet, CatalogServlet, ProductDetailServlet, ProductMediaServlet
- database: 01_schema.sql (4 bảng catalog)
- test: ProductServiceTest, ImageStorageServiceTest
