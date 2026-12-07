<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title><c:out value="${product.name}"/> &bull; Chi tiết Sản phẩm</title>
    <link rel="stylesheet" href="<c:url value='/resources/css/style.css'/>">
    <link rel="stylesheet" href="<c:url value='/css/mystyles.css'/>">
</head>
<body>
<header class="site-header">
    <div class="container header-inner">
        <div>
            <span class="badge">GET /products/<c:out value="${product.id}"/> &bull; @PathVariable</span>
            <h1><c:out value="${product.name}"/></h1>
            <p class="subtitle">Hiển thị bởi <code>/WEB-INF/views/product-detail.jsp</code></p>
        </div>
        <nav class="main-nav">
            <a href="<c:url value='/home'/>" class="nav-link">Trang chủ</a>
            <a href="<c:url value='/products'/>" class="nav-link">&larr; Danh sách Sản phẩm</a>
        </nav>
    </div>
</header>

<main class="container">
    <article class="card detail-card">
        <div class="section-head">
            <div>
                <span class="muted">Mã sản phẩm #<c:out value="${product.id}"/></span>
                <h2><c:out value="${product.name}"/></h2>
            </div>
            <span class="price-large">$<c:out value="${product.price}"/></span>
        </div>

        <dl class="detail-meta">
            <div>
                <dt>ID</dt>
                <dd>#<c:out value="${product.id}"/></dd>
            </div>
            <div>
                <dt>Danh mục</dt>
                <dd>
                    <c:choose>
                        <c:when test="${not empty product.category}">
                            <c:out value="${product.category.name}"/>
                        </c:when>
                        <c:otherwise>Chưa gán</c:otherwise>
                    </c:choose>
                </dd>
            </div>
            <div>
                <dt>Tệp hình ảnh</dt>
                <dd><code><c:out value="${not empty product.image ? product.image : '/images/placeholder.svg'}"/></code></dd>
            </div>
        </dl>

        <div class="detail-description">
            <h3>Mô tả</h3>
            <p><c:out value="${product.description}"/></p>
        </div>

        <div class="detail-actions">
            <a href="<c:url value='/products/edit/${product.id}'/>" class="btn btn-primary">Chỉnh sửa (@ModelAttribute)</a>
            <a href="<c:url value='/products'/>" class="btn btn-outline">&larr; Quay lại danh sách</a>
        </div>
    </article>
</main>
</body>
</html>
