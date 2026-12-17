<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html><html lang="vi"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Quản lý tài khoản | Fashion Store</title><link rel="stylesheet" href="<c:url value='/assets/css/catalog.css'/>"><link rel="stylesheet" href="<c:url value='/assets/css/account.css'/>">
<script defer src="<c:url value='/assets/js/accounts-admin.js'/>"></script></head>
<body><header class="site-header"><a class="brand" href="<c:url value='/api/admin/home'/>">FASHION STORE / ADMIN</a><%@ include file="/WEB-INF/views/fragments/account-nav.jspf" %></header>
<main class="container account-admin" id="accounts-admin" data-base="<c:url value='/api/admin/'/>" data-admin-id="${adminId}" data-csrf="<c:out value='${csrfToken}'/>">
<div class="section-heading"><h1>Quản lý tài khoản</h1><a class="secondary" href="<c:url value='/api/admin/home'/>">Quay lại khu vực Staff</a></div>
<p id="account-status" role="status" aria-live="polite"></p>
<section class="panel"><h2>Tạo Staff</h2>
<form id="staff-create" method="post" action="<c:url value='/api/admin/staff'/>" autocomplete="off"><div class="form-row">
<label>Email<input type="email" name="email" maxlength="255" autocomplete="off" required></label>
<label>Mật khẩu ban đầu<input type="password" name="password" minlength="15" maxlength="128" autocomplete="new-password" required></label>
<label>Xác nhận mật khẩu<input type="password" name="confirmPassword" minlength="15" maxlength="128" autocomplete="new-password" required></label>
<label>Vai trò<select name="role"><option value="SALES_STAFF">Sales Staff</option><option value="INVENTORY_STAFF">Inventory Staff</option><option value="ADMIN">Admin</option></select></label></div>
<p class="help">Cấp mật khẩu riêng cho nhân viên thông qua kênh bảo mật. Không gửi mật khẩu qua log hoặc URL.</p><div><button>Tạo nhân viên</button></div></form>
</section>
<section class="panel"><div class="section-heading"><h2>Staff</h2><button class="secondary" id="reload-staff">Làm mới</button></div>
<div class="scroll-table"><table class="account-table"><thead><tr><th>Email</th><th>Vai trò</th><th>Trạng thái</th><th>Thao tác</th></tr></thead><tbody id="staff-rows"></tbody></table></div>
<div class="row-actions"><button class="secondary" id="staff-prev">Trước</button><span id="staff-page">Trang 1</span><button class="secondary" id="staff-next">Sau</button></div></section>
<section class="panel"><div class="section-heading"><h2>Customer</h2><button class="secondary" id="reload-customers">Làm mới</button></div>
<div class="scroll-table"><table class="account-table"><thead><tr><th>Họ tên</th><th>Email</th><th>Điện thoại</th><th>Trạng thái</th><th>Thao tác</th></tr></thead><tbody id="customer-rows"></tbody></table></div>
<div class="row-actions"><button class="secondary" id="customer-prev">Trước</button><span id="customer-page">Trang 1</span><button class="secondary" id="customer-next">Sau</button></div></section>
</main></body></html>
