<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html>
<html lang="vi">
<head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
    <title>Quản lý đơn hàng | Mộc</title>
    <link rel="stylesheet" href="<c:url value='/assets/css/catalog.css'/>">
    <link rel="stylesheet" href="<c:url value='/assets/css/account.css'/>">
    <link rel="stylesheet" href="<c:url value='/assets/css/order-flow.css'/>">
    <script src="<c:url value='/assets/js/order-admin.js'/>" defer></script>
</head>
<body>
<header class="site-header"><a class="brand" href="<c:url value='/api/admin/home'/>">MỘC / STAFF</a>
    <%@ include file="/WEB-INF/views/fragments/account-nav.jspf" %>
</header>
<main class="container order-admin-shell" id="order-admin"
      data-csrf="<c:out value='${csrfToken}'/>"
      data-orders="<c:url value='/api/admin/orders'/>"
      data-shipments="<c:url value='/api/admin/shipments'/>"
      data-payment="<c:url value='/api/admin/payments'/>"
      data-login="<c:url value='/auth/login'/>">
    <nav class="order-tabs" aria-label="Khu vực nhân viên">
        <a href="<c:url value='/api/admin/home'/>">Trang quản trị</a>
        <c:if test="${staffRole eq 'ADMIN' or staffRole eq 'SALES_STAFF'}">
            <a href="<c:url value='/api/admin/orders/view'/>" class="selected">Đơn hàng</a>
        </c:if>
        <c:if test="${staffRole eq 'ADMIN' or staffRole eq 'SALES_STAFF'}"><a href="<c:url value='/api/admin/payments'/>">Thanh toán COD</a></c:if>
    </nav>
    <div class="order-heading"><div><h1>Quản lý đơn hàng</h1><p class="order-subtle"><c:out value="${staffRole}"/></p></div>
        <button id="refresh-orders" type="button" class="secondary">Làm mới</button></div>
    <p id="operation-message" class="message" role="status" aria-live="polite" hidden></p>
    <noscript><p class="message error">Cần bật JavaScript để kết nối API quản lý đơn.</p></noscript>
    <section class="order-panel">
        <div class="order-filters">
            <label>Trạng thái<select id="status-filter"><option value="">Tất cả trạng thái</option></select></label>
            <label>Tìm trong danh sách<input id="text-filter" type="search" placeholder="Mã đơn, người nhận…"></label>
            <form id="id-lookup" class="order-lookup"><label>ID đơn hàng<input name="id" type="number" min="1" step="1" required placeholder="Nhập ID"></label><button class="secondary" type="submit">Tra cứu</button></form>
        </div>
        <p class="order-subtle" id="list-summary" aria-live="polite">Đang tải dữ liệu…</p>
        <div class="scroll-table"><table class="account-table order-table"><thead id="list-head"></thead><tbody id="list-body"></tbody></table></div>
    </section>
    <section id="record-detail" tabindex="-1" class="order-stack" aria-live="polite" aria-label="Chi tiết" hidden></section>
</main>
</body></html>
