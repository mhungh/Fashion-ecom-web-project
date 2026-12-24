<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="tags.jspf" %>
<%@ include file="header.jspf" %>
<main>
    <c:if test="${home}">
        <section class="hero">
            <header class="hero-copy">
                <p class="kicker">Bộ sưu tập mới</p>
                <h1>Mute <em>Collection</em></h1>
                <a href="${store}?section=mute">Khám phá bộ sưu tập &nbsp; ↗︎</a>
            </header>
            <figure class="hero-photo"><img src="${base}/media?banner=mute" alt="Bộ sưu tập Mute của Mộc"></figure>
        </section>
    </c:if>
    <c:if test="${not home}">
        <header class="container">
            <a class="back" href="${store}">← Trang chủ</a>
            <h1><c:out value="${title}"/></h1>
        </header>
    </c:if>
    <c:if test="${section ne 'collections'}">
        <section id="catalog" class="section container">
            <c:if test="${home}">
                <header class="row">
                    <h2><c:out value="${title}"/></h2>
                    <a href="${store}?section=all">Xem tất cả ↗︎</a>
                </header>
            </c:if>
            <%@ include file="filters.jspf" %>
            <div id="results" class="grid">
                <c:set var="area" value="list"/>
                <c:forEach items="${items}" var="product">
                    <%@ include file="card.jspf" %>
                </c:forEach>
                <c:if test="${empty items}"><p class="note">Không có sản phẩm phù hợp.</p></c:if>
            </div>
            <c:if test="${section eq 'best' and suggestions}">
                <p class="note">Gợi ý của MỘC trong khi chưa có doanh số giao thành công.</p>
            </c:if>
        </section>
    </c:if>
    <c:if test="${showExtras or section eq 'collections'}">
        <section class="section container">
            <c:if test="${showExtras}">
                <header class="row"><h2>Bộ sưu tập</h2><a href="${store}?section=collections">Xem tất cả ↗︎</a></header>
            </c:if>
            <div class="duo">
                <c:forEach var="cover" items="${covers}">
                    <a href="${store}?section=${fn:toLowerCase(cover.key)}">
                        <c:if test="${cover.value.preview.front > 0}">
                            <img src="${base}/media?id=${cover.value.preview.front}" loading="lazy"
                                 alt="${fn:escapeXml(cover.value.name)}">
                        </c:if>
                        <p class="row"><strong><c:out value="${cover.key}"/> Collection</strong>Khám phá ↗︎</p>
                    </a>
                </c:forEach>
            </div>
        </section>
    </c:if>
    <c:if test="${showExtras}">
        <section class="section container">
            <header class="row"><h2>Bán chạy</h2><a href="${store}?section=best">Xem tất cả ↗︎</a></header>
            <div class="grid">
                <c:set var="area" value="best"/>
                <c:forEach var="product" items="${best}" end="3">
                    <%@ include file="card.jspf" %>
                </c:forEach>
            </div>
            <c:if test="${suggestions}"><p class="note">Gợi ý của MỘC trong khi chưa có doanh số giao thành công.</p></c:if>
        </section>
    </c:if>
</main>
<%@ include file="footer.jspf" %>
