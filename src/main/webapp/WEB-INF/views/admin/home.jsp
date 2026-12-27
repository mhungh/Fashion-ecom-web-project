<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="adminPage" value="home"/><c:set var="adminTitle" value="Tổng quan"/>
<!doctype html><html lang="vi"><head><%@ include file="/WEB-INF/views/fragments/admin-head.jspf" %>
<link rel="stylesheet" href="<c:url value='/assets/css/admin.css'/>"></head>
<body class="admin-body"><%@ include file="/WEB-INF/views/fragments/admin-nav.jspf" %>
<main class="container" id="admin-main"><h1>Việc cần làm</h1>
<div class="task-grid">
<c:if test="${staffRole ne 'INVENTORY_STAFF'}"><a class="task-card ${summary.pendingOrders() gt 0 ? 'has-work' : ''}" href="<c:url value='/api/admin/orders/view?status=PENDING'/>"><strong>${summary.pendingOrders()}</strong><span>Đơn chờ xác nhận</span><small>Kiểm tra rồi xác nhận</small></a></c:if>
<c:if test="${staffRole ne 'INVENTORY_STAFF'}"><a class="task-card ${summary.confirmedOrders() gt 0 ? 'has-work' : ''}" href="<c:url value='/api/admin/orders/view?status=CONFIRMED'/>"><strong>${summary.confirmedOrders()}</strong><span>Đơn chờ chuẩn bị</span><small>Bắt đầu soạn hàng</small></a></c:if>
<c:if test="${staffRole ne 'INVENTORY_STAFF'}"><a class="task-card ${summary.ordersToShip() gt 0 ? 'has-work' : ''}" href="<c:url value='/api/admin/orders/view?status=PROCESSING'/>"><strong>${summary.ordersToShip()}</strong><span>Đơn chưa có vận đơn</span><small>Tạo vận đơn</small></a></c:if>
<a class="task-card ${summary.pendingShipments() gt 0 ? 'has-work' : ''}" href="<c:url value='/api/admin/shipments/view?status=PENDING'/>"><strong>${summary.pendingShipments()}</strong><span>Vận đơn chờ xuất kho</span><small>Đóng gói và xuất hàng</small></a>
<a class="task-card ${summary.failedShipments() gt 0 ? 'has-work' : ''}" href="<c:url value='/api/admin/shipments/view?status=FAILED'/>"><strong>${summary.failedShipments()}</strong><span>Giao thất bại</span><small>Liên hệ và giao lại</small></a>
<c:if test="${staffRole ne 'INVENTORY_STAFF'}"><a class="task-card ${summary.codToCollect() gt 0 ? 'has-work' : ''}" href="<c:url value='/api/admin/orders/view?status=DELIVERED'/>"><strong>${summary.codToCollect()}</strong><span>Đơn COD chưa ghi nhận tiền</span><small>Đối chiếu rồi ghi nhận</small></a></c:if>
<c:if test="${staffRole ne 'SALES_STAFF'}"><a class="task-card ${summary.lowStock() gt 0 ? 'has-work' : ''}" href="<c:url value='/api/admin/inventory/view?low=1'/>"><strong>${summary.lowStock()}</strong><span>SKU sắp hết hoặc đã hết</span><small>Còn bán được từ 5 trở xuống</small></a></c:if>
</div></main></body></html>
