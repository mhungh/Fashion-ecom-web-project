<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<fmt:setLocale value="vi_VN"/>
<!doctype html>
<html lang="vi">
<head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Bộ sưu tập | Fashion Store</title>
<link rel="stylesheet" href="<c:url value='/assets/css/catalog.css'/>"><link rel="stylesheet" href="<c:url value='/assets/css/account.css'/>"></head>
<body>
<header class="site-header"><a class="brand" href="<c:url value='/store/catalog'/>">FASHION STORE</a><%@ include file="/WEB-INF/views/fragments/account-nav.jspf" %></header>
<main class="container">
  <div class="intro"><h1>Khám phá bộ sưu tập</h1><p>Tìm sản phẩm phù hợp với phong cách của bạn.</p></div>
  <form method="get" action="<c:url value='/store/catalog'/>" class="filters">
    <label>Tìm kiếm<input name="q" maxlength="150" placeholder="Tên hoặc mô tả sản phẩm" value="<c:out value='${q}'/>"></label>
    <label>Danh mục<select name="category"><option value="">Tất cả</option>
      <c:forEach items="${categories}" var="cat"><option value="${cat.id}" <c:if test="${category eq cat.id}">selected</c:if>><c:out value="${cat.name}"/></option></c:forEach>
    </select></label><button type="submit">Lọc sản phẩm</button>
    <a class="secondary" href="<c:url value='/store/catalog'/>">Xóa bộ lọc</a>
  </form>
  <c:if test="${empty items}"><div class="empty">Không tìm thấy sản phẩm đang bán.</div></c:if>
  <div class="product-grid">
    <c:forEach items="${items}" var="p">
      <c:url var="link" value="/store/product"><c:param name="id" value="${p.id}"/></c:url>
      <a class="product-card" href="<c:out value='${link}'/>">
        <div class="product-photo"><c:choose><c:when test="${not empty p.imageUrl}">
          <img src="<c:out value='${p.imageUrl}'/>" alt="<c:out value='${p.name}'/>" loading="lazy" referrerpolicy="no-referrer">
        </c:when><c:otherwise><span>Chưa có ảnh</span></c:otherwise></c:choose></div>
        <div class="product-info"><small><c:out value="${p.categoryName}"/></small><h2><c:out value="${p.name}"/></h2>
          <span>Từ <fmt:formatNumber value="${p.price}" maxFractionDigits="2"/> ₫</span></div>
      </a>
    </c:forEach>
  </div>
  <nav class="pagination" aria-label="Phân trang">
    <c:if test="${pageNumber gt 1}"><c:url var="prev" value="/store/catalog"><c:param name="page" value="${pageNumber-1}"/><c:param name="q" value="${q}"/><c:param name="category" value="${category}"/></c:url><a href="<c:out value='${prev}'/>">Trang trước</a></c:if>
    <span>Trang ${pageNumber}</span>
    <c:if test="${hasNext}"><c:url var="next" value="/store/catalog"><c:param name="page" value="${pageNumber+1}"/><c:param name="q" value="${q}"/><c:param name="category" value="${category}"/></c:url><a href="<c:out value='${next}'/>">Trang sau</a></c:if>
  </nav>
</main></body></html>
