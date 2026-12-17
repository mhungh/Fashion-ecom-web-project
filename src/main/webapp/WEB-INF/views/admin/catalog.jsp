<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html><html lang="vi"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Quản trị catalog</title>
<link rel="stylesheet" href="<c:url value='/assets/css/catalog.css'/>">
<link rel="stylesheet" href="<c:url value='/assets/css/catalog-admin.css'/>">
<script defer src="<c:url value='/assets/js/catalog-admin.js'/>"></script></head>
<body>
<header class="site-header"><a class="brand" href="<c:url value='/api/admin/catalog/view'/>">FASHION STORE / ADMIN</a><nav><a href="<c:url value='/api/admin/home'/>">Khu vực Staff</a> · <a href="<c:url value='/store/catalog'/>">Cửa hàng</a> · <a href="<c:url value='/api/admin/inventory/view'/>">Tồn kho</a></nav></header>
<main id="admin-catalog" class="container admin" data-base="<c:url value='/api/admin/'/>" data-csrf="<c:out value='${csrfToken}'/>">
<h1>Quản trị catalog</h1><p id="status" role="status" aria-live="polite"></p>
<div class="admin-grid">
<section class="panel"><h2>Danh mục</h2><div id="category-list" class="record-list"></div>
<form id="category-form"><input type="hidden" name="id"><label>Tên danh mục<input name="name" maxlength="150" required></label>
<label class="check"><input type="checkbox" name="active" checked>Hiện trong bộ lọc</label><div class="actions"><button>Lưu danh mục</button><button type="reset" class="secondary">Tạo mới</button></div></form></section>
<section class="panel"><h2>Sản phẩm</h2><div id="product-list" class="record-list"></div><div class="actions"><button type="button" id="prev" class="secondary">Trước</button><span id="page-number">1</span><button type="button" id="next" class="secondary">Sau</button></div>
<form id="product-form"><input type="hidden" name="id"><label>Danh mục<select name="categoryId" required></select></label>
<label>Tên sản phẩm<input name="name" maxlength="255" required></label><label>Mô tả<textarea name="description" rows="3" maxlength="10000"></textarea></label>
<label class="check"><input type="checkbox" name="active">Đang bán (cần biến thể active)</label>
<div class="actions"><button>Lưu sản phẩm</button><button type="reset" class="secondary">Tạo mới</button></div></form></section>
</div>
<section class="panel" id="product-editor" hidden><h2 id="selected-title"></h2>
<div class="admin-grid">
<section><h3>Biến thể size / màu</h3><div id="variant-list" class="record-list"></div>
<form id="variant-form-admin"><input type="hidden" name="id"><label>SKU (không sửa sau tạo)<input name="sku" maxlength="100" required pattern="[A-Za-z0-9][A-Za-z0-9._-]{0,99}"></label>
<label>Tên biến thể<input name="variantName" maxlength="255" required></label><div class="two"><label>Size<input name="size" maxlength="100" required></label><label>Màu<input name="color" maxlength="100" required></label></div>
<label>Giá (₫)<input name="price" type="text" inputmode="decimal" required pattern="[0-9]{1,17}(\.[0-9]{1,2})?"></label><label class="check"><input type="checkbox" name="active" checked>Cho phép bán</label>
<p class="note">SKU mới có tồn bằng 0; nhập tồn tại trang Tồn kho.</p><div class="actions"><button>Lưu biến thể</button><button type="reset" class="secondary">Tạo mới</button></div></form>
</section>
<section><h3>Ảnh sản phẩm</h3><div id="image-list" class="record-list"></div>
<form id="image-form"><input type="hidden" name="id"><label>URL ảnh HTTPS<input name="imageUrl" type="url" maxlength="2048" required placeholder="https://…"></label>
<label>Thứ tự<input name="sortOrder" type="number" min="0" max="2147483647" value="0" required></label><label class="check"><input type="checkbox" name="primary">Ảnh đại diện</label><div class="actions"><button>Lưu ảnh</button><button type="reset" class="secondary">Tạo mới</button></div></form></section>
</div></section>
</main></body></html>
