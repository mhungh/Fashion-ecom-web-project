// Gói service xử lý quy tắc nghiệp vụ.
package com.fashionstore.service;

// Sử dụng các lớp nội bộ của cửa hàng, JDBC để làm việc với PostgreSQL.
import com.fashionstore.dao.InventoryAdjustmentDAO;
import com.fashionstore.dao.InventoryItemDAO;
import com.fashionstore.exception.ConflictException;
import com.fashionstore.exception.DataAccessException;
import com.fashionstore.exception.ValidationException;
import com.fashionstore.model.InventoryItem;
import com.fashionstore.util.TransactionManager;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

// Quản lý tồn theo biến thể. Ví dụ có 5 áo, giữ 2 thì còn bán được 3.
public final class InventoryService {
    // DAO thực hiện các lệnh SQL có điều kiện trên từng dòng kho.
    private final InventoryItemDAO dao;
    // Nhớ các yêu cầu điều chỉnh đã xử lý để chống cộng trùng.
    private final InventoryAdjustmentDAO adjustments = new InventoryAdjustmentDAO();
    // Quản lý giao dịch cho các thao tác độc lập của nhân viên.
    private final TransactionManager transactions;
    // Nhận DAO và bộ quản lý giao dịch từ nơi khởi tạo dịch vụ.
    public InventoryService(InventoryItemDAO dao, TransactionManager transactions) {
        // Lưu hai phụ thuộc để dùng lại cho các yêu cầu sau.
        this.dao = dao; this.transactions = transactions;
    }

    // Lấy toàn bộ các dòng tồn để hiển thị cho nhân viên.
    public List<InventoryItem> list() {
        // c là kết nối được cấp cho truy vấn, DAO sắp xếp kết quả theo SKU.
        return transactions.inTransaction(c -> dao.findAll(c));
    }

    // delta là mức thay đổi, ví dụ nhập 5 truyền +5, giảm 2 truyền -2.
    // requestId do trình duyệt sinh. Gửi lại cùng mã thì chỉ trả tồn hiện tại, không cộng lần nữa.
    public InventoryItem adjust(UUID requestId, long variantId, int delta, Long staffId, String reason) {
        // Không có mã yêu cầu thì không chống được cộng trùng, nên từ chối.
        if (requestId == null) throw new ValidationException("Thiếu mã yêu cầu requestId");
        // Kiểm tra mã biến thể trước khi truy cập kho.
        CommonValidation.id(variantId, "variantId");
        // Từ chối yêu cầu không làm thay đổi tồn.
        if (delta == 0) throw new ValidationException("Chênh lệch phải khác 0");
        // Ghi mã yêu cầu và cập nhật tồn trong cùng một giao dịch.
        return transactions.inTransaction(c -> {
            // Đọc dòng tồn hiện tại của biến thể.
            InventoryItem item = dao.findByVariant(c, variantId);
            if (item == null) throw new ConflictException("Không tìm thấy mặt hàng trong kho");
            // Chuẩn hóa lý do, không nhập thì để trống (null).
            String normalizedReason = CommonValidation.reason(reason, null);
            // insert trả false khi mã yêu cầu đã tồn tại, tức là lần trước đã commit.
            if (!adjustments.insert(c, requestId, variantId, delta, staffId, normalizedReason)) {
                // Cùng mã nhưng nội dung khác là dùng sai mã, báo xung đột.
                if (!adjustments.matches(c, requestId, variantId, delta, staffId, normalizedReason))
                    throw new ConflictException("Mã yêu cầu đã dùng cho một lần điều chỉnh khác");
                // Cùng mã, cùng nội dung: chỉ trả tồn hiện tại, không cộng lần hai.
                return dao.findByVariant(c, variantId);
            }
            try {
                // Model tính thử trước để có thông báo lỗi dễ hiểu.
                item.adjustOnHand(delta);
            } catch (IllegalStateException e) {
                throw new ConflictException(e.getMessage());
            }
            // DAO chỉ ghi nếu tồn mới vẫn đủ cho các đơn đang giữ.
            if (!dao.adjustOnHand(c, variantId, delta))
                // Không có dòng thỏa điều kiện nên báo xung đột và hoàn tác, kể cả mã yêu cầu.
                throw new ConflictException("Tồn mới thấp hơn số đang giữ, hoặc SKU không còn");
            // Trả dòng kho sau điều chỉnh cho giao diện cập nhật.
            return dao.findByVariant(c, variantId);
        });
    }

    /** Transaction-participating checkout/order contract. Caller controls commit. */
    // Checkout gọi hàm này để giữ hàng khi đặt đơn.
    public void reserve(Connection c, long variantId, int quantity) {
        // Chọn thao tác tăng reserved, chưa xuất hàng.
        mutate(c, variantId, quantity, Mutation.RESERVE);
    }
    // Khi hủy trước xuất kho, mở lại số lượng đã giữ để bán.
    public void release(Connection c, long variantId, int quantity) {
        // Chọn thao tác giảm reserved, giữ nguyên on_hand.
        mutate(c, variantId, quantity, Mutation.RELEASE);
    }
    // Chỉ gọi khi bàn giao hàng cho đơn vị vận chuyển.
    public void deduct(Connection c, long variantId, int quantity) {
        // Trừ đồng thời số đã giữ và số thực có.
        mutate(c, variantId, quantity, Mutation.DEDUCT);
    }

    // Ba thao tác cùng dùng kết nối của dịch vụ đơn hàng hoặc vận chuyển.
    private void mutate(Connection c, long variantId, int quantity, Mutation operation) {
        // Kiểm tra mã biến thể trước khi truy cập kho.
        CommonValidation.id(variantId, "variantId");
        // Số lượng luôn dương. Loại thao tác quyết định cộng hay trừ.
        if (quantity <= 0) throw new ValidationException("Số lượng phải lớn hơn 0");
        // Nếu tự commit từng lệnh, lỗi ở SKU sau sẽ không hoàn tác được SKU trước.
        CommonValidation.callerTransaction(c, "Inventory mutation");
        try {
            // Đọc tồn và thử phép tính trên model (lớp kiểm tra thứ nhất).
            InventoryItem item = dao.findByVariant(c, variantId);
            if (item == null) throw new ConflictException("Không tìm thấy mặt hàng trong kho");
            try {
                // Gọi đúng phép tính theo loại thao tác.
                switch (operation) {
                    case RESERVE -> item.reserve(quantity);
                    case RELEASE -> item.release(quantity);
                    case DEDUCT -> item.deduct(quantity);
                }
            } catch (IllegalStateException e) {
                throw new ConflictException(e.getMessage());
            }
            // switch trả về kết quả cập nhật của đúng một nhánh.
            boolean changed = switch (operation) {
                // Chỉ giữ khi biến thể đang bán và còn đủ hàng.
                case RESERVE -> dao.reserve(c, variantId, quantity);
                // Chỉ nhả tối đa lượng đang giữ.
                case RELEASE -> dao.release(c, variantId, quantity);
                // Chỉ xuất khi cả tồn thực tế và lượng đã giữ đều đủ.
                case DEDUCT -> dao.deduct(c, variantId, quantity);
            };
            // Không có dòng được cập nhật. Ném lỗi để giao dịch ngoài rollback.
            if (!changed) throw new ConflictException("Tồn kho vừa thay đổi hoặc không đủ hàng");
        // Đây là lỗi database, khác với trường hợp thiếu tồn ở trên.
        } catch (SQLException e) {
            // Giữ nguyên nguyên nhân SQL để truy tìm lỗi.
            throw new DataAccessException("Inventory operation failed", e);
        }
    }
    // Khoanh vùng ba thao tác để tránh truyền nhầm chuỗi tự do.
    private enum Mutation { RESERVE, RELEASE, DEDUCT }

    // Tên sản phẩm, màu, cỡ theo biến thể để nhân viên không phải đoán từ mã SKU.
    public java.util.Map<Long, String> labels() { return transactions.inTransaction(dao::labels); }

    // Ai đã chỉnh tồn, bao nhiêu và vì sao, mới nhất trước.
    public List<InventoryAdjustmentDAO.Entry> recentAdjustments(int limit) {
        return transactions.inTransaction(c -> adjustments.recent(c, limit));
    }
}
