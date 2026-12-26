<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<fmt:setLocale value="vi_VN"/>
<!doctype html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width,initial-scale=1">
    <title>MỘC — Bộ sưu tập</title>
    <link rel="stylesheet" href="<c:url value='/assets/css/store.css'/>">
    <script defer src="<c:url value='/assets/js/moc-store.js'/>"></script>
</head>
<body>
<%@ include file="moc-header.jspf" %>
<main>
    <c:if test="${empty q and empty category and pageNumber eq 1}">
        <section class="hero">
            <header class="hero-copy">
                <p class="kicker">Thời trang tối giản</p>
                <h1>MỘC <em>Collection</em></h1>
                <a href="#catalog">Khám phá sản phẩm &nbsp; ↗︎</a>
            </header>
            <figure class="hero-photo">
                <img src="<c:url value='/assets/images/moc-hero.jpg'/>" alt="Thời trang MỘC">
            </figure>
        </section>
    </c:if>
    <section id="catalog" class="section container">
        <header class="row">
            <h1 class="catalog-heading">
                <c:choose>
                    <c:when test="${not empty q}">Kết quả cho “<c:out value="${q}"/>”</c:when>
                    <c:otherwise>Khám phá sản phẩm</c:otherwise>
                </c:choose>
            </h1>
        </header>
        <form class="catalog-filters" action="<c:url value='/store/catalog'/>#catalog" method="get" aria-label="Bộ lọc sản phẩm">
            <strong>Bộ lọc</strong>
            <input name="q" maxlength="150" aria-label="Tìm kiếm sản phẩm" placeholder="Tên hoặc mô tả sản phẩm"
                   value="<c:out value='${q}'/>">
            <select name="category" aria-label="Danh mục">
                <option value="">Tất cả danh mục</option>
                <c:forEach var="cat" items="${categories}">
                    <option value="${cat.id}" <c:if test="${category eq cat.id}">selected</c:if>><c:out value="${cat.name}"/></option>
                </c:forEach>
            </select>
            <button type="submit" class="filter-submit">Lọc</button>
            <a class="reset" href="<c:url value='/store/catalog'/>#catalog">Xóa bộ lọc</a>
            <output>${fn:length(items)} sản phẩm trên trang</output>
        </form>
        <div id="results" class="grid">
            <c:forEach items="${items}" var="p">
                <c:url var="detailUrl" value="/store/product"><c:param name="id" value="${p.id}"/></c:url>
                <article class="product-card">
                    <figure>
                        <a href="<c:out value='${detailUrl}'/>">
                            <c:choose>
                                <c:when test="${not empty p.imageUrl}">
                                    <img src="<c:out value='${p.imageUrl}'/>" alt="<c:out value='${p.name}'/>"
                                         loading="lazy" referrerpolicy="no-referrer">
                                </c:when>
                                <c:otherwise><span class="no-image">MỘC</span></c:otherwise>
                            </c:choose>
                        </a>
                        <a class="card-detail" href="<c:out value='${detailUrl}'/>">Chọn màu &amp; kích cỡ</a>
                    </figure>
                    <p class="category"><c:out value="${p.categoryName}"/></p>
                    <h3><a href="<c:out value='${detailUrl}'/>"><c:out value="${p.name}"/></a></h3>
                    <p class="price">Từ <fmt:formatNumber value="${p.price}" maxFractionDigits="2"/> ₫</p>
                </article>
            </c:forEach>
            <c:if test="${empty items}"><p class="note">Không tìm thấy sản phẩm đang bán.</p></c:if>
        </div>
        <nav class="moc-pagination" aria-label="Phân trang">
            <c:if test="${pageNumber gt 1}">
                <c:url var="prev" value="/store/catalog">
                    <c:param name="page" value="${pageNumber-1}"/><c:param name="q" value="${q}"/>
                    <c:param name="category" value="${category}"/>
                </c:url>
                <a href="<c:out value='${prev}'/>#catalog">← Trang trước</a>
            </c:if>
            <span>Trang ${pageNumber}</span>
            <c:if test="${hasNext}">
                <c:url var="next" value="/store/catalog">
                    <c:param name="page" value="${pageNumber+1}"/><c:param name="q" value="${q}"/>
                    <c:param name="category" value="${category}"/>
                </c:url>
                <a href="<c:out value='${next}'/>#catalog">Trang sau →</a>
            </c:if>
        </nav>
    </section>
</main>
<%@ include file="moc-footer.jspf" %>
</body>
</html>
