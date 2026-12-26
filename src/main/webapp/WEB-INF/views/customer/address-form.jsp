<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html><html lang="vi"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Địa chỉ | Fashion Store</title><link rel="stylesheet" href="<c:url value='/assets/css/catalog.css'/>"><link rel="stylesheet" href="<c:url value='/assets/css/account.css'/>"></head>
<body><header class="site-header"><a class="brand" href="<c:url value='/store/catalog'/>">FASHION STORE</a><%@ include file="/WEB-INF/views/fragments/account-nav.jspf" %></header>
<main class="container account-layout"><%@ include file="/WEB-INF/views/fragments/account-menu.jspf" %>
<section class="account-card"><h1><c:choose><c:when test="${address.id gt 0}">Sửa địa chỉ</c:when><c:otherwise>Thêm địa chỉ</c:otherwise></c:choose></h1>
<%@ include file="/WEB-INF/views/fragments/messages.jspf" %>
<form method="post" action="<c:url value='/customer/address'/>" accept-charset="UTF-8">
<input type="hidden" name="view" value="1"><input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
<input type="hidden" name="action" value="${address.id gt 0 ? 'update' : 'add'}"><input type="hidden" name="id" value="${address.id}">
<label>Số nhà, đường<input name="street" maxlength="255" required autocomplete="street-address" value="<c:out value='${address.street}'/>"></label>
<label>Phường / xã<input name="ward" maxlength="100" required value="<c:out value='${address.ward}'/>"></label>
<label>Quận / huyện (không bắt buộc)<input name="district" maxlength="100" value="<c:out value='${address.district}'/>"></label>
<label>Tỉnh / thành phố<input name="city" maxlength="100" required autocomplete="address-level1" value="<c:out value='${address.city}'/>"></label>
<label class="check-label"><input type="checkbox" name="isDefault" value="true" <<c:if test="${address['default']}">checked</c:if>> Đặt làm mặc định</label>
<div class="row-actions"><button type="submit">Lưu địa chỉ</button><a class="secondary" href="<c:url value='/customer/address'/>">Hủy</a></div>
</form></section></main></body></html>
