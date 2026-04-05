/**
 * ui-helpers.js
 * Chứa các hàm và lớp tiện ích dùng chung cho toàn bộ giao diện người dùng.
 * Mục tiêu: Áp dụng nguyên tắc DRY (Don't Repeat Yourself).
 */

/**
 * Hiển thị thông báo toast
 * @param {string} msg - Nội dung thông báo
 * @param {boolean} isError - Là thông báo lỗi hay thành công
 */
const showNotification = (msg, isError = false) => {
    Toastify({
        text: msg,
        duration: 3000,
        gravity: "top",
        position: "right",
        style: {
            background: isError ? "#dc3545" : "#28a745"
        }
    }).showToast();
};

/**
 * Định dạng số thành tiền tệ VND
 * @param {number} num - Số cần định dạng
 * @param {boolean} includeCurrencySymbol - Có bao gồm ký hiệu tiền tệ '₫' không
 */
const formatVND = (num, includeCurrencySymbol = true) => {
    try {
        const number = Number(num);
        if (isNaN(number)) return num; // Trả về nguyên nếu không phải số

        if (includeCurrencySymbol) {
            return number.toLocaleString('vi-VN', {
                style: 'currency',
                currency: 'VND',
                minimumFractionDigits: 0,
                maximumFractionDigits: 0
            });
        } else {
            // Chỉ định dạng số với dấu chấm phân cách hàng nghìn
            return number.toLocaleString('vi-VN');
        }
    } catch (e) {
        return String(num) + (includeCurrencySymbol ? ' ₫' : '');
    }
};

// Chuyển đổi chuỗi VND (ví dụ: "100.000 ₫") thành số
const parseVND = (str) => {
    if (!str) return 0;
    return Number(str.replace(/[^0-9]/g, ''));
};

/**
 * Nén ảnh phía client trước khi gửi lên server (Chống DDoS, lag server)
 * @param {File} file - File ảnh gốc
 * @param {number} maxWidth - Chiều rộng tối đa (px)
 * @param {number} maxHeight - Chiều cao tối đa (px)
 * @param {number} quality - Chất lượng ảnh JPEG (0.1 - 1.0)
 * @returns {Promise<string>} - Chuỗi Base64 đã nén
 */
const compressImage = (file, maxWidth = 800, maxHeight = 800, quality = 0.7) => {
    return new Promise((resolve, reject) => {
        const reader = new FileReader();
        reader.readAsDataURL(file);
        reader.onload = (event) => {
            const img = new Image();
            img.src = event.target.result;
            img.onload = () => {
                let width = img.width;
                let height = img.height;

                if (width > height && width > maxWidth) {
                    height = Math.round((height * maxWidth) / width);
                    width = maxWidth;
                } else if (height > maxHeight) {
                    width = Math.round((width * maxHeight) / height);
                    height = maxHeight;
                }

                const canvas = document.createElement('canvas');
                canvas.width = width;
                canvas.height = height;
                const ctx = canvas.getContext('2d');
                ctx.drawImage(img, 0, 0, width, height);
                resolve(canvas.toDataURL('image/jpeg', quality));
            };
            img.onerror = (e) => reject(e);
        };
        reader.onerror = (e) => reject(e);
    });
};

/**
 * Xử lý đăng xuất
 */
function logout() {
    localStorage.removeItem('token');
    localStorage.removeItem('user');
    window.location.href = '/'; 
}

/**
 * Lớp WalletUI (OOP)
 * Quản lý tất cả các tương tác liên quan đến ví tiền trên giao diện.
 */
class WalletUI {
    constructor(token) {
        this.token = token;
        this.depositForm = document.getElementById('depositForm');
        this.withdrawForm = document.getElementById('withdrawForm');
    }

    /**
     * Khởi tạo các event listeners cho form nạp và rút tiền.
     */
    init() {
        if (this.depositForm) {
            this.depositForm.addEventListener('submit', this._handleDepositSubmit.bind(this));
        }
        if (this.withdrawForm) {
            this.withdrawForm.addEventListener('submit', this._handleWithdrawSubmit.bind(this));
        }
    }

    async _handleDepositSubmit(e) {
        e.preventDefault();
        const amountRaw = e.target.querySelector('#depositAmount').value;
        const amount = parseVND(amountRaw); // Lọc bỏ dấu chấm nếu có
        const btn = e.target.querySelector('button');
        
        if (!amount || amount < 1000 || amount > 1000000000) {
            showNotification('Số tiền nạp phải từ 1.000đ đến 1.000.000.000đ', true);
            return;
        }

        btn.disabled = true;
        btn.innerHTML = '<span class="spinner-border spinner-border-sm"></span> Đang xử lý...';

        try {
            const response = await fetch('/api/users/deposit', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json', 'Authorization': `Bearer ${this.token}` },
                body: JSON.stringify({ amount })
            });
            const data = await response.json();
            if (response.ok && data.payUrl) {
                window.location.href = data.payUrl;
            } else {
                showNotification(data.message || 'Lỗi tạo giao dịch', true);
            }
        } catch (err) {
            showNotification('Lỗi kết nối', true);
        } finally {
            btn.disabled = false;
            btn.innerHTML = 'Tiếp tục thanh toán Momo';
        }
    }

    async _handleWithdrawSubmit(e) {
        e.preventDefault();
        const amountRaw = e.target.querySelector('#withdrawAmount').value;
        const amount = parseVND(amountRaw); // Lọc bỏ dấu chấm
        const momoPhoneNumber = e.target.querySelector('#momoPhoneNumber').value;
        const btn = e.target.querySelector('button');

        if (!amount || amount < 10000) {
            showNotification('Số tiền rút tối thiểu là 10.000đ', true);
            return;
        }

        btn.disabled = true;
        btn.innerHTML = '<span class="spinner-border spinner-border-sm"></span> Đang xử lý...';

        try {
            const response = await fetch('/api/users/withdraw', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json', 'Authorization': `Bearer ${this.token}` },
                body: JSON.stringify({ amount, momoPhoneNumber })
            });
            const data = await response.json();
            showNotification(data.message || 'Yêu cầu đã được gửi', !response.ok);
            if (response.ok) {
                // Sử dụng e.target.closest('.modal') để tìm modal cha của form
                bootstrap.Modal.getOrCreateInstance(e.target.closest('.modal')).hide();
                e.target.reset();
                // Thông báo cho các trang khác cập nhật lại ví
                window.dispatchEvent(new CustomEvent('walletUpdate'));
            }
        } catch (err) {
            showNotification('Lỗi kết nối khi thực hiện rút tiền', true);
        } finally {
            btn.disabled = false;
            btn.innerHTML = 'Xác nhận rút tiền';
        }
    }

    /**
     * Mở Modal Nạp tiền
     */
    openDeposit() {
        const modal = document.getElementById('depositModal');
        if (modal) bootstrap.Modal.getOrCreateInstance(modal).show();
        else showNotification('Không tìm thấy giao diện Nạp tiền', true);
    }

    /**
     * Mở Modal Rút tiền
     */
    openWithdraw() {
        const modal = document.getElementById('withdrawModal');
        if (modal) bootstrap.Modal.getOrCreateInstance(modal).show();
        else showNotification('Không tìm thấy giao diện Rút tiền', true);
    }
}

/**
 * Lớp ProfileUI (OOP)
 * Quản lý các tương tác liên quan đến hồ sơ người dùng (cập nhật, đổi mật khẩu).
 */
class ProfileUI {
    constructor(token) {
        this.token = token;
        this.form = document.getElementById('editProfileForm');
        this.passwordForm = document.getElementById('changePasswordForm');
        this.modalElement = document.getElementById('editProfileModal');

        // Thêm các form và modal mới cho OTP
        this.phoneForm = document.getElementById('changePhoneForm');
        this.emailForm = document.getElementById('changeEmailForm');
        this.googleInitialized = false; // Cờ kiểm soát khởi tạo Google

            // --- ĐẢM BẢO MODAL OTP PROFILE TỒN TẠI TRÊN DOM ---
            if (!document.getElementById('otpProfileChangeModal')) {
                const otpProfileHtml = `
                <div class="modal fade" id="otpProfileChangeModal" tabindex="-1" data-bs-backdrop="static">
                    <div class="modal-dialog modal-dialog-centered">
                        <div class="modal-content shadow-lg border-0">
                            <div class="modal-header bg-primary text-white">
                                <h5 class="modal-title fw-bold"><i class="fas fa-shield-alt me-2"></i>Xác thực thay đổi</h5>
                                <button type="button" class="btn-close btn-close-white" data-bs-dismiss="modal"></button>
                            </div>
                            <div class="modal-body p-4 text-center">
                                <p class="text-muted mb-4">Nhập mã OTP 6 chữ số để xác nhận thay đổi của bạn.</p>
                                <form id="otpProfileChangeForm">
                                    <input type="hidden" id="otpActionType">
                                    <div class="mb-4">
                                        <input type="text" class="form-control form-control-lg text-center fw-bold text-primary" 
                                            id="otpCode" minlength="6" maxlength="6" pattern="\\d{6}" required 
                                            placeholder="------" style="letter-spacing: 0.5rem; font-size: 1.5rem;"
                                            oninput="this.value = this.value.replace(/[^0-9]/g, '')">
                                    </div>
                                    <button type="submit" class="btn btn-primary w-100 py-2 fw-bold">XÁC NHẬN</button>
                                </form>
                            </div>
                        </div>
                    </div>
                </div>`;
                document.body.insertAdjacentHTML('beforeend', otpProfileHtml);
            }

            this.otpForm = document.getElementById('otpProfileChangeForm');
    }

    init() {
        if (this.form) {
            this.form.addEventListener('submit', this._handleSubmit.bind(this));
        }
        if (this.passwordForm) {
            this.passwordForm.addEventListener('submit', this._handleChangePassword.bind(this));
        }
        if (this.phoneForm) {
            this.phoneForm.addEventListener('submit', this._handleRequestPhoneChange.bind(this));
        }
        if (this.otpForm) {
            this.otpForm.addEventListener('submit', this._handleConfirmChange.bind(this));
        }
        if (this.emailForm) {
            this.emailForm.addEventListener('submit', this._handleRequestEmailChange.bind(this));
        }
        if (document.getElementById('btnGetPasswordOtp')) {
            document.getElementById('btnGetPasswordOtp').addEventListener('click', this.requestPasswordOtp.bind(this));
        }
        if (this.modalElement) {
            this.modalElement.addEventListener('show.bs.modal', this._populateForm.bind(this));
        }
        const avatarInput = document.getElementById('editProfileAvatar');
        if (avatarInput) {
            avatarInput.addEventListener('change', this._previewAvatar.bind(this));
        }
        
        // Tự động đồng bộ UI khi tải trang
        this.syncUI();
        
        // Lắng nghe sự kiện cập nhật hồ sơ toàn cầu
        window.addEventListener('profileUpdate', (e) => {
            this.syncUI(e.detail);
        });
    }

    /**
     * Đồng bộ hiển thị dữ liệu người dùng ra toàn bộ màn hình (Sidebar, Navbar, Profile Section)
     */
    syncUI(userData = null) {
        if (!userData) {
            const userStr = localStorage.getItem('user');
            if (userStr) userData = JSON.parse(userStr);
            else return;
        }

        const avatarSrc = userData.avatarUrl || userData.avatar || 'data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHdpZHRoPSIxNTAiIGhlaWdodD0iMTUwIj48cmVjdCB3aWR0aD0iMTUwIiBoZWlnaHQ9IjE1MCIgZmlsbD0iI2VlZSIvPjx0ZXh0IHg9IjUwJSIgeT0iNTAlIiBkb21pbmFudC1iYXNlbGluZT0ibWlkZGxlIiB0ZXh0LWFuY2hvcj0ibWlkZGxlIiBmaWxsPSIjNTU1Ij5BdmF0YXI8L3RleHQ+PC9zdmc+';
        document.querySelectorAll('#navAvatar, #profileAvatar').forEach(img => {
            img.src = avatarSrc;
            img.onerror = function() { this.src = 'data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHdpZHRoPSIxNTAiIGhlaWdodD0iMTUwIj48cmVjdCB3aWR0aD0iMTUwIiBoZWlnaHQ9IjE1MCIgZmlsbD0iI2VlZSIvPjx0ZXh0IHg9IjUwJSIgeT0iNTAlIiBkb21pbmFudC1iYXNlbGluZT0ibWlkZGxlIiB0ZXh0LWFuY2hvcj0ibWlkZGxlIiBmaWxsPSIjNTU1Ij5BdmF0YXI8L3RleHQ+PC9zdmc+'; };
        });

        const setText = (id, text) => { const el = document.getElementById(id); if (el) el.textContent = text; };
        setText('navName', userData.fullName || userData.name || 'Người dùng');
        setText('userFullName', userData.fullName || userData.name || 'Chưa cập nhật');
        setText('userEmail', userData.email || 'Chưa cập nhật');
        setText('userPhone', userData.phone || 'Chưa cập nhật');
        setText('userAddress', userData.address || 'Chưa cập nhật');
        setText('userBio', userData.bio || 'Chưa có tiểu sử');
    }

    /**
     * Hàm mở Modal Hồ sơ dùng chung từ mọi màn hình
     */
    open() {
        if (!this.modalElement) this.modalElement = document.getElementById('editProfileModal');
        if (this.modalElement) {
            this._populateForm(); // Nạp dữ liệu mới nhất trước khi show
            bootstrap.Modal.getOrCreateInstance(this.modalElement).show();
        } else {
            showNotification('Lỗi: Không tìm thấy giao diện Hồ sơ (editProfileModal)!', true);
        }
    }

    _populateForm() {
        const userStr = localStorage.getItem('user');
        if (userStr) {
            const currentUser = JSON.parse(userStr);
            // Điền thông tin vào form chính
            const nameInput = document.getElementById('editProfileName');
            if (nameInput) nameInput.value = currentUser.fullName || '';
            const phoneInput = document.getElementById('editProfilePhone');
            if (phoneInput) phoneInput.value = currentUser.phone || '';
            document.getElementById('editProfileAddress').value = currentUser.address || '';
            document.getElementById('editProfileBio').value = currentUser.bio || '';
            
            const cityInput = document.getElementById('editProfileCity');
            if (cityInput) cityInput.value = currentUser.city || '';
            
            const countryInput = document.getElementById('editProfileCountry');
            if (countryInput) countryInput.value = currentUser.country || '';

            // Cảnh báo realtime các trường còn thiếu
            const missing = [];
            if (!currentUser.phone) missing.push('Số điện thoại');
            if (!currentUser.address) missing.push('Địa chỉ');
            
            let alertBox = document.getElementById('profileMissingAlert');
            if (missing.length > 0) {
                if (!alertBox) {
                    alertBox = document.createElement('div');
                    alertBox.id = 'profileMissingAlert';
                    alertBox.className = 'alert alert-warning border-warning px-3 py-2 small fw-bold mb-3';
                    const formBody = document.getElementById('editProfileForm');
                    if (formBody) formBody.prepend(alertBox);
                }
                alertBox.innerHTML = `<i class="fas fa-exclamation-triangle text-warning me-2"></i>Bạn cần cập nhật <span class="text-danger">${missing.join(' và ')}</span> để có thể tham gia đặt giá.`;
                alertBox.style.display = 'block';
            } else if (alertBox) {
                alertBox.style.display = 'none';
            }

            // Ép buộc mở khóa hiển thị nút Đóng (Trường hợp bị trang khác khóa)
            if (this.modalElement) {
                this.modalElement.querySelectorAll('.btn-close').forEach(btn => btn.style.display = '');
            }

            // Reset các input file và password
            const avatarInput = document.getElementById('editProfileAvatar');
            if (avatarInput) avatarInput.value = '';
            document.getElementById('editProfilePreview').src = currentUser.avatarUrl || 'data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHdpZHRoPSIxMDAiIGhlaWdodD0iMTAwIj48cmVjdCB3aWR0aD0iMTAwIiBoZWlnaHQ9IjEwMCIgZmlsbD0iI2VlZSIvPjwvc3ZnPg==';

            // Cập nhật trạng thái liên kết Google
            const googleStatusEl = document.getElementById('googleLinkStatus');
            const googleActionEl = document.getElementById('googleLinkAction');
            if (googleStatusEl && googleActionEl) {
                if (currentUser.googleId) {
                    googleStatusEl.textContent = currentUser.email; // Thường email Google sẽ trùng với email tài khoản
                    googleActionEl.innerHTML = '<span class="badge bg-success px-2 py-1"><i class="fas fa-check-circle"></i> Đã liên kết</span>';
                } else {
                    googleStatusEl.textContent = 'Chưa liên kết';
                    googleActionEl.innerHTML = '<button type="button" id="btnLinkGoogle" class="btn btn-sm btn-outline-danger fw-bold"><i class="fas fa-link"></i> Liên kết ngay</button>';
                    
                    const btnLink = document.getElementById('btnLinkGoogle');
                    if (btnLink) {
                        btnLink.onclick = () => this.handleLinkGoogle();
                    }
                }
            }
        }
    }

    // HÀM MỚI: Xử lý bật Popup Google
    async handleLinkGoogle() {
        const btn = document.getElementById('btnLinkGoogle');
        if (btn) {
            btn.disabled = true;
            btn.innerHTML = '<span class="spinner-border spinner-border-sm"></span> Đang chờ...';
        }

        // Tải thư viện Google nếu chưa có
        if (typeof google === 'undefined' || !google.accounts) {
            await new Promise((resolve) => {
                const script = document.createElement('script');
                script.src = 'https://accounts.google.com/gsi/client';
                script.async = true;
                script.defer = true;
                script.onload = resolve;
                document.head.appendChild(script);
            });
        }

        // Khởi tạo Google Identity Services (Chỉ khởi tạo 1 lần để tránh cảnh báo)
        if (!this.googleInitialized) {
            google.accounts.id.initialize({
                // ĐỔI THÀNH CLIENT ID MỚI NHẤT CỦA BẠN TẠI ĐÂY (Giống hệt trong file application.yml)
                client_id: '722605123120-e90sumbj3uskdbj8llkhs8c8mts8c23u.apps.googleusercontent.com',
                callback: this.processGoogleToken.bind(this),
                auto_select: false,
                cancel_on_tap_outside: false,
                use_fedcm_for_prompt: true // Bật chuẩn FedCM mới của Google
            });
            this.googleInitialized = true;
        }

        // Hiển thị Popup One Tap chọn tài khoản
        google.accounts.id.prompt((notification) => {
            if (notification.isNotDisplayed() || notification.isSkippedMoment()) {
                showNotification('Không thể mở popup. Vui lòng chạy trên localhost/HTTPS và tắt AdBlock!', true);
                if (btn) {
                    btn.disabled = false;
                    btn.innerHTML = '<i class="fas fa-link"></i> Liên kết ngay';
                }
            }
        });
    }

    // HÀM MỚI: Gửi Token của Google lên Backend
    async processGoogleToken(response) {
        const idToken = response.credential;
        if (!idToken) return showNotification('Lỗi lấy dữ liệu từ Google', true);

        try {
            const res = await fetch('/api/users/link-google', {
                method: 'POST',
                headers: { 
                    'Content-Type': 'application/json',
                    'Authorization': `Bearer ${this.token}`
                },
                body: JSON.stringify({ token: idToken })
            });
            const data = await res.json();
            
            if (res.ok) {
                showNotification('Liên kết Google thành công!');
                const updatedUser = data.data || data;
                window.dispatchEvent(new CustomEvent('profileUpdate', { detail: updatedUser }));
                this._populateForm(); // Load lại form hiển thị chữ "Đã liên kết"
            } else {
                showNotification(data.message || 'Liên kết thất bại', true);
            }
        } catch (err) {
            showNotification('Lỗi kết nối máy chủ', true);
        } finally {
            const btn = document.getElementById('btnLinkGoogle');
            if (btn) {
                btn.disabled = false;
                btn.innerHTML = '<i class="fas fa-link"></i> Liên kết ngay';
            }
        }
    }

    _previewAvatar(e) {
        const fileInput = e.target;
        if (fileInput.files && fileInput.files[0]) {
            document.getElementById('editProfilePreview').src = URL.createObjectURL(fileInput.files[0]);
        }
    }

    async _handleSubmit(e) {
        e.preventDefault();
        const btnSubmit = e.target.querySelector('button[type="submit"]');
        const originalBtnText = btnSubmit.innerHTML;
        btnSubmit.innerHTML = '<span class="spinner-border spinner-border-sm"></span> Đang lưu...';
        btnSubmit.disabled = true;
        
        // Chỉ lấy các thông tin không nhạy cảm
        const fullName = document.getElementById('editProfileName').value;
        const address = document.getElementById('editProfileAddress').value;
        const bio = document.getElementById('editProfileBio').value;
        const city = document.getElementById('editProfileCity') ? document.getElementById('editProfileCity').value : null;
        const country = document.getElementById('editProfileCountry') ? document.getElementById('editProfileCountry').value : null;

        const fileInput = document.getElementById('editProfileAvatar');
        const submitUpdate = async (avatarBase64 = null) => {
            try {
                // Payload chỉ chứa các thông tin không cần OTP
                const payload = { fullName, address, bio, city, country };
                if (avatarBase64) payload.avatar = avatarBase64;

                // SỬA LẠI API ENDPOINT CHO ĐÚNG
                const response = await fetch('/api/users/profile', { 
                    method: 'PUT', 
                    headers: { 'Content-Type': 'application/json', 'Authorization': `Bearer ${this.token}` }, 
                    body: JSON.stringify(payload) 
                });

                const data = await response.json();
                if (response.ok) {
                    showNotification('Cập nhật hồ sơ thành công');
                    
                    const updatedUser = data.data || data;
                    window.dispatchEvent(new CustomEvent('profileUpdate', { detail: updatedUser }));
                    this._populateForm(); // Cập nhật lại UI lập tức
                    
                    // Cập nhật lại LocalStorage
                    const currentUserStr = localStorage.getItem('user');
                    if (currentUserStr) {
                        const mergedUser = { ...JSON.parse(currentUserStr), ...updatedUser };
                        localStorage.setItem('user', JSON.stringify(mergedUser));
                    }
                    
                    // Kiểm tra xem đã đủ thông tin chưa
                    if (!updatedUser.phone || !updatedUser.address) {
                        let missing = [];
                        if (!updatedUser.phone) missing.push('Số điện thoại');
                        if (!updatedUser.address) missing.push('Địa chỉ');
                        showNotification('Hồ sơ đã lưu nhưng bạn vẫn cần bổ sung ' + missing.join(' và ') + '!', true);
                    } else {
                        bootstrap.Modal.getOrCreateInstance(this.modalElement).hide();
                    }
                } else { showNotification(data.message || 'Cập nhật thất bại', true); }
            } catch (err) { showNotification('Lỗi cập nhật hồ sơ', true); } 
            finally { btnSubmit.innerHTML = originalBtnText; btnSubmit.disabled = false; }
        };

        if (fileInput.files && fileInput.files[0]) {
            try {
                // Ép kích thước avatar tối đa 400x400, chất lượng 70%
                const compressedBase64 = await compressImage(fileInput.files[0], 400, 400, 0.7);
                submitUpdate(compressedBase64);
            } catch (err) {
                console.error("Lỗi nén ảnh:", err);
                submitUpdate(null);
            }
        } else { submitUpdate(null); }
    }

    async _handleChangePassword(e) {
        e.preventDefault();
        const oldPassword = document.getElementById('oldPassword').value;
        const newPassword = document.getElementById('newPassword').value;
        const confirmNewPassword = document.getElementById('confirmNewPassword').value;
        const otp = document.getElementById('passwordOtp').value;

        if (newPassword !== confirmNewPassword) {
            showNotification('Mật khẩu mới không khớp!', true);
            return;
        }

        const btn = e.target.querySelector('button[type="submit"]');
        btn.disabled = true;
        btn.innerHTML = '<span class="spinner-border spinner-border-sm"></span> Đang đổi...';

        try {
            const res = await fetch('/api/auth/change-password', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json', 'Authorization': `Bearer ${this.token}` },
                body: JSON.stringify({ currentPassword: oldPassword, newPassword: newPassword, otp: otp })
            });
            const data = await res.json();
            showNotification(data.message, !res.ok);
            if (res.ok) {
                e.target.reset();
            }
        } catch (err) {
            showNotification('Lỗi kết nối server!', true);
        } finally {
            btn.disabled = false;
            btn.innerHTML = 'Đổi mật khẩu';
        }
    }

    // Hàm trợ giúp: Gắn vào nút "Lấy mã OTP" trong Form đổi mật khẩu
    async requestPasswordOtp() {
        const btn = document.getElementById('btnGetPasswordOtp');
        if(btn) btn.disabled = true;
        try {
            const res = await fetch('/api/auth/request-password-change', {
                method: 'POST',
                headers: { 'Authorization': `Bearer ${this.token}` }
            });
            const data = await res.json();
            if(res.ok) {
                showNotification('Mã OTP đã được gửi đến email của bạn.');
            } else {
                showNotification(data.message || 'Lỗi gửi mã OTP', true);
            }
        } catch(err) { showNotification('Lỗi kết nối', true); }
        finally { if(btn) btn.disabled = false; }
    }

    // HÀM MỚI: Yêu cầu đổi Email
    async _handleRequestEmailChange(e) {
        e.preventDefault();
        const newEmail = document.getElementById('newEmailAddress').value;
        if (!newEmail) {
            showNotification('Vui lòng nhập email mới', true);
            return;
        }

        const btn = e.target.querySelector('button');
        btn.disabled = true;
        btn.innerHTML = '<span class="spinner-border spinner-border-sm"></span> Đang gửi OTP...';

        try {
            const res = await fetch('/api/users/request-email-change', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json', 'Authorization': `Bearer ${this.token}` },
                body: JSON.stringify({ email: newEmail })
            });
            const data = await res.json();
            if (res.ok) {
                showNotification('Mã OTP đã được gửi đến địa chỉ email MỚI của bạn.');
                // Ẩn modal đổi Email, hiện modal nhập OTP
                bootstrap.Modal.getOrCreateInstance(e.target.closest('.modal')).hide();
                document.getElementById('otpActionType').value = 'EMAIL'; // Đánh dấu hành động
                bootstrap.Modal.getOrCreateInstance(document.getElementById('otpProfileChangeModal')).show();
            } else {
                showNotification(data.message || 'Yêu cầu thất bại', true);
            }
        } catch (err) {
            showNotification('Lỗi kết nối', true);
        } finally {
            btn.disabled = false;
            btn.innerHTML = 'Gửi mã xác thực';
        }
    }

    // HÀM MỚI: Yêu cầu đổi SĐT
    async _handleRequestPhoneChange(e) {
        e.preventDefault();
        const newPhone = document.getElementById('newPhoneNumber').value;
        if (!newPhone) {
            showNotification('Vui lòng nhập số điện thoại mới', true);
            return;
        }

        const btn = e.target.querySelector('button');
        btn.disabled = true;
        btn.innerHTML = '<span class="spinner-border spinner-border-sm"></span> Đang gửi OTP...';

        try {
            const res = await fetch('/api/users/request-phone-change', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json', 'Authorization': `Bearer ${this.token}` },
                body: JSON.stringify({ phone: newPhone })
            });
            const data = await res.json();
            if (res.ok) {
                showNotification('Mã OTP đã được gửi đến email của bạn.');
                // Ẩn modal đổi SĐT, hiện modal nhập OTP
                bootstrap.Modal.getOrCreateInstance(e.target.closest('.modal')).hide();
                document.getElementById('otpActionType').value = 'PHONE'; // Đánh dấu hành động
                bootstrap.Modal.getOrCreateInstance(document.getElementById('otpProfileChangeModal')).show();
            } else {
                showNotification(data.message || 'Yêu cầu thất bại', true);
            }
        } catch (err) {
            showNotification('Lỗi kết nối', true);
        } finally {
            btn.disabled = false;
            btn.innerHTML = 'Gửi mã xác thực';
        }
    }

    // HÀM MỚI: Xác nhận thay đổi bằng OTP
    async _handleConfirmChange(e) {
        e.preventDefault();
        const otp = document.getElementById('otpCode').value;
        const actionType = document.getElementById('otpActionType').value;

        let url = '';
        if (actionType === 'PHONE') {
            url = '/api/users/confirm-phone-change';
        } else if (actionType === 'EMAIL') {
            url = '/api/users/confirm-email-change';
        }

        if (!url) return;

        const btn = e.target.querySelector('button[type="submit"]');
        btn.disabled = true;
        btn.innerHTML = '<span class="spinner-border spinner-border-sm"></span> Đang xác thực...';

        try {
            const res = await fetch(url, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json', 'Authorization': `Bearer ${this.token}` },
                body: JSON.stringify({ otp: otp })
            });
            const data = await res.json();
            
            if (res.ok) {
                showNotification('Cập nhật thông tin thành công!');
                bootstrap.Modal.getOrCreateInstance(document.getElementById('otpProfileChangeModal')).hide();
                // Dọn dẹp form sau khi thành công
                if (actionType === 'PHONE' && document.getElementById('changePhoneForm')) {
                    document.getElementById('changePhoneForm').reset();
                } else if (actionType === 'EMAIL' && document.getElementById('changeEmailForm')) {
                    document.getElementById('changeEmailForm').reset();
                }
                // Cập nhật lại UI thông qua event
                window.dispatchEvent(new CustomEvent('profileUpdate', { detail: data.data || data }));
            } else {
                showNotification(data.message || 'Mã OTP không đúng hoặc đã hết hạn', true);
            }
        } catch (err) { showNotification('Lỗi kết nối', true); }
        finally { btn.disabled = false; btn.innerHTML = 'Xác nhận thay đổi'; }
    }
}

/**
 * Lớp BidModalUI (OOP)
 * Quản lý logic của Modal Đặt giá (hiển thị, format số, gửi API) dùng chung cho nhiều trang.
 */
class BidModalUI {
    constructor(token) {
        this.token = token;
        this.modalElement = document.getElementById('bidModal');
        if (this.modalElement) {
            this.modalInstance = bootstrap.Modal.getOrCreateInstance(this.modalElement);
        }
        this.form = document.getElementById('bidForm');
        this.input = document.getElementById('bidAmountInput');
        this.auctionIdInput = document.getElementById('bidAuctionId');
        this.errorText = document.getElementById('bidErrorText');
    }

    init() {
        if (this.input) {
            this.input.setAttribute('type', 'text');
            this.input.setAttribute('inputmode', 'numeric');

            this.input.addEventListener('input', (e) => {
                if (e.isComposing) return; // Chặn format lúc bàn phím đang ghép chữ
                this._formatInput(this.input);
            });

            this.input.addEventListener('compositionend', () => {
                this._formatInput(this.input); // Áp dụng ngay khi ghép chữ xong
            });
        }

        if (this.form) {
            this.form.addEventListener('submit', this._handleSubmit.bind(this));
        }
    }

    _formatInput(input) {
        let originalValue = input.value;
        let rawValue = originalValue.replace(/[^0-9]/g, ''); 
        
        if (rawValue) {
            let formattedValue = parseInt(rawValue, 10).toLocaleString('vi-VN');
            if (originalValue !== formattedValue) {
                let caretPosFromEnd = originalValue.length - input.selectionEnd;
                input.value = formattedValue;
                let newCursorPos = formattedValue.length - Math.max(0, caretPosFromEnd);
                input.setSelectionRange(newCursorPos, newCursorPos);
            }
        } else {
            input.value = '';
        }
    }

    async open(auctionId) {
        this.token = localStorage.getItem('token'); // Lấy token mới nhất
        if (!this.token) {
            showNotification('Vui lòng đăng nhập để đặt giá', true);
            const loginModal = document.getElementById('loginModal');
            if (loginModal) bootstrap.Modal.getOrCreateInstance(loginModal).show();
            return;
        }
        
        // CHỐT CHẶN: Ép buộc phải có SĐT và Địa chỉ mới được phép đặt giá
        const userStr = localStorage.getItem('user');
        if (userStr) {
            const user = JSON.parse(userStr);
            if (!user.phone || !user.address) {
                let missing = [];
                if (!user.phone) missing.push('Số điện thoại');
                if (!user.address) missing.push('Địa chỉ');
                showNotification('Vui lòng cập nhật ' + missing.join(' và ') + ' trước khi đặt giá!', true);
                
                // BỎ POPUP CHUYỂN TRANG DƯ THỪA - BẬT TRỰC TIẾP FORM HỒ SƠ
                if (this.modalInstance) this.modalInstance.hide();
                if (window.profileUI) {
                    window.profileUI.open();
                } else {
                    setTimeout(() => { window.location.href = '/user.html'; }, 1500);
                }
                return;
            }
        }

        this.auctionIdInput.value = auctionId;
        this.errorText.textContent = ''; 
        this.input.value = ''; 
        this.input.placeholder = '0'; 

        try {
            const response = await fetch(`/api/auctions/${auctionId}`);
            if (!response.ok) throw new Error('Không thể tải thông tin đấu giá');
            const json = await response.json();
            const auction = json.data || json; // Hỗ trợ cả 2 trường hợp có hoặc không có key 'data'

            const currentBid = Number((auction.currentPrice ?? auction.currentBid ?? auction.current_price) || 0);
            const startingPrice = Number((auction.startingPrice ?? auction.starting_price) || 0);
            const minBidIncrement = Number((auction.minBidIncrement ?? auction.min_bid_increment) || 0);
            const highestBidderId = auction.highestBidderId ?? auction.highest_bidder_id;

            let minimumBid = startingPrice;
            if (highestBidderId) minimumBid = currentBid + minBidIncrement;

            document.getElementById('bidModalTitle').textContent = `Đặt giá cho: ${auction.productName}`;
            document.getElementById('bidProductName').textContent = auction.productName;
            document.getElementById('bidCurrentPrice').textContent = formatVND(currentBid);
            document.getElementById('bidMinIncrement').textContent = formatVND(minBidIncrement);
            this.errorText.innerHTML = `<span class="text-muted small"><i class="fas fa-info-circle"></i> Giá đặt tối thiểu: <strong class="text-primary">${formatVND(minimumBid)}</strong></span>`;

            this.modalInstance.show();
        } catch (e) {
            showNotification(e.message || 'Lỗi tải thông tin đấu giá', true);
        }
    }

    async _handleSubmit(e) {
        e.preventDefault();
        const auctionId = this.auctionIdInput.value;
        const bidAmountRaw = this.input.value;
        const bidAmount = parseVND(bidAmountRaw); 

        if (!bidAmount || bidAmount <= 0) {
            showNotification('Vui lòng nhập giá đặt hợp lệ', true);
            return;
        }

        try {
            // Sửa lại endpoint và tham số JSON truyền lên cho khớp với BidRequest DTO trong Backend
            // Ghi chú: Nếu file BiddingController của bạn định nghĩa URL là /api/auctions/{id}/bids, hãy đổi URL fetch thành `/api/auctions/${auctionId}/bids`
            const response = await fetch(`/api/bids`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json', 'Authorization': `Bearer ${this.token}` },
                body: JSON.stringify({ 
                    auctionId: Number(auctionId),
                    amount: Number(bidAmount) 
                })
            });
            const data = await response.json();
            if (response.ok) {
                showNotification(data.message);
                this.modalInstance.hide();
                // Phóng sự kiện để các trang tự động update data của nó
                window.dispatchEvent(new CustomEvent('bidUpdateSuccess'));
            } else {
                showNotification(data.message || 'Đặt giá thất bại', true);
            }
        } catch (e) {
            showNotification('Lỗi khi đặt giá', true);
        }
    }
}

/**
 * Lớp PromoUI (OOP)
 * Quản lý giao diện, logic nhập mã khuyến mãi và hiệu ứng UI/UX.
 */
class PromoUI {
    constructor(token) {
        this.token = token;
        this.modalElement = document.getElementById('promoCodeModal');
        this.form = document.getElementById('promoCodeForm');
        this.input = document.getElementById('promoCodeInput');
    }

    init() {
        if (this.form) {
            this.form.addEventListener('submit', this._handleSubmit.bind(this));
        }
    }

    async _handleSubmit(e) {
        e.preventDefault();
        const code = this.input ? this.input.value.trim().toUpperCase() : '';
        const btn = e.target.querySelector('button[type="submit"]');
        this.token = localStorage.getItem('token');
        
        if (!code) return;
        
        btn.disabled = true;
        btn.innerHTML = '<span class="spinner-border spinner-border-sm"></span> Đang xử lý...';

        try {
            const response = await fetch('/api/promotions/apply', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json', 'Authorization': `Bearer ${this.token}` },
                body: JSON.stringify({ code: code })
            });
            const data = await response.json();
            
            if (response.ok) {
                bootstrap.Modal.getOrCreateInstance(this.modalElement).hide();
                if (this.input) this.input.value = '';
                
                // UI/UX: Hiệu ứng pháo hoa chúc mừng (Confetti)
                if (typeof confetti === 'undefined') {
                    await new Promise(resolve => { const s = document.createElement('script'); s.src = 'https://cdn.jsdelivr.net/npm/canvas-confetti@1.6.0/dist/confetti.browser.min.js'; s.onload = resolve; document.head.appendChild(s); });
                }
                confetti({ particleCount: 150, spread: 70, origin: { y: 0.6 }, zIndex: 9999, colors: ['#ffc107', '#28a745', '#17a2b8'] });
                
                showNotification(data.message || 'Áp dụng mã khuyến mãi thành công! Tiền đã được cộng vào ví.');
                window.dispatchEvent(new CustomEvent('walletUpdate')); // Cập nhật lại UI ví
            } else {
                showNotification(data.message || 'Mã khuyến mãi không hợp lệ, đã hết hạn hoặc bạn đã sử dụng rồi!', true);
            }
        } catch (err) { showNotification('Lỗi kết nối máy chủ', true); } 
        finally { btn.disabled = false; btn.innerHTML = 'Áp dụng mã'; }
    }
}

// ============================================================================
// XỬ LÝ LỖI GLOBAL
// ============================================================================
window.handleApiError = function(error, context = 'API') {
    console.group(`❌ API Error in ${context}`);
    if (error.status) {
        console.error(`[${error.status}] ${error.error || 'Lỗi không xác định'}`);
    }
    console.groupEnd();
    showNotification(error.message || 'Có lỗi xảy ra. Vui lòng thử lại.', true);
};

// ============================================================================
// WEBSOCKET GLOBAL (HOẠT ĐỘNG TRÊN MỌI TRANG)
// ============================================================================
window.connectGlobalWebSocket = function() {
    const token = localStorage.getItem('token');
    if (typeof window.StompJs === 'undefined' || typeof window.SockJS === 'undefined') return;
    if (window.stompClient) window.stompClient.deactivate();

    window.stompClient = new window.StompJs.Client({
        webSocketFactory: () => new window.SockJS('/ws/auction'),
        connectHeaders: { Authorization: token ? `Bearer ${token}` : '' },
        onConnect: (frame) => {
            window.stompClient.subscribe('/topic/bids', (msg) => window.dispatchEvent(new CustomEvent('ws-bid-update', { detail: JSON.parse(msg.body) })));
            window.stompClient.subscribe('/topic/auctions', (msg) => window.dispatchEvent(new CustomEvent('ws-auction-update', { detail: JSON.parse(msg.body) })));
        }
    });
    window.stompClient.activate();
};

// ĐỔI THÀNH HÀM GLOBAL ĐỂ CÁC TRANG CÓ THỂ AWAIT ĐỢI TẢI XONG DOM
window.loadSharedModals = async function() {
    return new Promise(async (resolve) => {
        const container = document.getElementById('sharedModalContainer');
        if (container && container.innerHTML.trim() === '') {
            try {
                const response = await fetch('/shared-profile-modal.html');
                if (response.ok) {
                    container.innerHTML = await response.text();
                    // Khởi tạo OOP cho Promo sau khi load HTML
                    window.promoUI = new PromoUI(localStorage.getItem('token'));
                    window.promoUI.init();
                }
            } catch (err) { console.error('Lỗi tải shared-profile-modal.html:', err); }
        } else if (!window.promoUI) {
            window.promoUI = new PromoUI(localStorage.getItem('token'));
            window.promoUI.init();
        }
        resolve();
    });
};