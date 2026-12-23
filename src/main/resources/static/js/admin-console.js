(function () {
    let categoriesCache = [];
    let productsCache = [];

    async function initAdmin() {
        const s = DanhTech.getSession();
        const gate = document.getElementById("adminAuthGate");
        const panel = document.getElementById("adminPanel");
        if (!s?.accessToken || !DanhTech.isAdmin()) {
            if (gate) gate.style.display = "block";
            if (panel) panel.style.display = "none";
            return;
        }
        if (gate) gate.style.display = "none";
        if (panel) panel.style.display = "block";

        await Promise.all([loadStats(), loadCategories(), loadProducts(), loadSupportQueue()]);
    }

    async function loginAsAdmin() {
        try {
            await DanhTech.login("admin", "123456");
            await initAdmin();
        } catch (err) {
            DanhTech.toast(err.message, "error");
        }
    }

    function switchTab(tabId) {
        document.querySelectorAll(".admin-tab-btn").forEach(b => b.classList.remove("dt-btn-primary"));
        document.querySelectorAll(".admin-tab-btn").forEach(b => b.classList.add("dt-btn-outline"));
        const activeBtn = document.querySelector(`[data-tab="${tabId}"]`);
        if (activeBtn) {
            activeBtn.classList.remove("dt-btn-outline");
            activeBtn.classList.add("dt-btn-primary");
        }
        document.querySelectorAll(".admin-tab-pane").forEach(p => p.style.display = "none");
        const pane = document.getElementById("tab-" + tabId);
        if (pane) pane.style.display = "block";
    }

    async function loadStats() {
        try {
            const res = await DanhTech.api("/api/admin/dashboard");
            const d = res.data || {};
            setText("statCategories", d.totalCategories);
            setText("statProducts", d.totalProducts);
            setText("statUsers", d.totalUsers);
            setText("statWaiting", d.waitingRooms);
            setText("statActive", d.activeRooms);
            setText("statUnread", d.totalUnreadForAgents);
        } catch (err) {
            DanhTech.toast(err.message, "error");
        }
    }

    async function loadCategories() {
        const res = await DanhTech.api("/api/categories");
        categoriesCache = res.data || [];
        const tbody = document.getElementById("adminCategoryRows");
        if (tbody) {
            tbody.innerHTML = categoriesCache.map(c => `
                <tr>
                    <td>${c.id}</td>
                    <td><strong>${DanhTech.escapeHtml(c.icon || "📦")} ${DanhTech.escapeHtml(c.name)}</strong></td>
                    <td><code>${DanhTech.escapeHtml(c.slug)}</code></td>
                    <td>${c.productCount}</td>
                    <td>
                        <button class="dt-btn dt-btn-danger dt-btn-sm" onclick="AdminConsole.deleteCategory(${c.id})">Xóa</button>
                    </td>
                </tr>
            `).join("");
        }
        const select = document.getElementById("prodCategoryId");
        if (select) {
            select.innerHTML = `<option value="">-- Chọn danh mục --</option>` +
                categoriesCache.map(c => `<option value="${c.id}">${DanhTech.escapeHtml(c.name)}</option>`).join("");
        }
    }

    async function createCategory(e) {
        e.preventDefault();
        const payload = {
            name: document.getElementById("catName").value.trim(),
            icon: document.getElementById("catIcon").value.trim() || "📦",
            description: document.getElementById("catDesc").value.trim()
        };
        try {
            await DanhTech.api("/api/admin/categories", { method: "POST", body: JSON.stringify(payload) });
            e.target.reset();
            DanhTech.toast("Đã tạo danh mục mới.", "success");
            await Promise.all([loadCategories(), loadStats()]);
        } catch (err) {
            DanhTech.toast(err.message, "error");
        }
    }

    async function deleteCategory(id) {
        if (!confirm("Xóa danh mục #" + id + "?")) return;
        try {
            await DanhTech.api("/api/admin/categories/" + id, { method: "DELETE" });
            DanhTech.toast("Đã xóa danh mục.", "info");
            await Promise.all([loadCategories(), loadStats()]);
        } catch (err) {
            DanhTech.toast(err.message, "error");
        }
    }

    async function loadProducts() {
        const res = await DanhTech.api("/api/products");
        productsCache = res.data || [];
        const tbody = document.getElementById("adminProductRows");
        if (tbody) {
            tbody.innerHTML = productsCache.map(p => `
                <tr>
                    <td>${p.id}</td>
                    <td>
                        <div style="display:flex;align-items:center;gap:10px;">
                            <img src="${DanhTech.escapeHtml(p.imageUrl || "/images/product-default.svg")}" style="width:44px;height:36px;object-fit:cover;border-radius:6px;">
                            <div>
                                <strong>${DanhTech.escapeHtml(p.name)}</strong>
                                <div class="dt-muted" style="font-size:0.76rem;">SKU: ${DanhTech.escapeHtml(p.sku || "N/A")}</div>
                            </div>
                        </div>
                    </td>
                    <td>${DanhTech.escapeHtml(p.categoryName || "—")}</td>
                    <td><strong>${DanhTech.formatVnd(p.price)}</strong></td>
                    <td>${p.stockQuantity ?? 0}</td>
                    <td>
                        <button class="dt-btn dt-btn-danger dt-btn-sm" onclick="AdminConsole.deleteProduct(${p.id})">Xóa</button>
                    </td>
                </tr>
            `).join("");
        }
    }

    async function createProduct(e) {
        e.preventDefault();
        let imageUrl = "/images/product-default.svg";
        const fileInput = document.getElementById("prodImageFile");
        try {
            if (fileInput?.files?.[0]) {
                const fd = new FormData();
                fd.append("file", fileInput.files[0]);
                const upRes = await DanhTech.api("/api/admin/media/products", { method: "POST", body: fd });
                imageUrl = upRes.data.publicUrl;
            }
            const catId = document.getElementById("prodCategoryId").value;
            const payload = {
                name: document.getElementById("prodName").value.trim(),
                sku: document.getElementById("prodSku").value.trim(),
                price: Number(document.getElementById("prodPrice").value),
                stockQuantity: Number(document.getElementById("prodStock").value || 10),
                categoryId: catId ? Number(catId) : null,
                description: document.getElementById("prodDesc").value.trim(),
                imageUrl
            };
            await DanhTech.api("/api/admin/products", { method: "POST", body: JSON.stringify(payload) });
            e.target.reset();
            DanhTech.toast("Đã thêm sản phẩm mới!", "success");
            await Promise.all([loadProducts(), loadStats()]);
        } catch (err) {
            DanhTech.toast(err.message, "error");
        }
    }

    async function deleteProduct(id) {
        if (!confirm("Xóa sản phẩm #" + id + "?")) return;
        try {
            await DanhTech.api("/api/admin/products/" + id, { method: "DELETE" });
            DanhTech.toast("Đã xóa sản phẩm.", "info");
            await Promise.all([loadProducts(), loadStats()]);
        } catch (err) {
            DanhTech.toast(err.message, "error");
        }
    }

    async function loadSupportQueue() {
        const status = document.getElementById("adminQueueFilter")?.value || "";
        const url = status ? "/api/support/rooms?status=" + encodeURIComponent(status) : "/api/support/rooms";
        const res = await DanhTech.api(url);
        const rooms = res.data || [];
        const tbody = document.getElementById("adminSupportRows");
        if (tbody) {
            tbody.innerHTML = rooms.map(r => `
                <tr>
                    <td><code>${DanhTech.escapeHtml(r.roomCode)}</code></td>
                    <td><strong>${DanhTech.escapeHtml(r.customerName)}</strong></td>
                    <td>
                        ${DanhTech.escapeHtml(r.topic)}
                        ${r.productName ? `<div class="dt-muted" style="font-size:0.76rem;">🛍️ ${DanhTech.escapeHtml(r.productName)}</div>` : ""}
                    </td>
                    <td><span class="dt-status dt-status-${r.status}">${r.status}</span></td>
                    <td>${r.unreadCount > 0 ? `<span class="dt-badge">${r.unreadCount}</span>` : "0"}</td>
                    <td>
                        <a class="dt-btn dt-btn-primary dt-btn-sm" href="/support?roomCode=${encodeURIComponent(r.roomCode)}">Mở chat</a>
                    </td>
                </tr>
            `).join("") || `<tr><td colspan="6" style="text-align:center;" class="dt-muted">Không có yêu cầu hỗ trợ nào.</td></tr>`;
        }
    }

    function setText(id, val) {
        const el = document.getElementById(id);
        if (el) el.textContent = String(val ?? 0);
    }

    document.addEventListener("DOMContentLoaded", initAdmin);

    window.AdminConsole = {
        loginAsAdmin,
        switchTab,
        createCategory,
        deleteCategory,
        createProduct,
        deleteProduct,
        loadSupportQueue
    };
})();
