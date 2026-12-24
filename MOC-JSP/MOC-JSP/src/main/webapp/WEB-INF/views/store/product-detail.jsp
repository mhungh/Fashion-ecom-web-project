<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="tags.jspf" %>
<%@ include file="header.jspf" %>
<c:set var="preview" value="${product.preview}"/>
<main class="container">
    <a class="back" href="${store}">← Trang chủ</a>
    <article class="detail">
        <figure class="gallery">
            <img src="${base}/media?id=${preview.front}" alt="${fn:escapeXml(product.name)}" ${preview.front == 0 ? 'hidden' : ''}>
            <span class="no-image" ${preview.front > 0 ? 'hidden' : ''}>MỘC</span>
            <figcaption class="thumbs" aria-label="Góc ảnh">
                <c:forEach var="colour" items="${product.colours}" varStatus="position">
                    <c:forEach var="image" items="${colour.images}" varStatus="shot">
                        <button type="button" data-gallery="${position.index}" aria-pressed="${shot.first and colour eq preview}"
                                aria-label="Xem ảnh ${shot.count} – ${fn:escapeXml(colour.name)}" ${colour ne preview ? 'hidden' : ''}>
                            <img src="${base}/media?id=${image}" alt="" loading="lazy">
                        </button>
                    </c:forEach>
                </c:forEach>
            </figcaption>
        </figure>
        <section class="info">
            <c:if test="${not empty product.collectionName}">
                <a class="kicker" href="${store}?section=${product.collectionName eq 'Bridal' ? 'bridal' : 'mute'}">
                    <c:out value="${product.collectionName}"/> Collection ↗︎
                </a>
            </c:if>
            <h1><c:out value="${product.name}"/></h1>
            <p class="price"><fmt:formatNumber value="${product.price}" pattern="#,##0.##"/> ₫</p>
            <p><c:out value="${product.description}"/></p>
            <c:set var="quick" value="${false}"/>
            <c:set var="area" value="detail"/>
            <%@ include file="choices.jspf" %>
        </section>
    </article>
</main>
<%@ include file="footer.jspf" %>
