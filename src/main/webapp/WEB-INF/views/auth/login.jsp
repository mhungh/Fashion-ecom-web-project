<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html><html lang="vi"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Đăng nhập | Fashion Store</title><link rel="stylesheet" href="<c:url value='/assets/css/catalog.css'/>"><link rel="stylesheet" href="<c:url value='/assets/css/account.css'/>"></head>
<body><header class="site-header"><a class="brand" href="<c:url value='/store/catalog'/>">FASHION STORE</a><a href="<c:url value='/store/catalog'/>">Tiếp tục xem sản phẩm</a></header>
<main class="auth-shell"><section class="auth-panel"><h1>Đăng nhập</h1><p>Chào mừng bạn trở lại.</p>
<%@ include file="/WEB-INF/views/fragments/messages.jspf" %>
<form method="post" action="<c:url value='/auth/login'/>" accept-charset="UTF-8">
<input type="hidden" name="view" value="1"><input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
<label>Email<input type="email" name="email" value="<c:out value='${email}'/>" maxlength="255" autocomplete="username" required></label>
<label>Mật khẩu<input type="password" name="password" maxlength="128" autocomplete="current-password" required></label>
<button type="submit">Đăng nhập</button></form>
<p>Chưa có tài khoản? <a class="inline-link" href="<c:url value='/auth/register'/>">Đăng ký Customer</a></p>
</section></main></body></html>
