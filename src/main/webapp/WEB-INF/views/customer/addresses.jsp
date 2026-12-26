<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html><html lang="vi"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Sổ địa chỉ | Fashion Store</title><link rel="stylesheet" href="<c:url value='/assets/css/catalog.css'/>"><link rel="stylesheet" href="<c:url value='/assets/css/account.css'/>"></head>
<body><header class="site-header"><a class="brand" href="<c:url value='/store/catalog'/>">FASHION STORE</a><%@ include file="/WEB-INF/views/fragments/account-nav.jspf" %></header>
<main class="container account-layout"><%@ include file="/WEB-INF/views/fragments/account-menu.jspf" %>
<section class="account-card"><div class="section-heading"><h1>Sổ địa chỉ</h1><a class="button-link" href="<c:url value='/customer/address?new=1'/>">+ Thêm địa chỉ</a></div>
<%@ include file="/WEB-INF/views/fragments/messages.jspf" %>
<c:if test="${empty addresses}"><p class="empty">Bạn chưa lưu địa chỉ giao hàng nào.</p></c:if>
<div class="address-list">
<c:forEach var="a" items="${addresses}">
  <article class="address-card">
    <c:if test="${a['default']}"><span class="default-label">Mặc định</span></c:if>
    <h2><c:out value="${a.street}"/></h2>
    <p><c:out value="${a.ward}"/><c:if test="${not empty a.district}">, <c:out value="${a.district}"/></c:if>, <c:out value="${a.city}"/></p>
    <div class="row-actions">
      <c:url var="edit" value="/customer/address"><c:param name="edit" value="${a.id}"/></c:url><a class="secondary" href="<c:out value='${edit}'/>">Sửa</a>
      <c:if test="${not a['default']}"><form method="post" action="<c:url value='/customer/address'/>">
        <input type="hidden" name="view" value="1"><input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>"><input type="hidden" name="id" value="${a.id}"><input type="hidden" name="action" value="setDefault">
        <button class="secondary">Đặt mặc định</button></form></c:if>
      <form method="post" action="<c:url value='/customer/address'/>" data-confirm="Xóa địa chỉ này?">
        <input type="hidden" name="view" value="1"><input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>"><input type="hidden" name="id" value="${a.id}"><input type="hidden" name="action" value="delete">
        <button class="secondary danger">Xóa</button></form>
    </div>
  </article>
</c:forEach></div></section></main>
<script defer src="<c:url value='/assets/js/account.js'/>"></script></body></html>
