<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="adminPage" value="inventory"/><c:set var="adminTitle" value="Tồn kho"/>
<!doctype html><html lang="vi"><head><%@ include file="/WEB-INF/views/fragments/admin-head.jspf" %>
<link rel="stylesheet" href="<c:url value='/assets/css/order-flow.css'/>">
<script defer src="<c:url value='/assets/js/inventory.js'/>"></script>
<link rel="stylesheet" href="<c:url value='/assets/css/admin.css'/>"></head>
<body class="admin-body"><%@ include file="/WEB-INF/views/fragments/admin-nav.jspf" %>
<%-- inventory.js đọc địa chỉ API và mã CSRF từ hai thuộc tính data của vùng này. --%>
<main class="container" id="admin-main"><div id="inventory" data-url="<c:url value='/api/admin/inventory'/>" data-csrf="<c:out value='${csrfToken}'/>" data-low="${lowStock}">
<h1>Tồn kho</h1><p class="lead">Nhập chênh lệch: <b>5</b> là nhập thêm 5, <b>-2</b> là giảm 2. Số đang giữ là hàng khách đã đặt nhưng chưa xuất.</p>
<p id="stock-status" class="message" role="status" hidden></p>
<section class="order-panel"><form class="toolbar" method="get" action="<c:url value='/api/admin/inventory/view'/>">
<label>Tìm SKU hoặc tên hàng<input id="stock-search" name="q" type="search" value="<c:out value='${param.q}'/>" placeholder="Ví dụ: sơ mi, SM-BE"></label>
<label class="check-label"><input id="stock-low" type="checkbox" name="low" value="1" <c:if test="${lowOnly}">checked</c:if>> Chỉ hiện hàng sắp hết (còn từ ${lowStock} trở xuống)</label>
<button type="submit">Tìm</button></form>
<p class="order-subtle">${stock.total} mặt hàng</p>
<div class="scroll-table"><table class="account-table stack-table stock-table"><thead><tr><th>Mặt hàng</th><th class="num">Trong kho</th><th class="num">Đang giữ</th><th class="num">Còn bán được</th><th>Điều chỉnh</th></tr></thead>
<%-- Mỗi SKU một hàng. data-field giúp JavaScript tìm đúng ô để cập nhật. --%>
<tbody id="stock-rows"><c:forEach var="item" items="${stock.rows}"><tr><td data-label="Mặt hàng"><strong><c:out value="${item.sku}"/></strong><small class="order-block"><c:out value="${labels[item.variantId]}"/></small></td><td class="num" data-label="Trong kho" data-field="onHand">${item.onHand}</td><td class="num" data-label="Đang giữ" data-field="reserved">${item.reserved}</td><td class="num" data-label="Còn bán được"><span data-field="available">${item.available}</span></td>
<td data-label="Điều chỉnh"><form class="stock-form" data-variant="${item.variantId}"><input type="number" name="delta" aria-label="Chênh lệch của <c:out value='${item.sku}'/>" placeholder="+/-" min="-2147483648" max="2147483647" required step="1"><input class="stock-reason" name="reason" maxlength="500" placeholder="Lý do" aria-label="Lý do điều chỉnh <c:out value='${item.sku}'/>"><button type="submit">Lưu</button></form></td></tr></c:forEach></tbody></table></div>
<c:if test="${empty stock.rows}"><p class="empty">Không có mặt hàng phù hợp.</p></c:if>
<c:if test="${stock.pages gt 1}"><nav class="pager" aria-label="Phân trang kho">
<c:if test="${stock.page gt 1}"><a class="secondary" href="<c:url value='/api/admin/inventory/view'><c:param name='q' value='${param.q}'/><c:param name='low' value='${param.low}'/><c:param name='page' value='${stock.page-1}'/></c:url>">Trước</a></c:if>
<span>Trang ${stock.page} / ${stock.pages}</span>
<c:if test="${stock.page lt stock.pages}"><a class="secondary" href="<c:url value='/api/admin/inventory/view'><c:param name='q' value='${param.q}'/><c:param name='low' value='${param.low}'/><c:param name='page' value='${stock.page+1}'/></c:url>">Sau</a></c:if>
</nav></c:if></section>
<section class="order-panel"><h2>Điều chỉnh gần đây</h2><div class="scroll-table"><table class="account-table stack-table"><thead><tr><th>Lúc</th><th>SKU</th><th class="num">Chênh lệch</th><th>Người chỉnh</th><th>Lý do</th></tr></thead><tbody id="adjustment-rows">
<c:forEach var="a" items="${adjustments}"><tr><td data-label="Lúc">${a.createdAtDisplay}</td><td data-label="SKU"><c:out value="${a.sku}"/></td><td class="num" data-label="Chênh lệch">${a.delta gt 0 ? '+' : ''}${a.delta}</td><td data-label="Người chỉnh"><c:out value="${empty a.staff ? 'Không rõ' : a.staff}"/></td><td data-label="Lý do"><c:out value="${empty a.reason ? '—' : a.reason}"/></td></tr></c:forEach></tbody></table></div>
<p class="empty" id="adjustment-empty" <c:if test="${not empty adjustments}">hidden</c:if>>Chưa có lần điều chỉnh nào.</p></section>
</div></main></body></html>
