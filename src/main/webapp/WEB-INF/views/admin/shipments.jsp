<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="adminPage" value="shipments"/><c:set var="adminTitle" value="Vận chuyển"/>
<!doctype html><html lang="vi"><head><%@ include file="/WEB-INF/views/fragments/admin-head.jspf" %>
<link rel="stylesheet" href="<c:url value='/assets/css/order-flow.css'/>">
<script defer src="<c:url value='/assets/js/order-admin.js'/>"></script>
<script defer src="<c:url value='/assets/js/shipment-admin.js'/>"></script>
<link rel="stylesheet" href="<c:url value='/assets/css/admin.css'/>"></head>
<body class="admin-body"><%@ include file="/WEB-INF/views/fragments/admin-nav.jspf" %>
<main class="container" id="admin-main" data-api="<c:url value='/api/admin/shipments'/>" data-csrf="<c:out value='${csrfToken}'/>">
<h1>Vận chuyển</h1><p id="shipment-message" class="message" role="status" hidden></p>
<c:if test="${not empty detail}"><c:set var="s" value="${detail.shipment()}"/>
<section class="order-panel shipment-detail" aria-label="Vận đơn đang xem">
<div class="section-heading"><h2>Vận đơn #${s.id} · Đơn #${s.orderId}</h2><span class="order-badge" data-shipment-state="${s.status}">${s.status}</span></div>
<p><c:out value="${s.carrier}"/> · Mã <strong><c:out value="${s.trackingNumber}"/></strong></p>
<div class="scroll-table"><table class="account-table stack-table"><thead><tr><th>Hàng cần đóng gói</th><th>SKU</th><th>Màu / cỡ</th><th class="num">Số lượng</th></tr></thead><tbody>
<c:forEach var="i" items="${detail.items()}"><tr><td data-label="Sản phẩm"><c:out value="${i.productName}"/></td><td data-label="SKU"><c:out value="${i.sku}"/></td><td data-label="Màu / cỡ"><c:out value="${i.color}"/> / <c:out value="${i.size}"/></td><td class="num" data-label="Số lượng"><strong>${i.quantity}</strong></td></tr></c:forEach></tbody></table></div>
<form id="shipment-command" class="order-command" data-id="${s.id}" data-status="${s.status}"><label>Ghi chú (không bắt buộc)<input name="reason" maxlength="500"></label><div class="order-actions"></div></form>
</section></c:if>
<section class="order-panel"><div class="toolbar"><label>Trạng thái<select id="shipment-filter"><option value="">Tất cả</option></select></label><label>Tìm<input id="shipment-search" type="search" placeholder="Mã vận đơn, ID đơn, đơn vị giao…"></label></div>
<p class="order-subtle" id="shipment-count" aria-live="polite"></p>
<div class="scroll-table"><table class="account-table stack-table"><thead><tr><th>Vận đơn</th><th>Đơn hàng</th><th>Trạng thái</th><th>Cập nhật</th><th></th></tr></thead><tbody id="shipment-rows">
<c:forEach var="x" items="${shipments}"><tr data-status="${x.status}" <c:if test="${not empty detail and detail.shipment().id eq x.id}">class="is-open"</c:if>><td data-label="Vận đơn"><strong><c:out value="${x.trackingNumber}"/></strong><small class="order-block"><c:out value="${x.carrier}"/></small></td><td data-label="Đơn hàng">#${x.orderId}</td><td data-label="Trạng thái"><span class="order-badge" data-shipment-state="${x.status}">${x.status}</span></td><td data-label="Cập nhật">${x.updatedAt.atZoneSameInstant(vnZone).format(dateFormat)}</td><td><a class="secondary" href="<c:url value='/api/admin/shipments/view'><c:param name='id' value='${x.id}'/></c:url>">Mở</a></td></tr></c:forEach>
</tbody></table></div><p id="shipment-empty" class="empty" hidden>Không có vận đơn phù hợp.</p></section></main></body></html>
