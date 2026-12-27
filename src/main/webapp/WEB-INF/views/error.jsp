<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html><html lang="vi"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Không thể hiển thị trang | Fashion Store</title><link rel="stylesheet" href="<c:url value='/assets/css/catalog.css'/>"><link rel="stylesheet" href="<c:url value='/assets/css/account.css'/>"></head>
<body><header class="site-header"><a class="brand" href="<c:url value='/store/catalog'/>">FASHION STORE</a></header>
<main class="container"><section class="account-card"><h1>Không thể hiển thị trang</h1>
<p class="message error"><c:out value="${error}"/></p>
<a class="button-link" href="<c:url value='/store/catalog'/>">Về trang sản phẩm</a></section></main></body></html>
