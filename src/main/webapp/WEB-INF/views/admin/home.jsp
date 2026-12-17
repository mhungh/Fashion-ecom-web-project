<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html><html lang="vi"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Khu vực Staff | Fashion Store</title><link rel="stylesheet" href="<c:url value='/assets/css/catalog.css'/>"><link rel="stylesheet" href="<c:url value='/assets/css/account.css'/>"></head>
<body><header class="site-header"><a class="brand" href="<c:url value='/store/catalog'/>">FASHION STORE / STAFF</a><%@ include file="/WEB-INF/views/fragments/account-nav.jspf" %></header>
<main class="container account-layout"><%@ include file="/WEB-INF/views/fragments/account-menu.jspf" %>
<section class="account-card"><h1>Quản lý cửa hàng</h1><p>Vai trò: <strong><c:out value="${staffRole}"/></strong></p>
<div class="staff-grid">
<c:if test="${staffRole eq 'ADMIN'}">
  <a class="staff-tile" href="<c:url value='/api/admin/accounts/view'/>">Tài khoản<small>Customer và Staff, phân quyền và trạng thái</small></a>
  <a class="staff-tile" href="<c:url value='/api/admin/coupons'/>">Mã giảm giá<small>Tạo, sửa và vô hiệu Coupon</small></a>
  <a class="staff-tile" href="<c:url value='/api/admin/catalog/view'/>">Catalog<small>Danh mục, sản phẩm, SKU và ảnh</small></a>
</c:if>
<c:if test="${staffRole eq 'ADMIN' or staffRole eq 'INVENTORY_STAFF'}">
  <a class="staff-tile" href="<c:url value='/api/admin/inventory/view'/>">Tồn kho<small>Xem và điều chỉnh tồn theo SKU</small></a>
</c:if>
<c:if test="${staffRole eq 'ADMIN' or staffRole eq 'SALES_STAFF'}">
  <a class="staff-tile" href="<c:url value='/api/admin/payments'/>">Thanh toán COD<small>Tra cứu và xác nhận tiền đã thu</small></a>
  <a class="staff-tile" href="<c:url value='/api/admin/orders'/>">Đơn hàng<small>API danh sách hiện tại; giao diện hoàn thiện ở Task 6</small></a>
</c:if>
<a class="staff-tile" href="<c:url value='/api/admin/shipments'/>">Vận chuyển<small>API vận đơn hiện tại</small></a>
</div></section></main></body></html>
