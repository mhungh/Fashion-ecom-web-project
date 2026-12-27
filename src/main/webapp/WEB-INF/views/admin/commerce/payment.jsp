<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="adminPage" value="payments"/><c:set var="adminTitle" value="Thu COD"/>
<!doctype html><html lang="vi"><head><%@ include file="/WEB-INF/views/fragments/admin-head.jspf" %>
<link rel="stylesheet" href="<c:url value='/assets/css/commerce.css'/>">
<link rel="stylesheet" href="<c:url value='/assets/css/admin.css'/>"></head>
<body class="admin-body"><%@ include file="/WEB-INF/views/fragments/admin-nav.jspf" %>
<main class="container commerce-layout"><%@ include file="/WEB-INF/views/fragments/messages.jspf" %>
<section class="account-card narrow-card"><h1 id="admin-main" tabindex="-1">Thu tiền COD</h1>
<form method="get" action="<c:url value='/api/admin/payments'/>"><label>ID đơn hàng<input type="number" name="orderId" min="1" required value="<c:out value='${orderId}'/>"></label><button>Tra cứu</button></form>
<c:if test="${not empty orderId and empty payment}"><p>Đơn này chưa có thông tin thanh toán.</p></c:if>
<c:if test="${not empty payment}"><p>Đơn #<c:out value="${orderId}"/> · <c:out value="${payment.method()}"/> · <strong><c:choose><c:when test="${payment.status() eq 'PENDING'}">Chưa thu tiền</c:when><c:when test="${payment.status() eq 'PAID'}">Đã thu tiền</c:when><c:when test="${payment.status() eq 'CANCELLED'}">Đã hủy</c:when><c:when test="${payment.status() eq 'REFUNDED'}">Đã hoàn tiền</c:when><c:otherwise>Thất bại</c:otherwise></c:choose></strong></p><p>Số tiền: <fmt:formatNumber value="${payment.amount()}"/> ₫</p><p>Mã: <c:out value="${payment.transactionReference()}"/></p>
<c:if test="${payment.method() eq 'COD' and payment.status() eq 'PENDING'}"><form method="post" action="<c:url value='/api/admin/payments'/>"><input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>"><input type="hidden" name="view" value="1"><input type="hidden" name="action" value="collect"><input type="hidden" name="orderId" value="<c:out value='${orderId}'/>"><p>Chỉ ghi nhận khi đơn đã giao và cửa hàng đã nhận đủ tiền.</p><label class="check-label"><input type="checkbox" required> Tôi đã nhận đủ tiền</label><button type="submit">Ghi nhận đã thu COD</button></form></c:if>
<c:if test="${payment.method() eq 'COD' and payment.status() eq 'PAID'}"><p>Nhân viên #<c:out value="${payment.collectedByStaffId()}"/> đã ghi nhận lúc <c:out value="${payment.collectedAt().atZoneSameInstant(vnZone).format(dateFormat)}"/>.</p></c:if></c:if></section>
</main></body></html>
