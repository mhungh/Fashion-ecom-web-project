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
<%-- Địa chỉ cũ nhập tay không khớp danh mục thì nhắc khách chọn lại. --%>
<c:if test="${address.id gt 0 and not empty address.ward}"><p class="help">Địa chỉ đang lưu: <c:out value="${address.ward}"/>, <c:if test="${not empty address.district}"><c:out value="${address.district}"/>, </c:if><c:out value="${address.city}"/></p></c:if>
<label>Tỉnh / thành phố<select id="city" name="city" required data-units="<c:url value='/assets/data/vn-units.json'/>">
<option value="">Chọn tỉnh / thành phố</option>
<c:forEach items="${provinces}" var="p"><option value="<c:out value='${p}'/>" <c:if test="${p eq address.city}">selected</c:if>><c:out value="${p}"/></option></c:forEach>
</select></label>
<label>Phường / xã<select id="ward" name="ward" required>
<option value="">Chọn phường / xã</option>
<c:forEach items="${wards}" var="w"><option value="<c:out value='${w}'/>" <c:if test="${w eq address.ward}">selected</c:if>><c:out value="${w}"/></option></c:forEach>
</select></label>
<label class="check-label"><input type="checkbox" name="isDefault" value="true" <c:if test="${address['default']}">checked</c:if>> Đặt làm mặc định</label>
<div class="row-actions"><button type="submit">Lưu địa chỉ</button><a class="secondary" href="<c:url value='/customer/address'/>">Hủy</a></div>
</form></section></main><script defer src="<c:url value='/assets/js/address-form.js'/>"></script></body></html>
