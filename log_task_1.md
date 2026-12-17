# Nhật ký tác vụ 1

## 1. Đã hoàn thành — tiếp nhận và kiểm kê
- Giải nén bản tổng hợp v1 vào bản làm việc riêng, giữ nguyên ZIP nguồn.
- Đối chiếu danh sách file với Gap Analysis v2; đọc README, phân công, pom.xml, cấu hình web và các filter hiện có.
- Phạm vi tác vụ 1 cần được xác định theo Gap Analysis v2; không coi tên file hiện hữu là chức năng đã kiểm thử.

## 2. Đã hoàn thành — kiểm tra nghiệp vụ trong source
- Đọc schema 01/02, Auth/Address/Customer/StaffService, UserDAO/AddressDAO, Cart/Order/Shipment và History DAO; xác định giỏ yêu cầu customer_id, coupon join table chưa giới hạn một mã, history đang lưu actor staff nullable.
- Tạo `docs/business-rules.md`: quy tắc MVP, tài khoản, catalog, tồn kho, checkout, thanh toán, shipment, các quyết định cần duyệt.
- Không thay đổi schema hay NeonDB; đây là tài liệu đề xuất cần nhóm xác nhận, không ghi nhận là quyết định đã được nhóm duyệt.

## 3. Đã hoàn thành — tạo bản đề xuất sửa Business Diagram
- Tạo `docs/diagrams/business-class-task1-proposed.json` từ JSON gốc; chỉnh bội số/đầu nối và quan hệ Inventory.
- Kiểm tra 18 class / 19 đường nối đều trỏ đến class có thật, giữ nguyên nội dung class. Tạo bản PlantUML quan hệ trong `docs/diagrams/business-class.puml`.
- Tạo `docs/diagrams/task1-change-notes.md` ghi 11 quan hệ thay đổi, các migration/hợp đồng chưa thực hiện và điều kiện duyệt. Chưa thử import Lucidchart/biên dịch PlantUML.

## 4. Đã hoàn thành — chuẩn bị phiếu duyệt
- Tạo `docs/task-1-review.md` với bằng chứng source, người review đề xuất, checklist chốt 3 business rules và tiêu chí nghiệm thu.
- Các mục duyệt nhóm được giữ trạng thái chưa hoàn thành; không tự xác nhận thay nhóm.

## 5. Đã hoàn thành — kiểm tra trước bàn giao
- Kiểm tra JSON parse được, đủ 18 class và 19 quan hệ, tất cả endpoint hợp lệ; các association/composition đều có bội số hai đầu.
- So sánh byte toàn bộ file có trong ZIP nguồn với bản làm việc: file gốc giữ nguyên; chỉ bổ sung tài liệu và sơ đồ đề xuất của Task 1.
- Không chạy Maven/Tomcat hoặc kết nối Neon (không có thay đổi runtime; môi trường không có Maven). Sơ đồ chưa render/import. Chờ nhóm duyệt quyết định tại docs/task-1-review.md.
