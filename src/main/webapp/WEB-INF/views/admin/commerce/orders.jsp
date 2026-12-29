<%-- Trang JSP trả HTML UTF-8 và không tự tạo session. --%>
<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%-- Khai báo thư viện thẻ JSTL core (tiền tố c). --%>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%-- adminPage để tô đậm mục menu, adminTitle là tiêu đề trang. --%>
<c:set var="adminPage" value="orders"/><c:set var="adminTitle" value="Đơn hàng"/>
<%-- Phần head dùng chung cho các trang quản trị. --%>
<!doctype html><html lang="vi"><head><%@ include file="/WEB-INF/views/fragments/admin-head.jspf" %>
<%-- CSS của luồng đơn hàng. c:url tự thêm context path. --%>
<link rel="stylesheet" href="<c:url value='/assets/css/order-flow.css'/>">
<%-- JavaScript của trang, defer nghĩa là chạy sau khi HTML đã đọc xong. --%>
<script defer src="<c:url value='/assets/js/order-admin.js'/>"></script>
<%-- CSS chung của quản trị. Đóng head. --%>
<link rel="stylesheet" href="<c:url value='/assets/css/admin.css'/>"></head>
<%-- Thanh menu dùng chung. --%>
<body class="admin-body"><%@ include file="/WEB-INF/views/fragments/admin-nav.jspf" %>
<%-- Vùng gốc của trang. Các thuộc tính data- bên dưới gửi cho JavaScript: mã CSRF và địa chỉ các API. --%>
<main class="container" id="admin-main"><div class="order-admin-shell" id="order-admin"
      data-csrf="<c:out value='${csrfToken}'/>"
      data-orders="<c:url value='/api/admin/orders'/>"
      data-shipments="<c:url value='/api/admin/shipments'/>"
      data-payment="<c:url value='/api/admin/payments'/>"
      data-login="<c:url value='/auth/login'/>">
    <%-- Tiêu đề và nút tải lại dữ liệu. --%>
    <div class="order-heading"><div><h1>Đơn hàng</h1></div>
        <button id="refresh-orders" type="button" class="secondary">Làm mới</button></div>
    <%-- Chỗ hiện thông báo kết quả thao tác. aria-live để trình đọc màn hình đọc được. --%>
    <p id="operation-message" class="message" role="status" aria-live="polite" hidden></p>
    <%-- Hiện khi trình duyệt tắt JavaScript. --%>
    <noscript><p class="message error">Cần bật JavaScript để kết nối API quản lý đơn.</p></noscript>
    <%-- Khung danh sách đơn. --%>
    <section class="order-panel" id="order-list">
        <div class="order-filters">
            <%-- Ô lọc theo trạng thái, các lựa chọn do JavaScript thêm vào. --%>
            <label>Trạng thái<select id="status-filter"><option value="">Tất cả trạng thái</option></select></label>
            <%-- Ô tìm theo mã đơn, tên, số điện thoại hoặc ID. --%>
            <label>Tìm đơn<input id="text-filter" type="search" maxlength="100" placeholder="Mã đơn, tên, số điện thoại hoặc ID…"></label>
        </div>
        <%-- Dòng tổng số đơn. --%>
        <p class="order-subtle" id="list-summary" aria-live="polite">Đang tải dữ liệu…</p>
        <%-- Bảng đơn: tiêu đề và các dòng do JavaScript dựng. --%>
        <div class="scroll-table"><table class="account-table order-table stack-table"><thead id="list-head"></thead><tbody id="list-body"></tbody></table></div>
        <%-- Nút chuyển trang. --%>
        <div class="pager" id="list-pager" hidden><button id="list-prev" type="button" class="secondary">Trước</button><span id="list-page"></span><button id="list-next" type="button" class="secondary">Sau</button></div>
    </section>
    <%-- Khung chi tiết một đơn, ban đầu ẩn. --%>
    <section id="record-detail" tabindex="-1" class="order-stack" aria-live="polite" aria-label="Chi tiết" hidden></section>
<%-- Đóng vùng gốc và nội dung chính. --%>
</div></main>
</body></html>
