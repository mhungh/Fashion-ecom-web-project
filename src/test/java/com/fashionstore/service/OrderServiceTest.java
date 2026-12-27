// Đặt bài kiểm thử cùng gói với dịch vụ cần kiểm tra.
package com.fashionstore.service;

// Sử dụng các lớp nội bộ của cửa hàng, JDBC để làm việc với PostgreSQL, JUnit để kiểm tra kết quả.
import com.fashionstore.enums.OrderStatus;
import com.fashionstore.model.Order;
import java.math.BigDecimal;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

// Kiểm tra quy tắc đơn hàng độc lập với PostgreSQL.
class OrderServiceTest {
    @Test void orderOwnsForwardStateTransitions() {
        Order order = order(OrderStatus.PENDING);
        order.confirm();
        assertEquals(OrderStatus.CONFIRMED, order.status());
        order.startProcessing();
        assertEquals(OrderStatus.PROCESSING, order.status());
        assertThrows(IllegalStateException.class, order::confirm);
        assertThrows(IllegalStateException.class, order::markDelivered);
    }

    @Test void cancellationNeedsAReasonAndCannotRepeatAfterDispatch() {
        Order order = order(OrderStatus.PROCESSING);
        assertThrows(IllegalArgumentException.class, () -> order.cancel(" "));
        order.cancel("Customer request");
        assertEquals(OrderStatus.CANCELLED, order.status());
        assertThrows(IllegalStateException.class, () -> order.cancel("Again"));

        Order shipped = order(OrderStatus.SHIPPED);
        assertThrows(IllegalStateException.class, () -> shipped.cancel("Too late"));
    }

    // Kiểm tra thứ tự bảo vệ giao dịch trước khi chạy hàm xác minh của checkout.
    @Test void createOrderRejectsAutoCommitBeforeCallingExternalValidator() {
        // Dùng Proxy mô phỏng Connection để không cần kết nối DB thật.
        Connection autoCommitConnection = (Connection) Proxy.newProxyInstance(
                // Nạp giao diện JDBC bằng bộ nạp lớp của bài kiểm thử.
                getClass().getClassLoader(), new Class<?>[]{Connection.class},
                // Nhận diện lệnh đọc chế độ tự động commit.
                (proxy, method, args) -> method.getName().equals("getAutoCommit")
                        // Mô phỏng bật auto-commit, các lời gọi khác dùng giá trị mặc định.
                        ? true : defaultValue(method.getReturnType()));
        // Cờ ghi nhận hàm xác minh đã bị gọi hay chưa.
        AtomicBoolean validatorCalled = new AtomicBoolean();
        // Không cần DAO vì kiểm tra phải thất bại trước khi đụng tới dữ liệu.
        OrderService service = new OrderService(null, null, null, null, null, null);
        // Tạo yêu cầu tối thiểu cho tình huống này.
        OrderService.CreateRequest request = new OrderService.CreateRequest(
                // Khách 1 đặt một đơn vị biến thể 1.
                1, null, List.of(new OrderService.RequestedLine(1, 1)));

        // Mong đợi lỗi do kết nối không tham gia giao dịch của checkout.
        IllegalStateException error = assertThrows(IllegalStateException.class,
                // Truyền hàm giả để phát hiện nếu kiểm tra giao dịch bị bỏ qua.
                () -> service.createOrder(autoCommitConnection, request, (connection, draft) -> {
                    // Nếu chạy tới đây thì thứ tự kiểm tra đã sai.
                    validatorCalled.set(true);
                    // Hàm giả không tạo dữ liệu đơn thật.
                    return null;
                }));
        // Kiểm tra đúng nguyên nhân từ chối.
        assertTrue(error.getMessage().contains("caller-managed transaction"));
        // Xác nhận hàm xác minh chưa hề chạy.
        assertFalse(validatorCalled.get());
    }

    // Cung cấp giá trị giả cho kiểu trả về của các hàm JDBC khác.
    private static Object defaultValue(Class<?> type) {
        // Với kiểu tham chiếu, dùng null.
        if (!type.isPrimitive()) return null;
        // Giá trị mặc định của boolean là false.
        if (type == boolean.class) return false;
        // Tạo giá trị số 0 cho nhóm kiểu số đang xét.
        if (type == long.class) return 0L;
        // Tạo giá trị số 0 cho nhóm kiểu số đang xét.
        if (type == int.class || type == short.class || type == byte.class) return 0;
        // Tạo giá trị số 0 cho nhóm kiểu số đang xét.
        if (type == float.class) return 0F;
        // Tạo giá trị số 0 cho nhóm kiểu số đang xét.
        if (type == double.class) return 0D;
        // Trả ký tự có mã 0.
        if (type == char.class) return '\0';
        // Phương thức không cần giá trị trả về thì dùng null.
        return null;
    }

    private static Order order(OrderStatus status) {
        BigDecimal zero = BigDecimal.ZERO.setScale(2);
        return new Order(1, "ORD-1", 1, null, status, zero, zero, zero, zero,
                "Recipient", "0123456789", "Address", OffsetDateTime.now(), OffsetDateTime.now());
    }
}
