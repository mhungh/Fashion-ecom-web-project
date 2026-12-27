<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="adminPage" value="accounts"/><c:set var="adminTitle" value="Tài khoản"/>
<!doctype html><html lang="vi"><head><%@ include file="/WEB-INF/views/fragments/admin-head.jspf" %>
<script defer src="<c:url value='/assets/js/accounts-admin.js'/>"></script>
<link rel="stylesheet" href="<c:url value='/assets/css/admin.css'/>"></head>
<body class="admin-body"><%@ include file="/WEB-INF/views/fragments/admin-nav.jspf" %>
<main class="container account-admin" id="accounts-admin" data-base="<c:url value='/api/admin/'/>" data-admin-id="${adminId}" data-csrf="<c:out value='${csrfToken}'/>">
<div class="section-heading"><h1 id="admin-main" tabindex="-1">Tài khoản</h1></div>
<p id="account-status" role="status" aria-live="polite"></p>

<section class="panel"><div class="section-heading"><h2>Nhân viên</h2><button class="secondary" id="reload-staff">Làm mới</button></div>
<div class="scroll-table"><table class="account-table stack-table"><thead><tr><th>Email</th><th>Vai trò</th><th>Trạng thái</th><th>Thao tác</th></tr></thead><tbody id="staff-rows"></tbody></table></div>
<div class="row-actions"><button class="secondary" id="staff-prev">Trước</button><span id="staff-page">Trang 1</span><button class="secondary" id="staff-next">Sau</button></div></section>
<section class="panel"><div class="section-heading"><h2>Khách hàng</h2><button class="secondary" id="reload-customers">Làm mới</button></div>
<div class="scroll-table"><table class="account-table stack-table"><thead><tr><th>Họ tên</th><th>Email</th><th>Điện thoại</th><th>Trạng thái</th><th>Thao tác</th></tr></thead><tbody id="customer-rows"></tbody></table></div>
<div class="row-actions"><button class="secondary" id="customer-prev">Trước</button><span id="customer-page">Trang 1</span><button class="secondary" id="customer-next">Sau</button></div></section>
<section class="panel"><h2>Thêm nhân viên</h2>
<form id="staff-create" method="post" action="<c:url value='/api/admin/staff'/>" autocomplete="off"><div class="form-row">
<label>Email<input type="email" name="email" maxlength="255" autocomplete="off" required></label>
<label>Mật khẩu ban đầu<input type="password" name="password" minlength="15" maxlength="128" autocomplete="new-password" required></label>
<label>Xác nhận mật khẩu<input type="password" name="confirmPassword" minlength="15" maxlength="128" autocomplete="new-password" required></label>
<label>Vai trò<select name="role"><option value="SALES_STAFF">Bán hàng</option><option value="INVENTORY_STAFF">Nhân viên kho</option><option value="ADMIN">Quản trị viên</option></select></label></div>
<p class="help">Mật khẩu từ 15 ký tự. Gửi riêng cho nhân viên và nhắc họ đổi sau lần đăng nhập đầu.</p><div><button>Tạo nhân viên</button></div></form>
</section>
</main></body></html>
