<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!doctype html><html lang="vi"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Xác nhận đơn | Fashion Store</title><link rel="stylesheet" href="<c:url value='/assets/css/catalog.css'/>"><link rel="stylesheet" href="<c:url value='/assets/css/account.css'/>"><link rel="stylesheet" href="<c:url value='/assets/css/commerce.css'/>"></head>
<body><header class="site-header"><a class="brand" href="<c:url value='/store/catalog'/>">FASHION STORE</a><%@ include file="/WEB-INF/views/fragments/account-nav.jspf" %></header>
<main class="container commerce-layout"><%@ include file="/WEB-INF/views/fragments/messages.jspf" %>
<section class="account-card"><h1>Kiểm tra và xác nhận</h1>
<p><strong><c:out value="${review.name()}"/></strong> · <c:out value="${review.phone()}"/><br><c:out value="${review.shippingAddress()}"/></p>
<div class="scroll-table"><table class="account-table"><thead><tr><th>Sản phẩm</th><th>Số lượng</th><th>Đơn giá</th></tr></thead><tbody><c:forEach items="${review.lines()}" var="line"><tr><td><c:out value="${line.productName()}"/> <small class="commerce-muted"><c:out value="${line.sku()}"/> · <c:out value="${line.color()}"/> · <c:out value="${line.size()}"/></small></td><td><c:out value="${line.quantity()}"/></td><td><fmt:formatNumber value="${line.unitPrice()}"/> ₫</td></tr></c:forEach></tbody></table></div>
<dl class="commerce-totals"><dt>Tạm tính</dt><dd><fmt:formatNumber value="${review.subtotal()}"/> ₫</dd><dt>Giảm giá <c:out value="${review.coupon().code()}"/></dt><dd>− <fmt:formatNumber value="${review.coupon().discount()}"/> ₫</dd><dt>Phí giao hàng</dt><dd><fmt:formatNumber value="${review.shippingFee()}"/> ₫</dd><dt><strong>Tổng tiền</strong></dt><dd><strong><fmt:formatNumber value="${review.total()}"/> ₫</strong></dd></dl>
<form id="place-order-form" method="post" action="<c:url value='/customer/checkout'/>"><input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>"><input type="hidden" name="view" value="1">
<input type="hidden" name="action" value="place"><input type="hidden" name="method" value="${paymentMethod}">
<input type="hidden" name="requestKey" value="<c:out value='${requestKey}'/>"><input type="hidden" name="reviewHash" value="<c:out value='${review.hash()}'/>">
<input type="hidden" name="recipientName" value="<c:out value='${review.name()}'/>"><input type="hidden" name="recipientPhone" value="<c:out value='${review.phone()}'/>">
<input type="hidden" name="addressId" value="<c:out value='${review.addressId()}'/>"><input type="hidden" name="couponCode" value="<c:out value='${review.coupon().code()}'/>">
<p class="help">Tồn và giá sẽ được kiểm tra lại khi xác nhận; bạn chưa bị tính tiền tại bước này.</p><button type="submit">Đặt hàng · ${paymentMethod}</button><a class="inline-link" href="<c:url value='/customer/checkout'/>">Sửa thông tin</a></form>
</section><script src="<c:url value='/assets/js/checkout.js'/>" defer></script>
</main></body></html>
