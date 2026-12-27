<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="adminPage" value="orders"/><c:set var="adminTitle" value="Đơn hàng"/>
<!doctype html><html lang="vi"><head><%@ include file="/WEB-INF/views/fragments/admin-head.jspf" %>
<link rel="stylesheet" href="<c:url value='/assets/css/order-flow.css'/>">
<script defer src="<c:url value='/assets/js/order-admin.js'/>"></script>
<link rel="stylesheet" href="<c:url value='/assets/css/admin.css'/>"></head>
<body class="admin-body"><%@ include file="/WEB-INF/views/fragments/admin-nav.jspf" %>
<main class="container" id="admin-main"><div class="order-admin-shell" id="order-admin"
      data-csrf="<c:out value='${csrfToken}'/>"
      data-orders="<c:url value='/api/admin/orders'/>"
      data-shipments="<c:url value='/api/admin/shipments'/>"
      data-payment="<c:url value='/api/admin/payments'/>"
      data-login="<c:url value='/auth/login'/>">
    <div class="order-heading"><div><h1>Đơn hàng</h1></div>
        <button id="refresh-orders" type="button" class="secondary">Làm mới</button></div>
    <p id="operation-message" class="message" role="status" aria-live="polite" hidden></p>
    <noscript><p class="message error">Cần bật JavaScript để kết nối API quản lý đơn.</p></noscript>
    <section class="order-panel" id="order-list">
        <div class="order-filters">
            <label>Trạng thái<select id="status-filter"><option value="">Tất cả trạng thái</option></select></label>
            <label>Tìm đơn<input id="text-filter" type="search" maxlength="100" placeholder="Mã đơn, tên, số điện thoại…"></label>
            <form id="id-lookup" class="order-lookup"><label>ID đơn hàng<input name="id" type="number" min="1" step="1" required placeholder="Nhập ID"></label><button class="secondary" type="submit">Tra cứu</button></form>
        </div>
        <p class="order-subtle" id="list-summary" aria-live="polite">Đang tải dữ liệu…</p>
        <div class="scroll-table"><table class="account-table order-table stack-table"><thead id="list-head"></thead><tbody id="list-body"></tbody></table></div>
        <div class="pager" id="list-pager" hidden><button id="list-prev" type="button" class="secondary">Trước</button><span id="list-page"></span><button id="list-next" type="button" class="secondary">Sau</button></div>
    </section>
    <section id="record-detail" tabindex="-1" class="order-stack" aria-live="polite" aria-label="Chi tiết" hidden></section>
</div></main>
</body></html>
