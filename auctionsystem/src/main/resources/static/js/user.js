let token = localStorage.getItem('token');
let currentUser = null;
let stompClient = null;

// THÊM: Hàm in log trực tiếp ra màn hình HTML
function printToScreen(title, data) {
    let debugBox = document.getElementById('onScreenDebug');
    if (!debugBox) {
        debugBox = document.createElement('div');
        debugBox.id = 'onScreenDebug';
        debugBox.className = 'bg-dark text-success p-3 rounded';
        debugBox.style.cssText = 'position: fixed; bottom: 10px; right: 10px; width: 400px; height: 300px; overflow-y: auto; z-index: 9999; opacity: 0.95; font-family: monospace; font-size: 12px; box-shadow: 0 0 15px rgba(0,0,0,0.8);';
        
        const closeBtn = document.createElement('button');
        closeBtn.innerHTML = 'ĐÓNG';
        closeBtn.className = 'btn btn-sm btn-danger float-end fw-bold';
        closeBtn.onclick = () => debugBox.style.display = 'none';
        debugBox.appendChild(closeBtn);
        
        const titleEl = document.createElement('h6');
        titleEl.className = 'text-warning m-0 mb-2 border-bottom pb-2 fw-bold';
        titleEl.textContent = '🛠️ CONSOLE DEBUG TRỰC TIẾP';
        debugBox.appendChild(titleEl);
        
        document.body.appendChild(debugBox);
    }
    
    const logItem = document.createElement('div');
    logItem.className = 'mb-2 border-bottom border-secondary pb-2';
    
    let safeData = "No data";
    if (typeof data === 'object' && data !== null) {
        let copy = JSON.parse(JSON.stringify(data));
        // Rút gọn ảnh base64 để không bị lag web
        if (copy.content && Array.isArray(copy.content)) {
            copy.content.forEach(item => {
                if (item.imageUrls && Array.isArray(item.imageUrls)) {
                    item.imageUrls = item.imageUrls.map(url => (url && url.length > 50) ? url.substring(0, 50) + '...[BASE64 HIDDEN]' : url);
                }
            });
        }
        safeData = JSON.stringify(copy, null, 2);
    } else {
        safeData = data;
    }
    
    logItem.innerHTML = `<strong class="text-info">${title}</strong><br><pre class="m-0 text-success mt-1" style="white-space: pre-wrap; word-break: break-all;">${safeData}</pre>`;
    debugBox.appendChild(logItem);
    debugBox.scrollTop = debugBox.scrollHeight;
}

// Check authentication and role
if (!token) {
    window.location.href = '/';
}

// Navigation Logic
function showSection(sectionId) {
    document.querySelectorAll('.section').forEach(el => el.classList.add('d-none'));
    document.getElementById(`${sectionId}-section`).classList.remove('d-none');
    
    document.querySelectorAll('.nav-link').forEach(el => el.classList.remove('active'));
    const activeLink = Array.from(document.querySelectorAll('.nav-link')).find(el => el.getAttribute('onclick').includes(sectionId));
    if(activeLink) activeLink.classList.add('active');
}

// Check if user has User role
async function checkUserRole() {
    try {
        const response = await fetch('/api/auth/me', {
            headers: { 'Authorization': `Bearer ${token}` }
        });
        if (response.ok) {
            const json = await response.json();
            const userData = json.data || json; // Đảm bảo lấy đúng object user
            
            let rawRoles = userData.roles || userData.role || userData.authorities || [];
            if (typeof rawRoles === 'string') rawRoles = [rawRoles];
            const roles = rawRoles.map(r => {
                if (typeof r === 'string') return r.toUpperCase().replace('ROLE_', '');
                if (r && r.name) return r.name.toUpperCase().replace('ROLE_', '');
                if (r && r.authority) return r.authority.toUpperCase().replace('ROLE_', '');
                return '';
            });
            
            if (!roles.includes('USER') && !roles.includes('BUYER')) {
                showNotification('Bạn không có quyền truy cập trang này', true);
                setTimeout(() => window.location.href = '/', 2000);
                return null;
            }
            return userData;
        } else {
            logout();
            return null;
        }
    } catch (e) {
        console.error('Role check error:', e);
        logout();
        return null;
    }
}

// Load user data
async function loadUserData(userData) {
    if (userData) {
        currentUser = userData;
        updateSidebarInfo();
        updateUserUI();
        return;
    }

    try {
        const response = await fetch('/api/auth/me', {
            headers: { 'Authorization': `Bearer ${token}` }
        });
        if (response.ok) {
            const json = await response.json();
            currentUser = json.data || json;
            updateSidebarInfo();
            updateUserUI();
        } else {
            console.error('Failed to load user data:', response.status);
            showNotification('Không thể tải thông tin người dùng', true);
        }
    } catch (e) {
        console.error('Load user data error:', e);
        showNotification('Lỗi tải thông tin người dùng', true);
    }
}

function updateSidebarInfo() {
    // DEBUG: In dữ liệu avatar ra Console
    console.log('=== DEBUG AVATAR ===');
    console.log('User Data:', currentUser);
    console.log('Avatar URL:', currentUser.avatarUrl);
    
    document.getElementById('navName').textContent = currentUser.fullName || 'Người dùng';
    if (currentUser.avatarUrl || currentUser.avatar) {
        const navAvatar = document.getElementById('navAvatar');
        if (navAvatar) {
            navAvatar.src = currentUser.avatarUrl || currentUser.avatar;
            navAvatar.onerror = function() { this.src='data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHdpZHRoPSIzMCIgaGVpZ2h0PSIzMCI+PHJlY3Qgd2lkdGg9IjMwIiBoZWlnaHQ9IjMwIiBmaWxsPSIjY2NjIi8+PC9zdmc+'; };
        }
    }
}

function updateUserUI() {
    const userEmailEl = document.getElementById('userEmail');
    if (userEmailEl) userEmailEl.textContent = currentUser.email || '';
    
    const userFullNameEl = document.getElementById('userFullName');
    if (userFullNameEl) userFullNameEl.textContent = currentUser.fullName || '';
    
    const profileAvatar = document.getElementById('profileAvatar');
    if (profileAvatar && (currentUser.avatarUrl || currentUser.avatar)) {
        profileAvatar.src = currentUser.avatarUrl || currentUser.avatar;
        // Bỏ thuộc tính onerror để trình duyệt không tự động xóa ảnh Base64 nếu mạng load chậm
        profileAvatar.onerror = null; 
    } else if (profileAvatar) {
        console.warn('Không có dữ liệu ảnh để hiển thị cho profileAvatar');
    }

    loadWalletBalance();
    connectWebSocket();
}

// Khởi tạo STOMP WebSocket (Thay thế cho Socket.IO)
function connectWebSocket() {
    try {
    if (stompClient) {
        stompClient.deactivate();
    }
    
    const currentToken = localStorage.getItem('token');
    const currentUserId = currentUser ? currentUser.id : null;

    if (typeof window.StompJs === 'undefined' || typeof window.SockJS === 'undefined') {
        console.error('User Page: Thư viện StompJs hoặc SockJS chưa được tải.');
        return;
    }

    stompClient = new window.StompJs.Client({
        webSocketFactory: () => new window.SockJS('/ws/auction'), // Khớp với WebSocketConfig.java
        connectHeaders: {
            Authorization: currentToken ? `Bearer ${currentToken}` : ''
        },
        onConnect: (frame) => {
            console.log('User Page: STOMP Connected');
            
            // Lắng nghe cập nhật giá chung
            stompClient.subscribe('/topic/bids', (message) => {
                const data = JSON.parse(message.body);
                handleBidUpdate(data);
            });

            // Lắng nghe thông báo riêng cho user (VD: rút tiền thành công, thắng đấu giá)
            if (currentUserId) {
                stompClient.subscribe(`/user/queue/notifications-${currentUserId}`, (message) => {
                    const data = JSON.parse(message.body);
                    showNotification(data.message, data.isError || false);
                    // Tải lại các section liên quan
                    if (data.type === 'WALLET_UPDATE') {
                        loadWalletBalance();
                        loadTransactions();
                    } else if (data.type === 'AUCTION_WON' || data.type === 'PAYMENT_STATUS') {
                        loadWonAuctions();
                    }
                });
            }
        },
        onStompError: (frame) => console.error('User Page: Broker error: ' + frame.headers['message'])
    });
    stompClient.activate();
    } catch (error) {
        console.error('Lỗi khi khởi tạo WebSocket:', error);
    }
}

// --- WALLET LOGIC ---
async function loadWalletBalance() {
    console.log('=== DEBUG WALLET ===: Bắt đầu gọi API');
    try {
        const response = await fetch(`/api/users/balance?t=${Date.now()}`, {
            headers: { 'Authorization': `Bearer ${token}` }
        });
        if (response.ok) {
            const json = await response.json();
            console.log('=== DEBUG WALLET ===: Dữ liệu nhận được:', json);
            printToScreen('DỮ LIỆU VÍ TIỀN:', json);
            const data = json.data || json;
            document.getElementById('statBalance').textContent = formatVND(data.balance || 0);
            document.getElementById('walletBalanceBig').textContent = formatVND(data.balance || 0);
            
            // Cập nhật thống kê thu chi
            const incomeEl = document.getElementById('statIncome');
            const expenseEl = document.getElementById('statExpense');
            if (incomeEl) incomeEl.textContent = formatVND(data.totalIncome || 0);
            if (expenseEl) expenseEl.textContent = formatVND(data.totalExpense || 0);
        } else {
            const errorData = await response.json().catch(()=>({}));
            console.error('=== DEBUG WALLET ===: API báo lỗi:', response.status, errorData);
        }
    } catch (e) { console.error('=== DEBUG WALLET ===: Lỗi JS:', e); }
}

// Load Participating Auctions
async function loadParticipating() {
    try {
        const response = await fetch(`/api/users/participating?t=${Date.now()}`, { headers: { 'Authorization': `Bearer ${token}` } });
        if (!response.ok) {
            const errorData = await response.json();
            throw errorData;
        }
        const pageData = await response.json();
        printToScreen('DỮ LIỆU ĐANG THAM GIA:', pageData);
        const auctions = pageData.content || (Array.isArray(pageData) ? pageData : []);
        const container = document.getElementById('participatingList');
        container.innerHTML = '';
        
        if (auctions.length === 0) {
            container.innerHTML = '<div class="col-12 text-center py-5"><p class="text-muted">Bạn chưa tham gia phiên đấu giá nào. Hãy ra trang chủ để tìm kiếm sản phẩm nhé!</p></div>';
            document.getElementById('statParticipating').textContent = 0;
            return;
        }

        auctions.forEach(auction => {
            const col = document.createElement('div');
            col.className = 'col-md-4 mb-4 fade-in';
            col.innerHTML = `
                <div class="card h-100 shadow-sm border-0 auction-card" data-id="${auction.id}">
                    <div class="position-relative">
                        <img class="card-img-top object-fit-cover item-img" style="height: 200px;">
                        <div class="position-absolute top-0 end-0 p-2">
                            <span class="badge bg-danger shadow-sm"><i class="fas fa-clock"></i> <span class="countdown" id="time-${auction.id}">...</span></span>
                        </div>
                    </div>
                    <div class="card-body d-flex flex-column">
                        <h5 class="card-title text-truncate mb-3 item-title"></h5>
                        <div class="d-flex justify-content-between align-items-center mb-2">
                            <span class="text-muted small">Giá hiện tại:</span>
                            <strong class="text-primary fs-5 current-price-el"></strong>
                        </div>
                        <div class="d-flex justify-content-between align-items-center mb-3">
                            <span class="text-muted small">Dẫn đầu:</span>
                            <span class="top-bidder-el"></span>
                        </div>
                        <button class="btn btn-outline-primary w-100 mt-auto" onclick="window.bidModalUI.open(${auction.id})">
                            <i class="fas fa-gavel"></i> Đặt giá tiếp
                        </button>
                    </div>
                </div>
            `;
            
            const imgEl = col.querySelector('.item-img'); // Đã sửa lỗi
            imgEl.src = (auction.imageUrls && auction.imageUrls.length > 0) ? auction.imageUrls[0] : 'data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHdpZHRoPSIzMDAiIGhlaWdodD0iMjAwIiBmaWxsPSIjZWVlIj48dGV4dCB4PSI1MCUiIHk9IjUwJSIgZmlsbD0iIzU1NSIgZG9taW5hbnQtYmFzZWxpbmU9Im1pZGRsZSIgdGV4dC1hbmNob3I9Im1pZGRsZSIgZm9udC1mYW1pbHk9ImFyaWFsIiBmb250LXNpemU9IjI0Ij5ObyBJbWFnZTwvdGV4dD48L3N2Zz4=';
            imgEl.alt = auction.productName;
            imgEl.onerror = function() { 
                printToScreen('LỖI TẢI ẢNH', 'Trình duyệt không thể hiển thị ảnh sản phẩm. Có thể do Base64 bị lỗi cấu trúc.');
                this.src='data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHdpZHRoPSIzMDAiIGhlaWdodD0iMjAwIj48cmVjdCBmaWxsPSIjZWVlIiB3aWR0aD0iMzAwIiBoZWlnaHQ9IjIwMCIvPjx0ZXh0IHg9IjUwJSIgeT0iNTAlIiBkeT0iLjNlbSIgZmlsbD0iIzU1NSIgdGV4dC1hbmNob3I9Im1pZGRsZSIgZm9udC1mYW1pbHk9ImFyaWFsIiBmb250LXNpemU9IjI0Ij5ObyBJbWFnZTwvdGV4dD48L3N2Zz4='; 
            };
            
            const titleEl = col.querySelector('.item-title');
            titleEl.title = auction.productName;
            titleEl.textContent = auction.productName;
            col.querySelector('.current-price-el').textContent = formatVND(auction.currentPrice);
            
            if (currentUser && auction.highestBidderId === currentUser.id) {
                col.querySelector('.top-bidder-el').innerHTML = '<span class="badge bg-success"><i class="fas fa-crown"></i> Bạn</span>';
            } else {
                col.querySelector('.top-bidder-el').innerHTML = `<span class="fw-medium bidder-name"></span>`;
                col.querySelector('.bidder-name').textContent = auction.highestBidderName || 'Khách';
            }
            
            container.appendChild(col);
            startCountdown(auction.id, auction.endDate);
        });
        document.getElementById('statParticipating').textContent = auctions.length;
    } catch (e) {
        console.error('Load auctions error', e);
    }
}

function startCountdown(auctionId, endTime) {
    const timer = setInterval(() => {
        const now = new Date().getTime();
        const end = new Date(endTime).getTime();
        const distance = end - now;

        if (distance < 0) {
            document.getElementById(`time-${auctionId}`).textContent = 'Đã kết thúc';
            const card = document.querySelector(`.auction-card[data-id="${auctionId}"]`);
            if (card) {
                const btn = card.querySelector('button');
                if (btn && !btn.disabled) {
                    btn.disabled = true;
                    btn.innerHTML = '<i class="fas fa-ban"></i> Đã kết thúc';
                    btn.className = 'btn btn-secondary w-100 mt-auto';
                }
            }
            clearInterval(timer);
        } else {
            const days = Math.floor(distance / (1000 * 60 * 60 * 24));
            const hours = Math.floor((distance % (1000 * 60 * 60 * 24)) / (1000 * 60 * 60));
            const minutes = Math.floor((distance % (1000 * 60 * 60)) / (1000 * 60));
            const seconds = Math.floor((distance % (1000 * 60)) / 1000);
            document.getElementById(`time-${auctionId}`).textContent = `${days}d ${hours}h ${minutes}m ${seconds}s`;
        }
    }, 1000);
}

async function requestSellerUpgrade() {
    if (!confirm('Bạn có chắc muốn đăng ký trở thành Người bán (Seller)?\nYêu cầu sẽ được gửi đến Admin phê duyệt.')) return;
    try {
        const response = await fetch('/api/users/request-seller', {
            method: 'POST',
            headers: { 'Authorization': `Bearer ${token}`, 'Content-Type': 'application/json' }
        });
        const data = await response.json();
        if (response.ok) { showNotification(data.message); } 
        else { showNotification(data.message || 'Gửi yêu cầu thất bại', true); }
    } catch (e) { showNotification('Lỗi kết nối server', true); }
}

async function loadWonAuctions() {
    console.log('=== DEBUG WON AUCTIONS ===: Bắt đầu gọi API');
    try {
        const response = await fetch(`/api/users/won-auctions?t=${Date.now()}`, { headers: { 'Authorization': `Bearer ${token}` } });
        if (!response.ok) {
            const errorData = await response.json();
            console.error('=== DEBUG WON AUCTIONS ===: API báo lỗi:', errorData);
            throw errorData;
        }
        const pageData = await response.json();
        console.log('=== DEBUG WON AUCTIONS ===: Dữ liệu nhận được:', pageData);
        printToScreen('DỮ LIỆU ĐÃ THẮNG:', pageData);
        const auctions = pageData.content || (Array.isArray(pageData) ? pageData : []);
        const container = document.getElementById('wonList');
        container.innerHTML = '';
        document.getElementById('statWon').textContent = auctions.length;

        if (auctions.length === 0) {
            container.innerHTML = '<div class="col-12"><p class="text-muted">Bạn chưa thắng phiên đấu giá nào.</p></div>';
            return;
        }
        auctions.forEach(a => {
            const col = document.createElement('div');
            col.className = 'col-md-4 mb-4 fade-in';
            let headerClass = 'warning', headerText = 'Chờ xử lý', buttonHtml = `<button class="btn btn-warning w-100" disabled><span class="spinner-border spinner-border-sm"></span> Đang xử lý</button>`, footerText = `<p class="small text-muted">Hệ thống sẽ tự động trừ tiền từ ví của bạn.</p>`;
            
            if (a.status === 'PROCESSING') { // PROCESSING nghĩa là thanh toán tự động đã trừ tiền OK
                headerClass = 'success'; headerText = 'Đã thanh toán'; buttonHtml = '<button class="btn btn-success w-100" disabled><i class="fas fa-check"></i> Hoàn tất</button>'; footerText = ''; 
            } else if (a.status === 'ENDED') { // ENDED = Thắng nhưng ví hết tiền, thanh toán failed
                headerClass = 'danger'; headerText = 'Thanh toán thất bại'; 
                buttonHtml = `<button class="btn btn-danger w-100" onclick="retryPayment(${a.id})"><i class="fas fa-redo"></i> Thanh toán lại</button>`; 
                footerText = `<p class="small text-danger">Số dư không đủ. Vui lòng nạp tiền vào ví.</p>`; 
            }

            col.innerHTML = `
                <div class="card border-${headerClass} h-100">
                    <div class="card-header bg-${headerClass} ${headerClass === 'warning' ? 'text-dark' : 'text-white'}">${headerText}</div>
                    <img class="card-img-top item-img" style="height: 200px; object-fit: cover;">
                    <div class="card-body d-flex flex-column">
                        <h5 class="card-title text-truncate item-title"></h5>
                        <p>Giá thắng: <strong class="item-price"></strong></p>
                        <p class="small text-muted">Người bán: <span class="item-seller"></span></p>
                        <div class="mt-auto">${footerText}${buttonHtml}</div>
                    </div>
                </div>`;
                
            const imgEl = col.querySelector('.item-img');
            imgEl.src = (a.imageUrls && a.imageUrls.length > 0) ? a.imageUrls[0] : 'data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHdpZHRoPSIzMDAiIGhlaWdodD0iMjAwIiBmaWxsPSIjZWVlIj48dGV4dCB4PSI1MCUiIHk9IjUwJSIgZmlsbD0iIzU1NSIgZG9taW5hbnQtYmFzZWxpbmU9Im1pZGRsZSIgdGV4dC1hbmNob3I9Im1pZGRsZSIgZm9udC1mYW1pbHk9ImFyaWFsIiBmb250LXNpemU9IjI0Ij5ObyBJbWFnZTwvdGV4dD48L3N2Zz4=';
            imgEl.onerror = function() { 
                printToScreen('LỖI TẢI ẢNH', 'Trình duyệt không thể hiển thị ảnh sản phẩm. Có thể do Base64 bị lỗi cấu trúc.');
                this.src='data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHdpZHRoPSIzMDAiIGhlaWdodD0iMjAwIj48cmVjdCB3aWR0aD0iMzAwIiBoZWlnaHQ9IjIwMCIgZmlsbD0iI2VlZSIvPjx0ZXh0IHg9IjUwJSIgeT0iNTAlIiBkb21pbmFudC1iYXNlbGluZT0ibWlkZGxlIiB0ZXh0LWFuY2hvcj0ibWlkZGxlIiBmaWxsPSIjNTU1Ij5Ob24tSW1hZ2U8L3RleHQ+PC9zdmc+'; 
            };
            
            col.querySelector('.item-title').textContent = a.productName;
            col.querySelector('.item-price').textContent = formatVND(a.currentPrice);
            col.querySelector('.item-seller').textContent = a.sellerName;
            
            container.appendChild(col);
        });
    } catch (e) { console.error('=== DEBUG WON AUCTIONS ===: Lỗi JS:', e); }
}

async function retryPayment(auctionId) {
    console.log(`=== DEBUG RETRY PAYMENT ===: Bắt đầu gọi API thanh toán lại cho Auction ID: ${auctionId}`);
    try {
        const res = await fetch(`/api/payments/retry-auction/${auctionId}`, {
            method: 'POST',
            headers: { 'Authorization': `Bearer ${token}` }
        });
        const data = await res.json();
        console.log('=== DEBUG RETRY PAYMENT ===: Phản hồi từ Server:', res.status, data);
        
        if (res.ok) {
            showNotification('Thanh toán thành công!');
            loadWonAuctions();
            loadWalletBalance();
            loadTransactions();
        } else {
            showNotification(data.message || 'Thanh toán thất bại', true);
        }
    } catch (e) { console.error('=== DEBUG RETRY PAYMENT ===: Lỗi JS:', e); showNotification('Lỗi kết nối', true); }
}

async function loadBidHistory() {
    try {
        const response = await fetch(`/api/users/bids?t=${Date.now()}`, { headers: { 'Authorization': `Bearer ${token}` } });
        if (!response.ok) {
            const errorData = await response.json();
            throw errorData;
        }
        const pageData = await response.json();
        const bids = pageData.content || (Array.isArray(pageData) ? pageData : []);
        const tbody = document.getElementById('recentBidsBody');
        tbody.innerHTML = '';
        bids.slice(0, 10).forEach(bid => {
            const row = document.createElement('tr');
            row.innerHTML = `<td class="bid-name"></td><td class="fw-bold text-primary bid-amount"></td><td class="small text-muted bid-time"></td>`;
            row.querySelector('.bid-name').textContent = bid.productName;
            row.querySelector('.bid-amount').textContent = formatVND(bid.amount);
            row.querySelector('.bid-time').textContent = new Date(bid.bidTime).toLocaleString('vi-VN');
            tbody.appendChild(row);
        });
    } catch (e) { console.error('Load bid history error', e); }
}

async function loadTransactions() {
    console.log('=== DEBUG TRANSACTIONS ===: Bắt đầu gọi API lấy lịch sử giao dịch');
    try {
        const response = await fetch(`/api/users/transactions?t=${Date.now()}`, { headers: { 'Authorization': `Bearer ${token}` } });
        if (!response.ok) {
            const errorData = await response.json();
            console.error('=== DEBUG TRANSACTIONS ===: API báo lỗi:', response.status, errorData);
            throw errorData;
        }
        const pageData = await response.json();
        console.log('=== DEBUG TRANSACTIONS ===: Dữ liệu nhận được từ DB:', pageData);
        printToScreen('DỮ LIỆU GIAO DỊCH:', pageData);
        
        const transactions = pageData.content || (Array.isArray(pageData) ? pageData : []);
        const tbody = document.getElementById('transactionHistoryBody');
        tbody.innerHTML = '';
        transactions.forEach(t => {
            let typeText, typeBadge, amountPrefix, amountClass, infoText;

            if (t.type === 'DEPOSIT') {
                typeText = 'Nạp tiền';
                typeBadge = 'bg-success';
                amountPrefix = '+';
                amountClass = 'text-success';
                infoText = 'Thông tin: Nạp tiền ví MoMo';
            } else if (t.type === 'WITHDRAWAL') {
                typeText = 'Rút tiền';
                typeBadge = 'bg-info';
                amountPrefix = '-';
                amountClass = 'text-info';
                infoText = 'Thông tin: Rút tiền về ví MoMo';
            } else { // PAYMENT
                typeText = 'Thanh toán';
                typeBadge = 'bg-primary';
                amountPrefix = '-';
                amountClass = 'text-danger';
                infoText = 'Thông tin: Thanh toán đấu giá';
            }
            
            // Tối ưu hiển thị trạng thái
            let statusBadgeColor = 'warning';
            if (t.status === 'SUCCESS' || t.status === 'Paid') statusBadgeColor = 'success';
            else if (t.status === 'FAILED' || t.status === 'CANCELLED') statusBadgeColor = 'danger text-white';

            const row = document.createElement('tr');
            row.innerHTML = `
                <td><div class="fw-bold text-dark trans-id"></div><small class="text-muted trans-info"></small></td>
                <td><span class="badge ${typeBadge}">${typeText}</span></td>
                <td class="${amountClass} fw-bold trans-amount"></td>
                <td><span class="badge bg-${statusBadgeColor}">${t.status}</span></td>
                <td class="small trans-time"></td>
            `;
            
            row.querySelector('.trans-id').textContent = t.momoOrderId || t.transactionId || t.id;
            row.querySelector('.trans-info').textContent = infoText;
            row.querySelector('.trans-amount').textContent = amountPrefix + formatVND(t.amount || 0, false);
            row.querySelector('.trans-time').textContent = new Date(t.createdAt).toLocaleString('vi-VN');
            tbody.appendChild(row);
        });
    } catch (e) { console.error('=== DEBUG TRANSACTIONS ===: Lỗi khi render bảng:', e); }
}

// Socket events
function handleBidUpdate(data) {
    // Cập nhật DOM trực tiếp thay vì load lại toàn bộ
    const card = document.querySelector(`.auction-card[data-id="${data.auctionId}"]`);
    if (card) {
        const priceEl = card.querySelector('.current-price-el');
        const bidderEl = card.querySelector('.top-bidder-el');
        if (priceEl) priceEl.textContent = formatVND(data.bidAmount);

        // Kiểm tra xem user hiện tại có vừa bị vượt mặt hay là người đặt giá
        if (currentUser && data.bidderId === currentUser.id) {
            if (bidderEl) bidderEl.innerHTML = '<span class="badge bg-success"><i class="fas fa-crown"></i> Bạn</span>';
        } else {
            if (bidderEl) bidderEl.innerHTML = `<span class="fw-medium">${data.bidderName || 'Khách'}</span>`;
        }
    }
}

// Lắng nghe sự kiện từ ui-helpers để tải lại ví và giao dịch
window.addEventListener('walletUpdate', () => {
    loadWalletBalance();
    loadTransactions();
});

window.addEventListener('profileUpdate', (event) => {
    localStorage.setItem('user', JSON.stringify(event.detail));
    loadUserData(event.detail);
});


checkUserRole().then(userData => {
    if (userData) {
        loadUserData(userData);
        loadParticipating();
        loadBidHistory();
        loadWonAuctions();
        loadTransactions();

        window.bidModalUI = new BidModalUI(token);
        window.bidModalUI.init();
        window.addEventListener('bidUpdateSuccess', () => {
            loadParticipating();
            loadBidHistory();
        });

        // Khởi tạo lớp WalletUI
        const walletUI = new WalletUI(token);
        walletUI.init();
        // Khởi tạo lớp ProfileUI
        const profileUI = new ProfileUI(token);
        profileUI.init();
    }
});