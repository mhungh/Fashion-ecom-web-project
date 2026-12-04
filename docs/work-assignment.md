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
