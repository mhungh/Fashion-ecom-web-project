<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!doctype html><html lang="vi"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Đặt hàng | Fashion Store</title><link rel="stylesheet" href="<c:url value='/assets/css/catalog.css'/>"><link rel="stylesheet" href="<c:url value='/assets/css/account.css'/>"><link rel="stylesheet" href="<c:url value='/assets/css/commerce.css'/>"></head>
<body><header class="site-header"><a class="brand" href="<c:url value='/store/catalog'/>">FASHION STORE</a><%@ include file="/WEB-INF/views/fragments/account-nav.jspf" %></header>
<main class="container commerce-layout"><%@ include file="/WEB-INF/views/fragments/messages.jspf" %>
<section class="account-card"><h1>Thông tin giao hàng</h1><p><a class="inline-link" href="<c:url value='/customer/cart'/>">Quay lại giỏ hàng</a></p>
<c:choose><c:when test="${empty form.addresses()}"><p>Bạn cần thêm địa chỉ trước khi đặt hàng.</p><a class="button-link" href="<c:url value='/customer/address?new=1'/>">Thêm địa chỉ</a></c:when>
<c:otherwise><form method="post" action="<c:url value='/customer/checkout'/>"><input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>"><input type="hidden" name="view" value="1">
<input type="hidden" name="action" value="preview">
<label>Người nhận<input name="recipientName" required maxlength="150" autocomplete="name" value="<c:out value='${form.name()}'/>"></label>
<label>Số điện thoại<input name="recipientPhone" required type="tel" maxlength="30" autocomplete="tel" value="<c:out value='${form.phone()}'/>"></label>
<label>Địa chỉ giao hàng<select name="addressId" required><c:forEach items="${form.addresses()}" var="address"><option value="<c:out value='${address.id}'/>"><c:out value="${address.street}"/>, <c:out value="${address.ward}"/>, <c:out value="${address.district}"/>, <c:out value="${address.city}"/></option></c:forEach></select></label>
<a class="inline-link" href="<c:url value='/customer/address'/>">Quản lý địa chỉ</a>
<label>Mã giảm giá (không bắt buộc)<input name="couponCode" maxlength="50" autocomplete="off"></label>
<label>Phương thức thanh toán
<select name="method" required>
<option value="COD">COD · Thanh toán khi nhận hàng</option>
<c:if test="${vnPayEnabled}"><option value="VNPAY">VNPay Sandbox · Thanh toán thử nghiệm</option></c:if>
</select></label>
<button type="submit">Kiểm tra đơn và tổng tiền</button></form></c:otherwise></c:choose></section>
</main></body></html>
