<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html><html lang="vi"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Đăng ký | Fashion Store</title><link rel="stylesheet" href="<c:url value='/assets/css/catalog.css'/>"><link rel="stylesheet" href="<c:url value='/assets/css/account.css'/>"></head>
<body><header class="site-header"><a class="brand" href="<c:url value='/store/catalog'/>">FASHION STORE</a><a href="<c:url value='/auth/login'/>">Đăng nhập</a></header>
<main class="auth-shell"><section class="auth-panel"><h1>Tạo tài khoản</h1>
<%@ include file="/WEB-INF/views/fragments/messages.jspf" %>
<form method="post" action="<c:url value='/auth/register'/>" accept-charset="UTF-8">
<input type="hidden" name="view" value="1"><input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
<label>Họ tên<input name="fullName" maxlength="150" required autocomplete="name" value="<c:out value='${fullName}'/>"></label>
<label>Email<input type="email" name="email" maxlength="255" required autocomplete="email" value="<c:out value='${email}'/>"></label>
<label>Điện thoại (không bắt buộc)<input type="tel" name="phone" maxlength="30" autocomplete="tel" value="<c:out value='${phone}'/>"></label>
<label>Mật khẩu<input type="password" name="password" minlength="15" maxlength="128" autocomplete="new-password" required></label><p class="help">Dùng 15–128 ký tự; có thể sử dụng cụm từ dài.</p>
<label>Xác nhận mật khẩu<input type="password" name="confirmPassword" minlength="15" maxlength="128" autocomplete="new-password" required></label>
<button type="submit">Đăng ký</button></form><p>Đã có tài khoản? <a class="inline-link" href="<c:url value='/auth/login'/>">Đăng nhập</a></p></section></main></body></html>
