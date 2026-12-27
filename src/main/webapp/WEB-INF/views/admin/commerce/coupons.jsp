<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="adminPage" value="coupons"/><c:set var="adminTitle" value="Mã giảm giá"/>
<!doctype html><html lang="vi"><head><%@ include file="/WEB-INF/views/fragments/admin-head.jspf" %>
<link rel="stylesheet" href="<c:url value='/assets/css/commerce.css'/>">
<link rel="stylesheet" href="<c:url value='/assets/css/admin.css'/>"></head>
<body class="admin-body"><%@ include file="/WEB-INF/views/fragments/admin-nav.jspf" %>
<main class="container commerce-layout"><%@ include file="/WEB-INF/views/fragments/messages.jspf" %>
<section class="account-card"><h1 id="admin-main" tabindex="-1">Mã giảm giá</h1>
<div class="scroll-table"><table class="account-table stack-table"><thead><tr><th>Mã</th><th>Mức giảm</th><th>Lượt dùng</th><th>Hiệu lực</th><th></th></tr></thead><tbody><c:forEach items="${coupons}" var="entry"><tr>
<td data-label="Mã"><c:out value="${entry.coupon().code()}"/></td><td data-label="Mức giảm"><c:choose><c:when test="${entry.coupon().type() eq 'PERCENTAGE'}">Giảm <fmt:formatNumber value="${entry.coupon().value()}"/>%</c:when><c:otherwise>Giảm <fmt:formatNumber value="${entry.coupon().value()}"/> ₫</c:otherwise></c:choose></td>
<td data-label="Lượt dùng"><c:out value="${entry.used()}"/> / <c:out value="${entry.coupon().usageLimit() == null ? '∞' : entry.coupon().usageLimit()}"/></td>
<td data-label="Hiệu lực"><c:out value="${entry.coupon().active() ? 'Đang bật' : 'Đã tắt'}"/><small class="commerce-muted"><c:out value="${entry.coupon().startsAt().atZoneSameInstant(vnZone).format(dateFormat)}"/> → <c:out value="${entry.coupon().endsAt().atZoneSameInstant(vnZone).format(dateFormat)}"/></small></td>
<td><a class="inline-link" href="<c:url value='/api/admin/coupons'><c:param name='edit' value='${entry.coupon().id()}'/></c:url>">Sửa</a></td></tr></c:forEach><c:if test="${empty coupons}"><tr><td colspan="5">Chưa có mã giảm giá. Tạo mã đầu tiên bên dưới.</td></tr></c:if></tbody></table></div>
<%@ include file="/WEB-INF/views/admin/commerce/coupon-form.jspf" %></section>
</main></body></html>
