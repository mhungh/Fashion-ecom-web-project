<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<fmt:setLocale value="vi_VN"/>
<!doctype html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width,initial-scale=1">
    <title><c:out value="${product.name}"/> | MỘC</title>
    <link rel="stylesheet" href="<c:url value='/assets/css/store.css'/>">
    <script defer src="<c:url value='/assets/js/moc-store.js'/>"></script>
</head>
<body>
<%@ include file="moc-header.jspf" %>
<main class="container">
    <a class="back" href="<c:url value='/store/catalog'/>#catalog">← Bộ sưu tập</a>
    <article class="detail">
        <figure class="gallery">
            <c:choose>
                <c:when test="${not empty images}">
                    <img id="main-image" src="<c:out value='${images[0].imageUrl}'/>"
                         alt="<c:out value='${product.name}'/>" referrerpolicy="no-referrer">
                    <figcaption class="thumbs" aria-label="Góc ảnh">
                        <c:forEach var="image" items="${images}" varStatus="shot">
                            <button type="button" class="thumb" aria-pressed="${shot.first}" aria-label="Xem ảnh ${shot.count}"
                                    data-src="<c:out value='${image.imageUrl}'/>">
                                <img src="<c:out value='${image.imageUrl}'/>" alt="" loading="lazy" referrerpolicy="no-referrer">
                            </button>
                        </c:forEach>
                    </figcaption>
                </c:when>
                <c:otherwise><span class="no-image">MỘC</span></c:otherwise>
            </c:choose>
        </figure>
        <section class="info">
            <h1><c:out value="${product.name}"/></h1>
            <p><c:out value="${product.description}"/></p>
            <form class="buy" id="variant-form" action="<c:url value='/customer/cart'/>" method="post">
                <input type="hidden" name="action" value="add">
                <input type="hidden" name="view" value="1">
                <input type="hidden" name="csrfToken" value="<c:out value='${csrfToken}'/>">
                <label for="variant">Màu sắc / kích cỡ</label>
                <select class="moc-select" id="variant" name="variantId" required>
                    <option value="">Chọn màu và kích cỡ</option>
                    <c:forEach items="${variants}" var="v">
                        <option value="${v.variant.id}" data-price="${v.variant.price}" data-stock="${v.available}"
                                data-color="<c:out value='${v.variant.color}'/>" data-size="<c:out value='${v.variant.size}'/>"
                                <c:if test="${v.available le 0}">disabled</c:if>>
                            <c:out value="${v.variant.color}"/> / <c:out value="${v.variant.size}"/> —
                            <fmt:formatNumber value="${v.variant.price}" maxFractionDigits="2"/> ₫
                            <c:if test="${v.available le 0}">(Hết hàng)</c:if>
                        </option>
                    </c:forEach>
                </select>
                <div id="moc-variant-controls" hidden></div>
                <p class="price" id="variant-price"></p>
                <p id="variant-stock" role="status"></p>
                <label for="quantity">Số lượng</label>
                <input class="moc-select" id="quantity" type="number" name="quantity" min="1" value="1" required>
                <c:choose>
                    <c:when test="${isCustomer}"><button id="add-cart" class="black" type="submit">Thêm vào giỏ &nbsp; →</button></c:when>
                    <c:when test="${isStaff}"><p class="note">Tài khoản nhân viên không dùng để mua hàng.</p></c:when>
                    <c:otherwise><p class="note"><a class="login-link" href="<c:url value='/auth/login'/>">Đăng nhập</a> để thêm vào giỏ hàng.</p></c:otherwise>
                </c:choose>
            </form>
        </section>
    </article>
</main>
<%@ include file="moc-footer.jspf" %>
</body>
</html>
