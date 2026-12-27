// Đặt bài kiểm thử cùng gói với dịch vụ cần kiểm tra.
package com.fashionstore.service;

// Sử dụng các lớp nội bộ của cửa hàng, JUnit để kiểm tra kết quả.
import com.fashionstore.enums.ShipmentStatus;
import com.fashionstore.model.Shipment;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

// Kiểm tra các cặp chuyển trạng thái mà không cần dữ liệu vận đơn thật.
class ShipmentServiceTest {
    // Giao lại phải tiếp tục hành trình thay vì xuất thêm một lần.
    @Test void failedShipmentCanRetryWithoutRedispatchTransition() {
        Shipment shipment = shipment(ShipmentStatus.FAILED);
        shipment.changeStatus(ShipmentStatus.IN_TRANSIT);
        assertEquals(ShipmentStatus.IN_TRANSIT, shipment.status());
        assertThrows(IllegalStateException.class, () -> shipment.changeStatus(ShipmentStatus.SHIPPED));
        assertThrows(IllegalStateException.class, () -> shipment(ShipmentStatus.FAILED)
                .changeStatus(ShipmentStatus.DELIVERED));
    }

    // Kiểm tra trạng thái kết thúc và yêu cầu lặp.
    @Test void terminalAndRepeatTransitionsAreRejected() {
        // Duyệt tất cả trạng thái đích, kể cả chính nó.
        for (ShipmentStatus target : ShipmentStatus.values()) {
            assertThrows(IllegalStateException.class, () -> shipment(ShipmentStatus.DELIVERED).changeStatus(target));
            assertThrows(IllegalStateException.class, () -> shipment(ShipmentStatus.CANCELLED).changeStatus(target));
        }
        assertThrows(IllegalStateException.class, () -> shipment(ShipmentStatus.SHIPPED)
                .changeStatus(ShipmentStatus.SHIPPED));
        assertThrows(IllegalStateException.class, () -> shipment(ShipmentStatus.IN_TRANSIT)
                .changeStatus(ShipmentStatus.IN_TRANSIT));
    }

    // Xác nhận hai đường đi hợp lệ tới DELIVERED.
    @Test void activeShipmentCanDeliver() {
        shipment(ShipmentStatus.SHIPPED).changeStatus(ShipmentStatus.DELIVERED);
        shipment(ShipmentStatus.IN_TRANSIT).changeStatus(ShipmentStatus.DELIVERED);
    }

    // Hủy riêng vận đơn có thể làm đơn vẫn giữ chỗ trong kho.
    @Test void pendingShipmentCanBeCancelledByWholeOrderFlow() {
        assertTrue(Shipment.isAllowed(ShipmentStatus.PENDING, ShipmentStatus.CANCELLED));
        Shipment pending = shipment(ShipmentStatus.PENDING);
        pending.changeStatus(ShipmentStatus.CANCELLED);
        assertEquals(ShipmentStatus.CANCELLED, pending.status());
    }

    private static Shipment shipment(ShipmentStatus status) {
        return new Shipment(1, 1, "Carrier", "TRACK-1", status, null, null, OffsetDateTime.now());
    }
}
