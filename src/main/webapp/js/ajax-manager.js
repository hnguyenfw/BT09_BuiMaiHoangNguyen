(function () {
    "use strict";

    var root = document.getElementById("ajax-app");
    if (!root) {
        return;
    }

    var catApi = root.getAttribute("data-categories-api");
    var prodApi = root.getAttribute("data-products-api");
    var statusBox = document.getElementById("ajax-status");

    var catTbody = document.getElementById("cat-tbody");
    var catForm = document.getElementById("cat-form");
    var catIdInput = document.getElementById("cat-id");
    var catNameInput = document.getElementById("cat-name");
    var catIconInput = document.getElementById("cat-icon");
    var catResetBtn = document.getElementById("cat-reset");

    var prodTbody = document.getElementById("prod-tbody");
    var prodForm = document.getElementById("prod-form");
    var prodIdInput = document.getElementById("prod-id");
    var prodNameInput = document.getElementById("prod-name");
    var prodPriceInput = document.getElementById("prod-price");
    var prodDescInput = document.getElementById("prod-desc");
    var prodCatSelect = document.getElementById("prod-category-id");
    var prodResetBtn = document.getElementById("prod-reset");

    function notify(msg, isError) {
        statusBox.textContent = msg;
        statusBox.className = "status-banner " + (isError ? "err" : "ok");
    }

    function esc(val) {
        return String(val == null ? "" : val)
            .replace(/&/g, "&amp;")
            .replace(/</g, "&lt;")
            .replace(/>/g, "&gt;")
            .replace(/"/g, "&quot;");
    }

    function populateCategoryDropdown(categories) {
        var current = prodCatSelect.value;
        var opts = ['<option value="">-- Không chọn danh mục --</option>'];
        categories.forEach(function (c) {
            opts.push('<option value="' + esc(c.id) + '">' + esc(c.name) + '</option>');
        });
        prodCatSelect.innerHTML = opts.join("");
        if (current) {
            prodCatSelect.value = current;
        }
    }

    function loadCategories() {
        fetch(catApi, { headers: { "Accept": "application/json" } })
            .then(function (r) { return r.json(); })
            .then(function (items) {
                populateCategoryDropdown(items);
                if (!items.length) {
                    catTbody.innerHTML = '<tr><td colspan="4" class="muted">Chưa có danh mục nào.</td></tr>';
                    return;
                }
                catTbody.innerHTML = items.map(function (c) {
                    return '<tr>' +
                        '<td>#' + esc(c.id) + '</td>' +
                        '<td><strong>' + esc(c.name) + '</strong></td>' +
                        '<td><code>' + esc(c.icon || "-") + '</code></td>' +
                        '<td>' +
                        '<button type="button" class="btn btn-outline" data-edit-cat=\'' + esc(JSON.stringify(c)) + '\'>Sửa</button> ' +
                        '<button type="button" class="btn btn-danger" data-del-cat="' + esc(c.id) + '">Xóa</button>' +
                        '</td></tr>';
                }).join("");
            });
    }

    function loadProducts() {
        fetch(prodApi, { headers: { "Accept": "application/json" } })
            .then(function (r) { return r.json(); })
            .then(function (items) {
                if (!items.length) {
                    prodTbody.innerHTML = '<tr><td colspan="5" class="muted">Chưa có sản phẩm nào.</td></tr>';
                    return;
                }
                prodTbody.innerHTML = items.map(function (p) {
                    var catName = (p.category && p.category.name) ? p.category.name : "-";
                    return '<tr>' +
                        '<td>#' + esc(p.id) + '</td>' +
                        '<td><strong>' + esc(p.name) + '</strong></td>' +
                        '<td><span class="pill">' + esc(catName) + '</span></td>' +
                        '<td class="price-tag">$' + esc(p.price) + '</td>' +
                        '<td>' +
                        '<button type="button" class="btn btn-outline" data-edit-prod=\'' + esc(JSON.stringify(p)) + '\'>Sửa</button> ' +
                        '<button type="button" class="btn btn-danger" data-del-prod="' + esc(p.id) + '">Xóa</button>' +
                        '</td></tr>';
                }).join("");
            });
    }

    catForm.addEventListener("submit", function (e) {
        e.preventDefault();
        var id = catIdInput.value.trim();
        var method = id ? "PUT" : "POST";
        var url = id ? (catApi + "/" + encodeURIComponent(id)) : catApi;
        var payload = { name: catNameInput.value.trim(), icon: catIconInput.value.trim() };

        fetch(url, {
            method: method,
            headers: { "Content-Type": "application/json", "Accept": "application/json" },
            body: JSON.stringify(payload)
        }).then(function (res) {
            return res.json().then(function (body) { return { ok: res.ok, status: res.status, body: body }; });
        }).then(function (result) {
            if (result.ok) {
                notify(method + " Category thành công (#" + result.body.id + ")", false);
                catForm.reset();
                catIdInput.value = "";
                loadCategories();
                loadProducts();
            } else {
                notify("Lỗi Category: " + (result.body.message || result.status), true);
            }
        });
    });

    catResetBtn.addEventListener("click", function () {
        catForm.reset();
        catIdInput.value = "";
    });

    catTbody.addEventListener("click", function (e) {
        var editBtn = e.target.closest("[data-edit-cat]");
        if (editBtn) {
            var c = JSON.parse(editBtn.getAttribute("data-edit-cat"));
            catIdInput.value = c.id;
            catNameInput.value = c.name || "";
            catIconInput.value = c.icon || "";
            return;
        }
        var delBtn = e.target.closest("[data-del-cat]");
        if (delBtn) {
            var id = delBtn.getAttribute("data-del-cat");
            fetch(catApi + "/" + encodeURIComponent(id), { method: "DELETE" })
                .then(function (res) {
                    if (res.ok) {
                        notify("Đã xóa Category #" + id, false);
                        loadCategories();
                        loadProducts();
                    }
                });
        }
    });

    prodForm.addEventListener("submit", function (e) {
        e.preventDefault();
        var id = prodIdInput.value.trim();
        var method = id ? "PUT" : "POST";
        var url = id ? (prodApi + "/" + encodeURIComponent(id)) : prodApi;
        var catVal = prodCatSelect.value;
        var payload = {
            name: prodNameInput.value.trim(),
            price: Number(prodPriceInput.value),
            description: prodDescInput.value.trim(),
            categoryId: catVal ? Number(catVal) : null
        };

        fetch(url, {
            method: method,
            headers: { "Content-Type": "application/json", "Accept": "application/json" },
            body: JSON.stringify(payload)
        }).then(function (res) {
            return res.json().then(function (body) { return { ok: res.ok, status: res.status, body: body }; });
        }).then(function (result) {
            if (result.ok) {
                notify(method + " Product thành công (#" + result.body.id + ")", false);
                prodForm.reset();
                prodIdInput.value = "";
                loadProducts();
            } else {
                notify("Lỗi Product: " + (result.body.message || result.status), true);
            }
        });
    });

    prodResetBtn.addEventListener("click", function () {
        prodForm.reset();
        prodIdInput.value = "";
    });

    prodTbody.addEventListener("click", function (e) {
        var editBtn = e.target.closest("[data-edit-prod]");
        if (editBtn) {
            var p = JSON.parse(editBtn.getAttribute("data-edit-prod"));
            prodIdInput.value = p.id;
            prodNameInput.value = p.name || "";
            prodPriceInput.value = p.price != null ? p.price : "";
            prodDescInput.value = p.description || "";
            prodCatSelect.value = (p.category && p.category.id) ? p.category.id : "";
            return;
        }
        var delBtn = e.target.closest("[data-del-prod]");
        if (delBtn) {
            var id = delBtn.getAttribute("data-del-prod");
            fetch(prodApi + "/" + encodeURIComponent(id), { method: "DELETE" })
                .then(function (res) {
                    if (res.ok) {
                        notify("Đã xóa Product #" + id, false);
                        loadProducts();
                    }
                });
        }
    });

    loadCategories();
    loadProducts();
})();
