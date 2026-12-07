<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Danh sách Sản phẩm &bull; Spring MVC</title>
    <link rel="stylesheet" href="<c:url value='/resources/css/style.css'/>">
    <link rel="stylesheet" href="<c:url value='/css/mystyles.css'/>">
</head>
<body>
<header class="site-header">
    <div class="container header-inner">
        <div>
            <span class="badge">MVC @Controller &bull; @RequestParam</span>
            <h1>Danh sách Sản phẩm</h1>
            <p class="subtitle">Phân giải bởi <code>InternalResourceViewResolver</code> &rarr; <code>/WEB-INF/views/product-list.jsp</code></p>
        </div>
        <nav class="main-nav">
            <a href="<c:url value='/home'/>" class="nav-link">&larr; Trang chủ</a>
            <a href="<c:url value='/products/new'/>" class="nav-link active">+ Thêm Sản phẩm</a>
            <a href="<c:url value='/ajax'/>" class="nav-link">Quản trị AJAX</a>
        </nav>
    </div>
</header>

<main class="container">
    <section class="card">
        <div class="section-head">
            <h2>Tất cả Sản phẩm (<c:out value="${products.size()}"/>)</h2>
            <form method="get" action="<c:url value='/products'/>" class="inline-search">
                <input type="text" name="keyword" value="<c:out value='${keyword}'/>" placeholder="Lọc theo tên (@RequestParam)...">
                <button type="submit" class="btn btn-outline">Tìm kiếm</button>
            </form>
        </div>

        <table class="data-table">
            <thead>
            <tr>
                <th>ID</th>
                <th>Tên sản phẩm</th>
                <th>Danh mục</th>
                <th>Giá</th>
                <th>Thao tác</th>
            </tr>
            </thead>
            <tbody>
            <c:forEach var="p" items="${products}">
                <tr>
                    <td>#<c:out value="${p.id}"/></td>
                    <td><strong><c:out value="${p.name}"/></strong></td>
                    <td>
                        <c:choose>
                            <c:when test="${not empty p.category}">
                                <span class="pill"><c:out value="${p.category.name}"/></span>
                            </c:when>
                            <c:otherwise><span class="muted">Chưa phân loại</span></c:otherwise>
                        </c:choose>
                    </td>
                    <td class="price-tag">$<c:out value="${p.price}"/></td>
                    <td>
                        <a class="btn btn-outline" href="<c:url value='/products/${p.id}'/>">Chi tiết</a>
                        <a class="btn btn-outline" href="<c:url value='/products/edit/${p.id}'/>">Sửa</a>
                    </td>
                </tr>
            </c:forEach>
            <c:if test="${empty products}">
                <tr>
                    <td colspan="5" class="muted">Không tìm thấy sản phẩm phù hợp.</td>
                </tr>
            </c:if>
            </tbody>
        </table>
    </section>
</main>
</body>
</html>
