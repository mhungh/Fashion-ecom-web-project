<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!doctype html><html lang="vi"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Kết quả đặt hàng | Fashion Store</title><link rel="stylesheet" href="<c:url value='/assets/css/catalog.css'/>"><link rel="stylesheet" href="<c:url value='/assets/css/account.css'/>"><link rel="stylesheet" href="<c:url value='/assets/css/commerce.css'/>"></head>
<body><header class="site-header"><a class="brand" href="<c:url value='/store/catalog'/>">FASHION STORE</a><%@ include file="/WEB-INF/views/fragments/account-nav.jspf" %></header>
<main class="container commerce-layout"><%@ include file="/WEB-INF/views/fragments/messages.jspf" %>
<section class="account-card"><h1>Đơn hàng <c:out value="${receipt.order.orderNumber}"/></h1>
<p>Trạng thái đơn: <strong><c:out value="${receipt.order.status.label}"/></strong></p>
<p>Người nhận: <c:out value="${receipt.order.recipientName}"/> · <c:out value="${receipt.order.recipientPhone}"/><br><c:out value="${receipt.order.shippingAddress}"/></p>
<div class="scroll-table"><table class="account-table"><thead><tr><th>Sản phẩm</th><th>Số lượng</th><th>Đơn giá</th></tr></thead><tbody><c:forEach items="${receipt.items}" var="line"><tr><td><c:out value="${line.productName}"/><small class="commerce-muted"><c:out value="${line.sku}"/></small></td><td><c:out value="${line.quantity}"/></td><td><fmt:formatNumber value="${line.unitPrice}"/> ₫</td></tr></c:forEach></tbody></table></div>
<dl class="commerce-totals"><dt>Tạm tính</dt><dd><fmt:formatNumber value="${receipt.order.subtotal}"/> ₫</dd><dt>Giảm giá</dt><dd><fmt:formatNumber value="${receipt.order.discount}"/> ₫</dd><dt>Phí vận chuyển</dt><dd><fmt:formatNumber value="${receipt.order.shippingFee}"/> ₫</dd><dt><strong>Tổng đơn</strong></dt><dd><strong><fmt:formatNumber value="${receipt.order.total}"/> ₫</strong></dd></dl>
<c:if test="${not empty receipt.payment}"><p>Phương thức: <c:out value="${receipt.payment.method.label}"/> · Thanh toán: <strong><c:out value="${receipt.payment.status.label}"/></strong></p>
<p>Mã thanh toán: <c:out value="${receipt.payment.transactionReference}"/></p><c:if test="${receipt.payment.status eq 'PENDING'}"><c:choose><c:when test="${receipt.payment.method eq 'COD'}"><p>Bạn thanh toán khi nhận hàng.</p></c:when>
<c:otherwise><p>Đang chờ xác nhận từ cổng thử nghiệm VNPAY. Tải lại trang để kiểm tra trước khi đặt lại.</p></c:otherwise></c:choose></c:if></c:if>
<%-- Hàng chưa xuất kho thì khách tự hủy được. --%>
<c:if test="${receipt.order.cancellable}"><form method="post" action="<c:url value='/customer/orders'/>">
<input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>"><input type="hidden" name="id" value="${receipt.order.id}">
<label>Lý do hủy (không bắt buộc)<input type="text" name="reason" maxlength="300"></label>
<button type="submit" class="danger">Hủy đơn hàng</button></form></c:if>
<%-- Đơn đã hủy mà tiền VNPay đã thu thì báo khách chờ hoàn. --%>
<c:if test="${receipt.order.status eq 'CANCELLED' and receipt.payment.status eq 'PAID'}"><p class="message">Đơn đã hủy. Cửa hàng sẽ hoàn lại tiền bạn đã thanh toán.</p></c:if>
<a class="button-link" href="<c:url value='/customer/orders'/>">Đơn của tôi</a>
<a class="button-link" href="<c:url value='/store/catalog'/>">Tiếp tục mua sắm</a></section>
</main></body></html>
