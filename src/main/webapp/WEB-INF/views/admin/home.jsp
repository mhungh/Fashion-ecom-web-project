<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="adminPage" value="home"/><c:set var="adminTitle" value="Tổng quan"/>
<!doctype html><html lang="vi"><head><%@ include file="/WEB-INF/views/fragments/admin-head.jspf" %>
<link rel="stylesheet" href="<c:url value='/assets/css/admin.css'/>"></head>
<body class="admin-body"><%@ include file="/WEB-INF/views/fragments/admin-nav.jspf" %>
<main class="container" id="admin-main"><h1>Việc cần làm</h1>
<div class="task-grid">
<c:if test="${staffRole ne 'INVENTORY_STAFF'}"><a class="task-card ${summary.pendingOrders gt 0 ? 'has-work' : ''}" href="<c:url value='/api/admin/orders/view?status=PENDING'/>"><strong>${summary.pendingOrders}</strong><span>Đơn chờ xác nhận</span><small>Kiểm tra rồi xác nhận</small></a></c:if>
<c:if test="${staffRole ne 'INVENTORY_STAFF'}"><a class="task-card ${summary.confirmedOrders gt 0 ? 'has-work' : ''}" href="<c:url value='/api/admin/orders/view?status=CONFIRMED'/>"><strong>${summary.confirmedOrders}</strong><span>Đơn chờ chuẩn bị</span><small>Bắt đầu soạn hàng</small></a></c:if>
<c:if test="${staffRole ne 'INVENTORY_STAFF'}"><a class="task-card ${summary.ordersToShip gt 0 ? 'has-work' : ''}" href="<c:url value='/api/admin/orders/view?todo=NO_SHIPMENT'/>"><strong>${summary.ordersToShip}</strong><span>Đơn chưa có vận đơn</span><small>Tạo vận đơn</small></a></c:if>
<a class="task-card ${summary.pendingShipments gt 0 ? 'has-work' : ''}" href="<c:url value='/api/admin/shipments/view?status=PENDING'/>"><strong>${summary.pendingShipments}</strong><span>Vận đơn chờ xuất kho</span><small>Đóng gói và xuất hàng</small></a>
<a class="task-card ${summary.failedShipments gt 0 ? 'has-work' : ''}" href="<c:url value='/api/admin/shipments/view?status=FAILED'/>"><strong>${summary.failedShipments}</strong><span>Giao thất bại</span><small>Liên hệ và giao lại</small></a>
<c:if test="${staffRole ne 'INVENTORY_STAFF'}"><a class="task-card ${summary.codToCollect gt 0 ? 'has-work' : ''}" href="<c:url value='/api/admin/payments'/>"><strong>${summary.codToCollect}</strong><span>Đơn COD chưa ghi nhận tiền</span><small>Đối chiếu rồi ghi nhận</small></a></c:if>
<c:if test="${staffRole ne 'INVENTORY_STAFF' and summary.refundDue gt 0}"><a class="task-card has-work" href="<c:url value='/api/admin/payments'/>"><strong>${summary.refundDue}</strong><span>Đơn hủy cần hoàn tiền</span><small>Đã thu qua VNPay</small></a></c:if>
<c:if test="${staffRole ne 'SALES_STAFF'}"><a class="task-card ${summary.lowStock gt 0 ? 'has-work' : ''}" href="<c:url value='/api/admin/inventory/view?low=1'/>"><strong>${summary.lowStock}</strong><span>SKU sắp hết hoặc đã hết</span><small>Còn bán được từ 5 trở xuống</small></a></c:if>
</div>
<fmt:setLocale value="vi_VN"/>
<c:if test="${not empty revenue}">
<section class="report-block"><h2>Doanh thu đã thu</h2>
<div class="kpi-row">
<div class="chart-card"><span>Hôm nay</span><strong><fmt:formatNumber value="${revenue.today}" maxFractionDigits="0"/> đ</strong></div>
<div class="chart-card"><span>7 ngày</span><strong><fmt:formatNumber value="${revenue.week}" maxFractionDigits="0"/> đ</strong></div>
<div class="chart-card"><span>30 ngày</span><strong><fmt:formatNumber value="${revenue.month}" maxFractionDigits="0"/> đ</strong></div>
</div>
<div class="chart-card"><h3>Theo ngày, 30 ngày gần nhất</h3>
<p class="chart-peak">Cao nhất: <fmt:formatNumber value="${peak}" maxFractionDigits="0"/> đ một ngày</p>
<div class="column-chart">
<c:forEach var="d" items="${days}" varStatus="st"><fmt:formatNumber var="money" value="${d.amount}" maxFractionDigits="0"/>
<div class="column" tabindex="0" data-tip="${d.day}: ${money} đ" aria-label="${d.day}: ${money} đ"><i style="height:${d.percent}%"></i><c:if test="${st.index % 7 eq 1}"><small>${d.day}</small></c:if></div></c:forEach>
</div>
<details><summary>Xem dạng bảng</summary><table class="account-table"><thead><tr><th>Ngày</th><th class="num">Đã thu</th></tr></thead><tbody>
<c:forEach var="d" items="${days}"><c:if test="${d.amount gt 0}"><tr><td>${d.day}</td><td class="num"><fmt:formatNumber value="${d.amount}" maxFractionDigits="0"/> đ</td></tr></c:if></c:forEach>
</tbody></table></details></div></section></c:if>

<div class="chart-grid report-block">
<c:if test="${not empty statusCounts}">
<section class="chart-card"><h3>Đơn theo trạng thái</h3>
<c:forEach var="row" items="${statusCounts}"><div class="bar-row">
<span><c:choose><c:when test="${row.status eq 'PENDING'}">Chờ xác nhận</c:when><c:when test="${row.status eq 'CONFIRMED'}">Đã xác nhận</c:when><c:when test="${row.status eq 'PROCESSING'}">Đang chuẩn bị</c:when><c:when test="${row.status eq 'SHIPPED'}">Đã gửi hàng</c:when><c:when test="${row.status eq 'DELIVERED'}">Đã giao</c:when><c:otherwise>Đã hủy</c:otherwise></c:choose></span>
<div class="bar-track"><i style="width:${row.percent}%"></i></div><b>${row.count} <small>(${row.percent}%)</small></b></div></c:forEach>
</section></c:if>
<c:if test="${not empty revenue}">
<section class="chart-card"><h3>Bán chạy trong 30 ngày (số lượng)</h3>
<c:if test="${empty topProducts}"><p>Chưa có đơn nào trong 30 ngày.</p></c:if>
<c:forEach var="item" items="${topProducts}"><div class="bar-row" title="Tiền hàng: <fmt:formatNumber value='${item.amount}' maxFractionDigits='0'/> đ">
<span><c:out value="${item.name}"/></span>
<div class="bar-track"><i style="width:${item.quantity * 100 / topProducts[0].quantity}%"></i></div><b>${item.quantity}</b></div></c:forEach>
</section></c:if>
</div>
</main></body></html>
