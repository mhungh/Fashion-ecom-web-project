# MỘC V3 trên Java 17 và Tomcat 10.1

## 1. File cần cập nhật

Bản này dùng Catalog-source.zip làm mốc. Nếu chạy riêng, dùng cả dự án trong ZIP. Nếu ghép vào kho của nhóm, đối chiếu các file dưới đây và giữ các cấu hình khác của nhóm. Không cần dùng thư mục React cũ.

### File mới

- `database/demo/04_products.sql`
- `database/demo/05_stock_optional.sql`
- `database/migrations/03_moc.sql`
- `database/setup/01_baseline.sql`
- `src/main/java/com/fashionstore/config/CatalogJdbcListener.java`
- `src/main/java/com/fashionstore/controller/store/HomeServlet.java`
- `src/main/java/com/fashionstore/dao/StoreDAO.java`
- `src/main/java/com/fashionstore/dto/BagLine.java`
- `src/main/java/com/fashionstore/dto/StoreProduct.java`
- `src/main/java/com/fashionstore/service/StoreBag.java`
- `src/main/java/com/fashionstore/service/StoreService.java`
- `src/main/webapp/WEB-INF/views/store/bag.jsp`
- `src/main/webapp/WEB-INF/views/store/card.jspf`
- `src/main/webapp/WEB-INF/views/store/catalog.jsp`
- `src/main/webapp/WEB-INF/views/store/choices.jspf`
- `src/main/webapp/WEB-INF/views/store/filters.jspf`
- `src/main/webapp/WEB-INF/views/store/footer.jspf`
- `src/main/webapp/WEB-INF/views/store/header.jspf`
- `src/main/webapp/WEB-INF/views/store/product-detail.jsp`
- `src/main/webapp/WEB-INF/views/store/tags.jspf`
- `src/main/webapp/assets/css/store.css`
- `src/main/webapp/assets/js/catalog.js`
- `src/main/webapp/index.jsp`
- `src/test/java/com/fashionstore/service/StoreServiceTest.java`

### File đã sửa

- `pom.xml`
- `src/main/java/com/fashionstore/controller/store/ProductMediaServlet.java`
- `src/main/java/com/fashionstore/dao/ProductImageDAO.java`
- `src/main/java/com/fashionstore/service/CatalogService.java`
- `src/main/webapp/WEB-INF/web.xml`

Thêm thư mục `media/` chứa 27 ảnh sản phẩm và một banner. File `dist/catalog.war` là bản đã build để chạy thử. Khi chỉnh mã, dùng WAR mới sinh ở `target/catalog.war`.

## 2. Chạy dự án

### Cơ sở dữ liệu

Chạy SQL trên PostgreSQL hoặc Neon SQL Editor. Kiểm tra đúng database và nhánh trước khi nhập dữ liệu mẫu.

| Thứ tự | File | Khi nào cần chạy |
| --- | --- | --- |
| 1 | `database/setup/01_baseline.sql` | Database mới chưa có kho, đơn hàng và vận chuyển của Tân |
| 2 | `database/migrations/02_catalog.sql` | Chỉ một lần nếu chưa có 4 bảng Catalog. Bỏ qua khi đã áp dụng bản cũ |
| 3 | `database/migrations/03_moc.sql` | Bổ sung mã mẫu, nhóm nam/nữ, bộ sưu tập, màu và góc ảnh |
| 4 | `database/demo/04_products.sql` | Nhập 7 sản phẩm, 24 SKU, 27 ảnh. Tồn ban đầu bằng 0. Chạy lại bỏ qua store_code đã có |
| 5 | `database/demo/05_stock_optional.sql` | Chỉ chạy một lần trên DB demo mới nếu muốn thử giỏ hàng với 5 sản phẩm mỗi SKU |

Nếu đã có baseline và Catalog thì bắt đầu ở bước 3. Bước 4 dùng giá và cỡ S/M/L minh họa. Không tạo đơn giả. Nếu database đã có mẫu MỘC nhập thủ công nhưng chưa có store_code, đối chiếu dữ liệu trước bước 4 để tránh trùng tên. Không cần chạy SQL của Nếp Studio hay seed Prisma.

### Tomcat và ảnh ngoài WAR

Ví dụ cho Windows. Trong thư mục gốc dự án, mở PowerShell. Đặt biến môi trường cho đúng tiến trình khởi động Tomcat. Đổi tên máy chủ, tên database, tài khoản, mật khẩu và đường dẫn cho phù hợp. Không đưa mật khẩu thật vào mã nguồn.

```powershell
$env:DB_URL = 'jdbc:postgresql://TEN_MAY_CHU_NEON/ten_database?sslmode=require'
$env:DB_USERNAME = 'ten_tai_khoan'
$env:DB_PASSWORD = 'mat_khau'
$env:UPLOAD_DIR = 'C:\MOC\media'
New-Item -ItemType Directory -Force -Path $env:UPLOAD_DIR
Copy-Item .\media\* -Destination $env:UPLOAD_DIR
```

Nếu dùng IDE, cấu hình bốn biến này trong mục Environment của Tomcat. Dùng đường dẫn tuyệt đối ngoài webapps. Có 9 ảnh AVIF chuyển sang PNG cùng kích thước để tuân thủ loại file của Catalog. Ảnh có tên UUID khớp dữ liệu SQL nên giữ nguyên tên file.

Để chạy ngay, triển khai `dist/catalog.war` lên Tomcat 10.1. Để tự build, cài JDK 17 và Maven rồi chạy `mvn clean package`. Với Tomcat đã cấu hình CATALINA_BASE và CATALINA_HOME, có thể dùng lệnh sau cho bản tự build.

```powershell
Copy-Item .\target\catalog.war "$env:CATALINA_BASE\webapps\catalog.war"
& "$env:CATALINA_HOME\bin\catalina.bat" run
```

Mở [trang chủ](http://localhost:8080/catalog/store). Nếu WAR đổi tên thì thay phần /catalog đầu tiên bằng context path tương ứng. Bản này cần Tomcat để biên dịch JSP, không cần npm, Node.js, React, Tailwind hay Vite.

## 3. Kiến trúc và cách đọc code

1. `HomeServlet` nhận GET /store và /store/product?id=…, xử lý POST /store/bag và forward tới JSP trong WEB-INF.
2. `StoreDAO` đọc sản phẩm, biến thể, lượng có thể bán, doanh số đơn DELIVERED và ảnh bằng JDBC. `StoreService` lọc, tìm kiếm và sắp xếp. Màu, cỡ và giá phải khớp cùng một SKU. Phiên bản này đọc danh mục đang bán vào bộ nhớ mỗi request, phù hợp bộ dữ liệu nhỏ của bài tập.
3. JSP dùng EL và JSTL để xuất HTML, không có scriptlet. `card.jspf` và `choices.jspf` dùng lại giữa các phần. `store.css` và `catalog.js` giữ thiết kế V3, đổi ảnh khi rê chuột, chọn màu rồi cỡ và hiển thị giỏ hàng.
4. `StoreBag` lưu ID biến thể và số lượng trong session. Giá và tồn được đọc từ DB khi nhận POST. Thêm giỏ không giữ hay trừ kho. Đây là giỏ của bản trình diễn Catalog, chưa kết nối Cart/Checkout của thành viên khác.
5. Trang chủ giữ bố cục Mute, sản phẩm mới, bộ sưu tập và bán chạy. Khi chưa có doanh số, mục bán chạy ghi rõ đang hiển thị gợi ý. Slogan và liên hệ giữ từ bản V3, cần xác nhận trước khi công bố.

Đối chiếu Murach’s Java Servlets and JSP, ấn bản 3, chương 2, 5–9 và 12 về MVC, Servlet, JSP, session, EL, JSTL và JDBC. Các package Jakarta và cú pháp PostgreSQL theo stack của nhóm. Phần giao diện tham khảo Murach’s HTML5 and CSS3, chương 3, 8, 9, 11 và 14.

## 4. Lưu ý khi ghép dự án nhóm

- Giữ nguyên API JSON GET /catalog và /product?id=…, servlet /media và các API quản trị. Cấu hình BASIC cho /admin/* trong WAR độc lập lấy từ Catalog cũ. Giữ cơ chế xác thực nội bộ của nhóm khi ghép, không thay nguyên web.xml của cả nhóm.
- `CatalogDatabase` của bản độc lập dùng DB_URL, DB_USERNAME và DB_PASSWORD. Nếu dự án đã có DataSource, dùng overload `CatalogDatabase.transaction(connection, work)` với Connection mới của pool, bảo đảm tất cả module trỏ cùng database. File patch trong integration là tùy chọn cũ cho AdminVariantServlet, không cần áp dụng để chạy WAR này.
- Hai màu Caily Dress dùng chung sản phẩm. Ảnh Kem có 2 góc, Baby Blue có 3 góc, Cecilia có 2 góc. Cột product_images.color để NULL cho ảnh dùng chung. Cột is_closeup chọn ảnh hover và zoom bật phóng to bằng CSS. Chỉ ảnh chính chung có is_primary=true.
- Các API admin cũ quản lý thông tin Catalog cơ bản. Để xếp mẫu bổ sung vào trang Nam/Nữ và Mute/Bridal, cập nhật products.audience và products.collection_name trong DB. Thiếu thông tin này, mẫu vẫn có thể xuất hiện ở danh sách tất cả.
- Dùng `mvn test` để kiểm tra. Đặt TEST_DB_URL, TEST_DB_USERNAME, TEST_DB_PASSWORD cho database thử nghiệm đã có baseline và Catalog để chạy cả ca rollback tồn kho.
