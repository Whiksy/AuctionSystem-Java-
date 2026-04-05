describe('Role - Chức năng Quản Trị Viên (Admin)', () => {
  
  it('TC01: [Bảo mật] Chặn truy cập trực tiếp /admin.html khi chưa đăng nhập', () => {
    cy.visit('/admin.html');
    // JS sẽ phát hiện không có token và đá văng về trang chủ
    cy.url().should('eq', Cypress.config().baseUrl + '/');
  });

  it('TC02: [Bảo mật] Chặn User thường truy cập /admin.html', () => {
    cy.request('POST', '/api/auth/login', { email: 'user@gmail.com', password: '12345678' }).then((res) => {
      window.localStorage.setItem('token', res.body.token);
    });
    cy.visit('/admin.html');
    cy.get('.toastify').should('contain', 'Bạn không có quyền truy cập');
    cy.url().should('eq', Cypress.config().baseUrl + '/');
  });

  describe('Các tính năng bên trong Admin Panel', () => {
    beforeEach(() => {
      cy.clearLocalStorage();
      cy.visit('/');
      cy.get('button[data-bs-target="#loginModal"]').click();
      cy.get('#email').clear().type('xiaogin2004@gmail.com');
      cy.get('#password').clear().type('Whisky2004');
      cy.get('#loginForm button[type="submit"]').click();
      cy.url().should('include', '/admin.html');
      cy.wait(500); // Chờ JS khởi tạo AdminApp
    });

    it('TC03: [Dashboard] Load thống kê tổng quan (Whitebox Check)', () => {
      cy.intercept('GET', '**/api/admin/stats').as('getStats');
      cy.visit('/admin.html'); // Reload để bắt API
      cy.wait('@getStats').its('response.statusCode').should('eq', 200);
      cy.get('#totalUsers').should('not.have.text', '0');
    });

    it('TC04: [Dashboard] Render Canvas Biểu đồ bằng Chart.js', () => {
      cy.get('#revenueChart').should('be.visible');
      cy.get('#auctionStatusChart').should('be.visible');
    });

    it('TC05: [Users] Tải danh sách và tìm kiếm người dùng', () => {
      cy.get('a[onclick="showSection(\'users\')"]').click();
      cy.get('#usersTableBody tr').should('have.length.greaterThan', 0);
      
      cy.log('Tìm kiếm user "xiaogin2004"');
      cy.get('#searchUserInput').type('xiaogin2004', { delay: 50 });
      cy.wait(400); // Chờ Debounce 300ms
      cy.get('#usersTableBody').should('contain', 'xiaogin2004');
    });

    it('TC06: [Users] Mở Modal Phân Quyền Người Dùng', () => {
      cy.get('a[onclick="showSection(\'users\')"]').click();
      cy.get('#usersTableBody button.btn-outline-primary').first().click();
      cy.get('#editUserModal').should('be.visible');
      cy.get('#editUserName').should('be.disabled'); // Không cho phép đổi tên ở đây
      cy.get('#editUserRole').should('be.visible');
    });

    it('TC07: [Products] Quản lý Sản Phẩm - Xóa (Mocked để an toàn DB)', () => {
      cy.get('a[onclick="showSection(\'products\')"]').click();
      cy.intercept('DELETE', '**/api/admin/products/*', { statusCode: 200, body: { message: "Đã xóa" } }).as('delProduct');
      
      // Bấm nút xóa đầu tiên, xử lý confirm dialog của trình duyệt
      cy.on('window:confirm', () => true);
      cy.get('#productsTableBody button.btn-outline-danger').first().click();
      
      cy.wait('@delProduct');
      cy.get('.toastify').should('contain', 'Đã xóa');
    });

    it('TC08: [Auctions] Xem chi tiết Đấu giá & Lịch sử Đặt giá', () => {
      cy.get('a[onclick="showSection(\'auctions\')"]').click();
      cy.get('#auctionsTableBody button.btn-outline-info').first().click();
      cy.get('#viewAuctionModal').should('be.visible');
      cy.get('#viewAuctionProduct').should('not.be.empty');
      cy.get('#viewAuctionBids').should('be.visible');
    });

    it('TC09: [Auctions] Admin kết thúc sớm phiên đấu giá (Force End)', () => {
      cy.get('a[onclick="showSection(\'auctions\')"]').click();
      cy.intercept('POST', '**/api/admin/auctions/*/end', { statusCode: 200 }).as('endAuction');
      cy.on('window:confirm', () => true);
      
      cy.get('#auctionsTableBody').find('.fa-stop').first().click({force: true});
      cy.wait('@endAuction');
      cy.get('.toastify').should('contain', 'Đã kết thúc');
    });

    it('TC10: [Categories] Form thêm Danh mục mới (Validation & Submit)', () => {
      cy.get('a[onclick="showSection(\'categories\')"]').click();
      cy.contains('button', 'Thêm danh mục').click();
      
      cy.get('#categoryName').type('Danh Mục Test Cypress');
      cy.get('#categoryDescription').type('Mô tả auto test');
      
      cy.intercept('POST', '**/api/categories', { statusCode: 201 }).as('addCategory');
      cy.get('#categoryForm button[type="submit"]').click();
      cy.wait('@addCategory');
      cy.get('.toastify').should('contain', 'Lưu danh mục thành công');
    });

    it('TC11 & 12: [Withdrawals] Duyệt / Từ chối Rút tiền', () => {
      cy.get('a[onclick="showSection(\'withdrawals\')"]').click();
      cy.intercept('POST', '**/api/admin/withdrawals/*/process?approve=true', { statusCode: 200 }).as('approveWithdraw');
      
      cy.on('window:confirm', () => true);
      // Thử bấm duyệt
      cy.get('#withdrawalsTableBody button.btn-success').first().click({force: true});
      // Đợi request bắt đúng tham số query params `?approve=true`
      cy.wait('@approveWithdraw');
    });
  });
});