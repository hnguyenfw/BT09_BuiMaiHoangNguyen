/**
 * GraphQL + Thymeleaf 3.1 Vanilla JS AJAX Client (/js/graphql-app.js)
 * Drives both /thymeleaf/home (#graphql-home-app) and /thymeleaf/manage (#graphql-manage-app).
 */
(function () {
    'use strict';

    const appRoot = document.getElementById('graphql-home-app') || document.getElementById('graphql-manage-app');
    if (!appRoot) {
        return;
    }

    const isHomePage = appRoot.id === 'graphql-home-app';
    const graphqlUrl = appRoot.getAttribute('data-graphql-url') || '/graphql';
    const contextBase = graphqlUrl.replace(/\/graphql\/?$/, '');
    const placeholderImg = appRoot.getAttribute('data-placeholder-img') || (contextBase + '/images/placeholder.svg');
    const homePageUrl = appRoot.getAttribute('data-home-url') || (contextBase + '/thymeleaf/home');

    // =========================================================================
    // Exact GraphQL Operations matching src/main/resources/graphql/schema.graphqls
    // =========================================================================
    const GQL = {
        CATEGORIES: `query AllCategories {
  categories {
    id
    name
    icon
  }
}`,
        PRODUCTS_SORTED_PRICE_ASC: `query ProductsSortedByPriceAsc {
  productsSortedByPriceAsc {
    id
    name
    price
    description
    image
    category {
      id
      name
      icon
    }
  }
}`,
        PRODUCTS_BY_CATEGORY: `query ProductsByCategory($categoryId: ID!) {
  productsByCategory(categoryId: $categoryId) {
    id
    name
    price
    description
    image
    category {
      id
      name
      icon
    }
  }
}`,
        PRODUCTS_PAGE: `query ProductsPage($keyword: String, $categoryId: ID, $page: Int, $size: Int, $sortDir: String) {
  productsPage(keyword: $keyword, categoryId: $categoryId, page: $page, size: $size, sortDir: $sortDir) {
    items {
      id
      name
      price
      description
      image
      category {
        id
        name
        icon
      }
    }
    page
    size
    totalElements
    totalPages
    hasNext
    hasPrevious
  }
}`,
        CATEGORIES_PAGE: `query CategoriesPage($keyword: String, $page: Int, $size: Int) {
  categoriesPage(keyword: $keyword, page: $page, size: $size) {
    items {
      id
      name
      icon
    }
    page
    size
    totalElements
    totalPages
    hasNext
    hasPrevious
  }
}`,
        CREATE_CATEGORY: `mutation CreateCategory($input: CategoryInput!) {
  createCategory(input: $input) {
    id
    name
    icon
  }
}`,
        UPDATE_CATEGORY: `mutation UpdateCategory($id: ID!, $input: CategoryInput!) {
  updateCategory(id: $id, input: $input) {
    id
    name
    icon
  }
}`,
        DELETE_CATEGORY: `mutation DeleteCategory($id: ID!) {
  deleteCategory(id: $id)
}`,
        CREATE_PRODUCT: `mutation CreateProduct($input: ProductInput!) {
  createProduct(input: $input) {
    id
    name
    price
    description
    image
    category {
      id
      name
      icon
    }
  }
}`,
        UPDATE_PRODUCT: `mutation UpdateProduct($id: ID!, $input: ProductInput!) {
  updateProduct(id: $id, input: $input) {
    id
    name
    price
    description
    image
    category {
      id
      name
      icon
    }
  }
}`,
        DELETE_PRODUCT: `mutation DeleteProduct($id: ID!) {
  deleteProduct(id: $id)
}`
    };

    // =========================================================================
    // Application State
    // =========================================================================
    const state = {
        categories: [],
        home: {
            mode: 'price-asc', // 'price-asc' | 'category'
            selectedCategoryId: '',
            selectedCategoryName: '',
            viewMode: 'cards', // 'cards' | 'table'
            items: []
        },
        productsPage: {
            keyword: '',
            categoryId: '',
            sortDir: 'asc',
            page: 0,
            size: 5
        },
        categoriesPage: {
            keyword: '',
            page: 0,
            size: 5
        },
        pendingDelete: null // { type: 'product' | 'category', id: string, name: string }
    };

    const usdFormatter = new Intl.NumberFormat('en-US', {
        style: 'currency',
        currency: 'USD',
        minimumFractionDigits: 2,
        maximumFractionDigits: 2
    });

    // =========================================================================
    // Safe DOM Creation & Formatting Helpers (XSS-Safe)
    // =========================================================================
    function el(tag, attrs, ...children) {
        const node = document.createElement(tag);
        if (attrs) {
            Object.entries(attrs).forEach(([key, val]) => {
                if (val === null || val === undefined || val === false) {
                    return;
                }
                if (key === 'className') {
                    node.className = String(val);
                } else if (key === 'dataset' && typeof val === 'object') {
                    Object.entries(val).forEach(([dKey, dVal]) => {
                        if (dVal !== null && dVal !== undefined) {
                            node.dataset[dKey] = String(dVal);
                        }
                    });
                } else if (key.startsWith('on') && typeof val === 'function') {
                    node.addEventListener(key.slice(2).toLowerCase(), val);
                } else if (val === true) {
                    node.setAttribute(key, '');
                } else {
                    node.setAttribute(key, String(val));
                }
            });
        }
        children.flat().forEach((child) => {
            if (child === null || child === undefined || child === false) {
                return;
            }
            if (child instanceof Node) {
                node.appendChild(child);
            } else {
                node.appendChild(document.createTextNode(String(child)));
            }
        });
        return node;
    }

    function clearNode(node) {
        if (node) {
            node.replaceChildren();
        }
    }

    function formatPrice(value) {
        const num = Number(value);
        return Number.isFinite(num) ? usdFormatter.format(num) : '$0.00';
    }

    function resolveImageUrl(rawImage) {
        if (!rawImage || !String(rawImage).trim()) {
            return placeholderImg;
        }
        const trimmed = String(rawImage).trim();
        if (/^(https?:\/\/|data:)/i.test(trimmed)) {
            return trimmed;
        }
        if (contextBase && trimmed.startsWith(contextBase + '/')) {
            return trimmed;
        }
        if (trimmed.startsWith('/')) {
            return contextBase + trimmed;
        }
        return contextBase + '/' + trimmed;
    }

    function createSafeProductImage(rawImage, altText, className) {
        const img = el('img', {
            src: resolveImageUrl(rawImage),
            alt: altText || 'Product image',
            className: className || '',
            loading: 'lazy'
        });
        img.addEventListener('error', () => {
            if (img.getAttribute('src') !== placeholderImg) {
                img.setAttribute('src', placeholderImg);
            }
        }, { once: true });
        return img;
    }

    function debounce(fn, delayMs) {
        let timerId = null;
        return function (...args) {
            if (timerId) {
                clearTimeout(timerId);
            }
            timerId = setTimeout(() => fn.apply(this, args), delayMs);
        };
    }

    // =========================================================================
    // Accessible Status Banner & GraphQL Inspector
    // =========================================================================
    const statusBanner = document.getElementById('gql-status-banner');
    const inspectorOp = document.getElementById('gql-last-operation');
    const inspectorLatency = document.getElementById('gql-last-latency');
    const inspectorQuery = document.getElementById('gql-last-query');
    const inspectorResponse = document.getElementById('gql-last-response');

    function setStatus(message, kind) {
        if (!statusBanner) {
            return;
        }
        statusBanner.className = 'gql-status-banner' + (kind ? ' ' + kind : '');
        statusBanner.textContent = message;
    }

    async function executeGraphQL(query, variables = {}, operationLabel = 'GraphQL') {
        const startedAt = performance.now();
        if (inspectorQuery) {
            inspectorQuery.textContent =
                `// Operation: ${operationLabel}\n` +
                `${query.trim()}\n\n` +
                `// Variables:\n${JSON.stringify(variables, null, 2)}`;
        }
        if (inspectorOp) {
            inspectorOp.textContent = `POST ${graphqlUrl} • ${operationLabel}`;
        }

        let response;
        let payload;
        try {
            response = await fetch(graphqlUrl, {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                    'Accept': 'application/json'
                },
                body: JSON.stringify({ query, variables })
            });
            payload = await response.json();
        } catch (networkErr) {
            const elapsedErr = Math.round(performance.now() - startedAt);
            if (inspectorLatency) {
                inspectorLatency.textContent = `${elapsedErr} ms`;
            }
            const msg = `Lỗi kết nối GraphQL (${graphqlUrl}): ${networkErr.message || networkErr}`;
            if (inspectorResponse) {
                inspectorResponse.textContent = JSON.stringify({ error: msg }, null, 2);
            }
            setStatus(msg, 'err');
            throw new Error(msg);
        }

        const elapsed = Math.round(performance.now() - startedAt);
        if (inspectorLatency) {
            inspectorLatency.textContent = `${elapsed} ms`;
        }
        if (inspectorResponse) {
            inspectorResponse.textContent = JSON.stringify(payload, null, 2);
        }

        if (!response.ok || (Array.isArray(payload.errors) && payload.errors.length > 0)) {
            const gqlErrText = Array.isArray(payload.errors) && payload.errors.length > 0
                ? payload.errors.map((e) => e.message || JSON.stringify(e)).join(' | ')
                : `HTTP ${response.status}`;
            const fullMsg = `Lỗi GraphQL [${operationLabel}]: ${gqlErrText}`;
            setStatus(fullMsg, 'err');
            throw new Error(gqlErrText);
        }

        return payload.data;
    }

    // =========================================================================
    // Category Synchronization Across Select Dropdowns & Home Filter Pills
    // =========================================================================
    function findCategoryNameById(categoryId) {
        const found = state.categories.find((c) => String(c.id) === String(categoryId));
        return found ? found.name : `Category #${categoryId}`;
    }

    function populateCategorySelect(selectEl, defaultLabel, preserveValue) {
        if (!selectEl) {
            return;
        }
        const currentVal = preserveValue !== undefined ? String(preserveValue) : selectEl.value;
        clearNode(selectEl);
        selectEl.appendChild(el('option', { value: '' }, defaultLabel));
        state.categories.forEach((cat) => {
            selectEl.appendChild(
                el('option', { value: String(cat.id) }, cat.name)
            );
        });
        const stillExists = state.categories.some((c) => String(c.id) === currentVal);
        selectEl.value = stillExists ? currentVal : '';
    }

    function renderHomeCategoryPills() {
        const pillsContainer = document.getElementById('home-category-pills');
        if (!pillsContainer) {
            return;
        }
        clearNode(pillsContainer);

        const allBtn = el(
            'button',
            {
                type: 'button',
                className: state.home.mode === 'price-asc' ? 'cat-pill active' : 'cat-pill',
                dataset: { mode: 'price-asc' },
                onClick: () => loadHomeProductsPriceAsc()
            },
            'Tất cả Product: Giá Thấp → Cao'
        );
        pillsContainer.appendChild(allBtn);

        state.categories.forEach((cat) => {
            const isSelected =
                state.home.mode === 'category' &&
                String(state.home.selectedCategoryId) === String(cat.id);
            const pillBtn = el(
                'button',
                {
                    type: 'button',
                    className: isSelected ? 'cat-pill active' : 'cat-pill',
                    dataset: {
                        categoryId: String(cat.id),
                        categoryName: cat.name
                    },
                    onClick: () => loadHomeProductsByCategory(cat.id, cat.name)
                },
                cat.name
            );
            pillsContainer.appendChild(pillBtn);
        });
    }

    async function syncAllCategories() {
        const data = await executeGraphQL(GQL.CATEGORIES, {}, 'categories');
        state.categories = Array.isArray(data.categories) ? data.categories : [];

        const ssrCatCount = document.getElementById('ssr-categories-count');
        if (ssrCatCount) {
            ssrCatCount.textContent = String(state.categories.length);
        }

        populateCategorySelect(
            document.getElementById('home-category-select'),
            '-- Chọn 01 Category (productsByCategory) --',
            state.home.mode === 'category' ? state.home.selectedCategoryId : ''
        );
        populateCategorySelect(
            document.getElementById('prod-filter-category'),
            'Tất cả Category',
            state.productsPage.categoryId
        );
        // Keep product filter state aligned if selected category was deleted
        const prodFilterEl = document.getElementById('prod-filter-category');
        if (prodFilterEl) {
            state.productsPage.categoryId = prodFilterEl.value;
        }
        populateCategorySelect(
            document.getElementById('product-category-id'),
            '-- Chưa phân loại --'
        );

        if (isHomePage) {
            renderHomeCategoryPills();
        }
    }

    // =========================================================================
    // Home Showcase Controller (productsSortedByPriceAsc & productsByCategory)
    // =========================================================================
    function syncHomeModeControls() {
        const btnPriceAsc = document.getElementById('btn-mode-price-asc');
        const homeCatSelect = document.getElementById('home-category-select');
        const isPriceAsc = state.home.mode === 'price-asc';

        if (btnPriceAsc) {
            btnPriceAsc.classList.toggle('active', isPriceAsc);
            btnPriceAsc.setAttribute('aria-pressed', isPriceAsc ? 'true' : 'false');
        }
        if (homeCatSelect) {
            homeCatSelect.value = isPriceAsc ? '' : String(state.home.selectedCategoryId);
        }
        document.querySelectorAll('#home-category-pills .cat-pill').forEach((pill) => {
            if (pill.dataset.mode === 'price-asc') {
                pill.classList.toggle('active', isPriceAsc);
            } else {
                const match = !isPriceAsc && String(pill.dataset.categoryId) === String(state.home.selectedCategoryId);
                pill.classList.toggle('active', match);
            }
        });
    }

    function renderHomeShowcaseItems(products) {
        const grid = document.getElementById('home-products-grid');
        const tbody = document.getElementById('home-products-tbody');
        const modeBadge = document.getElementById('showcase-mode-badge');
        const countBadge = document.getElementById('showcase-count-badge');
        const priceRangeBadge = document.getElementById('showcase-price-range');

        state.home.items = Array.isArray(products) ? products : [];

        if (modeBadge) {
            if (state.home.mode === 'price-asc') {
                modeBadge.textContent = 'Query: productsSortedByPriceAsc (Giá Thấp → Cao)';
            } else {
                const catLabel = state.home.selectedCategoryName || findCategoryNameById(state.home.selectedCategoryId);
                modeBadge.textContent = `Query: productsByCategory(categoryId: "${state.home.selectedCategoryId}") • ${catLabel}`;
            }
        }

        if (countBadge) {
            countBadge.textContent = `${state.home.items.length} sản phẩm`;
        }

        if (priceRangeBadge) {
            if (state.home.items.length === 0) {
                priceRangeBadge.textContent = 'Khoảng giá: Không có dữ liệu';
            } else {
                const prices = state.home.items
                    .map((p) => Number(p.price))
                    .filter((n) => Number.isFinite(n));
                const minPrice = Math.min(...prices);
                const maxPrice = Math.max(...prices);
                priceRangeBadge.textContent = minPrice === maxPrice
                    ? `Giá: ${formatPrice(minPrice)}`
                    : `Khoảng giá: ${formatPrice(minPrice)} → ${formatPrice(maxPrice)}`;
            }
        }

        if (state.home.mode === 'price-asc') {
            const ssrProdCount = document.getElementById('ssr-products-count');
            if (ssrProdCount) {
                ssrProdCount.textContent = String(state.home.items.length);
            }
        }

        // Render Cards Grid
        if (grid) {
            clearNode(grid);
            if (state.home.items.length === 0) {
                grid.appendChild(
                    el(
                        'div',
                        { className: 'gql-empty-state' },
                        state.home.mode === 'category'
                            ? 'Danh mục này hiện chưa có sản phẩm nào. Bạn có thể bấm "+ Thêm Product" bên dưới để bổ sung ngay!'
                            : 'Chưa có sản phẩm nào trong hệ thống.'
                    )
                );
            } else {
                state.home.items.forEach((product, idx) => {
                    const rank = idx + 1;
                    const rankClass = rank <= 3 ? `gql-rank-badge rank-${rank}` : 'gql-rank-badge';
                    const rankLabel = rank === 1 && state.home.mode === 'price-asc'
                        ? '#1 Giá thấp nhất'
                        : `#${rank}`;
                    const catName = product.category && product.category.name
                        ? product.category.name
                        : 'Chưa phân loại';

                    const card = el(
                        'article',
                        { className: 'gql-product-card' },
                        el(
                            'div',
                            { className: 'gql-card-top' },
                            el('span', { className: rankClass }, rankLabel),
                            el('span', { className: 'pill' }, catName)
                        ),
                        el(
                            'div',
                            { className: 'gql-card-media' },
                            createSafeProductImage(product.image, product.name, '')
                        ),
                        el(
                            'div',
                            { className: 'gql-card-body' },
                            el('h3', { className: 'gql-card-title' }, product.name),
                            el(
                                'p',
                                { className: 'gql-card-desc' },
                                product.description || 'Không có mô tả chi tiết.'
                            )
                        ),
                        el(
                            'div',
                            { className: 'gql-card-footer' },
                            el('span', { className: 'gql-price-value' }, formatPrice(product.price)),
                            el(
                                'div',
                                { className: 'gql-row-actions' },
                                el(
                                    'button',
                                    {
                                        type: 'button',
                                        className: 'btn btn-outline btn-sm',
                                        onClick: () => openEditProductDialog(product)
                                    },
                                    'Sửa'
                                ),
                                el(
                                    'button',
                                    {
                                        type: 'button',
                                        className: 'btn btn-danger btn-sm',
                                        onClick: () => openDeleteDialog('product', product.id, product.name)
                                    },
                                    'Xóa'
                                )
                            )
                        )
                    );
                    grid.appendChild(card);
                });
            }
        }

        // Render Ranking Table View
        if (tbody) {
            clearNode(tbody);
            if (state.home.items.length === 0) {
                tbody.appendChild(
                    el('tr', null, el('td', { colspan: '8', className: 'muted' }, 'Không có sản phẩm nào để hiển thị.'))
                );
            } else {
                state.home.items.forEach((product, idx) => {
                    const rank = idx + 1;
                    const rankClass = rank <= 3 ? `gql-rank-badge rank-${rank}` : 'gql-rank-badge';
                    const catName = product.category && product.category.name
                        ? product.category.name
                        : 'Chưa phân loại';

                    tbody.appendChild(
                        el(
                            'tr',
                            null,
                            el('td', null, el('span', { className: rankClass }, `#${rank}`)),
                            el('td', { className: 'gql-num' }, `#${product.id}`),
                            el('td', null, createSafeProductImage(product.image, product.name, 'gql-thumb')),
                            el('td', null, el('strong', null, product.name)),
                            el('td', null, el('span', { className: 'pill' }, catName)),
                            el('td', { className: 'price-tag gql-num' }, formatPrice(product.price)),
                            el('td', { className: 'muted' }, product.description || '--'),
                            el(
                                'td',
                                null,
                                el(
                                    'div',
                                    { className: 'gql-row-actions' },
                                    el(
                                        'button',
                                        {
                                            type: 'button',
                                            className: 'btn btn-outline btn-sm',
                                            onClick: () => openEditProductDialog(product)
                                        },
                                        'Sửa'
                                    ),
                                    el(
                                        'button',
                                        {
                                            type: 'button',
                                            className: 'btn btn-danger btn-sm',
                                            onClick: () => openDeleteDialog('product', product.id, product.name)
                                        },
                                        'Xóa'
                                    )
                                )
                            )
                        )
                    );
                });
            }
        }
    }

    async function loadHomeProductsPriceAsc(silentStatus) {
        if (!isHomePage) {
            return;
        }
        state.home.mode = 'price-asc';
        state.home.selectedCategoryId = '';
        state.home.selectedCategoryName = '';
        syncHomeModeControls();

        if (!silentStatus) {
            setStatus('Đang tải tất cả Product theo giá từ thấp đến cao (productsSortedByPriceAsc)...', 'loading');
        }
        const data = await executeGraphQL(GQL.PRODUCTS_SORTED_PRICE_ASC, {}, 'productsSortedByPriceAsc');
        const list = Array.isArray(data.productsSortedByPriceAsc) ? data.productsSortedByPriceAsc : [];
        renderHomeShowcaseItems(list);
        if (!silentStatus) {
            setStatus(`Đã tải ${list.length} Product sắp xếp theo giá từ thấp đến cao qua GraphQL AJAX.`, 'ok');
        }
    }

    async function loadHomeProductsByCategory(categoryId, categoryName, silentStatus) {
        if (!isHomePage) {
            return;
        }
        if (!categoryId) {
            return loadHomeProductsPriceAsc(silentStatus);
        }
        const resolvedName = categoryName || findCategoryNameById(categoryId);
        state.home.mode = 'category';
        state.home.selectedCategoryId = String(categoryId);
        state.home.selectedCategoryName = resolvedName;
        syncHomeModeControls();

        if (!silentStatus) {
            setStatus(`Đang lọc Product thuộc danh mục "${resolvedName}" (productsByCategory)...`, 'loading');
        }
        const data = await executeGraphQL(
            GQL.PRODUCTS_BY_CATEGORY,
            { categoryId: String(categoryId) },
            'productsByCategory'
        );
        const list = Array.isArray(data.productsByCategory) ? data.productsByCategory : [];
        renderHomeShowcaseItems(list);
        if (!silentStatus) {
            setStatus(`Đã tải ${list.length} Product thuộc danh mục "${resolvedName}" qua GraphQL AJAX.`, 'ok');
        }
    }

    async function refreshHomeShowcase(silentStatus) {
        if (!isHomePage) {
            return;
        }
        if (state.home.mode === 'category' && state.home.selectedCategoryId) {
            const existing = state.categories.find(
                (c) => String(c.id) === String(state.home.selectedCategoryId)
            );
            if (existing) {
                await loadHomeProductsByCategory(existing.id, existing.name, silentStatus);
                return;
            }
        }
        await loadHomeProductsPriceAsc(silentStatus);
    }

    // =========================================================================
    // Reusable Pagination Bar Renderer
    // =========================================================================
    function renderPaginationControls(navContainer, infoSpan, pageMeta, onSelectPage) {
        const currentPage = Number(pageMeta.page) || 0;
        const totalPages = Math.max(1, Number(pageMeta.totalPages) || 1);
        const totalElements = Number(pageMeta.totalElements) || 0;
        const displayPage = totalElements === 0 ? 1 : currentPage + 1;

        if (infoSpan) {
            infoSpan.textContent = `Trang ${displayPage} / ${totalPages} • Tổng ${totalElements} bản ghi`;
        }

        if (!navContainer) {
            return;
        }
        clearNode(navContainer);

        const makePageBtn = (label, targetPage, disabled, isActive, ariaLabel) =>
            el(
                'button',
                {
                    type: 'button',
                    className: isActive ? 'page-btn active' : 'page-btn',
                    disabled: Boolean(disabled),
                    'aria-label': ariaLabel || label,
                    'aria-current': isActive ? 'page' : null,
                    onClick: () => {
                        if (!disabled && !isActive) {
                            onSelectPage(targetPage);
                        }
                    }
                },
                label
            );

        const hasPrev = Boolean(pageMeta.hasPrevious) && currentPage > 0;
        const hasNext = Boolean(pageMeta.hasNext) && currentPage < totalPages - 1;

        navContainer.appendChild(makePageBtn('Đầu', 0, !hasPrev, false, 'Trang đầu'));
        navContainer.appendChild(makePageBtn('Trước', Math.max(0, currentPage - 1), !hasPrev, false, 'Trang trước'));

        const windowRadius = 2;
        const startPage = Math.max(0, currentPage - windowRadius);
        const endPage = Math.min(totalPages - 1, currentPage + windowRadius);

        for (let p = startPage; p <= endPage; p += 1) {
            navContainer.appendChild(
                makePageBtn(String(p + 1), p, false, p === currentPage, `Trang ${p + 1}`)
            );
        }

        navContainer.appendChild(
            makePageBtn('Sau', Math.min(totalPages - 1, currentPage + 1), !hasNext, false, 'Trang sau')
        );
        navContainer.appendChild(
            makePageBtn('Cuối', totalPages - 1, !hasNext, false, 'Trang cuối')
        );
    }

    // =========================================================================
    // Paginated Product CRUD Controller (productsPage + Product Mutations)
    // =========================================================================
    async function loadProductsPage(targetPage) {
        if (typeof targetPage === 'number') {
            state.productsPage.page = Math.max(0, targetPage);
        }

        const variables = {
            keyword: state.productsPage.keyword.trim() || null,
            categoryId: state.productsPage.categoryId ? String(state.productsPage.categoryId) : null,
            page: state.productsPage.page,
            size: state.productsPage.size,
            sortDir: state.productsPage.sortDir || 'asc'
        };

        const data = await executeGraphQL(GQL.PRODUCTS_PAGE, variables, 'productsPage');
        const pageData = data.productsPage || {
            items: [],
            page: 0,
            size: state.productsPage.size,
            totalElements: 0,
            totalPages: 0,
            hasNext: false,
            hasPrevious: false
        };

        if (pageData.items.length === 0 && pageData.totalElements > 0 && pageData.page > 0) {
            state.productsPage.page = Math.max(0, pageData.totalPages - 1);
            return loadProductsPage(state.productsPage.page);
        }

        const tbody = document.getElementById('products-page-tbody');
        if (tbody) {
            clearNode(tbody);
            if (!Array.isArray(pageData.items) || pageData.items.length === 0) {
                tbody.appendChild(
                    el(
                        'tr',
                        null,
                        el('td', { colspan: '7', className: 'muted' }, 'Không tìm thấy Product nào khớp điều kiện lọc.')
                    )
                );
            } else {
                pageData.items.forEach((product) => {
                    const catName = product.category && product.category.name
                        ? product.category.name
                        : 'Chưa phân loại';

                    tbody.appendChild(
                        el(
                            'tr',
                            null,
                            el('td', { className: 'gql-num' }, `#${product.id}`),
                            el('td', null, createSafeProductImage(product.image, product.name, 'gql-thumb')),
                            el('td', null, el('strong', null, product.name)),
                            el('td', null, el('span', { className: 'pill' }, catName)),
                            el('td', { className: 'price-tag gql-num' }, formatPrice(product.price)),
                            el('td', { className: 'muted' }, product.description || '--'),
                            el(
                                'td',
                                null,
                                el(
                                    'div',
                                    { className: 'gql-row-actions' },
                                    el(
                                        'button',
                                        {
                                            type: 'button',
                                            className: 'btn btn-outline btn-sm',
                                            onClick: () => openEditProductDialog(product)
                                        },
                                        'Sửa'
                                    ),
                                    el(
                                        'button',
                                        {
                                            type: 'button',
                                            className: 'btn btn-danger btn-sm',
                                            onClick: () => openDeleteDialog('product', product.id, product.name)
                                        },
                                        'Xóa'
                                    )
                                )
                            )
                        )
                    );
                });
            }
        }

        renderPaginationControls(
            document.getElementById('products-pagination-bar'),
            document.getElementById('products-page-info'),
            pageData,
            (nextPage) => loadProductsPage(nextPage)
        );
    }

    // =========================================================================
    // Paginated Category CRUD Controller (categoriesPage + Category Mutations)
    // =========================================================================
    async function loadCategoriesPage(targetPage) {
        if (typeof targetPage === 'number') {
            state.categoriesPage.page = Math.max(0, targetPage);
        }

        const variables = {
            keyword: state.categoriesPage.keyword.trim() || null,
            page: state.categoriesPage.page,
            size: state.categoriesPage.size
        };

        const data = await executeGraphQL(GQL.CATEGORIES_PAGE, variables, 'categoriesPage');
        const pageData = data.categoriesPage || {
            items: [],
            page: 0,
            size: state.categoriesPage.size,
            totalElements: 0,
            totalPages: 0,
            hasNext: false,
            hasPrevious: false
        };

        if (pageData.items.length === 0 && pageData.totalElements > 0 && pageData.page > 0) {
            state.categoriesPage.page = Math.max(0, pageData.totalPages - 1);
            return loadCategoriesPage(state.categoriesPage.page);
        }

        const tbody = document.getElementById('categories-page-tbody');
        if (tbody) {
            clearNode(tbody);
            if (!Array.isArray(pageData.items) || pageData.items.length === 0) {
                tbody.appendChild(
                    el(
                        'tr',
                        null,
                        el('td', { colspan: '5', className: 'muted' }, 'Không tìm thấy Category nào khớp từ khóa.')
                    )
                );
            } else {
                pageData.items.forEach((cat) => {
                    const quickActionCell = isHomePage
                        ? el(
                            'button',
                            {
                                type: 'button',
                                className: 'btn btn-outline btn-sm',
                                onClick: () => {
                                    loadHomeProductsByCategory(cat.id, cat.name);
                                    const heading = document.getElementById('home-showcase-heading');
                                    if (heading && typeof heading.scrollIntoView === 'function') {
                                        heading.scrollIntoView({ behavior: 'smooth', block: 'start' });
                                    }
                                }
                            },
                            'Lọc Product trên Home ↑'
                        )
                        : el(
                            'div',
                            { className: 'gql-row-actions' },
                            el(
                                'button',
                                {
                                    type: 'button',
                                    className: 'btn btn-outline btn-sm',
                                    onClick: () => {
                                        const prodCatSelect = document.getElementById('prod-filter-category');
                                        if (prodCatSelect) {
                                            prodCatSelect.value = String(cat.id);
                                        }
                                        state.productsPage.categoryId = String(cat.id);
                                        activateTab('both');
                                        loadProductsPage(0);
                                        setStatus(`Đang lọc bảng Product theo Category "${cat.name}".`, 'ok');
                                    }
                                },
                                'Lọc bảng Product'
                            ),
                            el(
                                'a',
                                {
                                    href: `${homePageUrl}?categoryId=${encodeURIComponent(cat.id)}`,
                                    className: 'btn btn-outline btn-sm'
                                },
                                'Mở trên Home →'
                            )
                        );

                    tbody.appendChild(
                        el(
                            'tr',
                            null,
                            el('td', { className: 'gql-num' }, `#${cat.id}`),
                            el('td', null, el('strong', null, cat.name)),
                            el('td', null, cat.icon ? el('code', null, cat.icon) : el('span', { className: 'muted' }, '--')),
                            el('td', null, quickActionCell),
                            el(
                                'td',
                                null,
                                el(
                                    'div',
                                    { className: 'gql-row-actions' },
                                    el(
                                        'button',
                                        {
                                            type: 'button',
                                            className: 'btn btn-outline btn-sm',
                                            onClick: () => openEditCategoryDialog(cat)
                                        },
                                        'Sửa'
                                    ),
                                    el(
                                        'button',
                                        {
                                            type: 'button',
                                            className: 'btn btn-danger btn-sm',
                                            onClick: () => openDeleteDialog('category', cat.id, cat.name)
                                        },
                                        'Xóa'
                                    )
                                )
                            )
                        )
                    );
                });
            }
        }

        renderPaginationControls(
            document.getElementById('categories-pagination-bar'),
            document.getElementById('categories-page-info'),
            pageData,
            (nextPage) => loadCategoriesPage(nextPage)
        );
    }

    // =========================================================================
    // Native <dialog> Modal Helpers & CRUD Mutations
    // =========================================================================
    const productDialog = document.getElementById('product-dialog');
    const categoryDialog = document.getElementById('category-dialog');
    const confirmDeleteDialog = document.getElementById('confirm-delete-dialog');

    function openDialog(dialogEl) {
        if (!dialogEl) {
            return;
        }
        if (typeof dialogEl.showModal === 'function') {
            if (!dialogEl.open) {
                dialogEl.showModal();
            }
        } else {
            dialogEl.setAttribute('open', '');
        }
    }

    function closeDialog(dialogEl) {
        if (!dialogEl) {
            return;
        }
        if (typeof dialogEl.close === 'function') {
            if (dialogEl.open) {
                dialogEl.close();
            }
        } else {
            dialogEl.removeAttribute('open');
        }
    }

    function setupDialogLightDismiss(dialogEl) {
        if (!dialogEl) {
            return;
        }
        let pointerDownOnBackdrop = false;
        dialogEl.addEventListener('pointerdown', (e) => {
            pointerDownOnBackdrop = e.target === dialogEl;
        });
        dialogEl.addEventListener('click', (e) => {
            if (pointerDownOnBackdrop && e.target === dialogEl) {
                closeDialog(dialogEl);
            }
            pointerDownOnBackdrop = false;
        });
    }

    [productDialog, categoryDialog, confirmDeleteDialog].forEach(setupDialogLightDismiss);

    function showFormError(errorEl, message) {
        if (!errorEl) {
            return;
        }
        if (message) {
            errorEl.textContent = message;
            errorEl.hidden = false;
        } else {
            errorEl.textContent = '';
            errorEl.hidden = true;
        }
    }

    // --- Product Create / Edit Dialog ---
    function openCreateProductDialog() {
        const form = document.getElementById('product-form');
        if (form) {
            form.reset();
        }
        document.getElementById('product-id').value = '';
        document.getElementById('product-dialog-title').textContent = 'Thêm Product mới (GraphQL createProduct)';
        document.getElementById('product-submit-btn').textContent = 'Tạo Product';
        // Preselect currently filtered category if active
        const catSelect = document.getElementById('product-category-id');
        if (catSelect) {
            const preferredCat = isHomePage && state.home.mode === 'category'
                ? state.home.selectedCategoryId
                : state.productsPage.categoryId;
            catSelect.value = preferredCat ? String(preferredCat) : '';
        }
        showFormError(document.getElementById('product-form-error'), '');
        openDialog(productDialog);
    }

    function openEditProductDialog(product) {
        document.getElementById('product-id').value = String(product.id);
        document.getElementById('product-name').value = product.name || '';
        document.getElementById('product-price').value = product.price !== null && product.price !== undefined
            ? String(product.price)
            : '0';
        document.getElementById('product-image').value = product.image || '';
        document.getElementById('product-description').value = product.description || '';
        const catSelect = document.getElementById('product-category-id');
        if (catSelect) {
            catSelect.value = product.category && product.category.id ? String(product.category.id) : '';
        }
        document.getElementById('product-dialog-title').textContent = `Cập nhật Product #${product.id} (GraphQL updateProduct)`;
        document.getElementById('product-submit-btn').textContent = 'Lưu thay đổi';
        showFormError(document.getElementById('product-form-error'), '');
        openDialog(productDialog);
    }

    // --- Category Create / Edit Dialog ---
    function openCreateCategoryDialog() {
        const form = document.getElementById('category-form');
        if (form) {
            form.reset();
        }
        document.getElementById('category-id').value = '';
        document.getElementById('category-dialog-title').textContent = 'Thêm Category mới (GraphQL createCategory)';
        document.getElementById('category-submit-btn').textContent = 'Tạo Category';
        showFormError(document.getElementById('category-form-error'), '');
        openDialog(categoryDialog);
    }

    function openEditCategoryDialog(category) {
        document.getElementById('category-id').value = String(category.id);
        document.getElementById('category-name').value = category.name || '';
        document.getElementById('category-icon').value = category.icon || '';
        document.getElementById('category-dialog-title').textContent = `Cập nhật Category #${category.id} (GraphQL updateCategory)`;
        document.getElementById('category-submit-btn').textContent = 'Lưu thay đổi';
        showFormError(document.getElementById('category-form-error'), '');
        openDialog(categoryDialog);
    }

    // --- Delete Confirmation Dialog ---
    function openDeleteDialog(entityType, id, displayName) {
        state.pendingDelete = {
            type: entityType,
            id: String(id),
            name: displayName || `#${id}`
        };
        const titleEl = document.getElementById('confirm-delete-title');
        const msgEl = document.getElementById('confirm-delete-message');
        if (entityType === 'category') {
            if (titleEl) {
                titleEl.textContent = `Xóa Category #${id}`;
            }
            if (msgEl) {
                msgEl.textContent = `Bạn có chắc chắn muốn xóa Category "${state.pendingDelete.name}" (#${id}) qua mutation deleteCategory?`;
            }
        } else {
            if (titleEl) {
                titleEl.textContent = `Xóa Product #${id}`;
            }
            if (msgEl) {
                msgEl.textContent = `Bạn có chắc chắn muốn xóa Product "${state.pendingDelete.name}" (#${id}) qua mutation deleteProduct?`;
            }
        }
        openDialog(confirmDeleteDialog);
    }

    // =========================================================================
    // Segmented Tabs Switching
    // =========================================================================
    function activateTab(target) {
        const panelProducts = document.getElementById('panel-products');
        const panelCategories = document.getElementById('panel-categories');
        const tabButtons = document.querySelectorAll('.gql-tabs [role="tab"]');

        tabButtons.forEach((btn) => {
            const isSelected = btn.dataset.tabTarget === target;
            btn.classList.toggle('active', isSelected);
            btn.setAttribute('aria-selected', isSelected ? 'true' : 'false');
        });

        if (target === 'both') {
            if (panelProducts) panelProducts.hidden = false;
            if (panelCategories) panelCategories.hidden = false;
        } else if (target === 'categories') {
            if (panelProducts) panelProducts.hidden = true;
            if (panelCategories) panelCategories.hidden = false;
        } else {
            if (panelProducts) panelProducts.hidden = false;
            if (panelCategories) panelCategories.hidden = true;
        }
    }

    // =========================================================================
    // Event Listeners Wiring
    // =========================================================================
    function bindEvents() {
        // Home Showcase Controls
        if (isHomePage) {
            const btnPriceAsc = document.getElementById('btn-mode-price-asc');
            if (btnPriceAsc) {
                btnPriceAsc.addEventListener('click', () => loadHomeProductsPriceAsc());
            }

            const homeCatSelect = document.getElementById('home-category-select');
            if (homeCatSelect) {
                homeCatSelect.addEventListener('change', () => {
                    const selectedId = homeCatSelect.value;
                    if (!selectedId) {
                        loadHomeProductsPriceAsc();
                    } else {
                        const selectedText = homeCatSelect.options[homeCatSelect.selectedIndex]?.textContent || '';
                        loadHomeProductsByCategory(selectedId, selectedText);
                    }
                });
            }

            // Delegate initial SSR category pills before syncAllCategories replaces them
            const pillsBar = document.getElementById('home-category-pills');
            if (pillsBar) {
                pillsBar.querySelectorAll('.cat-pill').forEach((pill) => {
                    pill.addEventListener('click', () => {
                        if (pill.dataset.mode === 'price-asc') {
                            loadHomeProductsPriceAsc();
                        } else if (pill.dataset.categoryId) {
                            loadHomeProductsByCategory(pill.dataset.categoryId, pill.dataset.categoryName);
                        }
                    });
                });
            }

            const btnViewCards = document.getElementById('btn-view-cards');
            const btnViewTable = document.getElementById('btn-view-table');
            const gridEl = document.getElementById('home-products-grid');
            const tableWrapEl = document.getElementById('home-products-table-wrap');

            if (btnViewCards && btnViewTable && gridEl && tableWrapEl) {
                btnViewCards.addEventListener('click', () => {
                    state.home.viewMode = 'cards';
                    btnViewCards.classList.add('active');
                    btnViewCards.setAttribute('aria-pressed', 'true');
                    btnViewTable.classList.remove('active');
                    btnViewTable.setAttribute('aria-pressed', 'false');
                    gridEl.hidden = false;
                    tableWrapEl.hidden = true;
                });
                btnViewTable.addEventListener('click', () => {
                    state.home.viewMode = 'table';
                    btnViewTable.classList.add('active');
                    btnViewTable.setAttribute('aria-pressed', 'true');
                    btnViewCards.classList.remove('active');
                    btnViewCards.setAttribute('aria-pressed', 'false');
                    gridEl.hidden = true;
                    tableWrapEl.hidden = false;
                });
            }

            const btnRefreshShowcase = document.getElementById('btn-refresh-showcase');
            if (btnRefreshShowcase) {
                btnRefreshShowcase.addEventListener('click', () => refreshHomeShowcase(false));
            }
        }

        // Tabs (with keyboard Left/Right support)
        const tabButtons = Array.from(document.querySelectorAll('.gql-tabs [role="tab"]'));
        tabButtons.forEach((btn, idx) => {
            btn.addEventListener('click', () => activateTab(btn.dataset.tabTarget));
            btn.addEventListener('keydown', (e) => {
                if (e.key === 'ArrowRight' || e.key === 'ArrowLeft') {
                    e.preventDefault();
                    const dir = e.key === 'ArrowRight' ? 1 : -1;
                    const nextBtn = tabButtons[(idx + dir + tabButtons.length) % tabButtons.length];
                    nextBtn.focus();
                    activateTab(nextBtn.dataset.tabTarget);
                }
            });
        });

        // Product Filter & Pagination Controls
        const prodFilterForm = document.getElementById('prod-filter-form');
        const prodSearchInput = document.getElementById('prod-search-keyword');
        const prodCatFilter = document.getElementById('prod-filter-category');
        const prodSortDir = document.getElementById('prod-sort-dir');
        const prodPageSize = document.getElementById('prod-page-size');
        const btnProdReset = document.getElementById('btn-prod-reset');

        if (prodFilterForm) {
            prodFilterForm.addEventListener('submit', (e) => {
                e.preventDefault();
                state.productsPage.keyword = prodSearchInput ? prodSearchInput.value : '';
                loadProductsPage(0);
            });
        }
        if (prodSearchInput) {
            prodSearchInput.addEventListener(
                'input',
                debounce(() => {
                    state.productsPage.keyword = prodSearchInput.value;
                    loadProductsPage(0);
                }, 280)
            );
        }
        if (prodCatFilter) {
            prodCatFilter.addEventListener('change', () => {
                state.productsPage.categoryId = prodCatFilter.value;
                loadProductsPage(0);
            });
        }
        if (prodSortDir) {
            prodSortDir.addEventListener('change', () => {
                state.productsPage.sortDir = prodSortDir.value || 'asc';
                loadProductsPage(0);
            });
        }
        if (prodPageSize) {
            prodPageSize.addEventListener('change', () => {
                state.productsPage.size = Number(prodPageSize.value) || 5;
                loadProductsPage(0);
            });
        }
        if (btnProdReset) {
            btnProdReset.addEventListener('click', () => {
                if (prodSearchInput) prodSearchInput.value = '';
                if (prodCatFilter) prodCatFilter.value = '';
                if (prodSortDir) prodSortDir.value = 'asc';
                if (prodPageSize) prodPageSize.value = '5';
                state.productsPage = { keyword: '', categoryId: '', sortDir: 'asc', page: 0, size: 5 };
                loadProductsPage(0);
            });
        }

        // Category Filter & Pagination Controls
        const catFilterForm = document.getElementById('cat-filter-form');
        const catSearchInput = document.getElementById('cat-search-keyword');
        const catPageSize = document.getElementById('cat-page-size');
        const btnCatReset = document.getElementById('btn-cat-reset');

        if (catFilterForm) {
            catFilterForm.addEventListener('submit', (e) => {
                e.preventDefault();
                state.categoriesPage.keyword = catSearchInput ? catSearchInput.value : '';
                loadCategoriesPage(0);
            });
        }
        if (catSearchInput) {
            catSearchInput.addEventListener(
                'input',
                debounce(() => {
                    state.categoriesPage.keyword = catSearchInput.value;
                    loadCategoriesPage(0);
                }, 280)
            );
        }
        if (catPageSize) {
            catPageSize.addEventListener('change', () => {
                state.categoriesPage.size = Number(catPageSize.value) || 5;
                loadCategoriesPage(0);
            });
        }
        if (btnCatReset) {
            btnCatReset.addEventListener('click', () => {
                if (catSearchInput) catSearchInput.value = '';
                if (catPageSize) catPageSize.value = '5';
                state.categoriesPage = { keyword: '', page: 0, size: 5 };
                loadCategoriesPage(0);
            });
        }

        // Open Create Modals
        const btnOpenCreateProd = document.getElementById('btn-open-create-product');
        if (btnOpenCreateProd) {
            btnOpenCreateProd.addEventListener('click', openCreateProductDialog);
        }
        const btnOpenCreateCat = document.getElementById('btn-open-create-category');
        if (btnOpenCreateCat) {
            btnOpenCreateCat.addEventListener('click', openCreateCategoryDialog);
        }

        // Submit Product Form (Create / Update)
        const productForm = document.getElementById('product-form');
        if (productForm) {
            productForm.addEventListener('submit', async (e) => {
                if (e.submitter && e.submitter.getAttribute('formmethod') === 'dialog') {
                    return; // Native HTML5 method="dialog" cancel
                }
                e.preventDefault();

                const errEl = document.getElementById('product-form-error');
                showFormError(errEl, '');

                const id = document.getElementById('product-id').value.trim();
                const name = document.getElementById('product-name').value.trim();
                const rawPrice = document.getElementById('product-price').value;
                const price = Number(rawPrice);
                const categoryId = document.getElementById('product-category-id').value;
                const image = document.getElementById('product-image').value.trim();
                const description = document.getElementById('product-description').value.trim();

                if (!name) {
                    showFormError(errEl, 'Tên Product không được để trống.');
                    return;
                }
                if (rawPrice === '' || !Number.isFinite(price) || price < 0) {
                    showFormError(errEl, 'Giá Product phải là số lớn hơn hoặc bằng 0.');
                    return;
                }

                const input = {
                    name,
                    price,
                    description: description || null,
                    image: image || null,
                    categoryId: categoryId ? String(categoryId) : null
                };

                const submitBtn = document.getElementById('product-submit-btn');
                if (submitBtn) submitBtn.disabled = true;

                try {
                    if (id) {
                        const res = await executeGraphQL(
                            GQL.UPDATE_PRODUCT,
                            { id: String(id), input },
                            'updateProduct'
                        );
                        closeDialog(productDialog);
                        await Promise.all([loadProductsPage(), refreshHomeShowcase(true)]);
                        setStatus(`Đã cập nhật Product "${res.updateProduct.name}" (#${id}) thành công!`, 'ok');
                    } else {
                        const res = await executeGraphQL(
                            GQL.CREATE_PRODUCT,
                            { input },
                            'createProduct'
                        );
                        closeDialog(productDialog);
                        await Promise.all([loadProductsPage(0), refreshHomeShowcase(true)]);
                        setStatus(`Đã thêm mới Product "${res.createProduct.name}" (#${res.createProduct.id}) thành công!`, 'ok');
                    }
                } catch (err) {
                    showFormError(errEl, err.message || 'Không thể lưu Product.');
                } finally {
                    if (submitBtn) submitBtn.disabled = false;
                }
            });
        }

        // Submit Category Form (Create / Update)
        const categoryForm = document.getElementById('category-form');
        if (categoryForm) {
            categoryForm.addEventListener('submit', async (e) => {
                if (e.submitter && e.submitter.getAttribute('formmethod') === 'dialog') {
                    return; // Native HTML5 method="dialog" cancel
                }
                e.preventDefault();

                const errEl = document.getElementById('category-form-error');
                showFormError(errEl, '');

                const id = document.getElementById('category-id').value.trim();
                const name = document.getElementById('category-name').value.trim();
                const icon = document.getElementById('category-icon').value.trim();

                if (!name) {
                    showFormError(errEl, 'Tên Category không được để trống.');
                    return;
                }

                const input = {
                    name,
                    icon: icon || null
                };

                const submitBtn = document.getElementById('category-submit-btn');
                if (submitBtn) submitBtn.disabled = true;

                try {
                    if (id) {
                        const res = await executeGraphQL(
                            GQL.UPDATE_CATEGORY,
                            { id: String(id), input },
                            'updateCategory'
                        );
                        closeDialog(categoryDialog);
                        await syncAllCategories();
                        await Promise.all([
                            loadCategoriesPage(),
                            loadProductsPage(),
                            refreshHomeShowcase(true)
                        ]);
                        setStatus(`Đã cập nhật Category "${res.updateCategory.name}" (#${id}) thành công!`, 'ok');
                    } else {
                        const res = await executeGraphQL(
                            GQL.CREATE_CATEGORY,
                            { input },
                            'createCategory'
                        );
                        closeDialog(categoryDialog);
                        await syncAllCategories();
                        await Promise.all([
                            loadCategoriesPage(0),
                            loadProductsPage(),
                            refreshHomeShowcase(true)
                        ]);
                        setStatus(`Đã thêm mới Category "${res.createCategory.name}" (#${res.createCategory.id}) thành công!`, 'ok');
                    }
                } catch (err) {
                    showFormError(errEl, err.message || 'Không thể lưu Category.');
                } finally {
                    if (submitBtn) submitBtn.disabled = false;
                }
            });
        }

        // Confirm Delete Handler
        const btnConfirmDelete = document.getElementById('btn-confirm-delete');
        if (btnConfirmDelete) {
            btnConfirmDelete.addEventListener('click', async () => {
                if (!state.pendingDelete) {
                    closeDialog(confirmDeleteDialog);
                    return;
                }
                const target = state.pendingDelete;
                btnConfirmDelete.disabled = true;
                try {
                    if (target.type === 'category') {
                        await executeGraphQL(
                            GQL.DELETE_CATEGORY,
                            { id: String(target.id) },
                            'deleteCategory'
                        );
                        closeDialog(confirmDeleteDialog);
                        state.pendingDelete = null;
                        await syncAllCategories();
                        await Promise.all([
                            loadCategoriesPage(),
                            loadProductsPage(),
                            refreshHomeShowcase(true)
                        ]);
                        setStatus(`Đã xóa Category "${target.name}" (#${target.id}) thành công.`, 'ok');
                    } else {
                        await executeGraphQL(
                            GQL.DELETE_PRODUCT,
                            { id: String(target.id) },
                            'deleteProduct'
                        );
                        closeDialog(confirmDeleteDialog);
                        state.pendingDelete = null;
                        await Promise.all([
                            loadProductsPage(),
                            refreshHomeShowcase(true)
                        ]);
                        setStatus(`Đã xóa Product "${target.name}" (#${target.id}) thành công.`, 'ok');
                    }
                } catch (err) {
                    closeDialog(confirmDeleteDialog);
                    setStatus(`Không thể xóa ${target.type} "${target.name}": ${err.message}`, 'err');
                } finally {
                    btnConfirmDelete.disabled = false;
                }
            });
        }
    }

    // =========================================================================
    // Bootstrap
    // =========================================================================
    async function init() {
        bindEvents();
        try {
            await syncAllCategories();

            if (isHomePage) {
                const urlParams = new URLSearchParams(window.location.search);
                const deepLinkCatId = urlParams.get('categoryId');
                if (deepLinkCatId) {
                    await Promise.all([
                        loadHomeProductsByCategory(deepLinkCatId, findCategoryNameById(deepLinkCatId), true),
                        loadProductsPage(0),
                        loadCategoriesPage(0)
                    ]);
                    setStatus(
                        `Đã tải sản phẩm của Category "${findCategoryNameById(deepLinkCatId)}" cùng bảng CRUD phân trang.`,
                        'ok'
                    );
                } else {
                    await Promise.all([
                        loadHomeProductsPriceAsc(true),
                        loadProductsPage(0),
                        loadCategoriesPage(0)
                    ]);
                    setStatus(
                        `Sẵn sàng! Đã tải ${state.home.items.length} Product giá Thấp → Cao và dữ liệu phân trang qua GraphQL.`,
                        'ok'
                    );
                }
            } else {
                await Promise.all([
                    loadProductsPage(0),
                    loadCategoriesPage(0)
                ]);
                setStatus(
                    'Đã đồng bộ thành công bảng phân trang Product & Category qua GraphQL AJAX.',
                    'ok'
                );
            }
        } catch (err) {
            setStatus(`Khởi tạo dữ liệu GraphQL gặp lỗi: ${err.message}`, 'err');
        }
    }

    init();
})();
