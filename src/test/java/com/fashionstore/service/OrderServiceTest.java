package com.fashionstore.service;

import com.fashionstore.enums.OrderStatus;
import com.fashionstore.enums.ShipmentStatus;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class OrderServiceTest {
    @Test void onlyForwardStaffPreparationTransitionsAreAllowed() {
        assertTrue(OrderService.isStaffTransitionAllowed(OrderStatus.PENDING, OrderStatus.CONFIRMED));
        assertTrue(OrderService.isStaffTransitionAllowed(OrderStatus.CONFIRMED, OrderStatus.PROCESSING));
        assertFalse(OrderService.isStaffTransitionAllowed(OrderStatus.PROCESSING, OrderStatus.SHIPPED));
        assertFalse(OrderService.isStaffTransitionAllowed(OrderStatus.CONFIRMED, OrderStatus.CONFIRMED));
        assertFalse(OrderService.isStaffTransitionAllowed(OrderStatus.DELIVERED, OrderStatus.CANCELLED));
    }

    @Test void cancellationStopsAtDispatch() {
        assertTrue(OrderService.canCancel(OrderStatus.PENDING));
        assertTrue(OrderService.canCancel(OrderStatus.CONFIRMED));
        assertTrue(OrderService.canCancel(OrderStatus.PROCESSING));
        assertFalse(OrderService.canCancel(OrderStatus.SHIPPED));
        assertFalse(OrderService.canCancel(OrderStatus.DELIVERED));
        assertFalse(OrderService.canCancel(OrderStatus.CANCELLED));
    }

    @Test void wholeOrderCancellationAcceptsPendingShipmentButRejectsDispatchedShipment() {
        assertTrue(OrderService.canCancelWithShipment(OrderStatus.PROCESSING, null));
        assertTrue(OrderService.canCancelWithShipment(OrderStatus.PROCESSING, ShipmentStatus.PENDING));
        assertTrue(OrderService.canCancelWithShipment(OrderStatus.PROCESSING, ShipmentStatus.CANCELLED),
                "allows recovery of a previously stranded pre-fix record");
        assertFalse(OrderService.canCancelWithShipment(OrderStatus.PROCESSING, ShipmentStatus.SHIPPED));
        assertFalse(OrderService.canCancelWithShipment(OrderStatus.PROCESSING, ShipmentStatus.FAILED));
        assertFalse(OrderService.canCancelWithShipment(OrderStatus.SHIPPED, ShipmentStatus.PENDING));
    }

    @Test void createOrderRejectsAutoCommitBeforeCallingExternalValidator() {
        Connection autoCommitConnection = (Connection) Proxy.newProxyInstance(
                getClass().getClassLoader(), new Class<?>[]{Connection.class},
                (proxy, method, args) -> method.getName().equals("getAutoCommit")
                        ? true : defaultValue(method.getReturnType()));
        AtomicBoolean validatorCalled = new AtomicBoolean();
        OrderService service = new OrderService(null, null, null, null, null, null);
        OrderService.CreateRequest request = new OrderService.CreateRequest(
                1, null, List.of(new OrderService.RequestedLine(1, 1)));

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> service.createOrder(autoCommitConnection, request, (connection, draft) -> {
                    validatorCalled.set(true);
                    return null;
                }));
        assertTrue(error.getMessage().contains("caller-managed transaction"));
        assertFalse(validatorCalled.get());
    }

    private static Object defaultValue(Class<?> type) {
        if (!type.isPrimitive()) return null;
        if (type == boolean.class) return false;
        if (type == long.class) return 0L;
        if (type == int.class || type == short.class || type == byte.class) return 0;
        if (type == float.class) return 0F;
        if (type == double.class) return 0D;
        if (type == char.class) return '\0';
        return null;
    }
}
