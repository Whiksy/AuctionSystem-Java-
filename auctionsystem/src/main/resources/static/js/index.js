        let token = localStorage.getItem('token');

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
                    
                    // Đảm bảo ảnh luôn hiển thị đúng chuẩn Base64
                    let avatarSrc = user.avatarUrl || user.avatar || 'data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHdpZHRoPSIzMCIgaGVpZ2h0PSIzMCI+PHJlY3Qgd2lkdGg9IjMwIiBoZWlnaHQ9IjMwIiBmaWxsPSIjY2NjIi8+PC9zdmc+';
                    if (avatarSrc !== 'data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHdpZHRoPSIzMCIgaGVpZ2h0PSIzMCI+PHJlY3Qgd2lkdGg9IjMwIiBoZWlnaHQ9IjMwIiBmaWxsPSIjY2NjIi8+PC9zdmc+') {
                        if (!avatarSrc.startsWith('http') && !avatarSrc.startsWith('data:image')) {
                            avatarSrc = 'data:image/jpeg;base64,' + avatarSrc;
                        }
                    }

                authArea.innerHTML = `
                    <div class="dropdown ms-3">
                        <button class="btn btn-outline-light dropdown-toggle text-dark border-0" type="button" data-bs-toggle="dropdown">
                            <img src="${avatarSrc}" class="rounded-circle me-1" style="width: 30px; height: 30px; object-fit: cover;" onerror="this.onerror=null;this.src='data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHdpZHRoPSIzMCIgaGVpZ2h0PSIzMCI+PHJlY3Qgd2lkdGg9IjMwIiBoZWlnaHQ9IjMwIiBmaWxsPSIjY2NjIi8+PC9zdmc+'">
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
            if (window.unlockUI) window.unlockUI();
            
            // Kết nối lại WebSoket với tư cách Khách
            if (window.connectGlobalWebSocket) window.connectGlobalWebSocket();
            
            updateAuthUI();
            loadAuctions(1); // Bổ sung: Render lại danh sách để hiển thị nút Đặt Giá
            showNotification('Đã đăng xuất thành công');
        }

        function checkStartAction() {
            if (token) {
                document.getElementById('auctions').scrollIntoView({behavior: 'smooth'});
            } else {
                bootstrap.Modal.getOrCreateInstance(document.getElementById('loginModal')).show();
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

        let currentHomePage = 1;

        function renderHomePagePagination(totalPages, currentPage) {
            const container = document.getElementById('auctionPagination');
            if (!container) return;
            if (totalPages <= 1) {
                container.innerHTML = '';
                return;
            }

            let html = '<nav><ul class="pagination justify-content-center mb-0">';
            html += `<li class="page-item ${currentPage === 1 ? 'disabled' : ''}"><a class="page-link" href="javascript:void(0)" onclick="${currentPage > 1 ? `loadAuctions(${currentPage - 1})` : ''}">Trước</a></li>`;
            
            for (let i = 1; i <= totalPages; i++) {
                if (i === 1 || i === totalPages || (i >= currentPage - 1 && i <= currentPage + 1)) {
                    html += `<li class="page-item ${currentPage === i ? 'active' : ''}"><a class="page-link" href="javascript:void(0)" onclick="loadAuctions(${i})">${i}</a></li>`;
                } else if (i === currentPage - 2 || i === currentPage + 2) {
                    html += `<li class="page-item disabled"><span class="page-link">...</span></li>`;
                }
            }
            
            html += `<li class="page-item ${currentPage === totalPages ? 'disabled' : ''}"><a class="page-link" href="javascript:void(0)" onclick="${currentPage < totalPages ? `loadAuctions(${currentPage + 1})` : ''}">Sau</a></li>`;
            html += '</ul></nav>';
            container.innerHTML = html;
        }

        // --- LOAD DỮ LIỆU ĐẤU GIÁ ---
        async function loadAuctions(page = 1) {
            currentHomePage = page;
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
                
                // Phân trang & Sắp xếp
                params.append('page', page - 1);
                params.append('size', 9);
                params.append('sort', 'status,asc'); // ACTIVE lên đầu
                params.append('sort', 'endDate,asc'); // Sắp kết thúc lên đầu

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
                const totalPages = result.totalPages || 1;
                
                const container = document.getElementById('auctionList');
                container.innerHTML = '';
                
                if (auctions.length === 0) {
                    container.innerHTML = '<div class="col-12 text-center text-muted py-5"><i class="fas fa-box-open fa-3x mb-3 text-secondary"></i><h5>Không tìm thấy phiên đấu giá nào</h5></div>';
                    renderHomePagePagination(0, 1);
                    return;
                }

                // Lấy thông tin user hiện tại để kiểm tra nút bấm
                const userStr = localStorage.getItem('user');
                const currentUserObj = userStr ? JSON.parse(userStr) : null;
                const currentUserId = currentUserObj ? currentUserObj.id : null;
                
                const template = document.getElementById('auction-card-template');
                const fragment = document.createDocumentFragment(); // TỐI ƯU: Vẽ DOM 1 lần duy nhất chống lag

                auctions.forEach(auction => {
                    const currentBid = auction.currentPrice;
                    const highestBidder = auction.highestBidderName || 'Chưa có';
                    
                    // Clone template để đảm bảo không bị XSS Attack
                    const clone = template.content.cloneNode(true);
                    
                    const card = clone.querySelector('.auction-item');
                    card.setAttribute('data-id', auction.id);
                    
                    const img = clone.querySelector('.item-img');
                    img.setAttribute('loading', 'lazy'); // TỐI ƯU: Tải ảnh lười
                    img.src = (auction.imageUrls && auction.imageUrls.length > 0) ? auction.imageUrls[0] : 'data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHdpZHRoPSIzMDAiIGhlaWdodD0iMjAwIiBmaWxsPSIjZWVlIj48dGV4dCB4PSI1MCUiIHk9IjUwJSIgZmlsbD0iIzU1NSIgZG9taW5hbnQtYmFzZWxpbmU9Im1pZGRsZSIgdGV4dC1hbmNob3I9Im1pZGRsZSIgZm9udC1mYW1pbHk9ImFyaWFsIiBmb250LXNpemU9IjI0Ij5ObyBJbWFnZTwvdGV4dD48L3N2Zz4=';
                    img.alt = auction.productName;
                    img.onclick = () => viewPublicAuctionDetails(auction.id);
                    img.onerror = function() { 
                        this.src='data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHdpZHRoPSIzMDAiIGhlaWdodD0iMjAwIj48cmVjdCBmaWxsPSIjZWVlIiB3aWR0aD0iMzAwIiBoZWlnaHQ9IjIwMCIvPjx0ZXh0IHg9IjUwJSIgeT0iNTAlIiBkeT0iLjNlbSIgZmlsbD0iIzU1NSIgdGV4dC1hbmNob3I9Im1pZGRsZSIgZm9udC1mYW1pbHk9ImFyaWFsIiBmb250LXNpemU9IjI0Ij5FcnJvcjwvdGV4dD48L3N2Zz4='; 
                    }; 
                    
                    if (auction.reservePrice) {
                        clone.querySelector('.item-badges').innerHTML = `<span class="badge bg-warning text-dark shadow-sm"><i class="fas fa-bolt"></i> Mua đứt: ${formatVND(auction.reservePrice)}</span>`;
                    }
                    
                    clone.querySelector('.item-title').textContent = auction.productName || 'Sản phẩm'; // textContent chống XSS
                    clone.querySelector('.countdown-timer').setAttribute('data-endtime', auction.endDate);
                    clone.querySelector('.countdown-timer').setAttribute('data-endtimestamp', new Date(auction.endDate).getTime()); // TỐI ƯU: Parse Date 1 lần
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
                    
                    fragment.appendChild(clone);
                });
                container.appendChild(fragment); // Render ra màn hình

                // Gọi hàm hiển thị phân trang
                renderHomePagePagination(totalPages, page);
            } catch (e) {
                handleApiError(e, 'loadAuctions');
                document.getElementById('auctionList').innerHTML = `<div class="col-12 text-center text-danger py-5"><h5>Không thể tải dữ liệu</h5><p>${e.message || 'Lỗi kết nối máy chủ.'}</p></div>`;
            }
        }

        // --- LOGIC ĐẾM NGƯỢC THỜI GIAN VÀ KHÓA NÚT KHẮP TRANG CHỦ ---
        function startGlobalCountdown() {
            setInterval(() => {
                const now = new Date().getTime();
                document.querySelectorAll('.countdown-timer').forEach(el => {
                    let endTimestamp = el.getAttribute('data-endtimestamp');
                    if (!endTimestamp) {
                        endTimestamp = new Date(el.getAttribute('data-endtime')).getTime();
                        el.setAttribute('data-endtimestamp', endTimestamp);
                    }
                    const distance = parseInt(endTimestamp, 10) - now;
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
                
                bootstrap.Modal.getOrCreateInstance(modalEl).show();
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
                    data.status = response.status; // Bổ sung status để hàm handleApiError nhận diện được lỗi 429

                    // LUỒNG THỰC TẾ: Bắt lỗi chưa xác thực để bật lại form OTP
                    if (data.message && data.message.toLowerCase().includes('chưa được xác thực')) {
                        showNotification(data.message, true);
                        bootstrap.Modal.getOrCreateInstance(document.getElementById('loginModal')).hide();
                        
                        const otpEmailInput = document.getElementById('otpEmail');
                        if (otpEmailInput) otpEmailInput.value = email; // Tự điền email vào form OTP
                        
                        bootstrap.Modal.getOrCreateInstance(document.getElementById('otpVerificationModal')).show();
                        return; // Dừng luồng bắn lỗi ra console
                    }
                    
                    throw data; // Ném lỗi để catch xử lý
                }

                // DEBUG: In toàn bộ dữ liệu Backend trả về để kiểm tra
                console.log('=== DEBUG API LOGIN RESPONSE ===', data);

                    // 1. Ghi đè token mới (Xóa sạch nghi ngờ về dữ liệu cũ)
                    // CHỐNG DDOS/LAG: Xóa ảnh Base64 khổng lồ trước khi lưu vào LocalStorage
                    const userToSave = { ...data.user };
                    delete userToSave.avatar; 
                    
                    localStorage.setItem('token', data.token);
                    localStorage.setItem('user', JSON.stringify(userToSave));
                    token = data.token;
                    
                    // Kết nối lại WebSocket kèm Token mới
                    if (window.connectGlobalWebSocket) window.connectGlobalWebSocket();
                    
                    showNotification('Đăng nhập thành công');
                    
                    // 2. Đóng Modal (Dùng Bootstrap 5 Standard - FIX LỖI)
                    bootstrap.Modal.getOrCreateInstance(document.getElementById('loginModal')).hide();

                    // 3. Cập nhật giao diện
                    updateAuthUI();
                    loadAuctions(1); // Bổ sung: Đồng bộ trạng thái ngay lập tức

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

            const avatarInput = document.getElementById('regAvatar');
            const avatarFile = avatarInput ? avatarInput.files[0] : null;

            const submitRegistration = async (avatarBase64 = null) => {
                try {
                    const response = await fetch('/api/auth/register', {
                        method: 'POST',
                        headers: { 'Content-Type': 'application/json' },
                        body: JSON.stringify({
                            fullName: document.getElementById('regName').value,
                            email: document.getElementById('regEmail').value,
                            password: document.getElementById('regPassword').value,
                            phone: document.getElementById('regPhone') ? document.getElementById('regPhone').value.trim() : '',
                            address: document.getElementById('regAddress') ? document.getElementById('regAddress').value.trim() : '',
                            role: document.getElementById('regRole').value,
                            avatar: avatarBase64
                        })
                    });
                    
                    let data;
                    const textResponse = await response.text();
                    try {
                        data = JSON.parse(textResponse);
                    } catch (err) {
                        data = { message: textResponse || 'Lỗi CORS hoặc server không phản hồi JSON' };
                    }
                    data.status = response.status; // Ép thêm status để bắt lỗi 429
                    
                    if (response.ok) {
                        showNotification('Đăng ký thành công! Vui lòng kiểm tra email để lấy mã OTP.');
                        
                        // Ẩn modal đăng ký và hiện modal xác thực OTP
                        bootstrap.Modal.getOrCreateInstance(document.getElementById('registerModal')).hide();

                        // Tự động điền email vào form OTP
                        const otpEmailInput = document.getElementById('otpEmail');
                        if(otpEmailInput) {
                            otpEmailInput.value = document.getElementById('regEmail').value;
                        }

                        bootstrap.Modal.getOrCreateInstance(document.getElementById('otpVerificationModal')).show();

                    } else {
                        console.group('❌ LỖI API ĐĂNG KÝ');
                        console.error('HTTP Status:', response.status);
                        console.error('Response Text:', textResponse);
                        console.error('Parsed Data:', data);
                        console.groupEnd();
                        
                    showNotification(data.message || data.error || 'Đăng ký thất bại', true);                    }
                } catch (e) {
                    console.group('❌ LỖI MẠNG / JS (ĐĂNG KÝ)');
                    console.error('Chi tiết lỗi:', e);
                    console.groupEnd();
                    showNotification('Lỗi kết nối server', true);
                }
            };

            // Nếu có ảnh, chuyển sang Base64 rồi mới gửi
            if (avatarFile) {
                try {
                    // Nén avatar xuống tối đa 400x400
                    const compressedBase64 = await compressImage(avatarFile, 400, 400, 0.7);
                    submitRegistration(compressedBase64);
                } catch (e) {
                    console.error("Lỗi nén ảnh đăng ký:", e);
                    submitRegistration(null);
                }
            } else {
                submitRegistration(null);
            }
        });

        // --- ĐẢM BẢO MODAL OTP ĐĂNG KÝ TỒN TẠI TRÊN DOM ---
        if (!document.getElementById('otpVerificationModal')) {
            const otpModalHtml = `
            <div class="modal fade" id="otpVerificationModal" tabindex="-1" data-bs-backdrop="static">
                <div class="modal-dialog modal-dialog-centered">
                    <div class="modal-content shadow-lg border-0">
                        <div class="modal-header bg-primary text-white">
                            <h5 class="modal-title fw-bold"><i class="fas fa-shield-alt me-2"></i>Xác thực OTP</h5>
                            <button type="button" class="btn-close btn-close-white" data-bs-dismiss="modal" aria-label="Close"></button>
                        </div>
                        <div class="modal-body p-4 text-center">
                            <p class="text-muted mb-4">Vui lòng nhập mã OTP 6 chữ số đã gửi đến email của bạn.</p>
                            <form id="otpVerificationForm">
                                <input type="hidden" id="otpEmail">
                                <div class="mb-4">
                                    <input type="text" class="form-control form-control-lg text-center fw-bold text-primary" 
                                        id="otpRegCode" minlength="6" maxlength="6" pattern="\\d{6}" required 
                                        placeholder="------" style="letter-spacing: 0.5rem; font-size: 1.5rem;"
                                        oninput="this.value = this.value.replace(/[^0-9]/g, '')">
                                    <div class="invalid-feedback">Vui lòng nhập đủ 6 chữ số.</div>
                                </div>
                                <button type="submit" class="btn btn-primary w-100 py-2 fw-bold">XÁC THỰC TÀI KHOẢN</button>
                            </form>
                            <button type="button" class="btn btn-link mt-3 text-secondary text-decoration-none" id="btnResendRegOtp">Chưa nhận được mã? Gửi lại OTP</button>
                        </div>
                    </div>
                </div>
            </div>`;
            document.body.insertAdjacentHTML('beforeend', otpModalHtml);
        }

        // --- XỬ LÝ NÚT GỬI LẠI MÃ OTP ĐĂNG KÝ ---
        const btnResendOtp = document.getElementById('btnResendRegOtp');
        if (btnResendOtp) {
            btnResendOtp.addEventListener('click', async () => {
                const email = document.getElementById('otpEmail').value;
                if (!email) {
                    showNotification('Không tìm thấy email để gửi lại', true);
                    return;
                }
                
                // Khóa nút để chống click Spam liên tục
                btnResendOtp.disabled = true;
                btnResendOtp.innerHTML = '<span class="spinner-border spinner-border-sm"></span> Đang gửi...';
                
                try {
                    const res = await fetch('/api/auth/resend-otp', {
                        method: 'POST',
                        headers: { 'Content-Type': 'application/json' },
                        body: JSON.stringify({ email })
                    });
                    const data = await res.json();
                    
                    if (res.ok) {
                        showNotification(data.message || 'Đã gửi lại mã OTP!');
                        // Đếm ngược 60 giây
                        let timeLeft = 60;
                        const interval = setInterval(() => {
                            timeLeft--;
                            btnResendOtp.innerHTML = `Gửi lại sau ${timeLeft}s`;
                            if (timeLeft <= 0) {
                                clearInterval(interval);
                                btnResendOtp.disabled = false;
                                btnResendOtp.innerHTML = 'Gửi lại mã OTP';
                            }
                        }, 1000);
                    } else { throw data; }
                } catch (err) {
                    showNotification(err.message || 'Lỗi gửi lại mã OTP', true);
                    btnResendOtp.disabled = false;
                    btnResendOtp.innerHTML = 'Gửi lại mã OTP';
                }
            });
        }

        // --- XỬ LÝ XÁC THỰC OTP ĐĂNG KÝ ---
        const otpForm = document.getElementById('otpVerificationForm');
        if (otpForm) {
            otpForm.addEventListener('submit', async (e) => {
                e.preventDefault();
                const email = document.getElementById('otpEmail').value;
                const otp = document.getElementById('otpRegCode').value;
                
                const btn = e.target.querySelector('button[type="submit"]');
                const originalText = btn.innerHTML;
                btn.innerHTML = '<span class="spinner-border spinner-border-sm"></span> Đang xác thực...';
                btn.disabled = true;

                try {
                    const response = await fetch('/api/auth/verify-registration', {
                        method: 'POST',
                        headers: { 'Content-Type': 'application/json' },
                        body: JSON.stringify({ email, otp })
                    });
                    const data = await response.json();
                    
                    if (response.ok) {
                        showNotification(data.message || 'Xác thực thành công!');
                        bootstrap.Modal.getOrCreateInstance(document.getElementById('otpVerificationModal')).hide();
                        bootstrap.Modal.getOrCreateInstance(document.getElementById('loginModal')).show();
                    } else {
                        showNotification(data.message || data.error || 'Xác thực thất bại', true);
                    }
                } catch (e) {
                    showNotification('Lỗi kết nối máy chủ', true);
                } finally {
                    btn.innerHTML = originalText;
                    btn.disabled = false;
                }
            });
        }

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
                    bootstrap.Modal.getOrCreateInstance(document.getElementById('forgotPasswordModal')).hide();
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
                    bootstrap.Modal.getOrCreateInstance(document.getElementById('resetPasswordModal')).hide();
                    // Xóa token khỏi URL để sạch đẹp
                    window.history.replaceState({}, document.title, "/");
                    // Mở modal đăng nhập
                    bootstrap.Modal.getOrCreateInstance(document.getElementById('loginModal')).show();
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
            // Xử lý sự kiện có đấu giá mới
            if (data.type === 'NEW_AUCTION' && data.data) {
                showNotification(`Một phiên đấu giá mới vừa bắt đầu!`, false);
                setTimeout(() => loadAuctions(1), 1500);
                return;
            }

            // Xử lý sự kiện kết thúc đấu giá (từ scheduler hoặc admin)
            const auctionId = data.id || data.auctionId; // Chấp nhận cả 2 key cho tương thích
            const newStatus = data.status;

            if (auctionId && (newStatus === 'ENDED' || newStatus === 'CANCELLED' || newStatus === 'PROCESSING')) {
                const card = document.querySelector(`.auction-item[data-id="${auctionId}"]`);
                if (card) {
                    const btn = card.querySelector('button');
                    const timer = card.querySelector('.countdown-timer');

                    if (timer) {
                        timer.textContent = 'Đã kết thúc';
                        timer.classList.remove('text-danger');
                        timer.classList.add('text-muted');
                    }
                    if (btn) {
                        btn.className = 'btn btn-secondary w-100';
                        btn.disabled = true;
                        btn.textContent = 'Đã kết thúc';
                    }
                }
            }
        }

        // Init page
        document.addEventListener('DOMContentLoaded', () => {
            // FIX LỖI PHÂN TRANG: Đưa các hàm lên global để HTML onclick gọi được
            window.loadAuctions = loadAuctions;
            window.viewPublicAuctionDetails = viewPublicAuctionDetails;
            
            loadCategoriesForFilter();
            loadAuctions(1);
            startGlobalCountdown();
            if (window.connectGlobalWebSocket) window.connectGlobalWebSocket(); // Khởi tạo WebSocket lần đầu

            window.addEventListener('ws-bid-update', (e) => updateBidUI(e.detail));
            window.addEventListener('ws-auction-update', (e) => handleAuctionStatusEvent(e.detail));

            // BỔ SUNG: Tự động tải lại danh sách khi tích/bỏ tích Checkbox
            document.getElementById('showEndedAuctions')?.addEventListener('change', () => {
                loadAuctions(1);
            });

            window.bidModalUI = new BidModalUI(token);
            window.bidModalUI.init();
            window.addEventListener('bidUpdateSuccess', () => loadAuctions(currentHomePage));

            // BỔ SUNG: Lắng nghe sự kiện cập nhật hồ sơ để đồng bộ LocalStorage toàn cục
            window.addEventListener('profileUpdate', (e) => {
                const updatedUser = e.detail;
                const currentUserStr = localStorage.getItem('user');
                if (currentUserStr && updatedUser) {
                    const currentUser = JSON.parse(currentUserStr);
                    const mergedUser = { ...currentUser, ...updatedUser };
                    localStorage.setItem('user', JSON.stringify(mergedUser));
                    updateAuthUI();
                }
            });
            
            const urlParams = new URLSearchParams(window.location.search);

            // --- 1. XỬ LÝ ĐĂNG NHẬP GOOGLE ---
            if (urlParams.has('token')) {
                const token = urlParams.get('token');
                localStorage.setItem('token', token);
                
                // Gọi API lấy thông tin user để lưu vào localStorage (cần thiết cho updateAuthUI)
                fetch('/api/auth/me', {
                    headers: { 'Authorization': `Bearer ${token}` }
                })
                .then(async res => {
                    const data = await res.json();
                    if (!res.ok) throw data;
                    return data;
                })
                .then(response => {
                    // SỬA LỖI: Bóc tách đúng trường 'data' từ API /me
                    const user = response.data || response; 
                    
                    localStorage.setItem('user', JSON.stringify(user));
                    updateAuthUI();
                    showNotification(`Đăng nhập thành công! Xin chào ${user.fullName}`);
                    
                    // Xóa token trên thanh địa chỉ để nhìn gọn gàng hơn
                    window.history.replaceState({}, document.title, "/");
                    if (window.connectGlobalWebSocket) window.connectGlobalWebSocket();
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
                        else if (parsedRoles.includes('SELLER')) window.location.href = '/seller.html';
                        else window.location.href = '/user.html'; // Chuyển hướng về trang User để hoàn thiện hồ sơ
                    }, 1000);
                })
                .catch(err => {
                    console.error('Lỗi lấy thông tin user:', err);
                    showNotification('Lỗi xác thực: ' + (err.message || 'Phiên đăng nhập không hợp lệ'), true);
                    localStorage.removeItem('token');
                });
            } else {
                updateAuthUI(); // Kiểm tra token cũ trong localStorage
            }

            // --- 2. XỬ LÝ RESET PASSWORD ---
            if (urlParams.has('resetToken')) {
                bootstrap.Modal.getOrCreateInstance(document.getElementById('resetPasswordModal')).show();
            }
        });