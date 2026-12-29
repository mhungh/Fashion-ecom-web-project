<%-- Trang JSP trả HTML UTF-8, không tự tạo session. --%>
<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%-- Thư viện thẻ JSTL core. --%>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%-- Mục menu đang chọn và tiêu đề. --%>
<c:set var="adminPage" value="shipments"/><c:set var="adminTitle" value="Vận chuyển"/>
<%-- Phần head dùng chung. --%>
<!doctype html><html lang="vi"><head><%@ include file="/WEB-INF/views/fragments/admin-head.jspf" %>
<%-- CSS bảng và khung. --%>
<link rel="stylesheet" href="<c:url value='/assets/css/order-flow.css'/>">
<%-- Nạp trước để dùng lại nhãn trạng thái và hàm gọi API. --%>
<script defer src="<c:url value='/assets/js/order-admin.js'/>"></script>
<%-- Nút thao tác của trang vận chuyển. --%>
<script defer src="<c:url value='/assets/js/shipment-admin.js'/>"></script>
<%-- CSS quản trị. --%>
<link rel="stylesheet" href="<c:url value='/assets/css/admin.css'/>"></head>
<%-- Menu dùng chung. --%>
<body class="admin-body"><%@ include file="/WEB-INF/views/fragments/admin-nav.jspf" %>
<%-- Gửi địa chỉ API và mã CSRF cho JavaScript qua data-. --%>
<main class="container" id="admin-main" data-api="<c:url value='/api/admin/shipments'/>" data-csrf="<c:out value='${csrfToken}'/>">
<%-- Tiêu đề và chỗ hiện thông báo. --%>
<h1>Vận chuyển</h1><p id="shipment-message" class="message" role="status" hidden></p>
<%-- Chỉ hiện khung chi tiết khi đang mở một vận đơn. Đặt biến s cho gọn. --%>
<c:if test="${not empty detail}"><c:set var="s" value="${detail.shipment}"/>
<%-- Khung vận đơn đang xem. --%>
<section class="order-panel shipment-detail" aria-label="Vận đơn đang xem">
<%-- Mã vận đơn, mã đơn và nhãn trạng thái tiếng Việt. --%>
<div class="section-heading"><h2>Vận đơn <c:out value="${s.trackingNumber}"/> · Đơn <c:out value="${s.orderNumber}"/></h2><span class="order-badge" data-state="${s.status}">${s.status.label}</span></div>
<%-- Đơn vị vận chuyển và người nhận. --%>
<p><c:out value="${s.carrier}"/> · Người nhận <strong><c:out value="${s.recipientName}"/></strong></p>
<%-- Tiêu đề bảng hàng cần đóng gói. --%>
<div class="scroll-table"><table class="account-table stack-table"><thead><tr><th>Hàng cần đóng gói</th><th>SKU</th><th>Màu / cỡ</th><th class="num">Số lượng</th></tr></thead><tbody>
<%-- Mỗi dòng hàng: tên, SKU, màu/cỡ, số lượng. --%>
<c:forEach var="i" items="${detail.items}"><tr><td data-label="Sản phẩm"><c:out value="${i.productName}"/></td><td data-label="SKU"><c:out value="${i.sku}"/></td><td data-label="Màu / cỡ"><c:out value="${i.color}"/> / <c:out value="${i.size}"/></td><td class="num" data-label="Số lượng"><strong>${i.quantity}</strong></td></tr></c:forEach></tbody></table></div>
<%-- Form ghi chú. data-id và data-status cho JavaScript biết vận đơn nào, đang ở bước nào. --%>
<form id="shipment-command" class="order-command" data-id="${s.id}" data-status="${s.status}"><label>Ghi chú (không bắt buộc)<input name="reason" maxlength="500"></label><div class="order-actions"></div></form>
</section></c:if>
<%-- Form lọc theo trạng thái và tìm kiếm. --%>
<section class="order-panel"><form class="toolbar" id="shipment-filter" method="get" action="<c:url value='/api/admin/shipments/view'/>"><label>Trạng thái<select name="status"><option value="">Tất cả</option><c:forEach var="x" items="${statuses}"><option value="${x}" <c:if test="${param.status eq x.name}">selected</c:if>>${x.label}</option></c:forEach></select></label><label>Tìm<input name="q" type="search" maxlength="100" value="<c:out value='${param.q}'/>" placeholder="Mã vận đơn, mã đơn, người nhận…"></label><button type="submit">Tìm</button></form>
<%-- Tổng số vận đơn. --%>
<p class="order-subtle">${list.total} vận đơn</p>
<%-- Tiêu đề bảng danh sách vận đơn. --%>
<div class="scroll-table"><table class="account-table stack-table"><thead><tr><th>Vận đơn</th><th>Đơn hàng</th><th>Trạng thái</th><th>Cập nhật</th><th></th></tr></thead><tbody id="shipment-rows">
<%-- Mỗi vận đơn một dòng, dòng đang mở được tô. Liên kết 'Mở' giữ nguyên bộ lọc và số trang. --%>
<c:forEach var="x" items="${list.rows}"><tr data-status="${x.status}" <c:if test="${not empty detail and detail.shipment.id eq x.id}">class="is-open"</c:if>><td data-label="Vận đơn"><strong><c:out value="${x.trackingNumber}"/></strong><small class="order-block"><c:out value="${x.carrier}"/></small></td><td data-label="Đơn hàng"><c:out value="${x.orderNumber}"/><small class="order-block"><c:out value="${x.recipientName}"/></small></td><td data-label="Trạng thái"><span class="order-badge" data-state="${x.status}">${x.status.label}</span></td><td data-label="Cập nhật">${x.updatedAtDisplay}</td><td><a class="secondary" href="<c:url value='/api/admin/shipments/view'><c:param name='q' value='${param.q}'/><c:param name='status' value='${param.status}'/><c:param name='page' value='${list.page}'/><c:param name='id' value='${x.id}'/></c:url>">Mở</a></td></tr></c:forEach>
<%-- Câu báo khi không có kết quả. --%>
</tbody></table></div><c:if test="${empty list.rows}"><p class="empty">Không có vận đơn phù hợp.</p></c:if>
<%-- Phân trang, giữ nguyên bộ lọc. --%>
<c:if test="${list.pages gt 1}"><nav class="pager" aria-label="Phân trang"><c:if test="${list.page gt 1}"><a class="secondary" href="<c:url value='/api/admin/shipments/view'><c:param name='q' value='${param.q}'/><c:param name='status' value='${param.status}'/><c:param name='page' value='${list.page-1}'/></c:url>">Trước</a></c:if><span>Trang ${list.page} / ${list.pages}</span><c:if test="${list.page lt list.pages}"><a class="secondary" href="<c:url value='/api/admin/shipments/view'><c:param name='q' value='${param.q}'/><c:param name='status' value='${param.status}'/><c:param name='page' value='${list.page+1}'/></c:url>">Sau</a></c:if></nav></c:if></section></main></body></html>
