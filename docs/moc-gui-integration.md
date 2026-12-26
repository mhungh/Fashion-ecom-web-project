# MỘC — tích hợp giao diện giai đoạn 1

Nguồn GUI: commit 7593344; backend: tong-hop-v1 b7e12b1 + checkpoint Email Outbox và test.
Không merge nguyên ứng dụng MOC-JSP (trùng servlet, mô hình DB, session và cơ chế transaction).

- Catalog, chi tiết sản phẩm, header/footer, CSS và banner từ GUI được thích nghi với backend tổng hợp.
- Catalog dùng CatalogServlet/CatalogService: q, category (ID), page. Ảnh/giá đọc từ DB.
- Chi tiết sản phẩm dùng ProductDetailServlet: product, variants, images, isCustomer và csrfToken.
- Chọn biến thể gửi variantId và quantity tới CartServlet, action=add, csrfToken, view=1 (POST/redirect).
- Không thay đổi Java backend, filter, migration, auth, DAO, service hoặc các test cũ.
- Chưa tích hợp bộ lọc nâng cao, Nam/Nữ, bộ sưu tập, bán chạy, ảnh theo màu, mua nhanh và ngăn giỏ hàng; cần đối chiếu schema/CartService trước. Chưa nhập dữ liệu demo GUI.
- Banner là asset do nhóm cung cấp. Ảnh sản phẩm vẫn dùng image_url hiện có. Chưa công bố thông tin liên hệ chưa được xác nhận.

## Kiểm thử trên Tomcat

1. Mở /store/catalog, tìm kiếm, chọn danh mục, phân trang, mở chi tiết.
2. Mở chi tiết với và không có ảnh; thử chọn ảnh, màu, kích cỡ, số lượng.
3. Kiểm tra biến thể hết hàng, khách chưa đăng nhập, tài khoản staff, và customer.
4. Customer thêm biến thể còn hàng vào giỏ; kiểm tra đúng variantId và quantity, redirect đến /customer/cart.
5. Kiểm tra thao tác trên điện thoại và khi JavaScript bị tắt.
6. Chạy mvn clean verify trên DB test đã cấu hình; không đưa credential vào Git.
