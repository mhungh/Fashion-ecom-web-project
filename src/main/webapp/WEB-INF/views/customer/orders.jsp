<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!doctype html><html lang="vi"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Đơn của tôi | Fashion Store</title><link rel="stylesheet" href="<c:url value='/assets/css/catalog.css'/>"><link rel="stylesheet" href="<c:url value='/assets/css/account.css'/>"><link rel="stylesheet" href="<c:url value='/assets/css/commerce.css'/>"></head>
<body><header class="site-header"><a class="brand" href="<c:url value='/store/catalog'/>">FASHION STORE</a><%@ include file="/WEB-INF/views/fragments/account-nav.jspf" %></header>
<main class="container commerce-layout"><%@ include file="/WEB-INF/views/fragments/messages.jspf" %>
<section class="account-card"><h1>Đơn của tôi</h1>
<%-- Chưa có đơn thì chỉ hiện một câu. --%>
<c:choose><c:when test="${empty orders}"><p>Bạn chưa có đơn hàng nào.</p></c:when><c:otherwise>
<div class="scroll-table"><table class="account-table"><thead><tr><th>Mã đơn</th><th>Trạng thái</th><th>Tổng tiền</th><th></th></tr></thead><tbody>
<%-- Mỗi đơn một dòng, bấm Xem để mở chi tiết và hủy nếu còn được. --%>
<c:forEach items="${orders}" var="o"><tr><td><c:out value="${o.orderNumber}"/></td><td><c:out value="${o.status.label}"/></td>
<td><fmt:formatNumber value="${o.total}"/> ₫</td>
<td><a class="inline-link" href="<c:url value='/customer/checkout-result'><c:param name='id' value='${o.id}'/></c:url>">${o.cancellable ? 'Xem / hủy' : 'Xem'}</a></td></tr></c:forEach>
</tbody></table></div></c:otherwise></c:choose>
</section></main></body></html>
