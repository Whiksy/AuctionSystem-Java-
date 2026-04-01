        let token = localStorage.getItem('token');
        let stompClient = null;
        
        // THÊM: Hàm in log trực tiếp ra màn hình HTML
        function printToScreen(title, data) {
            let debugBox = document.getElementById('onScreenDebug');
            if (!debugBox) {
                debugBox = document.createElement('div');
                debugBox.id = 'onScreenDebug';
                debugBox.className = 'bg-dark text-success p-3 rounded shadow-lg';
                debugBox.style.cssText = 'position: fixed; bottom: 10px; right: 10px; width: 450px; height: 350px; overflow-y: auto; z-index: 9999; opacity: 0.95; font-family: monospace; font-size: 12px; border: 1px solid #444;';
                
                const closeBtn = document.createElement('button');
                closeBtn.innerHTML = 'ĐÓNG';
                closeBtn.className = 'btn btn-sm btn-danger float-end fw-bold';
                closeBtn.onclick = () => debugBox.style.display = 'none';
                debugBox.appendChild(closeBtn);
                
                const titleEl = document.createElement('h6');
                titleEl.className = 'text-warning m-0 mb-2 border-bottom pb-2 fw-bold';
                titleEl.textContent = '🛠️ CONSOLE DEBUG TRANG CHỦ';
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

        // Khởi tạo STOMP WebSocket (Thay thế cho Socket.IO)
        function connectWebSocket() {
             try {
            if (stompClient) {
                stompClient.deactivate();
            }
            
            const currentToken = localStorage.getItem('token');
            
            if (typeof window.StompJs === 'undefined' || typeof window.SockJS === 'undefined') {
                console.error('Thư viện StompJs hoặc SockJS chưa được tải. Vui lòng kiểm tra thẻ <script> trong file HTML.');
                return;
            }

            // Cần đảm bảo bạn đã import SockJS và StompJs trong file HTML
            stompClient = new window.StompJs.Client({
                webSocketFactory: () => new window.SockJS('/ws/auction'), // Dùng window.SockJS an toàn hơn
                connectHeaders: {
                    Authorization: currentToken ? `Bearer ${currentToken}` : ''
                },
                onConnect: (frame) => {
                    console.log('Đã kết nối WebSocket (STOMP)');
                    
                    // Lắng nghe cập nhật giá mới
                    stompClient.subscribe('/topic/bids', (message) => {
                        const data = JSON.parse(message.body);
                        updateBidUI(data);
                    });

                    // Lắng nghe trạng thái đấu giá (kết thúc, mới)
                    stompClient.subscribe('/topic/auctions', (message) => {
                        const data = JSON.parse(message.body);
                        handleAuctionStatusEvent(data);
                    });
                },
                onStompError: (frame) => {
                    console.error('Lỗi Broker: ' + frame.headers['message']);
                }
            });
            stompClient.activate();
             } catch (error) {
                console.error('Lỗi khi khởi tạo WebSocket (không ảnh hưởng luồng chính):', error);
             }
        }
        
        // Hàm xử lý lỗi API tập trung để debug
        function handleApiError(error, context = 'API') {
            console.group(`❌ API Error in ${context}`);
            if (error.status) { // Lỗi có cấu trúc từ backend
                console.error(`[${error.status}] ${error.error || 'Lỗi không xác định'}`);
                console.error(`Message: ${error.message}`);
                console.error(`Path: ${error.method || ''} ${error.path || ''}`);
                console.error(`Timestamp: ${error.timestamp}`);
                if(error.errors) {
                    console.error("Validation Details:", error.errors);
                }
            } else { // Lỗi Javascript thông thường
                console.error('An unexpected error occurred:', error);
            }
            console.groupEnd();
            showNotification(error.message || 'Có lỗi xảy ra. Vui lòng thử lại.', true);
        }

        // Hàm cập nhật giao diện Login/Logout
        function updateAuthUI() {
            const authArea = document.getElementById('authButtonArea');
            const userStr = localStorage.getItem('user');
            token = localStorage.getItem('token');
            
            if (token && userStr) { // Đã đăng nhập
                const user = JSON.parse(userStr);
                
                // Xử lý linh hoạt định dạng roles từ Backend (chuỗi, mảng chuỗi, mảng object có chứa 'ROLE_')
                let rawRoles = user.roles || user.role || user.authorities || [];
                if (typeof rawRoles === 'string') rawRoles = [rawRoles];
                
                const roles = rawRoles.map(r => {
                    if (typeof r === 'string') return r.toUpperCase().replace('ROLE_', '');
                    if (r && r.name) return r.name.toUpperCase().replace('ROLE_', '');
                    if (r && r.authority) return r.authority.toUpperCase().replace('ROLE_', '');
                    return '';
                });
                
                // Tạo menu dropdown cho người dùng
                let menuItems = '';
                if (roles.includes('USER') || roles.includes('BUYER')) {
                    menuItems += `<li><a class="dropdown-item" href="/user.html">Hồ sơ & Đấu giá</a></li>`;
                }
                
                if (roles.includes('SELLER')) {
                    menuItems += `<li><a class="dropdown-item fw-bold text-primary" href="/seller.html">Kênh người bán</a></li>`;
                }
                if (roles.includes('ADMIN')) {
                    menuItems += `<li><a class="dropdown-item fw-bold text-danger" href="/admin.html">Trang quản trị</a></li>`;
                }

                authArea.innerHTML = `
                    <div class="dropdown ms-3">
                        <button class="btn btn-outline-light dropdown-toggle text-dark border-0" type="button" data-bs-toggle="dropdown">
                            <img src="${user.avatarUrl || user.avatar || 'data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHdpZHRoPSIzMCIgaGVpZ2h0PSIzMCI+PHJlY3Qgd2lkdGg9IjMwIiBoZWlnaHQ9IjMwIiBmaWxsPSIjY2NjIi8+PC9zdmc+'}" class="rounded-circle me-1" style="width: 30px; height: 30px; object-fit: cover;" onerror="this.onerror=null;this.src='data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHdpZHRoPSIzMCIgaGVpZ2h0PSIzMCI+PHJlY3Qgd2lkdGg9IjMwIiBoZWlnaHQ9IjMwIiBmaWxsPSIjY2NjIi8+PC9zdmc+';">
                            ${user.fullName || user.name || 'Người dùng'}
                        </button>
                        <ul class="dropdown-menu dropdown-menu-end">
                            ${menuItems}
                            <li><hr class="dropdown-divider"></li>
                            <li><a class="dropdown-item text-danger" href="#" onclick="logout()">Đăng xuất</a></li>
                        </ul>
                    </div>`;
            } else {
                // Nếu chưa: Hiện nút Đăng nhập
                authArea.innerHTML = `<button class="btn btn-primary ms-3" data-bs-toggle="modal" data-bs-target="#loginModal">Đăng nhập</button>`;
            }
        }

        function logout() {
            localStorage.removeItem('token');
            localStorage.removeItem('user');
            token = null;
            
            // Kết nối lại WebSoket với tư cách Khách
            connectWebSocket();
            
            updateAuthUI();
            loadAuctions(); // Bổ sung: Render lại danh sách để hiển thị nút Đặt Giá
            showNotification('Đã đăng xuất thành công');
        }

        function checkStartAction() {
            if (token) {
                document.getElementById('auctions').scrollIntoView({behavior: 'smooth'});
            } else {
                // Mở modal login bằng Bootstrap 5 JS thuần
                new bootstrap.Modal(document.getElementById('loginModal')).show();
            }
        }
    // Lọc danh mục    
    async function loadCategoriesForFilter() {
        try {
            const res = await fetch('/api/categories');
            if (res.ok) {
                const json = await res.json();
                const select = document.getElementById('categoryFilter');
                // API trả về mảng trực tiếp, không có thuộc tính 'data'
                const categories = Array.isArray(json) ? json : [];
                
                categories.forEach(c => {
                    select.innerHTML += `<option value="${c.id}">${c.name}</option>`;
                });
            }
        } catch (e) {
            console.error('Lỗi tải danh mục', e);
        }
    }

        // --- LOAD DỮ LIỆU ĐẤU GIÁ ---
        async function loadAuctions() {
            console.log('Loading auctions...');
            try {
                // Lấy giá trị từ bộ lọc
                const q = document.getElementById('searchInput')?.value || '';
                const min = document.getElementById('minPrice')?.value || '';
                const max = document.getElementById('maxPrice')?.value || '';
                const category = document.getElementById('categoryFilter')?.value || '';
                const showEnded = document.getElementById('showEndedAuctions')?.checked;

                // Tạo query string
                const params = new URLSearchParams();
                if (q) params.append('q', q);
                if (min) params.append('minPrice', min);
                if (max) params.append('maxPrice', max);
                if (category) params.append('category', category);
                
                // Gửi tham số status cho Backend xử lý thay vì lọc ở Frontend
                if (!showEnded) {
                    params.append('status', 'ACTIVE');
                } else {
                    params.append('status', 'ALL'); // Gửi chuỗi 'ALL' để Backend bỏ qua bộ lọc ACTIVE
                }

                const response = await fetch(`/api/auctions/search?${params.toString()}`);
                const result = await response.json();
                
                if (!response.ok) {
                    throw result; // Ném đối tượng lỗi JSON từ backend
                }

                // Hỗ trợ cả Page object và mảng trực tiếp
                let auctions = result.content || (Array.isArray(result) ? result : []);
                
                // In log ra màn hình HTML
                printToScreen('DỮ LIỆU TRANG CHỦ (Đấu Giá):', result);
                
                const container = document.getElementById('auctionList');
                container.innerHTML = '';
                
                // Lấy thông tin user hiện tại để kiểm tra nút bấm
                const userStr = localStorage.getItem('user');
                const currentUserObj = userStr ? JSON.parse(userStr) : null;
                const currentUserId = currentUserObj ? currentUserObj.id : null;
                
                const template = document.getElementById('auction-card-template');

                auctions.forEach(auction => {
                    const currentBid = auction.currentPrice;
                    const highestBidder = auction.highestBidderName || 'Chưa có';
                    
                    // Clone template để đảm bảo không bị XSS Attack
                    const clone = template.content.cloneNode(true);
                    
                    const card = clone.querySelector('.auction-item');
                    card.setAttribute('data-id', auction.id);
                    
                    const img = clone.querySelector('.item-img');
                    img.src = (auction.imageUrls && auction.imageUrls.length > 0) ? auction.imageUrls[0] : 'data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHdpZHRoPSIzMDAiIGhlaWdodD0iMjAwIiBmaWxsPSIjZWVlIj48dGV4dCB4PSI1MCUiIHk9IjUwJSIgZmlsbD0iIzU1NSIgZG9taW5hbnQtYmFzZWxpbmU9Im1pZGRsZSIgdGV4dC1hbmNob3I9Im1pZGRsZSIgZm9udC1mYW1pbHk9ImFyaWFsIiBmb250LXNpemU9IjI0Ij5ObyBJbWFnZTwvdGV4dD48L3N2Zz4=';
                    img.alt = auction.productName;
                    img.onclick = () => viewPublicAuctionDetails(auction.id);
                    img.onerror = function() { 
                        console.warn('Không thể tải ảnh cho sản phẩm ID ' + auction.id);
                        this.src='data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHdpZHRoPSIzMDAiIGhlaWdodD0iMjAwIj48cmVjdCBmaWxsPSIjZWVlIiB3aWR0aD0iMzAwIiBoZWlnaHQ9IjIwMCIvPjx0ZXh0IHg9IjUwJSIgeT0iNTAlIiBkeT0iLjNlbSIgZmlsbD0iIzU1NSIgdGV4dC1hbmNob3I9Im1pZGRsZSIgZm9udC1mYW1pbHk9ImFyaWFsIiBmb250LXNpemU9IjI0Ij5FcnJvcjwvdGV4dD48L3N2Zz4='; 
                    }; 
                    
                    if (auction.reservePrice) {
                        clone.querySelector('.item-badges').innerHTML = `<span class="badge bg-warning text-dark shadow-sm"><i class="fas fa-bolt"></i> Mua đứt: ${formatVND(auction.reservePrice)}</span>`;
                    }
                    
                    clone.querySelector('.item-title').textContent = auction.productName || 'Sản phẩm'; // textContent chống XSS
                    clone.querySelector('.countdown-timer').setAttribute('data-endtime', auction.endDate);
                    clone.querySelector('.item-price').textContent = formatVND(currentBid);
                    clone.querySelector('.item-bidder').textContent = highestBidder;
                    
                    const actionArea = clone.querySelector('.item-action-area');
                    if ((auction.status || '').toUpperCase() === 'ACTIVE') {
                        if (currentUserId && currentUserId === auction.sellerId) actionArea.innerHTML = `<button class="btn btn-secondary w-100" disabled><i class="fas fa-ban"></i> Sản phẩm của bạn</button>`;
                        else actionArea.innerHTML = `<button class="btn btn-primary w-100" onclick="window.bidModalUI.open(${auction.id})">Đặt giá ngay</button>`;
                    } else if ((auction.status || '').toUpperCase() === 'PROCESSING') {
                        actionArea.innerHTML = `<button class="btn btn-warning w-100" disabled><i class="fas fa-cog fa-spin"></i> Đang xử lý</button>`;
                    } else {
                        actionArea.innerHTML = `<button class="btn btn-secondary w-100" disabled>Đã kết thúc</button>`;
                    }
                    
                    container.appendChild(clone);
                });
            } catch (e) {
                handleApiError(e, 'loadAuctions');
                document.getElementById('auctionList').innerHTML = `<div class="col-12 text-center text-danger py-5"><h5>Không thể tải dữ liệu</h5><p>${e.message || 'Lỗi kết nối máy chủ.'}</p></div>`;
            }
        }

        // --- LOGIC ĐẾM NGƯỢC THỜI GIAN VÀ KHÓA NÚT KHẮP TRANG CHỦ ---
        function startGlobalCountdown() {
            setInterval(() => {
                document.querySelectorAll('.countdown-timer').forEach(el => {
                    const end = new Date(el.getAttribute('data-endtime')).getTime();
                    const now = new Date().getTime();
                    const distance = end - now;
                    if (distance < 0) {
                        if (el.textContent !== 'Đã kết thúc') {
                            el.textContent = 'Đã kết thúc';
                            el.classList.replace('text-danger', 'text-muted');
                            const card = el.closest('.auction-item');
                            if (card) {
                                const btn = card.querySelector('button');
                                if (btn && !btn.disabled && !btn.textContent.includes('Sản phẩm của bạn')) {
                                    btn.disabled = true;
                                    btn.className = 'btn btn-secondary w-100';
                                    btn.innerHTML = 'Đã kết thúc';
                                }
                            }
                        }
                    } else {
                        const days = Math.floor(distance / (1000 * 60 * 60 * 24));
                        const hours = Math.floor((distance % (1000 * 60 * 60 * 24)) / (1000 * 60 * 60));
                        const minutes = Math.floor((distance % (1000 * 60 * 60)) / (1000 * 60));
                        const seconds = Math.floor((distance % (1000 * 60)) / 1000);
                        el.textContent = `${days > 0 ? days + 'd ' : ''}${hours}h ${minutes}m ${seconds}s`;
                    }
                });
            }, 1000);
        }

        // --- BỔ SUNG: XEM CHI TIẾT ẢNH SẢN PHẨM TRÊN TRANG CHỦ ---
        window.viewPublicAuctionDetails = async function(id) {
            try {
                const res = await fetch(`/api/auctions/${id}`); // AuctionResponse đã chứa đủ thông tin
                if (!res.ok) throw new Error('Không thể tải chi tiết đấu giá');
                const auction = await res.json();

                let modalEl = document.getElementById('publicAuctionModal');
                if (!modalEl) {
                    modalEl = document.createElement('div');
                    modalEl.className = 'modal fade';
                    modalEl.id = 'publicAuctionModal';
                    modalEl.innerHTML = `
                        <div class="modal-dialog modal-lg">
                            <div class="modal-content">
                                <div class="modal-header">
                                    <h5 class="modal-title fw-bold text-primary" id="publicModalTitle"></h5>
                                    <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
                                </div>
                                <div class="modal-body p-0">
                                    <div id="publicCarousel" class="carousel slide" data-bs-ride="carousel">
                                        <div class="carousel-inner bg-dark" id="publicCarouselInner"></div>
                                        <button class="carousel-control-prev" type="button" data-bs-target="#publicCarousel" data-bs-slide="prev"><span class="carousel-control-prev-icon"></span></button>
                                        <button class="carousel-control-next" type="button" data-bs-target="#publicCarousel" data-bs-slide="next"><span class="carousel-control-next-icon"></span></button>
                                    </div>
                                    <div class="p-3 bg-light" id="publicModalDesc" style="white-space: pre-line;"></div>
                                </div>
                            </div>
                        </div>`;
                    document.body.appendChild(modalEl);
                }
                document.getElementById('publicModalTitle').textContent = auction.productName;
                document.getElementById('publicModalDesc').textContent = auction.productDescription || 'Chưa có thông tin mô tả.';
                
                const carouselInner = document.getElementById('publicCarouselInner');
                carouselInner.innerHTML = (auction.imageUrls && auction.imageUrls.length > 0) 
                    ? auction.imageUrls.map((url, idx) => `<div class="carousel-item ${idx===0?'active':''}"><img src="${url}" class="d-block w-100 object-fit-contain" style="height: 450px;"></div>`).join('')
                    : `<div class="carousel-item active"><img src="data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHdpZHRoPSI4MDAiIGhlaWdodD0iNjAwIiBmaWxsPSIjZWVlIj48dGV4dCB4PSI1MCUiIHk9IjUwJSIgZmlsbD0iIzU1NSIgZG9taW5hbnQtYmFzZWxpbmU9Im1pZGRsZSIgdGV4dC1hbmNob3I9Im1pZGRsZSIgZm9udC1mYW1pbHk9ImFyaWFsIiBmb250LXNpemU9IjI0Ij5ObyBJbWFnZTwvdGV4dD48L3N2Zz4=" class="d-block w-100 object-fit-contain" style="height: 450px;"></div>`;
                
                new bootstrap.Modal(modalEl).show();
            } catch (e) { console.error(e); showNotification('Không thể tải chi tiết', true); }
        };

        // --- XỬ LÝ ĐĂNG NHẬP (QUAN TRỌNG) ---
        document.getElementById('loginForm').addEventListener('submit', async (e) => {
            e.preventDefault();
            const email = document.getElementById('email').value;
            const password = document.getElementById('password').value;

            try {
                const response = await fetch('/api/auth/login', {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({ email, password })
                });

                const data = await response.json();
                
                if (!response.ok) {
                    throw data; // Ném lỗi để catch xử lý
                }

                // DEBUG: In toàn bộ dữ liệu Backend trả về để kiểm tra
                console.log('=== DEBUG API LOGIN RESPONSE ===', data);

                    // 1. Ghi đè token mới (Xóa sạch nghi ngờ về dữ liệu cũ)
                    localStorage.setItem('token', data.token);
                    localStorage.setItem('user', JSON.stringify(data.user)); // Lưu đối tượng user
                    token = data.token;
                    
                    // Kết nối lại WebSocket kèm Token mới
                    connectWebSocket();
                    
                    showNotification('Đăng nhập thành công');
                    
                    // 2. Đóng Modal (Dùng Bootstrap 5 Standard - FIX LỖI)
                    const modalElement = document.getElementById('loginModal');
                    const modalInstance = bootstrap.Modal.getInstance(modalElement);
                    if (modalInstance) modalInstance.hide();

                    // 3. Cập nhật giao diện
                    updateAuthUI();
                    loadAuctions(); // Bổ sung: Đồng bộ trạng thái ngay lập tức

                    // 4. Kiểm tra quyền và Chuyển hướng
                    let rawRoles = data.user.roles || data.user.role || data.user.authorities || [];
                    if (typeof rawRoles === 'string') rawRoles = [rawRoles];
                    const parsedRoles = rawRoles.map(r => {
                        if (typeof r === 'string') return r.toUpperCase().replace('ROLE_', '');
                        if (r && r.name) return r.name.toUpperCase().replace('ROLE_', '');
                        if (r && r.authority) return r.authority.toUpperCase().replace('ROLE_', '');
                        return '';
                    });
                    console.log('User Roles parsed:', parsedRoles);

                    setTimeout(() => {
                        if (parsedRoles.includes('ADMIN')) {
                            window.location.href = '/admin.html';
                        }
                        // Seller và User sẽ ở lại trang chủ, menu Dropdown đã được cập nhật
                    }, 100); // Delay 1s để user thấy thông báo
            } catch (e) {
                handleApiError(e, 'Login');
            }
        });

        // --- XỬ LÝ ĐĂNG KÝ ---
        document.getElementById('registerForm').addEventListener('submit', async (e) => {
            e.preventDefault();
            
            const avatarFile = document.getElementById('regAvatar').files[0];

            const submitRegistration = async (avatarBase64 = null) => {
                try {
                    const response = await fetch('/api/auth/register', {
                        method: 'POST',
                        headers: { 'Content-Type': 'application/json' },
                        body: JSON.stringify({
                            fullName: document.getElementById('regName').value,
                            email: document.getElementById('regEmail').value,
                            password: document.getElementById('regPassword').value,
                            role: document.getElementById('regRole').value,
                            avatar: avatarBase64
                        })
                    });
                    const data = await response.json();
                    
                    if (response.ok) {
                        showNotification('Đăng ký thành công! Vui lòng đăng nhập.');
                        // Chuyển sang modal đăng nhập
                        const regModal = bootstrap.Modal.getInstance(document.getElementById('registerModal'));
                        regModal.hide();
                        new bootstrap.Modal(document.getElementById('loginModal')).show();
                    } else {
                        showNotification(data.message || data.error || 'Đăng ký thất bại', true);
                    }
                } catch (e) {
                    console.error(e);
                    showNotification('Lỗi kết nối server', true);
                }
            };

            // Nếu có ảnh, chuyển sang Base64 rồi mới gửi
            if (avatarFile) {
                const reader = new FileReader();
                reader.onloadend = () => submitRegistration(reader.result);
                reader.readAsDataURL(avatarFile);
            } else {
                submitRegistration(null);
            }
        });

        // --- XỬ LÝ QUÊN MẬT KHẨU ---
        document.getElementById('forgotPasswordForm').addEventListener('submit', async (e) => {
            e.preventDefault();
            const email = document.getElementById('forgotEmail').value;
            const btn = e.target.querySelector('button');
            
            btn.disabled = true;
            btn.textContent = 'Đang gửi...';

            try {
                const response = await fetch('/api/auth/forgot-password', {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({ email })
                });
                const data = await response.json();
                showNotification(data.message, !response.ok);
                if (response.ok) {
                    bootstrap.Modal.getInstance(document.getElementById('forgotPasswordModal')).hide();
                }
            } catch (e) {
                showNotification('Lỗi kết nối server', true);
            } finally {
                btn.disabled = false;
                btn.textContent = 'Gửi yêu cầu';
            }
        });

        // --- XỬ LÝ ĐẶT LẠI MẬT KHẨU (Khi có token trên URL) ---
        document.getElementById('resetPasswordForm').addEventListener('submit', async (e) => {
            e.preventDefault();
            const urlParams = new URLSearchParams(window.location.search);
            const token = urlParams.get('resetToken');
            const newPassword = document.getElementById('newResetPassword').value;
            const confirmPassword = document.getElementById('confirmResetPassword').value;

            if (newPassword !== confirmPassword) {
                showNotification('Mật khẩu xác nhận không khớp', true);
                return;
            }

            try {
                const response = await fetch('/api/auth/reset-password', {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({ token, newPassword })
                });
                const data = await response.json();
                showNotification(data.message, !response.ok);
                if (response.ok) {
                    bootstrap.Modal.getInstance(document.getElementById('resetPasswordModal')).hide();
                    // Xóa token khỏi URL để sạch đẹp
                    window.history.replaceState({}, document.title, "/");
                    // Mở modal đăng nhập
                    new bootstrap.Modal(document.getElementById('loginModal')).show();
                }
            } catch (e) {
                showNotification('Lỗi kết nối server', true);
            }
        });

        // Socket events
        function updateBidUI(data) {
            const card = document.querySelector(`.auction-item[data-id="${data.auctionId}"]`);
            if (card) {
                const priceEl = card.querySelector('.price-text');
                const bidderEl = card.querySelector('.bidder-text');
                if (priceEl) priceEl.innerHTML = `Giá hiện tại: <strong class="text-danger">${formatVND(data.bidAmount)}</strong>`;
                if (bidderEl) bidderEl.innerHTML = `Người dẫn đầu: ${data.bidderName || data.bidder || 'Khách'}`;
            }
        }

        function handleAuctionStatusEvent(data) {
            if (data.status === 'ENDED' || data.type === 'auctionEnded') {
                const card = document.querySelector(`.auction-item[data-id="${data.auctionId}"]`);
                if (card) {
                    const btn = card.querySelector('button');
                    if (btn) {
                        btn.className = 'btn btn-secondary w-100';
                        btn.disabled = true;
                        btn.innerHTML = 'Đã kết thúc';
                    }
                }
            } else if (data.status === 'NEW' || data.type === 'newAuction') {
                showNotification(`Một phiên đấu giá mới vừa bắt đầu!`, false);
                setTimeout(loadAuctions, 2000); 
            }
        }

        // Init page
        document.addEventListener('DOMContentLoaded', () => {
            loadCategoriesForFilter();
            loadAuctions();
            startGlobalCountdown();
            connectWebSocket(); // Khởi tạo WebSocket lần đầu khi tải trang

            // BỔ SUNG: Tự động tải lại danh sách khi tích/bỏ tích Checkbox
            document.getElementById('showEndedAuctions')?.addEventListener('change', () => {
                loadAuctions();
            });

            window.bidModalUI = new BidModalUI(token);
            window.bidModalUI.init();
            window.addEventListener('bidUpdateSuccess', () => loadAuctions());
            
            const urlParams = new URLSearchParams(window.location.search);

            // --- 1. XỬ LÝ ĐĂNG NHẬP GOOGLE ---
            if (urlParams.has('token')) {
                const token = urlParams.get('token');
                localStorage.setItem('token', token);
                
                // Gọi API lấy thông tin user để lưu vào localStorage (cần thiết cho updateAuthUI)
                fetch('/api/auth/me', {
                    headers: { 'Authorization': `Bearer ${token}` }
                })
                .then(res => res.json())
                .then(response => {
                    // Trích xuất dữ liệu thực tế từ response.data
                    const user = response; // API /me trả về trực tiếp user
                    
                    localStorage.setItem('user', JSON.stringify(user));
                    updateAuthUI();
                    showNotification(`Đăng nhập thành công! Xin chào ${user.fullName}`);
                    
                    // Xóa token trên thanh địa chỉ để nhìn gọn gàng hơn
                    window.history.replaceState({}, document.title, "/");
                    connectWebSocket(); // Kết nối websocket sau khi đăng nhập bằng social
                    // Chuyển hướng vào trang User (hoặc trang tương ứng với Role)
                    setTimeout(() => {
                        let rawRoles = user.roles || user.role || user.authorities || [];
                        if (typeof rawRoles === 'string') rawRoles = [rawRoles];
                        const parsedRoles = rawRoles.map(r => {
                            if (typeof r === 'string') return r.toUpperCase().replace('ROLE_', '');
                            if (r && r.name) return r.name.toUpperCase().replace('ROLE_', '');
                            if (r && r.authority) return r.authority.toUpperCase().replace('ROLE_', '');
                            return '';
                        });
                        if (parsedRoles.includes('ADMIN')) window.location.href = '/admin.html';
                    }, 1000);
                })
                .catch(err => console.error('Lỗi lấy thông tin user:', err));
            } else {
                updateAuthUI(); // Kiểm tra token cũ trong localStorage
            }

            // --- 2. XỬ LÝ RESET PASSWORD ---
            if (urlParams.has('resetToken')) {
                const resetModal = new bootstrap.Modal(document.getElementById('resetPasswordModal'));
                resetModal.show();
            }
        });