describe('Account - Chức năng Đăng Nhập', () => {
  beforeEach(() => {
    cy.clearLocalStorage();
    cy.visit('/');
    
    cy.log('[Setup] Mở Modal Đăng nhập');
    cy.get('button[data-bs-target="#loginModal"]').click();
    cy.get('#loginModal').should('have.class', 'show').and('be.visible');
    cy.wait(300); 
  });

  it('[Black Box - UI] Bắt lỗi HTML5 Form Validation', () => {
    cy.log('BƯỚC 1: Bỏ trống form, kiểm tra trình duyệt chặn submit');
    cy.get('#loginForm button[type="submit"]').click();
    cy.get('#email').invoke('prop', 'validationMessage').should('not.be.empty');

    cy.log('BƯỚC 2: Nhập sai định dạng Email');
    cy.get('#email').clear().type('not-an-email', { delay: 50 });
    cy.get('#loginForm button[type="submit"]').click();
    cy.get('#email').invoke('prop', 'validationMessage').should('contain', '@');
  });

  it('[Security - UI/API] Chống DDoS, SQLi và XSS ở form Đăng nhập', () => {
    cy.log('BƯỚC 1: Nhập email cực dài để test tràn bộ nhớ (DDoS/Buffer Overflow)');
    const hugeEmail = 'a'.repeat(300) + '@gmail.com';
    cy.get('#email').clear().type(hugeEmail, { delay: 0 });
    cy.get('#password').clear().type('password123');
    
    cy.intercept('POST', '**/api/auth/login').as('loginReqDdos');
    cy.get('#loginForm button[type="submit"]').click();
    cy.wait('@loginReqDdos').its('response.statusCode').should('be.oneOf', [400, 401, 413, 500]);

    cy.log('BƯỚC 2: Nhập chuỗi XSS / SQL Injection để kiểm tra backend có chặn an toàn không');
    cy.get('#email').clear().type("' OR '1'='1' --", { delay: 0 });
    cy.get('#password').clear().type("<script>alert(1)</script>", { delay: 0 });
    cy.intercept('POST', '**/api/auth/login').as('loginReqSqli');
    cy.get('#loginForm button[type="submit"]').click();
    cy.wait('@loginReqSqli').its('response.statusCode').should('be.oneOf', [401, 400]);
  });

  it('[White Box - API] Xử lý lỗi HTTP 401 khi sai tài khoản/mật khẩu', () => {
    cy.get('#email').clear().type('user@gmail.com', { delay: 50 });
    cy.get('#password').clear().type('mat-khau-sai', { delay: 50 });

    cy.intercept('POST', '**/api/auth/login').as('loginRequest');
    cy.get('#loginForm button[type="submit"]').click();
    
    cy.log('Kiểm tra Backend phải trả về status 401 Unauthorized');
    cy.wait('@loginRequest').its('response.statusCode').should('eq', 401);
    
    cy.log('Kiểm tra Frontend hiển thị Toast lỗi');
    cy.get('.toastify').should('be.visible').and('have.css', 'background-color', 'rgb(220, 53, 69)');
  });

  it('[Black Box - Luồng Phụ] Hiển thị form OTP khi tài khoản chưa xác thực', () => {
    cy.log('Giả lập API trả về lỗi chưa xác thực để test logic chuyển form');
    cy.intercept('POST', '**/api/auth/login', {
      statusCode: 403,
      body: { message: "Tài khoản chưa được xác thực" }
    }).as('unverifiedLogin');

    cy.get('#email').clear().type('user@gmail.com', { delay: 50 });
    cy.get('#password').clear().type('12345678', { delay: 50 });
    cy.get('#loginForm button[type="submit"]').click();
    cy.wait('@unverifiedLogin');

    cy.log('Kiểm tra Modal Login đóng và Modal OTP mở ra tự động điền email');
    cy.get('#loginModal').should('not.be.visible');
    cy.get('#otpVerificationModal').should('have.class', 'show').and('be.visible');
    cy.get('#otpEmail').should('have.value', 'user@gmail.com');
  });

  it('[E2E] Đăng nhập thành công - Tài khoản USER thực tế', () => {
    cy.get('#email').clear().type('user@gmail.com');
    cy.get('#password').clear().type('12345678');
    
    cy.intercept('POST', '**/api/auth/login').as('loginReq');
    cy.get('#loginForm button[type="submit"]').click();

    cy.wait('@loginReq').then((interception) => {
      expect(interception.response.statusCode).to.eq(200);
      cy.log('White Box: Kiểm tra Token đã được lưu vào LocalStorage');
      expect(localStorage.getItem('token')).to.be.a('string').and.not.empty;
      expect(localStorage.getItem('user')).to.include('user@gmail.com');
    });

    cy.log('Black Box: Kiểm tra giao diện Navbar thay đổi');
    cy.get('.toastify').should('contain', 'Đăng nhập thành công').and('have.css', 'background-color', 'rgb(40, 167, 69)');
    cy.get('#loginModal').should('not.be.visible');
    cy.get('#authButtonArea button.dropdown-toggle').should('be.visible').click();
    cy.get('.dropdown-menu').should('contain', 'Hồ sơ & Đấu giá');
  });

  it('[E2E] Đăng nhập thành công - Tài khoản SELLER thực tế', () => {
    cy.get('#email').clear().type('phobo0hanh@gmail.com');
    cy.get('#password').clear().type('Whisky2004');
    cy.get('#loginForm button[type="submit"]').click();

    cy.get('.toastify').should('contain', 'Đăng nhập thành công');
    cy.get('#authButtonArea button.dropdown-toggle').should('be.visible').click();
    cy.get('.dropdown-menu').should('contain', 'Kênh người bán');
  });

  it('[E2E] Đăng nhập thành công - Tài khoản ADMIN và tự động chuyển hướng', () => {
    cy.get('#email').clear().type('xiaogin2004@gmail.com');
    cy.get('#password').clear().type('Whisky2004');
    cy.get('#loginForm button[type="submit"]').click();

    cy.get('.toastify').should('contain', 'Đăng nhập thành công');
    cy.log('Kiểm tra quyền Admin tự động đẩy sang /admin.html');
    cy.url().should('include', '/admin.html');
  });

  it('[Integration] Xử lý Callback từ Google OAuth2 (Token trên URL)', () => {
    cy.log('Giả lập người dùng vừa được Google Redirect về kèm Token');
    const fakeToken = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.fake_google_token";
    
    // Đón lõng API /me do JS gọi sau khi nhận token
    cy.intercept('GET', '**/api/auth/me', {
      statusCode: 200,
      body: { id: 1, email: 'google_user@gmail.com', fullName: 'Google User', roles: ['USER'] }
    }).as('googleMe');

    cy.visit(`/?token=${fakeToken}`);
    cy.wait('@googleMe');
    
    cy.log('Kiểm tra JS tự động xóa token khỏi thanh địa chỉ (History API)');
    cy.url().should('not.include', 'token=');
    
    cy.get('.toastify').should('contain', 'Đăng nhập thành công');
    cy.get('#authButtonArea button.dropdown-toggle').should('contain', 'Google User');
  });
});
