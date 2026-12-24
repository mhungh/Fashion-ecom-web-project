<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="tags.jspf" %>
<div id="lines" data-count="${count}">
    <c:if test="${not empty bagMessage}"><p role="alert"><c:out value="${bagMessage}"/></p></c:if>
    <c:if test="${empty lines}"><p>Giỏ hàng đang trống.</p></c:if>
    <c:forEach var="line" items="${lines}">
        <article class="line">
            <c:choose>
                <c:when test="${line.image > 0}"><img src="${base}/media?id=${line.image}" alt=""></c:when>
                <c:otherwise><span class="no-image">MỘC</span></c:otherwise>
            </c:choose>
            <section>
                <h3><c:out value="${line.product.name}"/></h3>
                <p><c:out value="${line.variant.color}"/> / <c:out value="${line.variant.size}"/></p>
                <p><fmt:formatNumber value="${line.subtotal}" pattern="#,##0.##"/> ₫</p>
                <form class="quantity" action="${store}/bag" method="post">
                    <input type="hidden" name="csrf" value="${csrf}">
                    <input type="hidden" name="variantId" value="${line.variant.id}">
                    <button name="action" value="less" aria-label="Giảm số lượng"
                            ${line.quantity <= 1 ? 'disabled' : ''}>−</button>
                    ${line.quantity}
                    <button name="action" value="add" aria-label="Tăng số lượng"
                            ${line.quantity >= line.variant.available ? 'disabled' : ''}>+</button>
                    <button name="action" value="remove" class="remove">Xóa</button>
                </form>
                <c:if test="${line.quantity > line.variant.available}"><small>Không đủ hàng.</small></c:if>
            </section>
        </article>
    </c:forEach>
</div>
<p id="total"><c:if test="${count > 0}">Tạm tính <fmt:formatNumber value="${total}" pattern="#,##0.##"/> ₫</c:if></p>
