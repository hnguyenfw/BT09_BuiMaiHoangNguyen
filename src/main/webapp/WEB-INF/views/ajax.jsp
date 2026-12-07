<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Quản trị AJAX CRUD &bull; Categories &amp; Products</title>
    <link rel="stylesheet" href="<c:url value='/resources/css/style.css'/>">
    <link rel="stylesheet" href="<c:url value='/css/mystyles.css'/>">
</head>
<body>
<header class="site-header">
    <div class="container header-inner">
        <div>
            <span class="badge">RESTful API + AJAX CRUD</span>
            <h1>Quản trị Danh mục &amp; Sản phẩm bằng AJAX</h1>
            <p class="subtitle">Giao tiếp trực tiếp với <code>/api/v1/categories</code> và <code>/api/v1/products</code></p>
        </div>
        <nav class="main-nav">
            <a href="<c:url value='/home'/>" class="nav-link">&larr; Trang chủ</a>
            <a href="<c:url value='/products'/>" class="nav-link">Sản phẩm (JSP)</a>
        </nav>
    </div>
</header>

<main class="container" id="ajax-app"
      data-categories-api="<c:url value='/api/v1/categories'/>"
      data-products-api="<c:url value='/api/v1/products'/>">

    <div id="ajax-status" class="status-banner">Sẵn sàng thực hiện CRUD qua RESTful JSON API.</div>

    <div class="two-col">
        <section class="card">
            <h2>1. CRUD Category (AJAX)</h2>
            <form id="cat-form" class="api-form form-stack">
                <input type="hidden" id="cat-id">
                <div class="form-row">
                    <div class="form-field">
                        <label for="cat-name">Tên Category *</label>
                        <input type="text" id="cat-name" required placeholder="Nhập tên danh mục">
                    </div>
                    <div class="form-field">
                        <label for="cat-icon">Icon</label>
                        <input type="text" id="cat-icon" placeholder="category/icon.png">
                    </div>
                </div>
                <div class="detail-actions">
                    <button type="submit" class="btn btn-primary">Lưu Category (POST / PUT)</button>
                    <button type="button" id="cat-reset" class="btn btn-outline">Làm mới</button>
                </div>
            </form>

            <table class="data-table">
                <thead>
                <tr>
                    <th>ID</th>
                    <th>Tên</th>
                    <th>Icon</th>
                    <th>Thao tác</th>
                </tr>
                </thead>
                <tbody id="cat-tbody"></tbody>
            </table>
        </section>

        <section class="card">
            <h2>2. CRUD Product (AJAX)</h2>
            <form id="prod-form" class="api-form form-stack">
                <input type="hidden" id="prod-id">
                <div class="form-row">
                    <div class="form-field">
                        <label for="prod-name">Tên Sản phẩm *</label>
                        <input type="text" id="prod-name" required placeholder="Nhập tên sản phẩm">
                    </div>
                    <div class="form-field">
                        <label for="prod-price">Giá (USD) *</label>
                        <input type="number" step="0.01" id="prod-price" class="form-control" required placeholder="49.99">
                    </div>
                </div>
                <div class="form-row">
                    <div class="form-field">
                        <label for="prod-category-id">Danh mục</label>
                        <select id="prod-category-id" class="form-control"></select>
                    </div>
                    <div class="form-field">
                        <label for="prod-desc">Mô tả</label>
                        <input type="text" id="prod-desc" placeholder="Mô tả ngắn">
                    </div>
                </div>
                <div class="detail-actions">
                    <button type="submit" class="btn btn-primary">Lưu Product (POST / PUT)</button>
                    <button type="button" id="prod-reset" class="btn btn-outline">Làm mới</button>
                </div>
            </form>

            <table class="data-table">
                <thead>
                <tr>
                    <th>ID</th>
                    <th>Sản phẩm</th>
                    <th>Danh mục</th>
                    <th>Giá</th>
                    <th>Thao tác</th>
                </tr>
                </thead>
                <tbody id="prod-tbody"></tbody>
            </table>
        </section>
    </div>
</main>

<script src="<c:url value='/js/ajax-manager.js'/>"></script>
</body>
</html>
