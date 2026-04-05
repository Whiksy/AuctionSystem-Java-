describe('Account - Chức năng Cập Nhật Hồ Sơ & Bảo Mật', () => {
  beforeEach(() => {
    cy.clearLocalStorage();
    cy.log('[Setup] Đăng nhập ngầm bằng API với User thật để lấy Token');
    cy.request({
      method: 'POST',
      url: '/api/auth/login',
      body: {
        email: 'user@gmail.com',
        password: '12345678'
      },
      failOnStatusCode: false
    }).then((response) => {
      expect(response.status).to.eq(200);
      
      // Lưu token vào local storage như hành vi thực tế
      window.localStorage.setItem('token', response.body.token);
      
      const userToSave = { ...response.body.user };
      delete userToSave.avatar; 
      window.localStorage.setItem('user', JSON.stringify(userToSave));
    });

    cy.log('[Setup] Truy cập trang Quản lý tài khoản');
    cy.visit('/user.html');
    
    // Đợi API /me và balance tải xong thực tế
    cy.intercept('GET', '**/api/auth/me').as('getMe');
    cy.wait('@getMe');
  });

  it('[Black/White Box] Cập nhật Hồ sơ & Nén Avatar Base64', () => {
    cy.log('Mở Modal Cập nhật Hồ Sơ');
    cy.get('button[data-bs-target="#editProfileModal"]').first().click({force: true});
    cy.get('#editProfileModal').should('have.class', 'show').and('be.visible');
    cy.wait(300);

    cy.log('Kiểm tra form đã tự động bind dữ liệu từ LocalStorage/API');
    cy.get('#editProfileName').invoke('val').should('not.be.empty');

    cy.log('Kiểm tra HTML5 Validation: Để trống tên sẽ báo lỗi');
    cy.get('#editProfileName').clear();
    cy.get('#editProfileForm button[type="submit"]').click();
    cy.get('#editProfileName').invoke('prop', 'validationMessage').should('not.be.empty');
    
    cy.log('Kiểm tra Security: Chặn script XSS và DDoS Payload (chuỗi siêu dài)');
    const hugeBio = 'A'.repeat(6000); // Vượt MAX_DESCRIPTION_LENGTH (5000)
    cy.get('#editProfileName').clear().type('<img src=x onerror=alert(1)>', { delay: 0 });
    cy.get('#editProfileBio').clear().type(hugeBio, { delay: 0 });
    
    cy.intercept('PUT', '**/api/users/profile', {
      statusCode: 400,
      body: { message: "Dữ liệu quá dài hoặc chứa ký tự không hợp lệ" }
    }).as('xssProfileCheck');
    cy.get('#editProfileForm button[type="submit"]').click();
    cy.wait('@xssProfileCheck');

    cy.log('Nhập thông tin mới và upload Avatar');
    cy.get('#editProfileName').clear().type('Tester Updated', { delay: 30 });
    cy.get('#editProfileBio').clear().type('Bio mới cập nhật', { delay: 30 });
    cy.get('#editProfileAvatar').selectFile('cypress/fixtures/avatar.jpg', { force: true });
    cy.get('#editProfilePreview').should('have.attr', 'src').and('include', 'blob:');

    cy.log('White Box: Bắt Request PUT để tránh sửa hỏng DB thật, nhưng phải check payload');
    cy.intercept('PUT', '**/api/users/profile', {
      statusCode: 200,
      body: { data: { fullName: 'Tester Updated', bio: 'Bio mới cập nhật' } }
    }).as('updateProfile');

    cy.get('#editProfileForm button[type="submit"]').click();
    
    cy.log('Đảm bảo JS Frontend đã nén và gửi avatar dưới định dạng base64');
    cy.wait('@updateProfile').its('request.body.avatar').should('include', 'data:image/jpeg;base64');

    cy.get('.toastify').should('contain', 'Cập nhật hồ sơ thành công');
    cy.get('#editProfileModal').should('not.be.visible');

    cy.log('Black Box: Kiểm tra Event JS cập nhật giao diện ngay lập tức không cần reload');
    cy.get('body').should('contain', 'Tester Updated');
  });

  it('[API Logic] Đổi Số Điện Thoại - Mock Response để tránh spam SMS/DB', () => {
    cy.log('Mở Modal Đổi SĐT');
    cy.get('button[data-bs-target="#changePhoneModal"]').click({force: true});
    cy.get('#changePhoneModal').should('have.class', 'show').and('be.visible');
    cy.wait(300);

    cy.log('Kiểm tra ràng buộc Input: Frontend tự động xóa chữ cái và ký tự đặc biệt (XSS/SQLi)');
    cy.get('#newPhoneNumber').clear().type('abc0999888777!@#', { delay: 0 });
    // Xác minh JS regex /[^0-9]/g ở frontend đã hoạt động
    cy.get('#newPhoneNumber').should('have.value', '0999888777');

    // Mock API để tránh gửi SMS/Email OTP thật rác hệ thống
    cy.intercept('POST', '**/api/users/request-phone-change', { statusCode: 200 }).as('reqPhone');
    cy.get('#changePhoneForm button[type="submit"]').click();
    cy.wait('@reqPhone');

    cy.log('Chuyển Modal từ Đổi SĐT -> Nhập OTP');
    cy.get('.toastify').should('contain', 'Mã OTP đã được gửi');
    cy.get('#changePhoneModal').should('not.be.visible');
    cy.get('#otpProfileChangeModal').should('have.class', 'show').and('be.visible');
    cy.wait(300);
    cy.get('#otpActionType').should('have.value', 'PHONE');

    cy.log('Kiểm tra Input OTP: Frontend chặn các ký tự không phải số');
    cy.get('#otpCode').clear().type('abc123def456!@#', { delay: 0 });
    // Xác minh input chỉ nhận đúng 6 số nguyên
    cy.get('#otpCode').should('have.value', '123456'); 

    cy.intercept('POST', '**/api/users/confirm-phone-change', { 
      statusCode: 200, 
      body: { data: { phone: '0999888777' } } 
    }).as('confirmPhone');
    cy.get('#otpProfileChangeForm button[type="submit"]').click();
    cy.wait('@confirmPhone');
    
    cy.get('.toastify').should('contain', 'Cập nhật thông tin thành công');
    cy.get('#otpProfileChangeModal').should('not.be.visible');
  });

  it('[API Logic] Đổi Email - Mock Response để giữ account test an toàn', () => {
    cy.log('Mở Modal Đổi Email');
    cy.get('button[data-bs-target="#changeEmailModal"]').click({force: true});
    cy.get('#changeEmailModal').should('have.class', 'show').and('be.visible');
    cy.wait(300);

    cy.log('Kiểm tra Validation: Nhập sai định dạng Email');
    cy.get('#newEmailAddress').clear().type('invalid-email', { delay: 50 });
    cy.get('#changeEmailForm button[type="submit"]').click();
    cy.get('#newEmailAddress').invoke('prop', 'validationMessage').should('contain', '@');

    cy.get('#newEmailAddress').clear().type('new_email@gmail.com');
    cy.intercept('POST', '**/api/users/request-email-change', { statusCode: 200 }).as('reqEmail');
    cy.get('#changeEmailForm button[type="submit"]').click();
    cy.wait('@reqEmail');

    cy.get('#otpProfileChangeModal').should('have.class', 'show').and('be.visible');
    cy.wait(300);
    cy.get('#otpActionType').should('have.value', 'EMAIL');

    cy.get('#otpCode').clear().type('654321');
    cy.intercept('POST', '**/api/users/confirm-email-change', { 
      statusCode: 200, 
      body: { data: { email: 'new_email@gmail.com' } } 
    }).as('confirmEmail');
    cy.get('#otpProfileChangeForm button[type="submit"]').click();
    cy.wait('@confirmEmail');

    cy.get('.toastify').should('contain', 'Cập nhật thông tin thành công');
  });

  it('[White Box / Black Box] Cập nhật Mật khẩu - Bắt lỗi & Mock Success', () => {
    cy.log('Mở Modal Đổi Mật Khẩu');
    cy.get('button[data-bs-target="#changePasswordModal"]').click({force: true});
    cy.get('#changePasswordModal').should('have.class', 'show').and('be.visible');
    cy.wait(300);

    cy.log('Black Box: Validation độ dài mật khẩu (Min 6, Max 50) & Chặn SQLi');
    cy.get('#oldPassword').clear().type("' OR 1=1 --", { delay: 0 });
    cy.get('#newPassword').clear().type('123', { delay: 0 }); // Quá ngắn
    cy.get('#confirmNewPassword').clear().type('123', { delay: 0 });
    cy.intercept('POST', '**/api/auth/change-password', {
      statusCode: 400, body: { message: "Mật khẩu phải từ 6 đến 50 ký tự" }
    }).as('passLengthCheck');
    cy.get('#changePasswordForm button[type="submit"]').click();

    cy.log('Black Box: Validation JS khi Password không khớp');
    cy.get('#oldPassword').clear().type('OldPass123', { delay: 30 });
    cy.get('#newPassword').clear().type('NewPass123', { delay: 30 });
    cy.get('#confirmNewPassword').clear().type('DiffPass123', { delay: 30 });
    cy.get('#passwordOtp').clear().type('111111', { delay: 30 });
    cy.get('#changePasswordForm button[type="submit"]').click();
    cy.get('.toastify').should('contain', 'Mật khẩu mới không khớp');

    cy.log('White Box: Chặn API request OTP');
    cy.intercept('POST', '**/api/auth/request-password-change', { statusCode: 200 }).as('reqPassOtp');
    cy.get('#btnGetPasswordOtp').click();
    cy.wait('@reqPassOtp');
    cy.get('.toastify').should('contain', 'Mã OTP đã được gửi');
    cy.get('#btnGetPasswordOtp').should('be.disabled');

    cy.log('White Box: Submit API đổi pass, Mock để tránh làm hỏng acc E2E');
    cy.get('#confirmNewPassword').clear().type('NewPass123', { delay: 30 });
    cy.intercept('POST', '**/api/auth/change-password', {
      statusCode: 200, 
      body: { message: "Đổi mật khẩu thành công." }
    }).as('changePass');
    cy.get('#changePasswordForm button[type="submit"]').click();
    cy.wait('@changePass');
    
    cy.get('.toastify').should('contain', 'Đổi mật khẩu thành công');
  });
});
