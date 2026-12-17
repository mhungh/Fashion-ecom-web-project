<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!doctype html><html lang="vi"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Thanh toán COD | Fashion Store</title><link rel="stylesheet" href="<c:url value='/assets/css/catalog.css'/>"><link rel="stylesheet" href="<c:url value='/assets/css/account.css'/>"><link rel="stylesheet" href="<c:url value='/assets/css/commerce.css'/>"></head>
<body><header class="site-header"><a class="brand" href="<c:url value='/store/catalog'/>">FASHION STORE</a><%@ include file="/WEB-INF/views/fragments/account-nav.jspf" %></header>
<main class="container commerce-layout"><%@ include file="/WEB-INF/views/fragments/messages.jspf" %>
<section class="account-card"><h1>Thanh toán COD</h1><p><a class="inline-link" href="<c:url value='/api/admin/home'/>">Khu vực Staff</a></p>
<form method="get" action="<c:url value='/api/admin/payments'/>"><label>Mã ID đơn hàng<input type="number" name="orderId" min="1" required value="<c:out value='${orderId}'/>"></label><button>Tra cứu</button></form>
<c:if test="${not empty orderId and empty payment}"><p>Đơn này chưa có payment.</p></c:if>
<c:if test="${not empty payment}"><p>Đơn #<c:out value="${orderId}"/> · <c:out value="${payment.method()}"/> · <strong><c:out value="${payment.status()}"/></strong></p><p>Số tiền: <fmt:formatNumber value="${payment.amount()}"/> ₫</p><p>Mã: <c:out value="${payment.transactionReference()}"/></p>
<c:if test="${payment.status() eq 'PENDING'}"><form method="post" action="<c:url value='/api/admin/payments'/>"><input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>"><input type="hidden" name="view" value="1"><input type="hidden" name="action" value="collect"><input type="hidden" name="orderId" value="<c:out value='${orderId}'/>"><p>Chỉ xác nhận sau khi đã kiểm chứng thực nhận tiền COD; server yêu cầu đơn DELIVERED.</p><label class="check-label"><input type="checkbox" required> Tôi đã kiểm chứng nhận tiền</label><button type="submit">Ghi nhận đã thu COD</button></form></c:if>
<c:if test="${payment.status() eq 'PAID'}"><p>Đã ghi nhận bởi Staff #<c:out value="${payment.collectedByStaffId()}"/> lúc <c:out value="${payment.collectedAt()}"/>.</p></c:if></c:if></section>
</main></body></html>
