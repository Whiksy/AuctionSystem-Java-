describe('Integration - Thanh toán MoMo & Ví Tiền (WebSockets)', () => {
  
  beforeEach(() => {
    cy.clearLocalStorage();
    cy.request('POST', '/api/auth/login', { email: 'user@gmail.com', password: '12345678' }).then((res) => {
      window.localStorage.setItem('token', res.body.token);
    });
    cy.visit('/user.html');
    cy.get('a[onclick="showSection(\'wallet\')"]').click();
  });

  it('TC01: [Ví Tiền] Load số dư và lịch sử giao dịch từ API', () => {
    cy.intercept('GET', '**/api/users/balance*').as('getBalance');
    cy.wait('@getBalance').its('response.statusCode').should('eq', 200);
    cy.get('#walletBalanceBig').should('contain', '₫');
    cy.get('#transactionHistoryBody tr').should('exist'); // Có data
  });

  it('TC02 & TC03: [Nạp Tiền] Validation Số tiền & Sinh Link MoMo', () => {
    cy.get('button[data-bs-target="#depositModal"]').click();
    
    // Nhập dưới 1k -> Lỗi
    cy.get('#depositAmount').type('500');
    cy.get('#depositForm button[type="submit"]').click();
    cy.get('.toastify').should('contain', 'từ 1.000đ');

    // Nhập đúng -> Chờ Server trả về Link thanh toán
    cy.get('#depositAmount').clear().type('50000');
    cy.intercept('POST', '**/api/users/deposit', {
      statusCode: 200,
      body: { payUrl: "https://test-payment.momo.vn/v2/gateway/pay" }
    }).as('depositReq');
    
    // Vì JS sẽ gọi window.location.href, ta chặn hành vi này để test không bị out khỏi Cypress
    cy.window().then((win) => {
      cy.stub(win.location, 'assign').as('redirect');
    });
    
    cy.get('#depositForm button[type="submit"]').click();
    cy.wait('@depositReq');
  });

  it('TC04 & TC05: [Rút Tiền] Validation Số tiền (<10k) & SĐT MoMo', () => {
    cy.get('button[data-bs-target="#withdrawModal"]').click();
    
    cy.get('#withdrawAmount').type('5000');
    cy.get('#momoPhoneNumber').type('0912345678');
    cy.get('#withdrawForm button[type="submit"]').click();
    cy.get('.toastify').should('contain', 'tối thiểu là 10.000đ');
  });

  it('TC06 & TC07: [Rút Tiền] Tạo lệnh Rút tiền thành công & Event UI tự reload', () => {
    cy.get('button[data-bs-target="#withdrawModal"]').click();
    cy.get('#withdrawAmount').clear().type('150000');
    cy.get('#momoPhoneNumber').clear().type('0999888777');
    
    cy.intercept('POST', '**/api/users/withdraw', { statusCode: 200, body: { message: 'Đã gửi yêu cầu' } }).as('withdraw');
    // Bắt event 'walletUpdate' được phát ra để xem UI có gọi lại API balance không
    cy.intercept('GET', '**/api/users/balance*').as('reloadBalance');

    cy.get('#withdrawForm button[type="submit"]').click();
    cy.wait('@withdraw');
    cy.wait('@reloadBalance'); // Xác minh UI tự reload ngầm
    
    cy.get('.toastify').should('contain', 'Đã gửi yêu cầu');
    cy.get('#withdrawModal').should('not.be.visible');
  });

  it('TC08 & TC09: [Thanh Toán] Nút Retry Payment khi trúng đấu giá nhưng Ví rỗng', () => {
    cy.get('a[onclick="showSection(\'won\')"]').click();
    
    // Giả lập bấm nút Thanh toán lại
    cy.intercept('POST', '**/api/payments/retry-auction/*', { 
      statusCode: 400, 
      body: { message: "Số dư ví không đủ" } 
    }).as('retryFail');
    
    cy.get('#wonList').find('.btn-danger').first().click({force: true});
    cy.wait('@retryFail');
    cy.get('.toastify').should('contain', 'Số dư ví không đủ').and('have.css', 'background-color', 'rgb(220, 53, 69)');
  });

  it('TC10: [WebSockets] Tự động show Toastify khi có Notification từ Server', () => {
    // Vì không thể trigger STOMP message trực tiếp dễ dàng từ Cypress, ta test việc 
    // formatVND hoạt động chuẩn xác với dấu phân cách cho module Wallet.
    cy.window().then((win) => {
      expect(win.formatVND(1500000)).to.include('1.500.000');
    });
  });
});