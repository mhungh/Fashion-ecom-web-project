<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!doctype html><html lang="vi"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Quản lý coupon | Fashion Store</title><link rel="stylesheet" href="<c:url value='/assets/css/catalog.css'/>"><link rel="stylesheet" href="<c:url value='/assets/css/account.css'/>"><link rel="stylesheet" href="<c:url value='/assets/css/commerce.css'/>"></head>
<body><header class="site-header"><a class="brand" href="<c:url value='/store/catalog'/>">FASHION STORE</a><%@ include file="/WEB-INF/views/fragments/account-nav.jspf" %></header>
<main class="container commerce-layout"><%@ include file="/WEB-INF/views/fragments/messages.jspf" %>
<section class="account-card"><h1>Mã giảm giá</h1><p><a class="inline-link" href="<c:url value='/api/admin/home'/>">Khu vực Staff</a></p>
<div class="scroll-table"><table class="account-table"><thead><tr><th>Mã</th><th>Loại / giá trị</th><th>Lượt dùng</th><th>Hiệu lực</th><th></th></tr></thead><tbody><c:forEach items="${coupons}" var="entry"><tr>
<td><c:out value="${entry.coupon().code()}"/></td><td><c:out value="${entry.coupon().type()}"/> · <c:out value="${entry.coupon().value()}"/></td>
<td><c:out value="${entry.used()}"/> / <c:out value="${entry.coupon().usageLimit() == null ? '∞' : entry.coupon().usageLimit()}"/></td>
<td><c:out value="${entry.coupon().active() ? 'Bật' : 'Tắt'}"/><small class="commerce-muted"><c:out value="${entry.coupon().startsAt()}"/> → <c:out value="${entry.coupon().endsAt()}"/></small></td>
<td><a class="inline-link" href="<c:url value='/api/admin/coupons'><c:param name='edit' value='${entry.coupon().id()}'/></c:url>">Sửa</a></td></tr></c:forEach></tbody></table></div>
<%@ include file="/WEB-INF/views/admin/commerce/coupon-form.jspf" %></section>
</main></body></html>
