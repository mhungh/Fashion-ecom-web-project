<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html><html lang="vi"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Đổi mật khẩu | Fashion Store</title><link rel="stylesheet" href="<c:url value='/assets/css/catalog.css'/>"><link rel="stylesheet" href="<c:url value='/assets/css/account.css'/>"></head>
<body><header class="site-header"><a class="brand" href="<c:url value='/store/catalog'/>">FASHION STORE</a><%@ include file="/WEB-INF/views/fragments/account-nav.jspf" %></header>
<main class="container account-layout"><%@ include file="/WEB-INF/views/fragments/account-menu.jspf" %>
<section class="account-card"><h1>Đổi mật khẩu</h1><p>Đổi mật khẩu sẽ yêu cầu đăng nhập lại trên các thiết bị khác.</p>
<%@ include file="/WEB-INF/views/fragments/messages.jspf" %>
<form method="post" action="<c:url value='/auth/change-password'/>">
<input type="hidden" name="view" value="1"><input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
<label>Mật khẩu hiện tại<input type="password" name="oldPassword" maxlength="128" required autocomplete="current-password"></label>
<label>Mật khẩu mới<input type="password" name="newPassword" minlength="15" maxlength="128" required autocomplete="new-password"></label>
<label>Xác nhận mật khẩu mới<input type="password" name="confirmPassword" minlength="15" maxlength="128" required autocomplete="new-password"></label><p class="help">15–128 ký tự.</p>
<button type="submit">Đổi mật khẩu</button></form></section></main></body></html>
