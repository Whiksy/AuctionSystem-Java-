describe('Role - Chức năng Người Bán (Seller)', () => {
  
  beforeEach(() => {
    cy.clearLocalStorage();
    cy.visit('/');
    cy.get('button[data-bs-target="#loginModal"]').click();
    cy.get('#email').clear().type('phobo0hanh@gmail.com');
    cy.get('#password').clear().type('Whisky2004');
    cy.get('#loginForm button[type="submit"]').click();
    
    // Chờ login xong và dropdown hiện ra
    cy.get('#authButtonArea button.dropdown-toggle').should('be.visible').click();
    cy.get('a[href="/seller.html"]').click();
    cy.url().should('include', '/seller.html');
    cy.wait(500); // Chờ JS khởi tạo SellerApp
  });

  it('TC01: [UI/UX] Sidebar hoạt động chuyển trang mượt mà không reload', () => {
    cy.get('a[onclick="showSection(\'products\')"]').click();
    cy.get('#products-section').should('not.have.class', 'd-none');
    cy.get('#dashboard-section').should('have.class', 'd-none');
    cy.get('#pageTitle').should('have.text', 'Danh sách sản phẩm');
  });

  it('TC02: [Thống kê] Load API thống kê Seller (Whitebox)', () => {
    cy.intercept('GET', '**/api/seller/stats').as('getStats');
    cy.visit('/seller.html'); // Reload để bắt API
    cy.wait('@getStats');
    cy.get('#totalProducts').should('be.visible');
  });

  it('TC03: [Products] Load danh sách sản phẩm và hiển thị dạng Thẻ (Cards)', () => {
    cy.get('a[onclick="showSection(\'products\')"]').click();
    cy.get('#productList .product-card').should('have.length.greaterThan', 0);
  });

  it('TC04: [Products] Thêm sản phẩm mới - Bắt lỗi Validation HTML5', () => {
    cy.get('a[onclick="showSection(\'products\')"]').click();
    cy.get('button[data-bs-target="#addProductModal"]').click();
    
    cy.log('Bỏ trống giá');
    cy.get('#productName').type('Sản phẩm Test');
    cy.get('#addProductForm button[type="submit"]').click();
    cy.get('#productPrice').invoke('prop', 'validationMessage').should('not.be.empty');
  });

  it('TC05 & TC06: [Products] Thêm SP thành công với Link Ảnh (JSON Payload Check)', () => {
    cy.get('a[onclick="showSection(\'products\')"]').click();
    cy.get('button[data-bs-target="#addProductModal"]').click();
    
    cy.get('#productName').type('Đồng hồ thông minh Test');
    cy.get('#productDescription').type('Mô tả tự động từ Cypress');
    cy.get('#productPrice').type('500000');
    cy.get('#productStock').type('10');
    
    // Chuyển sang Tab Link Online
    cy.get('button[data-bs-target="#urlTab"]').click();
    cy.get('button[onclick="addUrlInput()"]').click();
    cy.get('#urlInputsContainer input').first().type('https://via.placeholder.com/150');

    cy.intercept('POST', '**/api/products').as('addProduct');
    cy.get('#addProductForm button[type="submit"]').click();
    
    cy.wait('@addProduct').then((req) => {
      expect(req.request.body.name).to.eq('Đồng hồ thông minh Test');
      expect(req.request.body.images[0]).to.eq('https://via.placeholder.com/150');
    });
  });

  it('TC07: [Auctions] Validation Ngày kết thúc khi tạo Đấu giá', () => {
    cy.get('a[onclick="showSection(\'auctions\')"]').click();
    cy.get('button[data-bs-target="#createAuctionModal"]').click();
    
    // Điền ngày kết thúc trong quá khứ (Hôm qua)
    const pastDate = new Date(Date.now() - 86400000).toISOString().slice(0,16);
    cy.get('#endTime').type(pastDate);
    cy.get('#createAuctionForm button[type="submit"]').click();
    
    cy.get('.toastify').should('contain', 'Thời gian kết thúc phải ở trong tương lai');
  });

  it('TC08 & TC09: [Auctions] Xem chi tiết Đấu giá & Lịch sử giá', () => {
    cy.get('a[onclick="showSection(\'auctions\')"]').click();
    cy.get('#auctionTableBody button').contains('Chi tiết').first().click();
    cy.get('#auctionDetailModal').should('be.visible');
    cy.get('#detailProductName').should('not.be.empty');
  });

  it('TC10: [Auctions] Tính năng Đăng lại (Relist) cho SP ế', () => {
    cy.get('a[onclick="showSection(\'auctions\')"]').click();
    cy.intercept('POST', '**/api/seller/auctions/*/relist', { statusCode: 200 }).as('relist');
    
    // Mock hàm prompt của JS để tự điền "3" ngày
    cy.window().then((win) => { cy.stub(win, 'prompt').returns('3'); });
    
    cy.get('#auctionTableBody').find('.fa-redo').first().click({force: true});
    cy.wait('@relist');
    cy.get('.toastify').should('contain', 'Đăng lại thành công');
  });

  it('TC11 & TC12: [Sold Items] Xem đơn đã bán và Quét mã Giao hàng', () => {
    cy.get('a[onclick="showSection(\'soldItems\')"]').click();
    cy.get('#soldItemsTableBody tr').should('exist');
    
    // Stub prompt nhập mã
    cy.window().then((win) => { cy.stub(win, 'prompt').returns('AP-000123'); });
    cy.intercept('POST', '**/api/seller/verify-pickup', { statusCode: 200 }).as('verifyCode');
    cy.get('#soldItemsTableBody button').contains('Nhập mã').first().click({force: true});
  });
});