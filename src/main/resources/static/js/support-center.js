(function () {
    let stompClient = null;
    let roomSubscription = null;
    let queueSubscription = null;
    let notifySubscription = null;
    let currentRoomCode = null;
    let roomsCache = [];
    let pendingFile = null;
    let reconnectDelay = 500;
    let reconnectTimer = null;
    let typingTimer = null;

    const STATUS_LABELS = {
        WAITING: "Chờ tiếp nhận",
        ACTIVE: "Đang xử lý",
        WAITING_CUSTOMER: "Chờ khách phản hồi",
        RESOLVED: "Đã giải quyết",
        CLOSED: "Đã đóng"
    };

    function setConnStatus(state, label) {
        const dot = document.getElementById("wsDot");
        const txt = document.getElementById("wsStatusText");
        if (dot) {
            dot.className = "dt-conn-dot" + (state === "online" ? " online" : state === "reconnecting" ? " reconnecting" : "");
        }
        if (txt) txt.textContent = label;
    }

    function authImageUrl(url) {
        const s = DanhTech.getSession();
        if (!url) return "";
        if (url.startsWith("/api/media/support/") && s?.accessToken) {
            const sep = url.includes("?") ? "&" : "?";
            return url + sep + "token=" + encodeURIComponent(s.accessToken);
        }
        return url;
    }

    async function quickDemoLogin(username, password) {
        try {
            await DanhTech.login(username, password);
            await bootstrapSupport();
        } catch (err) {
            DanhTech.toast(err.message, "error");
        }
    }

    async function bootstrapSupport() {
        const session = DanhTech.getSession();
        const gate = document.getElementById("supportAuthGate");
        const workspace = document.getElementById("supportWorkspace");
        if (!session?.accessToken) {
            if (gate) gate.style.display = "block";
            if (workspace) workspace.style.display = "none";
            return;
        }
        if (gate) gate.style.display = "none";
        if (workspace) workspace.style.display = "grid";

        const adminControls = document.getElementById("adminRoomControls");
        if (adminControls) {
            adminControls.style.display = DanhTech.isAdmin() ? "flex" : "none";
        }
        const statusFilter = document.getElementById("roomStatusFilter");
        if (statusFilter) {
            statusFilter.style.display = DanhTech.isAdmin() ? "block" : "none";
        }

        await loadRooms();
        connectStomp();

        const initialRoom = document.getElementById("initialRoomCode")?.value;
        if (initialRoom && roomsCache.some(r => r.roomCode === initialRoom)) {
            await selectRoom(initialRoom);
        } else if (roomsCache.length > 0 && !currentRoomCode) {
            await selectRoom(roomsCache[0].roomCode);
        }
    }

    async function loadRooms() {
        const filterVal = document.getElementById("roomStatusFilter")?.value || "";
        const url = filterVal && DanhTech.isAdmin()
            ? "/api/support/rooms?status=" + encodeURIComponent(filterVal)
            : "/api/support/rooms";
        try {
            const res = await DanhTech.api(url);
            roomsCache = res.data || [];
            renderRooms();
        } catch (err) {
            DanhTech.toast(err.message, "error");
        }
    }

    function renderRooms() {
        const listEl = document.getElementById("roomList");
        if (!listEl) return;
        if (roomsCache.length === 0) {
            listEl.innerHTML = `<div style="padding:24px;text-align:center;" class="dt-muted">Chưa có phiên hỗ trợ nào. Hãy tạo yêu cầu mới ở phía trên.</div>`;
            return;
        }
        const isAdmin = DanhTech.isAdmin();
        listEl.innerHTML = roomsCache.map(room => {
            const unread = isAdmin ? (room.unreadCount || 0) : (room.customerUnreadCount || 0);
            const activeClass = room.roomCode === currentRoomCode ? " active" : "";
            const productBadge = room.productName
                ? `<div style="font-size:0.76rem;color:#0f766e;margin-top:4px;">🛍️ ${DanhTech.escapeHtml(room.productName)}</div>`
                : "";
            return `
                <div class="dt-room-item${activeClass}" onclick="SupportCenter.selectRoom('${DanhTech.escapeHtml(room.roomCode)}')">
                    <div style="display:flex;justify-content:space-between;align-items:center;gap:6px;">
                        <strong style="font-size:0.92rem;">${DanhTech.escapeHtml(room.topic)}</strong>
                        ${unread > 0 ? `<span class="dt-badge">${unread}</span>` : ""}
                    </div>
                    <div style="display:flex;justify-content:space-between;align-items:center;margin-top:5px;">
                        <span class="dt-muted" style="font-size:0.78rem;">${DanhTech.escapeHtml(room.customerName)} · ${DanhTech.escapeHtml(room.roomCode)}</span>
                        <span class="dt-status dt-status-${room.status}">${STATUS_LABELS[room.status] || room.status}</span>
                    </div>
                    ${productBadge}
                    <div class="dt-muted" style="font-size:0.8rem;margin-top:5px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">
                        ${DanhTech.escapeHtml(room.lastMessage || "")}
                    </div>
                </div>
            `;
        }).join("");
    }

    function connectStomp() {
        const session = DanhTech.getSession();
        if (!session?.accessToken) return;
        if (stompClient && stompClient.connected) return;

        setConnStatus("reconnecting", "Đang kết nối WebSocket...");
        const socket = new SockJS("/ws");
        stompClient = Stomp.over(socket);
        stompClient.debug = null;

        const headers = { Authorization: "Bearer " + session.accessToken };
        stompClient.connect(headers, () => {
            reconnectDelay = 500;
            setConnStatus("online", "Đã kết nối Realtime (STOMP)");

            if (DanhTech.isAdmin()) {
                queueSubscription = stompClient.subscribe("/topic/rooms", (frame) => {
                    try {
                        const updated = JSON.parse(frame.body);
                        const filterVal = document.getElementById("roomStatusFilter")?.value || "";
                        roomsCache = filterVal ? updated.filter(r => r.status === filterVal) : updated;
                        renderRooms();
                        syncCurrentRoomHeader();
                    } catch { /* ignore */ }
                });
                notifySubscription = stompClient.subscribe("/topic/notify.admins", (frame) => {
                    try {
                        const data = JSON.parse(frame.body);
                        DanhTech.updateBadge("dtSupportBadge", data.unreadSupportMessages || 0);
                    } catch { /* ignore */ }
                });
            } else if (session.user?.username) {
                notifySubscription = stompClient.subscribe("/topic/notify." + session.user.username, (frame) => {
                    try {
                        const data = JSON.parse(frame.body);
                        DanhTech.updateBadge("dtSupportBadge", data.unreadSupportMessages || 0);
                        loadRooms();
                    } catch { /* ignore */ }
                });
            }

            if (currentRoomCode) {
                subscribeRoom(currentRoomCode);
            }
        }, () => {
            setConnStatus("reconnecting", "Mất kết nối — thử lại sau " + (reconnectDelay / 1000).toFixed(1) + "s");
            clearTimeout(reconnectTimer);
            reconnectTimer = setTimeout(() => {
                reconnectDelay = Math.min(reconnectDelay * 2, 15000);
                connectStomp();
            }, reconnectDelay);
        });
    }

    function subscribeRoom(roomCode) {
        if (roomSubscription) {
            try { roomSubscription.unsubscribe(); } catch { /* ignore */ }
            roomSubscription = null;
        }
        if (!stompClient || !stompClient.connected) return;

        roomSubscription = stompClient.subscribe("/topic/rooms." + roomCode, (frame) => {
            const msg = JSON.parse(frame.body);
            if (msg.type === "TYPING") {
                showTyping(msg);
                return;
            }
            appendMessage(msg);
            if (msg.type === "STATUS" || msg.type === "CLOSE") {
                loadRooms();
            }
        });
    }

    function showTyping(msg) {
        const s = DanhTech.getSession();
        if (msg.senderUsername === s?.user?.username) return;
        const indicator = document.getElementById("typingIndicator");
        if (!indicator) return;
        indicator.textContent = (msg.senderName || "Đối phương") + " đang nhập...";
        clearTimeout(typingTimer);
        typingTimer = setTimeout(() => { indicator.textContent = ""; }, 2200);
    }

    async function selectRoom(roomCode) {
        currentRoomCode = roomCode;
        renderRooms();
        syncCurrentRoomHeader();
        subscribeRoom(roomCode);

        try {
            const res = await DanhTech.api("/api/support/rooms/" + encodeURIComponent(roomCode) + "/messages");
            const box = document.getElementById("messagesBox");
            if (box) {
                box.innerHTML = "";
                (res.data || []).forEach(appendMessage);
            }
            await DanhTech.api("/api/support/rooms/" + encodeURIComponent(roomCode) + "/read", { method: "POST" });
            await DanhTech.refreshBadges();
        } catch (err) {
            DanhTech.toast(err.message, "error");
        }
    }

    function syncCurrentRoomHeader() {
        const room = roomsCache.find(r => r.roomCode === currentRoomCode);
        const titleEl = document.getElementById("activeRoomTitle");
        const metaEl = document.getElementById("activeRoomMeta");
        const statusSel = document.getElementById("adminStatusSelect");
        if (!room) return;
        if (titleEl) titleEl.textContent = room.topic;
        if (metaEl) {
            const prod = room.productName ? " · Sản phẩm: " + room.productName : "";
            metaEl.innerHTML = `Mã phòng: <strong>${DanhTech.escapeHtml(room.roomCode)}</strong> · Khách: ${DanhTech.escapeHtml(room.customerName)}${DanhTech.escapeHtml(prod)} <span class="dt-status dt-status-${room.status}" style="margin-left:6px;">${STATUS_LABELS[room.status] || room.status}</span>`;
        }
        if (statusSel) statusSel.value = room.status;
    }

    function appendMessage(msg) {
        const box = document.getElementById("messagesBox");
        if (!box) return;
        const s = DanhTech.getSession();
        const isMine = msg.senderUsername && msg.senderUsername === s?.user?.username;
        const isSystem = msg.senderRole === "SYSTEM" || msg.type === "JOIN" || msg.type === "CLOSE" || msg.type === "STATUS";

        const div = document.createElement("div");
        if (isSystem) {
            div.className = "dt-msg dt-msg-system";
            div.textContent = msg.content;
        } else {
            div.className = "dt-msg " + (isMine ? "dt-msg-mine" : "dt-msg-other");
            const timeStr = msg.timestamp ? msg.timestamp.substring(11, 16) : "";
            let imgHtml = "";
            if (msg.attachmentUrl) {
                const fullUrl = authImageUrl(msg.attachmentUrl);
                imgHtml = `<img class="dt-msg-img" src="${DanhTech.escapeHtml(fullUrl)}" alt="${DanhTech.escapeHtml(msg.attachmentName || "Hình ảnh")}" onclick="DanhTech.openLightbox('${DanhTech.escapeHtml(fullUrl)}')">`;
            }
            div.innerHTML = `
                <div class="dt-msg-meta">${DanhTech.escapeHtml(msg.senderName || msg.senderUsername)} · ${timeStr}</div>
                ${msg.content ? `<div>${DanhTech.escapeHtml(msg.content)}</div>` : ""}
                ${imgHtml}
            `;
        }
        box.appendChild(div);
        box.scrollTop = box.scrollHeight;
    }

    async function createRoom(e) {
        e.preventDefault();
        const topic = document.getElementById("newRoomTopic").value.trim();
        const initialMessage = document.getElementById("newRoomMessage").value.trim();
        const productIdEl = document.getElementById("linkedProductId");
        const productId = productIdEl && productIdEl.value ? Number(productIdEl.value) : null;

        if (!topic) {
            DanhTech.toast("Vui lòng nhập chủ đề cần hỗ trợ.", "error");
            return;
        }
        try {
            const res = await DanhTech.api("/api/support/rooms", {
                method: "POST",
                body: JSON.stringify({ topic, initialMessage, productId })
            });
            document.getElementById("newRoomTopic").value = "";
            document.getElementById("newRoomMessage").value = "";
            DanhTech.toast("Đã tạo yêu cầu hỗ trợ thành công!", "success");
            await loadRooms();
            await selectRoom(res.data.roomCode);
        } catch (err) {
            DanhTech.toast(err.message, "error");
        }
    }

    async function sendMessage(e) {
        e.preventDefault();
        if (!currentRoomCode) {
            DanhTech.toast("Vui lòng chọn hoặc tạo một phiên hỗ trợ.", "error");
            return;
        }
        const input = document.getElementById("chatInput");
        const content = input.value.trim();

        if (pendingFile) {
            const formData = new FormData();
            formData.append("file", pendingFile);
            formData.append("caption", content);
            try {
                await DanhTech.api("/api/support/rooms/" + encodeURIComponent(currentRoomCode) + "/attachments", {
                    method: "POST",
                    body: formData
                });
                input.value = "";
                clearSelectedImage();
            } catch (err) {
                DanhTech.toast(err.message, "error");
            }
            return;
        }

        if (!content) return;
        if (!stompClient || !stompClient.connected) {
            DanhTech.toast("WebSocket chưa sẵn sàng, vui lòng chờ kết nối lại.", "error");
            return;
        }

        stompClient.send("/app/chat.send/" + currentRoomCode, {}, JSON.stringify({
            roomCode: currentRoomCode,
            content
        }));
        input.value = "";
    }

    function sendTyping() {
        if (!currentRoomCode || !stompClient || !stompClient.connected) return;
        stompClient.send("/app/chat.typing/" + currentRoomCode, {}, JSON.stringify({
            roomCode: currentRoomCode,
            content: "..."
        }));
    }

    function handleImagePick(input) {
        const file = input.files?.[0];
        if (!file) return;
        if (file.size > 5 * 1024 * 1024) {
            DanhTech.toast("Ảnh vượt quá giới hạn 5 MB.", "error");
            input.value = "";
            return;
        }
        pendingFile = file;
        const bar = document.getElementById("imagePreviewBar");
        const img = document.getElementById("imagePreviewThumb");
        const name = document.getElementById("imagePreviewName");
        if (bar && img && name) {
            img.src = URL.createObjectURL(file);
            name.textContent = file.name + " (" + Math.round(file.size / 1024) + " KB)";
            bar.style.display = "flex";
        }
    }

    function clearSelectedImage() {
        pendingFile = null;
        const input = document.getElementById("chatImageInput");
        if (input) input.value = "";
        const bar = document.getElementById("imagePreviewBar");
        if (bar) bar.style.display = "none";
    }

    async function updateStatus() {
        if (!currentRoomCode) return;
        const status = document.getElementById("adminStatusSelect")?.value;
        try {
            await DanhTech.api("/api/support/rooms/" + encodeURIComponent(currentRoomCode) + "/status", {
                method: "PATCH",
                body: JSON.stringify({ status })
            });
            DanhTech.toast("Đã cập nhật trạng thái phòng hỗ trợ.", "success");
            await loadRooms();
            syncCurrentRoomHeader();
        } catch (err) {
            DanhTech.toast(err.message, "error");
        }
    }

    async function closeCurrentRoom() {
        if (!currentRoomCode) return;
        try {
            await DanhTech.api("/api/support/rooms/" + encodeURIComponent(currentRoomCode) + "/close", {
                method: "POST"
            });
            DanhTech.toast("Đã đóng phiên hỗ trợ.", "info");
            await loadRooms();
            syncCurrentRoomHeader();
        } catch (err) {
            DanhTech.toast(err.message, "error");
        }
    }

    document.addEventListener("DOMContentLoaded", bootstrapSupport);

    window.SupportCenter = {
        quickDemoLogin,
        loadRooms,
        selectRoom,
        createRoom,
        sendMessage,
        sendTyping,
        handleImagePick,
        clearSelectedImage,
        updateStatus,
        closeCurrentRoom
    };
})();
