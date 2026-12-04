# Fashion E-commerce — nền tảng dự án

Khung Maven WAR dùng Java 17/Jakarta Servlet 6 cho Tomcat 10.1. Bản commit này **chưa có giao diện, backend, xác thực, API hoặc kết nối database**; các module nghiệp vụ sẽ được nhóm triển khai sau.

## Build WAR

Yêu cầu JDK 17+ và Maven 3.9+:

```bash
mvn test
mvn package
```

Artifact dự kiến: `target/fashion-ecommerce.war`. Cài Tomcat 10.1 riêng, chép WAR vào `webapps/`, rồi khởi động Tomcat theo hướng dẫn của bản cài. WAR hiện chưa có trang chức năng; repository không kèm Tomcat và chưa kiểm thử runtime container.

## Database / Neon (giai đoạn sau)

Khi tích hợp, cấu hình biến môi trường bên ngoài ứng dụng dựa trên `.env.example`; không commit `.env` hay thông tin bí mật. Java không tự đọc file `.env`. Dùng Neon branch/role riêng cho development, testing và production; commit này chưa truy cập DB.

Xem thêm: `docs/architecture.md`, `docs/endpoints.md`, `docs/work-assignment.md`.
