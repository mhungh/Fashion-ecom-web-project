<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="adminPage" value="accounts"/><c:set var="adminTitle" value="Tài khoản"/>
<!doctype html><html lang="vi"><head><%@ include file="/WEB-INF/views/fragments/admin-head.jspf" %>
<script defer src="<c:url value='/assets/js/accounts-admin.js'/>"></script>
<link rel="stylesheet" href="<c:url value='/assets/css/admin.css'/>"></head>
<body class="admin-body"><%@ include file="/WEB-INF/views/fragments/admin-nav.jspf" %>
<main class="container account-admin" id="accounts-admin" data-base="<c:url value='/api/admin/'/>" data-csrf="<c:out value='${csrfToken}'/>">
<div class="section-heading"><h1 id="admin-main" tabindex="-1">Tài khoản</h1></div>
<p id="account-status" role="status" aria-live="polite"></p>

<section class="panel"><div class="section-heading"><h2>Nhân viên</h2><button type="button" class="secondary reload">Làm mới</button></div>
<div class="scroll-table"><table class="account-table stack-table"><thead><tr><th>Email</th><th>Vai trò</th><th>Trạng thái</th><th>Thao tác</th></tr></thead><tbody>
<c:forEach var="staff" items="${staffList}">
<c:set var="self" value="${staff.id == adminId}"/>
<tr data-id="${staff.id}" data-email="<c:out value='${staff.email}'/>">
<td data-label="Email"><c:out value="${staff.email}"/><c:if test="${self}"> (Bạn)</c:if></td>
<td data-label="Vai trò"><select aria-label="Vai trò của <c:out value='${staff.email}'/>" <c:if test="${self}">disabled</c:if>>
<option value="ADMIN" <c:if test="${staff.role == 'ADMIN'}">selected</c:if>>Quản trị viên</option>
<option value="SALES_STAFF" <c:if test="${staff.role == 'SALES_STAFF'}">selected</c:if>>Bán hàng</option>
<option value="INVENTORY_STAFF" <c:if test="${staff.role == 'INVENTORY_STAFF'}">selected</c:if>>Nhân viên kho</option></select></td>
<td data-label="Trạng thái" class="${staff.active ? 'status-active' : 'status-inactive'}">${staff.active ? 'Hoạt động' : 'Đã khóa'}</td>
<td data-label="Thao tác" class="row-actions">
<button type="button" class="secondary" data-action="updateRole" <c:if test="${self}">disabled</c:if>>Đổi vai trò</button>
<button type="button" class="secondary" data-action="${staff.active ? 'deactivate' : 'activate'}" <c:if test="${self}">disabled</c:if>>${staff.active ? 'Khóa' : 'Mở khóa'}</button></td></tr>
</c:forEach>
<c:if test="${empty staffList}"><tr><td colspan="4">Không có tài khoản trong trang này.</td></tr></c:if>
</tbody></table></div>
<div class="row-actions"><c:if test="${staffPage > 1}"><c:url var="link" value="/api/admin/accounts/view"><c:param name="staffPage" value="${staffPage-1}"/><c:param name="customerPage" value="${customerPage}"/></c:url><a class="button-link" href="<c:out value='${link}'/>">Trước</a></c:if><span>Trang ${staffPage}</span><c:if test="${staffHasNext}"><c:url var="link" value="/api/admin/accounts/view"><c:param name="staffPage" value="${staffPage+1}"/><c:param name="customerPage" value="${customerPage}"/></c:url><a class="button-link" href="<c:out value='${link}'/>">Sau</a></c:if></div></section>
<section class="panel"><div class="section-heading"><h2>Khách hàng</h2><button type="button" class="secondary reload">Làm mới</button></div>
<div class="scroll-table"><table class="account-table stack-table"><thead><tr><th>Họ tên</th><th>Email</th><th>Điện thoại</th><th>Trạng thái</th><th>Thao tác</th></tr></thead><tbody>
<c:forEach var="customer" items="${customerList}">
<tr data-id="${customer.id}" data-email="<c:out value='${customer.email}'/>">
<td data-label="Họ tên"><c:out value="${customer.fullName}"/></td>
<td data-label="Email"><c:out value="${customer.email}"/></td>
<td data-label="Điện thoại"><c:out value="${customer.phone}" default="—"/></td>
<td data-label="Trạng thái" class="${customer.active ? 'status-active' : 'status-inactive'}">${customer.active ? 'Hoạt động' : 'Đã khóa'}</td>
<td data-label="Thao tác"><button type="button" class="secondary" data-customer data-action="${customer.active ? 'deactivate' : 'activate'}">${customer.active ? 'Khóa' : 'Mở khóa'}</button></td></tr>
</c:forEach>
<c:if test="${empty customerList}"><tr><td colspan="5">Không có tài khoản trong trang này.</td></tr></c:if>
</tbody></table></div>
<div class="row-actions"><c:if test="${customerPage > 1}"><c:url var="link" value="/api/admin/accounts/view"><c:param name="customerPage" value="${customerPage-1}"/><c:param name="staffPage" value="${staffPage}"/></c:url><a class="button-link" href="<c:out value='${link}'/>">Trước</a></c:if><span>Trang ${customerPage}</span><c:if test="${customerHasNext}"><c:url var="link" value="/api/admin/accounts/view"><c:param name="customerPage" value="${customerPage+1}"/><c:param name="staffPage" value="${staffPage}"/></c:url><a class="button-link" href="<c:out value='${link}'/>">Sau</a></c:if></div></section>
<section class="panel"><h2>Thêm nhân viên</h2>
<form id="staff-create" method="post" action="<c:url value='/api/admin/staff'/>" autocomplete="off"><div class="form-row">
<label>Email<input type="email" name="email" maxlength="255" autocomplete="off" required></label>
<label>Mật khẩu ban đầu<input type="password" name="password" minlength="15" maxlength="128" autocomplete="new-password" required></label>
<label>Xác nhận mật khẩu<input type="password" name="confirmPassword" minlength="15" maxlength="128" autocomplete="new-password" required></label>
<label>Vai trò<select name="role"><option value="SALES_STAFF">Bán hàng</option><option value="INVENTORY_STAFF">Nhân viên kho</option><option value="ADMIN">Quản trị viên</option></select></label></div>
<p class="help">Mật khẩu từ 15 ký tự. Gửi riêng cho nhân viên và nhắc họ đổi sau lần đăng nhập đầu.</p><div><button>Tạo nhân viên</button></div></form>
</section>
</main></body></html>
