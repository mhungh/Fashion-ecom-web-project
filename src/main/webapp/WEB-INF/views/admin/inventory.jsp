<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html><html lang="vi"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1"><title>Tồn kho</title>
<link rel="stylesheet" href="<c:url value='/assets/css/catalog.css'/>"><link rel="stylesheet" href="<c:url value='/assets/css/catalog-admin.css'/>"><script defer src="<c:url value='/assets/js/inventory.js'/>"></script></head>
<body><header class="site-header"><a class="brand" href="<c:url value='/api/admin/home'/>">FASHION STORE / STAFF</a><c:if test="${staffRole eq 'ADMIN'}"><a href="<c:url value='/api/admin/catalog/view'/>">Quản trị catalog</a></c:if></header>
<main class="container admin" id="inventory" data-url="<c:url value='/api/admin/inventory'/>" data-csrf="<c:out value='${csrfToken}'/>">
<h1>Tồn kho trung tâm</h1><p>Vai trò: <c:out value="${requestScope.staffRole}"/></p><p id="stock-status" role="status"></p>
<c:choose><c:when test="${empty stock}"><div class="empty">Chưa có SKU trong kho.</div></c:when><c:otherwise>
<div class="table-wrap"><table class="inventory-table"><thead><tr><th>SKU</th><th>Trong kho</th><th>Đã giữ</th><th>Khả dụng</th><th>Điều chỉnh (+/-)</th></tr></thead>
<tbody><c:forEach var="item" items="${stock}"><tr><th><c:out value="${item.sku}"/></th><td data-field="onHand">${item.onHand}</td><td data-field="reserved">${item.reserved}</td><td data-field="available">${item.available}</td>
<td><form class="stock-form" data-variant="${item.variantId}"><label>Chênh lệch<input type="number" name="delta" min="-2147483648" max="2147483647" required step="1"></label><button type="submit">Lưu</button></form></td></tr></c:forEach></tbody></table></div>
</c:otherwise></c:choose></main></body></html>
