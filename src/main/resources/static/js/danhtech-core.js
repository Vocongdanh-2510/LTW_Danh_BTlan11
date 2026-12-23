window.DanhTech = (function () {
    const STORAGE_KEY = "danhtech_session_v1";

    function getSession() {
        try {
            const raw = localStorage.getItem(STORAGE_KEY);
            return raw ? JSON.parse(raw) : null;
        } catch {
            return null;
        }
    }

    function saveSession(authData) {
        if (!authData || !authData.accessToken) return;
        const session = {
            accessToken: authData.accessToken,
            refreshToken: authData.refreshToken || "",
            user: authData.user || null
        };
        localStorage.setItem(STORAGE_KEY, JSON.stringify(session));
        syncNavbar();
    }

    function clearSession() {
        localStorage.removeItem(STORAGE_KEY);
        syncNavbar();
    }

    function isAdmin() {
        const s = getSession();
        return s?.user?.role === "ROLE_ADMIN";
    }

    function formatVnd(amount) {
        const num = Number(amount || 0);
        return new Intl.NumberFormat("vi-VN").format(num) + " ₫";
    }

    function escapeHtml(str) {
        if (str === null || str === undefined) return "";
        return String(str)
            .replace(/&/g, "&amp;")
            .replace(/</g, "&lt;")
            .replace(/>/g, "&gt;")
            .replace(/"/g, "&quot;")
            .replace(/'/g, "&#39;");
    }

    function toast(message, type = "info") {
        let wrap = document.getElementById("dtToastWrap");
        if (!wrap) {
            wrap = document.createElement("div");
            wrap.id = "dtToastWrap";
            wrap.className = "dt-toast-wrap";
            document.body.appendChild(wrap);
        }
        const el = document.createElement("div");
        el.className = "dt-toast " + type;
        el.textContent = message;
        wrap.appendChild(el);
        setTimeout(() => el.remove(), 3500);
    }

    function openLightbox(url) {
        const box = document.getElementById("dtLightbox");
        const img = document.getElementById("dtLightboxImg");
        if (box && img) {
            img.src = url;
            box.classList.add("open");
        }
    }

    function closeLightbox() {
        const box = document.getElementById("dtLightbox");
        if (box) box.classList.remove("open");
    }

    async function api(url, options = {}) {
        const session = getSession();
        const headers = Object.assign({}, options.headers || {});
        if (!(options.body instanceof FormData) && !headers["Content-Type"]) {
            headers["Content-Type"] = "application/json";
        }
        if (session?.accessToken) {
            headers["Authorization"] = "Bearer " + session.accessToken;
        }
        const res = await fetch(url, Object.assign({}, options, { headers }));
        const text = await res.text();
        let json = null;
        try {
            json = text ? JSON.parse(text) : null;
        } catch {
            json = { success: res.ok, message: text };
        }
        if (!res.ok) {
            throw new Error(json?.message || "Yêu cầu thất bại (HTTP " + res.status + ")");
        }
        return json;
    }

    async function login(username, password) {
        const res = await api("/api/auth/login", {
            method: "POST",
            body: JSON.stringify({ username, password })
        });
        saveSession(res.data);
        toast("Đăng nhập thành công: " + (res.data?.user?.fullName || username), "success");
        await refreshBadges();
        return res.data;
    }

    async function register(payload) {
        const res = await api("/api/auth/register", {
            method: "POST",
            body: JSON.stringify(payload)
        });
        toast("Đăng ký tài khoản thành công! Bạn có thể đăng nhập ngay.", "success");
        return res.data;
    }

    async function logout() {
        const s = getSession();
        try {
            if (s?.accessToken) {
                await api("/api/auth/logout", {
                    method: "POST",
                    body: JSON.stringify({ refreshToken: s.refreshToken || "" })
                });
            }
        } catch {
            // ignore logout error
        }
        clearSession();
        toast("Đã đăng xuất.", "info");
        window.location.href = "/";
    }

    async function addToCart(productId, quantity = 1) {
        const s = getSession();
        if (!s?.accessToken) {
            toast("Vui lòng đăng nhập để thêm sản phẩm vào giỏ hàng.", "error");
            setTimeout(() => { window.location.href = "/login"; }, 700);
            return;
        }
        try {
            const res = await api("/api/cart/items", {
                method: "POST",
                body: JSON.stringify({ productId, quantity })
            });
            updateBadge("dtCartBadge", res.data?.totalQuantity || 0);
            toast("Đã thêm sản phẩm vào giỏ hàng!", "success");
        } catch (err) {
            toast(err.message, "error");
        }
    }

    function updateBadge(id, count) {
        const el = document.getElementById(id);
        if (!el) return;
        const n = Number(count || 0);
        el.textContent = n > 99 ? "99+" : String(n);
        el.classList.toggle("hidden", n <= 0);
    }

    async function refreshBadges() {
        const s = getSession();
        if (!s?.accessToken) {
            updateBadge("dtCartBadge", 0);
            updateBadge("dtSupportBadge", 0);
            return;
        }
        try {
            const res = await api("/api/support/notifications");
            const data = res.data || {};
            updateBadge("dtSupportBadge", data.unreadSupportMessages || 0);
            updateBadge("dtCartBadge", data.cartQuantity || 0);
        } catch {
            // token might be expired
        }
    }

    function syncNavbar() {
        const s = getSession();
        const box = document.getElementById("dtUserArea");
        const adminLink = document.getElementById("dtNavAdmin");
        if (adminLink) {
            adminLink.style.display = s?.user?.role === "ROLE_ADMIN" ? "inline-flex" : "none";
        }
        if (!box) return;
        if (s?.user) {
            const roleText = s.user.role === "ROLE_ADMIN" ? "ADMIN" : "USER";
            box.innerHTML = `
                <span class="dt-user-pill">
                    <span>${escapeHtml(s.user.fullName || s.user.username)}</span>
                    <span class="dt-role-tag">${roleText}</span>
                </span>
                <button class="dt-btn dt-btn-outline dt-btn-sm" onclick="DanhTech.logout()">Đăng xuất</button>
            `;
        } else {
            box.innerHTML = `
                <a class="dt-btn dt-btn-outline dt-btn-sm" href="/login">Đăng nhập</a>
                <a class="dt-btn dt-btn-primary dt-btn-sm" href="/register">Đăng ký</a>
            `;
        }
    }

    function init() {
        syncNavbar();
        refreshBadges();
        const lightbox = document.getElementById("dtLightbox");
        if (lightbox) {
            lightbox.addEventListener("click", closeLightbox);
        }
    }

    document.addEventListener("DOMContentLoaded", init);

    return {
        getSession,
        saveSession,
        clearSession,
        isAdmin,
        formatVnd,
        escapeHtml,
        toast,
        openLightbox,
        closeLightbox,
        api,
        login,
        register,
        logout,
        addToCart,
        refreshBadges,
        updateBadge,
        syncNavbar
    };
})();
