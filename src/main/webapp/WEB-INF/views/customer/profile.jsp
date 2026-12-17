<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html><html lang="vi"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Hồ sơ | Fashion Store</title><link rel="stylesheet" href="<c:url value='/assets/css/catalog.css'/>"><link rel="stylesheet" href="<c:url value='/assets/css/account.css'/>"></head>
<body><header class="site-header"><a class="brand" href="<c:url value='/store/catalog'/>">FASHION STORE</a><%@ include file="/WEB-INF/views/fragments/account-nav.jspf" %></header>
<main class="container account-layout"><%@ include file="/WEB-INF/views/fragments/account-menu.jspf" %>
<section class="account-card"><h1>Hồ sơ của bạn</h1><%@ include file="/WEB-INF/views/fragments/messages.jspf" %>
<form method="post" action="<c:url value='/customer/profile'/>" accept-charset="UTF-8">
<input type="hidden" name="view" value="1"><input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
<label>Email đăng nhập<input type="email" value="<c:out value='${profile.email}'/>" readonly></label>
<label>Họ tên<input name="fullName" maxlength="150" required autocomplete="name" value="<c:out value='${profile.fullName}'/>"></label>
<label>Điện thoại<input type="tel" name="phone" maxlength="30" autocomplete="tel" value="<c:out value='${profile.phone}'/>"></label>
<button type="submit">Lưu thay đổi</button></form>
</section></main></body></html>
