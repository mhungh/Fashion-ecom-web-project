<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Tồn kho</title>
</head>
<body>
<main>
    <h1>Tồn kho</h1>
    <p>Vai trò: <c:out value="${requestScope.staffRole}"/></p>
    <c:choose>
        <c:when test="${empty requestScope.stock}">
            <p>Quản lý kho chưa có mặt hàng nào.</p>
        </c:when>
        <c:otherwise>
            <table>
                <thead>
                    <tr>
                        <th scope="col">SKU</th>
                        <th scope="col">Trong kho</th>
                        <th scope="col">Đã giữ</th>
                        <th scope="col">Còn bán được</th>
                    </tr>
                </thead>
                <tbody>
                    <c:forEach var="item" items="${requestScope.stock}">
                        <tr>
                            <th scope="row"><c:out value="${item.sku}"/></th>
                            <td>${item.onHand}</td>
                            <td>${item.reserved}</td>
                            <td>${item.available}</td>
                        </tr>
                    </c:forEach>
                </tbody>
            </table>
        </c:otherwise>
    </c:choose>
</main>
</body>
</html>
