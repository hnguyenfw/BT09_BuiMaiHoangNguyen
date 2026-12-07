<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="form" uri="http://www.springframework.org/tags/form" %>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Biểu mẫu Sản phẩm &bull; @ModelAttribute</title>
    <link rel="stylesheet" href="<c:url value='/resources/css/style.css'/>">
    <link rel="stylesheet" href="<c:url value='/css/mystyles.css'/>">
</head>
<body>
<header class="site-header">
    <div class="container header-inner">
        <div>
            <span class="badge">@ModelAttribute + MultipartResolver</span>
            <h1><c:out value="${empty productForm.id ? 'Thêm Sản phẩm mới' : 'Cập nhật Sản phẩm'}"/></h1>
            <p class="subtitle">Liên kết dữ liệu HTML Form vào DTO <code>ProductForm</code> kèm tải tệp ảnh</p>
        </div>
        <nav class="main-nav">
            <a href="<c:url value='/products'/>" class="nav-link">&larr; Danh sách Sản phẩm</a>
        </nav>
    </div>
</header>

<main class="container">
    <section class="card detail-card">
        <c:url var="saveUrl" value="/products/save"/>
        <form:form action="${saveUrl}" method="post" modelAttribute="productForm" enctype="multipart/form-data" cssClass="form-stack">
            <form:hidden path="id"/>
            <form:hidden path="image"/>

            <div class="form-field">
                <label for="name">Tên sản phẩm *</label>
                <form:input path="name" id="name" cssClass="form-control" placeholder="Nhập tên sản phẩm..."/>
                <form:errors path="name" cssClass="field-error"/>
            </div>

            <div class="form-row">
                <div class="form-field">
                    <label for="price">Đơn giá (USD) *</label>
                    <form:input path="price" id="price" type="number" step="0.01" cssClass="form-control"/>
                    <form:errors path="price" cssClass="field-error"/>
                </div>
                <div class="form-field">
                    <label for="categoryId">Danh mục</label>
                    <form:select path="categoryId" id="categoryId" cssClass="form-control">
                        <form:option value="" label="-- Chọn danh mục --"/>
                        <form:options items="${categories}" itemValue="id" itemLabel="name"/>
                    </form:select>
                </div>
            </div>

            <div class="form-field">
                <label for="description">Mô tả chi tiết</label>
                <form:textarea path="description" id="description" rows="3" cssClass="form-control"/>
            </div>

            <div class="form-field">
                <label for="imageFile">Tải ảnh sản phẩm (MultipartFile - tùy chọn)</label>
                <input type="file" id="imageFile" name="imageFile" class="form-control" accept="image/*">
            </div>

            <div class="detail-actions">
                <button type="submit" class="btn btn-primary">Lưu Sản phẩm</button>
                <a href="<c:url value='/products'/>" class="btn btn-outline">Hủy</a>
            </div>
        </form:form>
    </section>
</main>
</body>
</html>
