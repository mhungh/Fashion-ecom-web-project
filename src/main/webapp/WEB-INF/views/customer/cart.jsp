<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!doctype html><html lang="vi"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Giỏ hàng | Fashion Store</title><link rel="stylesheet" href="<c:url value='/assets/css/catalog.css'/>"><link rel="stylesheet" href="<c:url value='/assets/css/account.css'/>"><link rel="stylesheet" href="<c:url value='/assets/css/commerce.css'/>"></head>
<body><header class="site-header"><a class="brand" href="<c:url value='/store/catalog'/>">FASHION STORE</a><%@ include file="/WEB-INF/views/fragments/account-nav.jspf" %></header>
<main class="container commerce-layout"><%@ include file="/WEB-INF/views/fragments/messages.jspf" %>
<section class="account-card"><h1>Giỏ hàng</h1>
<c:choose><c:when test="${empty cart.items}"><p>Giỏ hàng của bạn đang trống.</p><a class="button-link" href="<c:url value='/store/catalog'/>">Mua sắm</a></c:when>
<c:otherwise><div class="scroll-table"><table class="account-table"><thead><tr><th>Sản phẩm</th><th>Giá</th><th>Số lượng</th><th>Thành tiền</th><th></th></tr></thead><tbody>
<c:forEach var="item" items="${cart.items}"><tr>
<td><a class="inline-link" href="<c:url value='/store/product'><c:param name='id' value='${item.product.productId}'/></c:url>"><c:out value="${item.product.variantName}"/></a>
<small class="commerce-muted"><c:out value="${item.product.sku}"/> · <c:out value="${item.product.color}"/> · <c:out value="${item.product.size}"/></small>
<c:if test="${not item.product.active or item.availableQuantity lt item.quantity}"><small class="status-inactive">Không đủ tồn / sản phẩm đã ngừng bán.</small></c:if></td>
<td><fmt:formatNumber value="${item.product.price}"/> ₫</td><td>
<form class="quantity-form" method="post" action="<c:url value='/customer/cart'/>"><input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>"><input type="hidden" name="view" value="1">
<input type="hidden" name="action" value="update"><input type="hidden" name="variantId" value="<c:out value='${item.product.id}'/>">
<input aria-label="Số lượng" name="quantity" type="number" min="1" value="<c:out value='${item.quantity}'/>" required><button type="submit" class="secondary">Cập nhật</button></form></td>
<td><fmt:formatNumber value="${item.lineTotal}"/> ₫</td>
<td><form method="post" action="<c:url value='/customer/cart'/>"><input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>"><input type="hidden" name="view" value="1"><input type="hidden" name="action" value="remove"><input type="hidden" name="variantId" value="<c:out value='${item.product.id}'/>"><button class="secondary danger">Xóa</button></form></td></tr></c:forEach>
</tbody></table></div><div class="commerce-actions"><form method="post" action="<c:url value='/customer/cart'/>"><input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>"><input type="hidden" name="view" value="1"><input type="hidden" name="action" value="clear"><button class="secondary danger">Xóa giỏ</button></form>
<div><p>Tạm tính <strong><fmt:formatNumber value="${subtotal}"/> ₫</strong></p>
<c:choose><c:when test="${canCheckout}"><a class="button-link" href="<c:url value='/customer/checkout'/>">Tiến hành đặt hàng</a></c:when><c:otherwise><p class="status-inactive">Hãy cập nhật giỏ trước khi đặt hàng.</p></c:otherwise></c:choose></div></div>
</c:otherwise></c:choose></section>
</main></body></html>
