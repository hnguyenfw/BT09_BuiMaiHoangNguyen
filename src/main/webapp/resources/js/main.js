(function () {
    "use strict";

    var consoleRoot = document.getElementById("rest-console");
    if (!consoleRoot) {
        return;
    }

    var baseAttr = consoleRoot.getAttribute("data-api-url");
    var ctxPath = document.body.getAttribute("data-context-path") || "";
    var apiBase = (baseAttr && baseAttr.length > 0)
        ? baseAttr.replace(/\/$/, "")
        : (ctxPath ? ctxPath + "/api/v1/categories" : "api/v1/categories");

    var tbody = document.getElementById("ajax-category-tbody");
    var statusBanner = document.getElementById("api-status");
    var jsonPreview = document.getElementById("json-preview");
    var createForm = document.getElementById("category-create-form");
    var searchForm = document.getElementById("category-search-form");
    var refreshBtn = document.getElementById("btn-refresh-categories");

    function updateStatus(text, isError) {
        statusBanner.textContent = text;
        statusBanner.className = "status-banner " + (isError ? "err" : "ok");
    }

    function showJson(payload) {
        jsonPreview.textContent = JSON.stringify(payload, null, 2);
    }

    function escapeHtml(raw) {
        return String(raw == null ? "" : raw)
            .replace(/&/g, "&amp;")
            .replace(/</g, "&lt;")
            .replace(/>/g, "&gt;")
            .replace(/"/g, "&quot;");
    }

    function renderRows(items) {
        if (!Array.isArray(items) || items.length === 0) {
            tbody.innerHTML = '<tr><td colspan="4" class="muted">No matching categories returned.</td></tr>';
            return;
        }
        tbody.innerHTML = items.map(function (item) {
            return '<tr>' +
                '<td>#' + escapeHtml(item.id) + '</td>' +
                '<td><strong>' + escapeHtml(item.name) + '</strong></td>' +
                '<td><code>' + escapeHtml(item.icon || "-") + '</code></td>' +
                '<td><button type="button" class="btn btn-danger" data-delete-id="' + escapeHtml(item.id) + '">DELETE</button></td>' +
                '</tr>';
        }).join("");
    }

    function loadCategories() {
        fetch(apiBase, { headers: { "Accept": "application/json" } })
            .then(function (res) {
                return res.json().then(function (data) {
                    return { status: res.status, ok: res.ok, data: data };
                });
            })
            .then(function (result) {
                showJson(result.data);
                if (result.ok) {
                    renderRows(result.data);
                    updateStatus("GET " + apiBase + " -> HTTP " + result.status + " (" + result.data.length + " items)", false);
                } else {
                    updateStatus("GET failed with HTTP " + result.status, true);
                }
            })
            .catch(function (err) {
                updateStatus("Network error: " + err.message, true);
            });
    }

    createForm.addEventListener("submit", function (event) {
        event.preventDefault();
        var nameInput = document.getElementById("cat-name");
        var iconInput = document.getElementById("cat-icon");
        var payload = {
            name: nameInput.value.trim(),
            icon: iconInput.value.trim()
        };

        fetch(apiBase, {
            method: "POST",
            headers: {
                "Content-Type": "application/json",
                "Accept": "application/json"
            },
            body: JSON.stringify(payload)
        })
            .then(function (res) {
                return res.json().then(function (data) {
                    return { status: res.status, ok: res.ok, data: data };
                });
            })
            .then(function (result) {
                showJson(result.data);
                if (result.ok) {
                    nameInput.value = "";
                    iconInput.value = "";
                    updateStatus("POST " + apiBase + " -> HTTP " + result.status + " Created #" + result.data.id, false);
                    loadCategories();
                } else {
                    var msg = (result.data && result.data.message) ? result.data.message : ("HTTP " + result.status);
                    updateStatus("Validation / Error: " + msg, true);
                }
            })
            .catch(function (err) {
                updateStatus("POST failed: " + err.message, true);
            });
    });

    searchForm.addEventListener("submit", function (event) {
        event.preventDefault();
        var term = document.getElementById("search-name").value.trim();
        if (!term) {
            loadCategories();
            return;
        }
        var url = apiBase + "/search?name=" + encodeURIComponent(term);
        fetch(url, { headers: { "Accept": "application/json" } })
            .then(function (res) {
                return res.json().then(function (data) {
                    return { status: res.status, ok: res.ok, data: data };
                });
            })
            .then(function (result) {
                showJson(result.data);
                if (result.ok && result.data && result.data.body) {
                    renderRows([result.data.body]);
                    updateStatus("GET /search -> HTTP " + result.status + ": " + result.data.message, false);
                } else {
                    renderRows([]);
                    var msg = (result.data && result.data.message) ? result.data.message : "Not found";
                    updateStatus("GET /search -> HTTP " + result.status + ": " + msg, true);
                }
            })
            .catch(function (err) {
                updateStatus("Search error: " + err.message, true);
            });
    });

    tbody.addEventListener("click", function (event) {
        var btn = event.target.closest("[data-delete-id]");
        if (!btn) {
            return;
        }
        var id = btn.getAttribute("data-delete-id");
        fetch(apiBase + "/" + encodeURIComponent(id), { method: "DELETE" })
            .then(function (res) {
                if (res.status === 204 || res.ok) {
                    showJson({ deletedId: Number(id), status: res.status });
                    updateStatus("DELETE " + apiBase + "/" + id + " -> HTTP " + res.status, false);
                    loadCategories();
                } else {
                    return res.json().then(function (errBody) {
                        showJson(errBody);
                        updateStatus("DELETE failed: " + (errBody.message || res.status), true);
                    });
                }
            })
            .catch(function (err) {
                updateStatus("DELETE error: " + err.message, true);
            });
    });

    refreshBtn.addEventListener("click", loadCategories);
    loadCategories();
})();
