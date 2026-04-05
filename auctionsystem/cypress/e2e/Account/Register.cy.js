describe('Account - Chức năng Đăng Ký', () => {
  beforeEach(() => {
    cy.clearLocalStorage();
    cy.visit('/');
    cy.get('a[data-bs-target="#registerModal"]').click({ force: true });
    cy.get('#registerModal').should('have.class', 'show').and('be.visible');
    cy.wait(300);
  });

  it('[Validation] Bắt lỗi HTML5 khi bỏ trống các trường bắt buộc', () => {
    cy.log('BƯỚC 1: Bỏ trống form, bấm Đăng ký');
    cy.get('#registerForm button[type="submit"]').click();
    cy.log('Kiểm tra cảnh báo trên trường Tên');
    cy.get('#regName').invoke('prop', 'validationMessage').should('not.be.empty');
    
    cy.log('BƯỚC 2: Nhập Tên, bỏ trống Email');
    cy.get('#regName').clear().type('Tester', { delay: 30 });
    cy.get('#registerForm button[type="submit"]').click();
    cy.log('Kiểm tra cảnh báo trên trường Email');
    cy.get('#regEmail').invoke('prop', 'validationMessage').should('not.be.empty');
  });

  it('[Logic API] Báo lỗi khi nhập số điện thoại sai định dạng', () => {
    cy.get('#regName').clear().type('Nguyễn Văn Test', { delay: 30 });
    cy.get('#regEmail').clear().type('test.phone@thaidev.net', { delay: 30 });
    cy.get('#regPassword').clear().type('Password123', { delay: 30 });
    cy.get('#regAddress').clear().type('Hà Nội', { delay: 30 });
    cy.get('#regPhone').clear().type('12345', { delay: 30 });

    cy.intercept('POST', '**/api/auth/register', {
      statusCode: 400,
      body: { message: "Số điện thoại không hợp lệ." }
    }).as('regInvalidPhone');

    cy.get('#registerForm button[type="submit"]').click();
    cy.wait('@regInvalidPhone');
    cy.get('.toastify').should('contain', 'Số điện thoại không hợp lệ').and('be.visible');
  });

  it('[Logic API] Xử lý lỗi khi Email đã tồn tại (HTTP 409)', () => {
    cy.get('#regName').clear().type('User Trùng Lặp', { delay: 30 });
    cy.get('#regEmail').clear().type('exist@thaidev.net', { delay: 30 });
    cy.get('#regPassword').clear().type('Password123', { delay: 30 });
    cy.get('#regAddress').clear().type('Hồ Chí Minh', { delay: 30 });

    cy.intercept('POST', '**/api/auth/register', {
      statusCode: 409,
      body: { message: "Email đã được đăng ký" }
    }).as('regExistEmail');

    cy.get('#registerForm button[type="submit"]').click();
    cy.wait('@regExistEmail');
    cy.get('.toastify').should('contain', 'Email đã được đăng ký').and('have.css', 'background-color', 'rgb(220, 53, 69)'); // Màu đỏ báo lỗi
  });

  it('[Luồng Chuẩn] Đăng ký thành công (Nén Avatar Base64) -> Chuyển sang OTP', () => {
    cy.get('#regName').clear().type('Thành Công User', { delay: 30 });
    cy.get('#regEmail').clear().type('success@thaidev.net', { delay: 30 });
    cy.get('#regPassword').clear().type('StrongPass123!', { delay: 30 });
    cy.get('#regAddress').clear().type('Đà Nẵng', { delay: 30 });
    cy.get('#regPhone').clear().type('0912345678', { delay: 30 });
    
    cy.log('BƯỚC 1: Chọn file ảnh (Yêu cầu có file cypress/fixtures/avatar.jpg)');
    cy.get('#regAvatar').selectFile('cypress/fixtures/avatar.jpg', { force: true });

    cy.intercept('POST', '**/api/auth/register', {
      statusCode: 201,
      body: { message: "Đăng ký thành công. Vui lòng kiểm tra email để lấy mã OTP." }
    }).as('regSuccess');

    cy.get('#registerForm button[type="submit"]').click();
    
    cy.log('BƯỚC 2: Kiểm tra Frontend có nén ảnh sang chuẩn base64 gửi lên Server không');
    cy.wait('@regSuccess').its('request.body.avatar').should('include', 'data:image/jpeg;base64'); 

    cy.log('BƯỚC 3: Kiểm tra hành vi Modal');
    cy.get('.toastify').should('contain', 'Đăng ký thành công');
    cy.get('#registerModal').should('not.be.visible'); // Đóng form đăng ký
    cy.get('#otpVerificationModal').should('have.class', 'show').and('be.visible'); // Mở form OTP
    cy.get('#otpEmail').should('have.value', 'success@thaidev.net'); // Tự điền email
  });

  it('[OTP Logic] Luồng xử lý OTP: Sai, Gửi lại, Thành công', () => {
    cy.log('BƯỚC 1: Đóng Modal Đăng ký đang mở mặc định ở beforeEach');
    cy.get('#registerModal .btn-close').click();
    cy.get('#registerModal').should('not.be.visible');

    cy.log('BƯỚC 2: Kích hoạt Modal OTP bằng JS chuẩn của Bootstrap 5');
    cy.window().then((win) => {
      const otpModal = win.bootstrap.Modal.getOrCreateInstance(win.document.getElementById('otpVerificationModal'));
      otpModal.show();
    });
    cy.get('#otpVerificationModal').should('have.class', 'show').and('be.visible');
    cy.wait(300);
    cy.get('#otpEmail').invoke('val', 'otp.test@thaidev.net');

    cy.log('--- TEST CASE: Bắt lỗi Validation HTML5 Form OTP (Thiếu ký tự) ---');
    cy.get('#otpRegCode').clear().type('123', { delay: 50 }); // Chỉ nhập 3 số thay vì 6
    cy.get('#otpVerificationForm button[type="submit"]').click();
    cy.get('#otpRegCode').invoke('prop', 'validationMessage').should('not.be.empty'); // Trình duyệt phải báo lỗi

    cy.log('--- TEST CASE A: Nhập sai OTP ---');
    cy.get('#otpRegCode').clear().type('000000', { delay: 50 });
    cy.intercept('POST', '**/api/auth/verify-registration', { statusCode: 400, body: { message: "Mã OTP không chính xác." } }).as('verifyFail');
    cy.get('#otpVerificationForm button[type="submit"]').click();
    cy.wait('@verifyFail');
    cy.get('.toastify').should('contain', 'Mã OTP không chính xác');

    cy.log('--- TEST CASE B: Bấm nút Gửi lại OTP ---');
    cy.intercept('POST', '**/api/auth/resend-otp', { statusCode: 200, body: { message: "Đã gửi lại mã OTP!" } }).as('resendOtp');
    cy.get('#btnResendRegOtp').click();
    cy.wait('@resendOtp');
    cy.get('.toastify').should('contain', 'Đã gửi lại mã OTP!');
    cy.get('#btnResendRegOtp').should('be.disabled').and('contain', 'Gửi lại sau');

    cy.log('--- TEST CASE C: Xác nhận OTP hợp lệ -> Mở Login ---');
    cy.get('#otpRegCode').clear().type('123456', { delay: 50 });
    cy.intercept('POST', '**/api/auth/verify-registration', { statusCode: 200, body: { message: "Xác thực tài khoản thành công" } }).as('verifySuccess');
    cy.get('#otpVerificationForm button[type="submit"]').click();
    cy.wait('@verifySuccess');
    cy.get('.toastify').should('contain', 'Xác thực tài khoản thành công');
    cy.get('#otpVerificationModal').should('not.be.visible');
    cy.get('#loginModal').should('have.class', 'show').and('be.visible');
  });
});