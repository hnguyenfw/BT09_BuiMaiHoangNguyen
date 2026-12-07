<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title><spring:message code="app.title"/></title>
    <link rel="stylesheet" href="<c:url value='/resources/css/style.css'/>">
    <link rel="stylesheet" href="<c:url value='/css/mystyles.css'/>">
</head>
<body data-context-path="${pageContext.request.contextPath}">
<header class="site-header">
    <div class="container header-inner">
        <div>
            <span class="badge">XML Context &bull; root-context.xml + servlet-context.xml</span>
            <h1><spring:message code="app.title"/></h1>
            <p class="subtitle"><spring:message code="app.subtitle"/></p>
            <div class="lang-bar">
                <span>i18n:</span>
                <a href="?lang=vi">Tiếng Việt</a>
                <a href="?lang=en">English</a>
            </div>
        </div>
        <nav class="main-nav">
            <a href="<c:url value='/home'/>" class="nav-link active"><spring:message code="nav.dashboard"/></a>
            <a href="<c:url value='/products'/>" class="nav-link"><spring:message code="nav.products"/> (<c:out value="${products.size()}"/>)</a>
            <a href="<c:url value='/products/new'/>" class="nav-link"><spring:message code="nav.addProduct"/></a>
            <a href="<c:url value='/ajax'/>" class="nav-link"><spring:message code="nav.ajax"/></a>
            <a href="<c:url value='/index.html'/>" class="nav-link"><spring:message code="nav.staticHtml"/></a>
        </nav>
    </div>
</header>

<main class="container">
    <section class="arch-grid">
        <article class="card metric-card">
            <h3>ContextLoaderListener</h3>
            <p>Nạp <code>/WEB-INF/spring/root-context.xml</code> (gom <code>xml-data-access-objects.xml</code> &amp; <code>xml-services.xml</code>).</p>
        </article>
        <article class="card metric-card">
            <h3>DispatcherServlet (appServlet)</h3>
            <p>Nạp <code>/WEB-INF/spring/appServlet/servlet-context.xml</code> với <code>&lt;mvc:annotation-driven/&gt;</code> &amp; <code>&lt;mvc:resources/&gt;</code>.</p>
        </article>
        <article class="card metric-card">
            <h3>JSP ViewResolver + i18n + Upload</h3>
            <p>Bảo vệ file <code>.jsp</code> trong <code>/WEB-INF/views/</code>, hỗ trợ đa ngôn ngữ và <code>StandardServletMultipartResolver</code>.</p>
        </article>
    </section>

    <div class="two-col">
        <section class="card">
            <div class="section-head">
                <h2>Danh mục (Model Attribute: categories)</h2>
                <a class="btn btn-outline" href="<c:url value='/ajax'/>">CRUD AJAX đầy đủ &rarr;</a>
            </div>
            <table class="data-table">
                <thead>
                <tr>
                    <th>ID</th>
                    <th>Tên danh mục</th>
                    <th>Icon</th>
                </tr>
                </thead>
                <tbody>
                <c:forEach var="cat" items="${categories}">
                    <tr>
                        <td>#<c:out value="${cat.id}"/></td>
                        <td><strong><c:out value="${cat.name}"/></strong></td>
                        <td><code><c:out value="${cat.icon}"/></code></td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>

            <div class="section-head spaced-top">
                <h2>Sản phẩm nổi bật</h2>
                <div>
                    <a class="btn btn-primary" href="<c:url value='/products/new'/>">+ Form @ModelAttribute</a>
                    <a class="btn btn-outline" href="<c:url value='/products'/>">Tất cả &rarr;</a>
                </div>
            </div>
            <ul class="item-list">
                <c:forEach var="p" items="${products}">
                    <li>
                        <div>
                            <a href="<c:url value='/products/${p.id}'/>" class="item-link"><c:out value="${p.name}"/></a>
                            <span class="muted">
                                <c:if test="${not empty p.category}">&bull; <c:out value="${p.category.name}"/></c:if>
                            </span>
                        </div>
                        <span class="price-tag">$<c:out value="${p.price}"/></span>
                    </li>
                </c:forEach>
            </ul>
        </section>

        <section class="card" id="rest-console" data-api-url="<c:url value='/api/v1/categories'/>">
            <div class="section-head">
                <h2>Quick RESTful API Console</h2>
                <button type="button" id="btn-refresh-categories" class="btn btn-outline">Reload GET</button>
            </div>

            <form id="category-create-form" class="api-form">
                <div class="form-row">
                    <div class="form-field">
                        <label for="cat-name">Tên danh mục *</label>
                        <input type="text" id="cat-name" name="name" placeholder="Ví dụ: Giày Thể Thao" required>
                    </div>
                    <div class="form-field">
                        <label for="cat-icon">Icon</label>
                        <input type="text" id="cat-icon" name="icon" placeholder="category/shoes.png">
                    </div>
                </div>
                <button type="submit" class="btn btn-primary">POST /api/v1/categories</button>
            </form>

            <form id="category-search-form" class="api-form inline-search">
                <input type="text" id="search-name" placeholder="Tìm theo tên: GET /search?name=...">
                <button type="submit" class="btn btn-outline">Tìm</button>
            </form>

            <div id="api-status" class="status-banner" aria-live="polite">Sẵn sàng gửi AJAX request.</div>

            <table class="data-table">
                <thead>
                <tr>
                    <th>ID</th>
                    <th>Tên</th>
                    <th>Icon</th>
                    <th>Thao tác</th>
                </tr>
                </thead>
                <tbody id="ajax-category-tbody"></tbody>
            </table>

            <details class="json-drawer">
                <summary>JSON Payload gần nhất</summary>
                <pre id="json-preview">{}</pre>
            </details>
        </section>
    </div>
</main>

<script src="<c:url value='/resources/js/main.js'/>"></script>
</body>
</html>
