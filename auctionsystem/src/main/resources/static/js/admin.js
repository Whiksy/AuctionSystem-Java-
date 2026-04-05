// --- CÁC LỚP TIỆN ÍCH DÀNH RIÊNG CHO ADMIN ---
class AdminApi {
    constructor(token) {
        this.headers = { 'Authorization': `Bearer ${token}`, 'Content-Type': 'application/json' };
    }
    async getStats() { return fetch(`/api/admin/stats?t=${Date.now()}`, { headers: this.headers }); }
    async getUsers() { return fetch(`/api/admin/users?t=${Date.now()}`, { headers: this.headers }); }
    async getProducts() { return fetch(`/api/admin/products?t=${Date.now()}`, { headers: this.headers }); }
    async getAuctions() { return fetch(`/api/admin/auctions?t=${Date.now()}`, { headers: this.headers }); }
    async getSellerRequests() { return fetch(`/api/admin/seller-requests?t=${Date.now()}`, { headers: this.headers }); }
    async getCategories() { return fetch(`/api/categories?t=${Date.now()}`, { headers: this.headers }); }
    async getWithdrawals() { return fetch(`/api/admin/withdrawals?t=${Date.now()}`, { headers: this.headers }); }
    async getPromotions() { return fetch(`/api/promotions/admin?t=${Date.now()}`, { headers: this.headers }); }
    
    async updateUser(id, data) { 
        // Tối ưu: Đảm bảo Role được gửi lên dưới dạng chữ IN HOA và truyền qua cả Query lẫn Body để Backend chắc chắn nhận được
        const roleName = (data.role || '').toUpperCase();
        console.log(`[API PUT] Đang gửi yêu cầu đổi quyền cho User ID ${id} -> ${roleName}`);
        return fetch(`/api/admin/users/${id}/role?roleName=${roleName}&role=${roleName}`, { method: 'PUT', headers: this.headers, body: JSON.stringify({ role: roleName, roleName: roleName }) }); 
    }
    async deleteUser(id) { return fetch(`/api/admin/users/${id}`, { method: 'DELETE', headers: this.headers }); }
    async toggleUserStatus(id, isActive) { return fetch(`/api/admin/users/${id}/status?isActive=${isActive}`, { method: 'PUT', headers: this.headers }); }
    async deleteProduct(id) { return fetch(`/api/admin/products/${id}`, { method: 'DELETE', headers: this.headers }); }
    async getAuctionDetails(id) { return fetch(`/api/admin/auctions/${id}?t=${Date.now()}`, { headers: this.headers }); }
    async endAuction(id) { return fetch(`/api/admin/auctions/${id}/end`, { method: 'POST', headers: this.headers }); }
    async approveSeller(id) { return fetch(`/api/admin/seller-requests/${id}/approve`, { method: 'POST', headers: this.headers }); }
    async rejectSeller(id) { return fetch(`/api/admin/seller-requests/${id}/reject`, { method: 'POST', headers: this.headers }); }
    async saveCategory(id, name, description) {
        const method = id ? 'PUT' : 'POST';
        const url = id ? `/api/categories/${id}` : '/api/categories';
        return fetch(url, { method, headers: this.headers, body: JSON.stringify({ name, description }) });
    }
    async deleteCategory(id) { return fetch(`/api/categories/${id}`, { method: 'DELETE', headers: this.headers }); }
    async processWithdrawal(id, action) { 
        const isApprove = action === 'APPROVE';
        return fetch(`/api/admin/withdrawals/${id}/process?approve=${isApprove}`, { method: 'POST', headers: this.headers }); 
    }

    async savePromotion(data) {
        const method = data.id ? 'PUT' : 'POST';
        const url = data.id ? `/api/promotions/admin/${data.id}` : '/api/promotions/admin';
        return fetch(url, { method, headers: this.headers, body: JSON.stringify(data) });
    }

    async togglePromotion(id) { return fetch(`/api/promotions/admin/${id}/toggle`, { method: 'POST', headers: this.headers }); }
}

class TableManager {
    constructor(tbodyId, fetchFn, renderFn) {
        this.tbody = document.getElementById(tbodyId);
        this.fetchFn = fetchFn;
        this.renderFn = renderFn;
        this.data = [];
        this.searchTerm = '';
    }
    async loadData() {
        try {
            console.log(`[API GET] Đang tải dữ liệu cho bảng: ${this.tbody.id}...`);
            const res = await this.fetchFn();
            if (res.ok) {
                const json = await res.json();
                // FIX: Hỗ trợ cấu trúc trả về của Spring Boot (Page có 'content', Response chung có 'data', hoặc mảng thuần)
                this.data = json.content || json.data || (Array.isArray(json) ? json : []);
                
                console.log(`[API GET] Thành công! Tải được ${this.data.length} bản ghi cho ${this.tbody.id}.`);
                this.render();
            } else {
                console.error(`[API GET] Thất bại! Bảng ${this.tbody.id} trả về mã lỗi: ${res.status}`);
            }
        } catch (e) { console.error('Failed to load table data', e); }
    }
    setSearch(term) {
        this.searchTerm = (term || '').toLowerCase();
        this.render();
    }
    render() {
        if (!this.tbody) return;
        this.renderFn(this.tbody, this.data, this.searchTerm);
    }
}

/**
 * Hàm Debounce: Trì hoãn việc thực thi một hàm cho đến khi người dùng ngừng gõ.
 * @param {Function} func - Hàm cần thực thi.
 * @param {number} delay - Thời gian trì hoãn (ms).
 */
function debounce(func, delay = 300) {
    let timeout;
    return function(...args) {
        clearTimeout(timeout);
        timeout = setTimeout(() => func.apply(this, args), delay);
    };
}

class AdminApp {
    constructor() {
        this.api = new AdminApi(localStorage.getItem('token'));
        this.token = localStorage.getItem('token');
        if (!this.token) {
            window.location.href = '/';
            return;
        }
        
        this.charts = { revenue: null, status: null };
        // Thay thế mảng data bằng đối tượng quản lý phân trang
        this.tableManagers = {
            users: new TableManager('usersTableBody', this.api.getUsers.bind(this.api), this.renderUsers.bind(this)),
            products: new TableManager('productsTableBody', this.api.getProducts.bind(this.api), this.renderProducts.bind(this)),
            auctions: new TableManager('auctionsTableBody', this.api.getAuctions.bind(this.api), this.renderAuctions.bind(this)),
            requests: new TableManager('requestsTableBody', this.api.getSellerRequests.bind(this.api), this.renderSellerRequests.bind(this)),
            categories: new TableManager('categoriesTableBody', this.api.getCategories.bind(this.api), this.renderCategories.bind(this)),
            withdrawals: new TableManager('withdrawalsTableBody', this.api.getWithdrawals.bind(this.api), this.renderWithdrawals.bind(this)),
            promotions: new TableManager('promotionsTableBody', this.api.getPromotions.bind(this.api), this.renderPromotions.bind(this)),
        };
        this.data = { users: [], products: [], auctions: [] };
        this.dashboardActivities = [];
        
        this.init();
    }

    async init() {
        const isValid = await this.checkAdminRole();
        if (isValid) {
            this.bindEvents();
            await this.loadDashboardData();
            this.tableManagers.users.loadData();
            this.tableManagers.products.loadData();
            this.tableManagers.auctions.loadData();
            this.tableManagers.requests.loadData();
            this.tableManagers.categories.loadData();
            this.tableManagers.withdrawals.loadData();
            this.tableManagers.promotions.loadData();

            // ĐỢI TẢI XONG MODAL DÙNG CHUNG TRƯỚC KHI KHỞI TẠO OOP
            await window.loadSharedModals();

            // Khởi tạo các module OOP (DRY)
            window.profileUI = new ProfileUI(this.token);
            window.profileUI.init();
            
            if (window.connectGlobalWebSocket) window.connectGlobalWebSocket();
            window.addEventListener('ws-bid-update', () => this.tableManagers.auctions.loadData());
            window.addEventListener('ws-auction-update', () => {
                this.tableManagers.auctions.loadData();
                this.loadDashboardData();
            });
        }
    }

    bindEvents() {
        // Bind search inputs
        document.getElementById('searchUserInput')?.addEventListener('input', debounce((e) => this.tableManagers.users.setSearch(e.target.value), 300));
        document.getElementById('searchProductInput')?.addEventListener('input', debounce((e) => this.tableManagers.products.setSearch(e.target.value), 300));
        document.getElementById('searchAuctionInput')?.addEventListener('input', debounce((e) => this.tableManagers.auctions.setSearch(e.target.value), 300));
        document.getElementById('searchRequestInput')?.addEventListener('input', debounce((e) => this.tableManagers.requests.setSearch(e.target.value), 300));
        document.getElementById('searchCategoryInput')?.addEventListener('input', debounce((e) => this.tableManagers.categories.setSearch(e.target.value), 300));
        document.getElementById('searchWithdrawalInput')?.addEventListener('input', debounce((e) => this.tableManagers.withdrawals.setSearch(e.target.value), 300));
        document.getElementById('searchPromoInput')?.addEventListener('input', debounce((e) => this.tableManagers.promotions.setSearch(e.target.value), 300));
        
        // Bind forms
        document.getElementById('editUserForm')?.addEventListener('submit', this.handleEditUser.bind(this));
        document.getElementById('categoryForm')?.addEventListener('submit', this.handleCategoryForm.bind(this));
        document.getElementById('adminPromoForm')?.addEventListener('submit', this.handlePromoForm.bind(this));
    }

    async checkAdminRole() {
        console.log('=== DEBUG: Checking Admin Role ===');
        if (!this.token) {
            console.error('No token found in localStorage');
            window.location.href = '/';
            return false;
        }

        // Dữ liệu dự phòng (Fallback) từ lúc Login
        let userData = null;
        try {
            const storedUser = localStorage.getItem('user');
            if (storedUser) userData = JSON.parse(storedUser);
        } catch(e) {}

        try {
            console.log('Calling /api/auth/me...');
            const response = await fetch('/api/auth/me', { headers: { 'Authorization': `Bearer ${this.token}` } });
            console.log('Response status:', response.status);
            
            if (response.ok) {
                const json = await response.json();
                console.log('Response JSON:', json);
                userData = json.data || json;
                localStorage.setItem('user', JSON.stringify(userData)); // Cập nhật lại kho lưu trữ
            } else {
                const errText = await response.text();
                console.error('API /api/auth/me failed. Status:', response.status, 'Body:', errText);
                // CHỈ XÓA TOKEN VÀ ĐUỔI RA NGOÀI KHI LỖI BẢO MẬT
                if (response.status === 401 || response.status === 403) {
                    console.warn('Token invalid. Clearing local storage and redirecting.');
                    localStorage.removeItem('token');
                    localStorage.removeItem('user');
                    window.location.href = '/';
                    return false;
                }
            }
        } catch (e) { 
            console.error('Role check exception:', e); 
        }
        
        if (!userData) {
            console.warn('No user data available. Clearing local storage and redirecting.');
            localStorage.removeItem('token');
            localStorage.removeItem('user');
            window.location.href = '/';
            return false;
        }

        let rawRoles = userData.roles || userData.role || userData.authorities || [];
        console.log('Raw roles:', rawRoles);
        if (typeof rawRoles === 'string') rawRoles = [rawRoles];
        const roles = rawRoles.map(r => {
            if (typeof r === 'string') return r.toUpperCase().replace('ROLE_', '');
            if (r && r.name) return r.name.toUpperCase().replace('ROLE_', '');
            if (r && r.authority) return r.authority.toUpperCase().replace('ROLE_', '');
            return '';
        });
        console.log('Parsed roles:', roles);
        
        if (!roles.includes('ADMIN')) {
            console.warn('User does not have ADMIN role. Redirecting...');
            showNotification('Bạn không có quyền truy cập trang này', true);
            setTimeout(() => window.location.href = '/', 3000); // Cho 3 giây để người dùng đọc thông báo lỗi
            return false;
        }
        
        // Cập nhật thông tin Admin lên giao diện an toàn
        if (window.profileUI) window.profileUI.syncUI(userData);
        return true;
    }

    // --- DASHBOARD ---
    async loadDashboardData() {
        try {
            const response = await this.api.getStats();
            if (response.ok) {
                const json = await response.json();
                const data = json.data || json;
                
                // Đọc trực tiếp từ Map trả về, bổ sung an toàn (fallback)
                document.getElementById('totalUsers').textContent = data.totalUsers || data.counts?.totalUsers || 0;
                document.getElementById('totalProducts').textContent = data.totalProducts || data.counts?.totalProducts || 0;
                document.getElementById('activeAuctions').textContent = data.activeAuctions || data.counts?.activeAuctions || 0;
                document.getElementById('totalRevenue').textContent = formatVND(data.totalRevenue || data.counts?.totalRevenue || 0);

                const activityDiv = document.getElementById('recentActivity');
                if (activityDiv) {
                    this.dashboardActivities = data.activity || [];
                    this.renderDashboardActivities('ALL');
                }

                const endedDiv = document.getElementById('recentEndedAuctions');
                if (endedDiv) {
                    const recents = data.recentEnded || [];
                    endedDiv.innerHTML = recents.length > 0 ? recents.map(auc => `
                        <div class="d-flex justify-content-between border-bottom py-2">
                            <div><strong class="text-truncate d-inline-block" style="max-width: 200px;" title="${auc.productName || 'Sản phẩm'}">${auc.productName || 'Sản phẩm'}</strong></div>
                            <div class="text-end">
                                <div class="text-success fw-bold">${formatVND(auc.currentPrice)}</div>
                                <small>Thắng: ${auc.highestBidderName || 'Không có'}</small>
                            </div>
                        </div>
                    `).join('') : '<p class="text-muted mb-0">Chưa có phiên đấu giá nào kết thúc gần đây.</p>';
                }

                this.renderCharts(data.revenueChart || [], data.statusChart || []);
            }
        } catch (e) { console.error('Dashboard Error', e); }
    }

    renderDashboardActivities(filter = 'ALL') {
        const activityDiv = document.getElementById('recentActivity');
        if (!activityDiv) return;

        let filtered = this.dashboardActivities;
        if (filter === 'SUSPICIOUS') {
            filtered = filtered.filter(act => {
                const text = ((act.action || '') + ' ' + (act.description || '')).toUpperCase();
                return text.includes('SPAM') || text.includes('LOCK') || text.includes('FAIL') || text.includes('REJECT') || text.includes('BLOCK') || text.includes('UNAUTHORIZED');
            });
        }

        let html = `
            <div class="d-flex justify-content-between align-items-center mb-3 pb-2 border-bottom bg-light p-2 rounded shadow-sm">
                <span class="text-muted small fw-bold"><i class="fas fa-filter"></i> Lọc hiển thị:</span>
                <select class="form-select form-select-sm w-auto shadow-sm" onchange="window.adminApp.renderDashboardActivities(this.value)">
                    <option value="ALL" ${filter === 'ALL' ? 'selected' : ''}>Tất cả hoạt động</option>
                    <option value="SUSPICIOUS" ${filter === 'SUSPICIOUS' ? 'selected' : ''}>⚠️ Đáng ngờ / Cảnh báo</option>
                </select>
            </div>
            <div style="max-height: 300px; overflow-y: auto; padding-right: 5px;">
        `;

        html += filtered.length > 0 ? filtered.map(act => {
            const actionUpper = (act.action || '').toUpperCase();
            let badgeClass = actionUpper.includes('USER') ? 'info' : 'success';
            if (actionUpper.includes('REJECT') || actionUpper.includes('LOCK') || actionUpper.includes('FAIL') || actionUpper.includes('SPAM')) {
                badgeClass = 'danger';
            }
            
            return `
            <div class="d-flex justify-content-between border-bottom py-2">
                <div>
                    <span class="badge bg-${badgeClass} me-2">${act.action || 'Hệ thống'}</span>
                    ${act.description || 'Không có mô tả'}
                </div>
                <small class="text-muted">${new Date(act.createdAt).toLocaleString('vi-VN')}</small>
            </div>`;
        }).join('') : '<p class="text-muted mb-0 text-center py-3">Không có hoạt động nào phù hợp.</p>';
        
        html += '</div>';
        activityDiv.innerHTML = html;
    }

    renderCharts(revenueData, statusData) {
        if(this.charts.revenue) this.charts.revenue.destroy();
        if(this.charts.status) this.charts.status.destroy();

        const revCanvas = document.getElementById('revenueChart');
        if (revCanvas) {
            const ctxRev = revCanvas.getContext('2d');
            this.charts.revenue = new Chart(ctxRev, {
                type: 'line',
                data: {
                    labels: revenueData.map(d => d.Month),
                    datasets: [{
                        label: 'Doanh thu (VND)',
                        data: revenueData.map(d => d.Revenue),
                        borderColor: '#667eea',
                        backgroundColor: 'rgba(102, 126, 234, 0.2)',
                        fill: true,
                        tension: 0.4
                    }]
                },
                options: { responsive: true }
            });
        }

        const statCanvas = document.getElementById('auctionStatusChart');
        if (statCanvas) {
            const ctxStat = statCanvas.getContext('2d');
            this.charts.status = new Chart(ctxStat, {
                type: 'doughnut',
                data: {
                    labels: statusData.map(d => d.Status),
                    datasets: [{
                        data: statusData.map(d => d.Count),
                        backgroundColor: ['#28a745', '#dc3545', '#ffc107'],
                    }]
                },
                options: { responsive: true }
            });
        }
    }

    // --- RENDER HÀM CHO TABLE MANAGER ---
    renderUsers(tbody, data, searchTerm) {
        let filtered = data;
        if (searchTerm) {
            filtered = filtered.filter(u => 
                (u.name || u.fullName || '').toLowerCase().includes(searchTerm) || 
                (u.email || '').toLowerCase().includes(searchTerm)
            );
        }
        filtered.sort((a, b) => {
            const getWeight = (r) => (r || '').toUpperCase().includes('ADMIN') ? 3 : (r || '').toUpperCase().includes('SELLER') ? 2 : 1;
            return getWeight(b.role || b.roles) - getWeight(a.role || a.roles) || (a.name || a.fullName || '').localeCompare(b.name || b.fullName || '');
        });
        tbody.innerHTML = filtered.map(user => {
            const roleStr = user.role || user.roles || '';
            
            let mainRole = 'USER';
            if (roleStr.toUpperCase().includes('ADMIN')) mainRole = 'ADMIN';
            else if (roleStr.toUpperCase().includes('SELLER')) mainRole = 'SELLER';
            
            const nameStr = user.name || user.fullName || 'Chưa có tên';
            const isActive = user.isActive !== undefined ? user.isActive : user.is_active;
            let roleBadge = mainRole === 'ADMIN' ? 'danger' : mainRole === 'SELLER' ? 'warning' : 'primary';
            return `
                <tr>
                    <td>#${user.id}</td>
                    <td>
                        <div class="d-flex align-items-center">
                            <img src="${user.avatarUrl || 'data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHdpZHRoPSI0MCIgaGVpZ2h0PSI0MCI+PHJlY3Qgd2lkdGg9IjQwIiBoZWlnaHQ9IjQwIiBmaWxsPSIjY2NjIi8+PC9zdmc+'}" class="rounded-circle me-2" width="40" height="40" style="object-fit: cover;" onerror="this.onerror=null;this.src='data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHdpZHRoPSI0MCIgaGVpZ2h0PSI0MCI+PHJlY3Qgd2lkdGg9IjQwIiBoZWlnaHQ9IjQwIiBmaWxsPSIjY2NjIi8+PC9zdmc+';">
                            <div class="fw-bold">${nameStr}</div>
                        </div>
                    </td>
                    <td>${user.email}</td>
                    <td><span class="badge bg-${roleBadge}">${mainRole}</span></td>
                    <td>${isActive ? '<span class="badge bg-success">Bình thường</span>' : '<span class="badge bg-secondary">Bị khóa</span>'}</td>
                    <td>
                        ${mainRole === 'ADMIN' ? 
                            `<button class="btn btn-secondary btn-sm" disabled title="Không thể thao tác trên Admin"><i class="fas fa-user-shield"></i></button>` 
                            : 
                            `<button class="btn btn-outline-primary btn-sm mb-1" onclick="window.adminApp.openEditUserModal(${user.id}, '${nameStr}', '${user.email}', '${roleStr}')" title="Sửa Role"><i class="fas fa-edit"></i></button>
                             <button class="btn btn-${isActive ? 'outline-warning' : 'outline-success'} btn-sm mb-1" onclick="window.adminApp.toggleUserStatus(${user.id}, ${isActive})" title="${isActive ? 'Khóa tài khoản' : 'Mở khóa tài khoản'}"><i class="fas fa-${isActive ? 'lock' : 'unlock'}"></i></button>
                             <button class="btn btn-outline-danger btn-sm mb-1" onclick="window.adminApp.deleteUser(${user.id})" title="Xóa tài khoản"><i class="fas fa-trash"></i></button>`
                        }
                    </td>
                </tr>`;
        }).join('');
    }

    openEditUserModal(id, name, email, role) {
        document.getElementById('editUserId').value = id;
        document.getElementById('editUserName').value = name;
        document.getElementById('editUserEmail').value = email;
        const mainRole = role.toUpperCase().includes('ADMIN') ? 'ADMIN' : role.toUpperCase().includes('SELLER') ? 'SELLER' : 'USER';
        
        const roleSelect = document.getElementById('editUserRole');
        if (roleSelect) {
            // Tự động tạo lại danh sách Dropbar để đảm bảo luôn có quyền USER và SELLER (sửa lỗi không hạ cấp được)
            roleSelect.innerHTML = `
                <option value="USER">Người dùng thường (USER)</option>
                <option value="SELLER">Người bán (SELLER)</option>
            `;
            roleSelect.value = mainRole; // Hiển thị quyền đang có
        }
        new bootstrap.Modal(document.getElementById('editUserModal')).show();
    }

    renderProducts(tbody, data, searchTerm) {
        let filtered = data;
        if (searchTerm) filtered = filtered.filter(p => (p.Name || p.name || '').toLowerCase().includes(searchTerm));
        tbody.innerHTML = filtered.map(product => {
            const id = product.id || product.Id;
            const name = product.name || product.Name;
            const price = product.priceStarting || product.Price;
            const stock = product.stock !== undefined ? product.stock : product.Stock;
            const seller = product.sellerName || product.SellerName || 'Unknown';
            return `
            <tr>
                <td>#${id}</td>
                <td><div class="text-truncate fw-bold" style="max-width: 250px;" title="${name}">${name}</div></td>
                <td class="text-success fw-bold">${formatVND(price)}</td>
                <td>${stock > 0 ? `<span class="badge bg-success">${stock} sẵn có</span>` : '<span class="badge bg-danger">Hết hàng</span>'}</td>
                <td><i class="fas fa-store text-muted"></i> ${seller}</td>
                <td>
                    <button class="btn btn-outline-danger btn-sm" onclick="window.adminApp.deleteProduct(${id})"><i class="fas fa-trash"></i></button>
                </td>
            </tr>`;
        }).join('');
    }

    renderAuctions(tbody, data, searchTerm) {
        let filtered = data;
        if (searchTerm) filtered = filtered.filter(a => (a.productName || '').toLowerCase().includes(searchTerm));
        tbody.innerHTML = filtered.map(auction => {
            const status = (auction.status || '').toUpperCase();
            let badge = status === 'ACTIVE' ? 'success' : status === 'ENDED' ? 'secondary' : 'warning';
            let statusText = status === 'ACTIVE' ? 'Đang diễn ra' : status === 'ENDED' ? 'Kết thúc' : status;
            return `
                <tr>
                    <td>#${auction.id}</td>
                    <td>
                        <div class="d-flex align-items-center">
                            <img src="${(auction.imageUrls && auction.imageUrls.length > 0) ? auction.imageUrls[0] : 'data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHdpZHRoPSI0MCIgaGVpZ2h0PSI0MCI+PHJlY3Qgd2lkdGg9IjQwIiBoZWlnaHQ9IjQwIiBmaWxsPSIjY2NjIi8+PC9zdmc+'}" width="40" height="40" class="rounded me-2 object-fit-cover" onerror="this.onerror=null;this.src='data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHdpZHRoPSI0MCIgaGVpZ2h0PSI0MCI+PHJlY3Qgd2lkdGg9IjQwIiBoZWlnaHQ9IjQwIiBmaWxsPSIjY2NjIi8+PC9zdmc+';">
                            <div class="text-truncate fw-bold" style="max-width: 200px;" title="${auction.productName}">${auction.productName}</div>
                        </div>
                    </td>
                    <td><div class="text-primary fw-bold">${formatVND(auction.currentPrice)}</div><small class="text-muted">Top: ${auction.highestBidderName || 'Chưa có'}</small></td>
                    <td><span class="badge bg-info text-dark">${auction.totalBids || 0} lượt</span></td>
                    <td>${new Date(auction.endDate).toLocaleString('vi-VN')}</td>
                    <td><span class="badge bg-${badge}">${statusText}</span></td>
                    <td>
                        <button class="btn btn-outline-info btn-sm" onclick="window.adminApp.viewAuctionDetails(${auction.id})"><i class="fas fa-eye"></i></button>
                        ${status === 'ACTIVE' ? `<button class="btn btn-outline-danger btn-sm" onclick="window.adminApp.endAuction(${auction.id})"><i class="fas fa-stop"></i></button>` : ''}
                    </td>
                </tr>`;
        }).join('');
    }

    renderSellerRequests(tbody, data, searchTerm) {
        let filtered = data;
        if (searchTerm) {
            filtered = filtered.filter(req => 
                (req.Name || req.fullName || '').toLowerCase().includes(searchTerm) ||
                (req.Email || req.email || '').toLowerCase().includes(searchTerm)
            );
        }
        tbody.innerHTML = filtered.length === 0 
            ? '<tr><td colspan="5" class="text-center">Không có yêu cầu nào</td></tr>'
            : filtered.map(req => {
                const id = req.id || req.Id;
                const name = req.fullName || req.Name;
                const email = req.email || req.Email;
                const avatar = req.avatarUrl || req.avatar || req.Avatar || 'data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHdpZHRoPSIzMCIgaGVpZ2h0PSIzMCI+PHJlY3Qgd2lkdGg9IjMwIiBoZWlnaHQ9IjMwIiBmaWxsPSIjY2NjIi8+PC9zdmc+';
                const date = req.createdAt || req.CreatedAt;
                return `
            <tr>
                <td>${id}</td>
                <td>
                    <div class="d-flex align-items-center">
                        <img src="${avatar}" class="rounded-circle me-2" width="30" height="30" onerror="this.onerror=null;this.src='data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHdpZHRoPSIzMCIgaGVpZ2h0PSIzMCI+PHJlY3Qgd2lkdGg9IjMwIiBoZWlnaHQ9IjMwIiBmaWxsPSIjY2NjIi8+PC9zdmc+';">
                        ${name}
                    </div>
                </td>
                <td>${email}</td>
                <td>${new Date(date).toLocaleDateString('vi-VN')}</td>
                <td>
                    <button class="btn btn-success btn-sm mb-1" onclick="window.adminApp.approveSeller(${id})"><i class="fas fa-check"></i> Duyệt</button>
                    <button class="btn btn-outline-danger btn-sm mb-1" onclick="window.adminApp.rejectSeller(${id})"><i class="fas fa-times"></i></button>
                </td>
            </tr>`;
            }).join('');
    }

    renderCategories(tbody, data, searchTerm) {
        let filtered = data;
        if (searchTerm) filtered = filtered.filter(cat => (cat.name || '').toLowerCase().includes(searchTerm));
        tbody.innerHTML = filtered.map(cat => `
            <tr>
                <td>${cat.id}</td>
                <td class="fw-bold text-primary">${cat.name}</td>
                <td>${cat.description || ''}</td>
                <td>
                    <button class="btn btn-outline-primary btn-sm" onclick="window.adminApp.editCategory(${cat.id}, '${cat.name}', '${cat.description || ''}')"><i class="fas fa-edit"></i></button>
                    <button class="btn btn-outline-danger btn-sm" onclick="window.adminApp.deleteCategory(${cat.id})"><i class="fas fa-trash"></i></button>
                </td>
            </tr>`).join('');
    }

    renderWithdrawals(tbody, data, searchTerm) {
        let filtered = data;
        if (searchTerm) {
            filtered = filtered.filter(w => 
                (w.userName || w.fullName || '').toLowerCase().includes(searchTerm) ||
                (w.email || w.userEmail || '').toLowerCase().includes(searchTerm) ||
                (w.phone || w.momoOrderId || w.phoneNumber || '').includes(searchTerm)
            );
        }
        tbody.innerHTML = filtered.length === 0 
            ? '<tr><td colspan="6" class="text-center text-muted py-4">Không có yêu cầu rút tiền nào đang chờ</td></tr>'
            : filtered.map(w => {
                const nameStr = w.userName || w.fullName || 'Người dùng';
                const emailStr = w.email || w.userEmail || 'Không có email';
                
                // Quét toàn diện các trường có thể lưu SĐT từ Backend
                const phoneStr = w.phone || w.phoneNumber || w.momoOrderId || w.momoPhoneNumber || w.momo_order_id || w.MomoOrderId || 'Không có SĐT';
                
                return `
            <tr>
                <td>#${w.id}</td>
                <td><div class="fw-bold">${nameStr}</div><small class="text-muted">${emailStr}</small></td>
                <td class="fw-bold text-danger">${formatVND(w.amount)}</td>
                <td class="fw-bold text-info">${phoneStr}</td>
                <td>${new Date(w.createdAt || w.created_at).toLocaleString('vi-VN')}</td>
                <td>
                    <button class="btn btn-success btn-sm mb-1 w-100" onclick="window.adminApp.processWithdrawal(${w.id}, 'APPROVE')"><i class="fas fa-check"></i> Đã chuyển khoản</button>
                    <button class="btn btn-outline-danger btn-sm w-100" onclick="window.adminApp.processWithdrawal(${w.id}, 'REJECT')"><i class="fas fa-times"></i> Từ chối</button>
                </td>
            </tr>`;
            }).join('');
    }

    renderPromotions(tbody, data, searchTerm) {
        let filtered = data;
        if (searchTerm) filtered = filtered.filter(p => (p.code || '').toLowerCase().includes(searchTerm));
        tbody.innerHTML = filtered.map(p => `
            <tr>
                <td class="fw-bold text-primary">${p.code}</td>
                <td class="fw-bold text-success">+${formatVND(p.rewardAmount)}</td>
                <td>${p.usedCount} / ${p.maxUses}</td>
                <td>${new Date(p.expiryDate).toLocaleString('vi-VN')}</td>
                <td>${p.active ? '<span class="badge bg-success">Hoạt động</span>' : '<span class="badge bg-secondary">Đã tắt</span>'}</td>
                <td>
                    <button class="btn btn-outline-primary btn-sm" onclick="window.adminApp.editPromotion(${p.id}, '${p.code}', ${p.rewardAmount}, ${p.maxUses}, '${p.expiryDate}')"><i class="fas fa-edit"></i></button>
                    <button class="btn btn-${p.active ? 'outline-warning' : 'outline-success'} btn-sm" onclick="window.adminApp.togglePromotion(${p.id})"><i class="fas fa-power-off"></i></button>
                </td>
            </tr>`).join('');
    }

    async handleEditUser(e) {
        e.preventDefault();
        const id = document.getElementById('editUserId').value;
        const role = document.getElementById('editUserRole').value.toUpperCase(); // Ép in hoa
        
        console.log(`[FRONTEND] Nhấn nút xác nhận đổi Role cho User ID ${id} thành ${role}`);
        try {
            const res = await this.api.updateUser(id, { role });
            if(res.ok) {
                console.log(`[API SUCCESS] Cập nhật Role thành công. Đang tải lại danh sách...`);
                showNotification('Cập nhật thành công');
                bootstrap.Modal.getInstance(document.getElementById('editUserModal')).hide();
                this.tableManagers.users.loadData();
                this.tableManagers.requests.loadData(); // Cập nhật lại yêu cầu seller (xóa đi nếu đã cấp quyền)
            } else {
                console.error(`[API ERROR] Cập nhật Role thất bại. Response Status: ${res.status}`);
                showNotification('Lỗi cập nhật', true);
            }
        } catch(e) { showNotification('Lỗi server', true); }
    }

    async deleteUser(id) {
        if (!confirm('Bạn có chắc muốn xóa người dùng này?')) return;
        try {
            const res = await this.api.deleteUser(id);
            if (res.ok) { showNotification('Đã xóa'); this.tableManagers.users.loadData(); this.tableManagers.requests.loadData(); this.loadDashboardData(); }
        } catch (e) { showNotification('Lỗi', true); }
    }

    async toggleUserStatus(id, currentStatus) {
        const newStatus = !currentStatus;
        const actionName = newStatus ? 'mở khóa' : 'khóa';
        if (!confirm(`Bạn có chắc muốn ${actionName} tài khoản này?`)) return;
        try {
            const res = await this.api.toggleUserStatus(id, newStatus);
            if (res.ok) {
                showNotification(`Đã ${actionName} tài khoản thành công`);
                this.tableManagers.users.loadData();
            } else { showNotification(`Lỗi khi ${actionName} tài khoản`, true); }
        } catch (e) { showNotification('Lỗi server', true); }
    }

    async deleteProduct(id) {
        if (!confirm('Bạn có chắc muốn xóa sản phẩm này?')) return;
        try {
            const res = await this.api.deleteProduct(id);
            if (res.ok) { showNotification('Đã xóa'); this.tableManagers.products.loadData(); }
        } catch (e) { showNotification('Lỗi', true); }
    }

    async viewAuctionDetails(id) {
        try {
            const res = await this.api.getAuctionDetails(id);
            if(res.ok) {
                const json = await res.json();
                // Đọc đúng cấu trúc Map từ AdminController: { auction: {}, bids: [] }
                const auction = json.auction || json.data?.auction || {};
                const bids = json.bids || json.data?.bids || [];
                
                document.getElementById('viewAuctionProduct').textContent = auction.productName || 'N/A';
                document.getElementById('viewAuctionSeller').textContent = auction.sellerName || 'N/A';
                document.getElementById('viewAuctionStart').textContent = formatVND(auction.startingPrice);
                document.getElementById('viewAuctionCurrent').textContent = formatVND(auction.currentPrice);
                document.getElementById('viewAuctionWinner').textContent = auction.winnerName || auction.highestBidderName || 'Chưa có';
                document.getElementById('viewAuctionEnd').textContent = new Date(auction.endDate).toLocaleString('vi-VN');
                
                document.getElementById('viewAuctionBids').innerHTML = bids.map(b => `
                    <tr><td>${b.bidderName || 'Khách'}</td><td class="text-success fw-bold">${formatVND(b.amount)}</td><td>${new Date(b.bidTime).toLocaleString('vi-VN')}</td></tr>
                `).join('');
                new bootstrap.Modal(document.getElementById('viewAuctionModal')).show();
            }
        } catch(e) { console.error(e); }
    }

    async endAuction(id) {
        if (!confirm('Bạn có chắc muốn kết thúc sớm đấu giá này?')) return;
        try {
            const res = await this.api.endAuction(id);
            if (res.ok) { showNotification('Đã kết thúc'); this.tableManagers.auctions.loadData(); this.loadDashboardData(); }
        } catch (e) { showNotification('Lỗi', true); }
    }

    async approveSeller(id) {
        if (!confirm('Bạn có chắc muốn phê duyệt người dùng này lên Seller?')) return;
        try {
            const res = await this.api.approveSeller(id);
            if (res.ok) { showNotification('Đã duyệt thành công'); this.tableManagers.requests.loadData(); this.tableManagers.users.loadData(); }
        } catch (e) { showNotification('Lỗi', true); }
    }

    async rejectSeller(id) {
        if (!confirm('Bạn có chắc muốn từ chối yêu cầu này?')) return;
        try {
            const res = await this.api.rejectSeller(id);
            if (res.ok) { showNotification('Đã từ chối'); this.tableManagers.requests.loadData(); }
        } catch (e) { showNotification('Lỗi', true); }
    }

    editCategory(id, name, desc) {
        document.getElementById('categoryId').value = id;
        document.getElementById('categoryName').value = name;
        document.getElementById('categoryDescription').value = desc;
        document.getElementById('categoryModalTitle').textContent = 'Sửa danh mục';
        new bootstrap.Modal(document.getElementById('categoryModal')).show();
    }

    async handleCategoryForm(e) {
        e.preventDefault();
        const id = document.getElementById('categoryId').value;
        const name = document.getElementById('categoryName').value;
        const description = document.getElementById('categoryDescription').value;

        try {
            const res = await this.api.saveCategory(id, name, description);
            if(res.ok) {
                showNotification('Lưu danh mục thành công');
                bootstrap.Modal.getInstance(document.getElementById('categoryModal'))?.hide();
                this.tableManagers.categories.loadData();
            }
        } catch(e) { console.error(e); }
    }

    async deleteCategory(id) {
        if (!confirm('Xóa danh mục này? Sản phẩm thuộc danh mục sẽ không bị xóa (chỉ mất liên kết).')) return;
        try {
            const res = await this.api.deleteCategory(id);
            if(res.ok) { showNotification('Đã xóa'); this.tableManagers.categories.loadData(); }
        } catch(e) { console.error(e); }
    }

    async processWithdrawal(id, action) {
        const actionText = action === 'APPROVE' ? 'XÁC NHẬN ĐÃ CHUYỂN KHOẢN cho' : 'TỪ CHỐI';
        if (!confirm(`Bạn có chắc muốn ${actionText} yêu cầu rút tiền này?`)) return;
        try {
            const res = await this.api.processWithdrawal(id, action);
            if(res.ok) { showNotification('Xử lý thành công'); this.tableManagers.withdrawals.loadData(); this.loadDashboardData(); };
        } catch(e) { console.error(e); }
    }

    editPromotion(id, code, value, maxUses, expiry) {
        document.getElementById('adminPromoId').value = id || '';
        document.getElementById('adminPromoCode').value = code || '';
        document.getElementById('adminPromoValue').value = value || '';
        document.getElementById('adminPromoMaxUses').value = maxUses || '';
        if (expiry) {
            const formatted = new Date(expiry).toISOString().slice(0, 16);
            document.getElementById('adminPromoExpiry').value = formatted;
        } else {
            document.getElementById('adminPromoExpiry').value = '';
        }
        new bootstrap.Modal(document.getElementById('adminPromoModal')).show();
    }

    async handlePromoForm(e) {
        e.preventDefault();
        const data = {
            id: document.getElementById('adminPromoId').value,
            code: document.getElementById('adminPromoCode').value.toUpperCase(),
            rewardAmount: document.getElementById('adminPromoValue').value,
            maxUses: document.getElementById('adminPromoMaxUses').value,
            expiryDate: new Date(document.getElementById('adminPromoExpiry').value).toISOString()
        };
        const res = await this.api.savePromotion(data);
        if (res.ok) { showNotification('Đã lưu mã khuyến mãi'); bootstrap.Modal.getInstance(document.getElementById('adminPromoModal'))?.hide(); this.tableManagers.promotions.loadData(); }
        else { const err = await res.json(); showNotification(err.message || 'Lỗi', true); }
    }

    async togglePromotion(id) {
        const res = await this.api.togglePromotion(id);
        if (res.ok) { showNotification('Đã thay đổi trạng thái'); this.tableManagers.promotions.loadData(); }
    }
}

// Toàn cục (Global) để HTML có thể gọi được
window.adminApp = new AdminApp();

function showSection(sectionName) {
    document.querySelectorAll('.section').forEach(section => section.classList.add('d-none'));
    const targetSection = document.getElementById(sectionName + '-section');
    if (targetSection) targetSection.classList.remove('d-none');
    
    document.querySelectorAll('.sidebar .nav-link').forEach(link => link.classList.remove('active'));
    const activeLink = Array.from(document.querySelectorAll('.sidebar .nav-link')).find(el => el.getAttribute('onclick') && el.getAttribute('onclick').includes(sectionName));
    if (activeLink) activeLink.classList.add('active');
}

function openCategoryModal() {
    document.getElementById('categoryForm')?.reset();
    document.getElementById('categoryId').value = '';
    document.getElementById('categoryModalTitle').textContent = 'Thêm danh mục';
    new bootstrap.Modal(document.getElementById('categoryModal')).show();
}

// FIX LỖI ONCLICK MENU
window.showSection = showSection;
window.openCategoryModal = openCategoryModal;