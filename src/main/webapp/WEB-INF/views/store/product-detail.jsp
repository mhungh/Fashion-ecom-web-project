<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html>
<html lang="vi"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title><c:out value="${product.name}"/> | Fashion Store</title>
<link rel="stylesheet" href="<c:url value='/assets/css/catalog.css'/>"><link rel="stylesheet" href="<c:url value='/assets/css/account.css'/>">
<script defer src="<c:url value='/assets/js/catalog.js'/>"></script></head>
<body><header class="site-header"><a class="brand" href="<c:url value='/store/catalog'/>">FASHION STORE</a><%@ include file="/WEB-INF/views/fragments/account-nav.jspf" %></header>
<main class="container"><a class="back" href="<c:url value='/store/catalog'/>">← Bộ sưu tập</a>
<div class="detail-grid">
  <section class="gallery" aria-label="Ảnh sản phẩm">
    <c:choose><c:when test="${not empty images}">
      <div class="product-photo detail-photo"><img id="main-image" src="<c:out value='${images[0].imageUrl}'/>" alt="<c:out value='${product.name}'/>" referrerpolicy="no-referrer"></div>
      <div class="thumbnails"><c:forEach var="image" items="${images}"><button type="button" class="thumb" data-src="<c:out value='${image.imageUrl}'/>" aria-label="Xem ảnh ${image.id}"><img src="<c:out value='${image.imageUrl}'/>" alt="" loading="lazy" referrerpolicy="no-referrer"></button></c:forEach></div>
    </c:when><c:otherwise><div class="product-photo detail-photo"><span>Chưa có ảnh</span></div></c:otherwise></c:choose>
  </section>
  <section class="detail-info"><h1><c:out value="${product.name}"/></h1><p class="description"><c:out value="${product.description}"/></p>
    <form id="variant-form" action="<c:url value='/customer/cart'/>" method="post" data-customer="${isCustomer}">
      <input type="hidden" name="action" value="add"><input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
      <label>Chọn màu / size<select id="variant" name="variantId" required>
        <c:forEach items="${variants}" var="v"><option value="${v.variant.id}" data-price="${v.variant.price}" data-stock="${v.available}"><c:out value="${v.variant.color}"/> / <c:out value="${v.variant.size}"/> — <c:out value="${v.variant.sku}"/></option></c:forEach>
      </select></label>
      <p class="price" id="variant-price"></p><p id="variant-stock" aria-live="polite"></p>
      <label>Số lượng<input id="quantity" type="number" name="quantity" min="1" value="1" required></label>
      <c:choose><c:when test="${isCustomer}"><button id="add-cart" type="submit" disabled>Thêm vào giỏ hàng</button></c:when>
      <c:otherwise><p class="notice"><a class="inline-link" href="<c:url value='/auth/login'/>">Đăng nhập</a> bằng tài khoản Customer để thêm vào giỏ.</p></c:otherwise></c:choose>
      <p id="cart-result" role="status"></p>
    </form>
  </section>
</div></main></body></html>
