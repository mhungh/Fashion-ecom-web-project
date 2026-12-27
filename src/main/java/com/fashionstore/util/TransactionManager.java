// Gói util cung cấp tiện ích dùng chung.
package com.fashionstore.util;

// Sử dụng các lớp nội bộ của cửa hàng, JDBC để làm việc với PostgreSQL.
import com.fashionstore.exception.DataAccessException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Objects;
import javax.sql.DataSource;

/** One transaction/connection per service use case. DAOs must not commit or close this connection. */
// Giữ các thao tác nhiều bảng trên một kết nối để cùng thành công hoặc cùng hoàn tác.
public final class TransactionManager {
    // Work<T> là hàm nhận kết nối và trả kết quả kiểu T, ví dụ ID đơn vừa tạo.
    @FunctionalInterface public interface Work<T> { T run(Connection connection) throws Exception; }
    // Nguồn cấp kết nối dùng chung của ứng dụng.
    private final ConnectionPool pool;
    // Từ chối khởi tạo nếu chưa có nguồn kết nối.
    public TransactionManager(ConnectionPool pool) { this.pool = Objects.requireNonNull(pool); }

    public TransactionManager(DataSource source) { this(new ConnectionPool(source)); }

    // Dịch vụ truyền vào phần việc cần chạy, thường dưới dạng c -> { ... }.
    public <T> T inTransaction(Work<T> work) {
        // Mượn kết nối từ pool. try-with-resources trả lại kết nối khi ra khỏi khối.
        try (Connection connection = pool.getConnection()) {
            // Tắt tự động commit để từng câu SQL chưa được chốt riêng lẻ.
            connection.setAutoCommit(false);
            try {
                // Chạy nghiệp vụ và tạm giữ kết quả.
                T result = work.run(connection);
                // Chỉ ghi nhận toàn bộ thay đổi sau khi nghiệp vụ thành công.
                connection.commit();
                // Trả kết quả khi commit không báo lỗi.
                return result;
            // Bắt cả lỗi nghiệp vụ và lỗi hệ thống để thử hoàn tác.
            } catch (Throwable failure) {
                try {
                    // Hủy những thay đổi chưa commit trên kết nối này.
                    connection.rollback();
                // Xử lý cả trường hợp bản thân lệnh rollback gặp lỗi.
                } catch (SQLException | RuntimeException rollbackFailure) {
                    // Đính kèm lỗi phụ để giữ nguyên nguyên nhân ban đầu.
                    failure.addSuppressed(rollbackFailure);
                    // Never reset autocommit after a failed rollback: doing so can commit pending writes.
                    // Best-effort discard an unusable physical connection; then close the pool proxy.
                    // Yêu cầu hủy kết nối không còn đáng tin cậy.
                    try { connection.abort(Runnable::run); }
                    // Nếu hủy kết nối cũng lỗi, ghi nhận tiếp để phục vụ chẩn đoán.
                    catch (SQLException | RuntimeException abortFailure) { failure.addSuppressed(abortFailure); }
                }
                // Ném lại lỗi runtime nguyên gốc để tầng trên nhận biết đúng loại.
                if (failure instanceof RuntimeException runtime) throw runtime;
                // Giữ nguyên lỗi nghiêm trọng của JVM.
                if (failure instanceof Error error) throw error;
                // Bọc lỗi còn lại. Không tự thử lại khi chưa rõ lần commit trước đã thành công chưa.
                throw new DataAccessException("Transaction failed; do not retry a potentially committed write blindly", failure);
            }
            // close() trả kết nối lại cho Tomcat sau khi commit hoặc rollback.
        // Bắt lỗi JDBC lúc lấy kết nối, cấu hình hoặc đóng kết nối.
        } catch (SQLException e) {
            // Giữ nguyên nguyên nhân gốc trong lỗi truy cập dữ liệu.
            throw new DataAccessException("Database connection or transaction cleanup failed", e);
        }
    }
}
